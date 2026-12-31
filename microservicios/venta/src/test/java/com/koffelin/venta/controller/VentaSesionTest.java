package com.koffelin.venta.controller;

import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.pago.PagoService;
import com.koffelin.venta.pago.WebpayClient;
import com.koffelin.venta.producto.LineaCompra;
import com.koffelin.venta.producto.SinStockException;
import com.koffelin.venta.service.CompraService;
import com.koffelin.venta.service.Entrega;
import com.koffelin.venta.service.Estado;
import com.koffelin.venta.service.Horario;
import com.koffelin.venta.service.Opcion;
import com.koffelin.venta.service.VentaService;
import com.koffelin.venta.sesion.AccesoInterno;
import com.koffelin.venta.sesion.SesionClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VentaController.class)
@Import(AccesoInterno.class)
class VentaSesionTest {
    
    private static final String ANA = "Bearer ana";
    private static final String JEFA = "Bearer jefa";
    private static final String COMPRA = "{\"detalles\":[{\"idProducto\":1,\"cantidad\":2}]}";
    
    @Autowired
    private MockMvc mvc;
    
    @MockBean
    private SesionClient sesiones;
    
    @MockBean
    private VentaService ventas;
    
    @MockBean
    private CompraService compras;
    
    @MockBean
    private Horario horario;
    
    @MockBean
    private PagoService pagos;
    
    @MockBean
    private WebpayClient webpay;
    
    @BeforeEach
    void iniciarSesion() {
        when(sesiones.usuario(ANA)).thenReturn(Optional.of(new SesionClient.UsuarioSesion(7L, "Ana Díaz", "CLIENTE")));
        when(sesiones.usuario(JEFA)).thenReturn(Optional.of(new SesionClient.UsuarioSesion(1L, "Jefa", "ADMIN")));
        when(pagos.iniciar(any(), any())).thenAnswer(i -> i.getArgument(0));
        when(pagos.devolver(any())).thenAnswer(i -> i.getArgument(0));
    }
    
    @Test
    void sinSesionResponde401() throws Exception {
        mvc.perform(get("/api/ventas")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content(COMPRA))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debes iniciar sesión"));
        verifyNoInteractions(ventas, compras);
    }
    
    @Test
    void listaSoloLasVentasDeQuienInicioSesion() throws Exception {
        when(ventas.obtenerVentasPorUsuario(7L)).thenReturn(List.of(new Venta(7L, 5000.0)));
        
        mvc.perform(get("/api/ventas").header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
    
    @Test
    void noMuestraLaVentaDeOtraPersona() throws Exception {
        when(ventas.obtenerVentaPorId(1L)).thenReturn(Optional.of(new Venta(8L, 5000.0)));
        
        mvc.perform(get("/api/ventas/1").header("Authorization", ANA)).andExpect(status().isNotFound());
    }
    
    @Test
    void compraANombreDeQuienInicioSesion() throws Exception {
        when(compras.comprar(any(), any(), any(), any(), any(), anyBoolean(), any(), any())).thenReturn(new Venta(7L, 7000.0));
        
        mvc.perform(post("/api/ventas").header("Authorization", ANA)
                        .contentType(MediaType.APPLICATION_JSON).content(COMPRA))
                .andExpect(status().isCreated());
        verify(compras).comprar(eq(7L), eq("Ana Díaz"), any(), any(), any(), eq(false), isNull(), isNull());
    }
    
    @Test
    void cadaDetalleNoRepiteLaVenta() throws Exception {
        Venta venta = new Venta(7L, 7000.0);
        DetalleVenta detalle = new DetalleVenta(10L, 2, 2500.0);
        detalle.setVenta(venta);
        venta.setDetalles(List.of(detalle));
        when(ventas.obtenerVentaPorId(20L)).thenReturn(Optional.of(venta));
        
        mvc.perform(get("/api/ventas/20").header("Authorization", ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles[0].subtotal").value(5000.0))
                .andExpect(jsonPath("$.detalles[0].venta").doesNotExist());
    }
    
    @Test
    void rechazaUnaCantidadQueNoEsNumero() throws Exception {
        mvc.perform(post("/api/ventas").header("Authorization", ANA).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"detalles\":[{\"idProducto\":1,\"cantidad\":\"dos\"}]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(compras);
    }
    
    @Test
    void sinStockResponde409ConElMotivo() throws Exception {
        when(compras.comprar(any(), any(), any(), any(), any(), anyBoolean(), any(), any())).thenThrow(new SinStockException("No hay stock"));
        
        mvc.perform(post("/api/ventas").header("Authorization", ANA)
                        .contentType(MediaType.APPLICATION_JSON).content(COMPRA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No hay stock"));
    }
    
    @Test
    void soloUnAdministradorCambiaElEstado() throws Exception {
        String listo = "{\"estado\":\"LISTO\",\"desde\":\"EN_PREPARACION\"}";
        
        mvc.perform(put("/api/ventas/1/estado").header("Authorization", ANA)
                        .contentType(MediaType.APPLICATION_JSON).content(listo))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/ventas/todas").header("Authorization", ANA)).andExpect(status().isForbidden());
        verifyNoInteractions(ventas);
        
        when(ventas.actualizarEstadoVenta(1L, Estado.EN_PREPARACION, Estado.LISTO)).thenReturn(new Venta(7L, 5000.0));
        mvc.perform(put("/api/ventas/1/estado").header("Authorization", JEFA)
                        .contentType(MediaType.APPLICATION_JSON).content(listo))
                .andExpect(status().isOk());
    }
    
    @Test
    void rechazaUnEstadoQueNoExiste() throws Exception {
        mvc.perform(put("/api/ventas/1/estado").header("Authorization", JEFA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"PERDIDO\"}"))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    void leeLasOpcionesYLaEntrega() throws Exception {
        when(ventas.puntosDisponibles(7L)).thenReturn(40);
        mvc.perform(get("/api/ventas/puntos").header("Authorization", ANA))
                .andExpect(jsonPath("$.disponibles").value(40));
        
        mvc.perform(post("/api/ventas").header("Authorization", ANA).contentType(MediaType.APPLICATION_JSON)
                .content("{\"detalles\":[{\"idProducto\":1,\"cantidad\":1,\"opciones\":[\"AVENA\"]}],"
                        + "\"entrega\":{\"tipo\":\"RETIRO\",\"hora\":\"2027-01-04T15:40\"},"
                        + "\"nota\":\"Sin espuma\",\"usarPuntos\":true,\"clave\":\"abc\"}"));
        verify(compras).comprar(7L, "Ana Díaz", List.of(new LineaCompra(1L, 1, List.of(Opcion.AVENA))),
                Entrega.retiro(LocalDateTime.of(2027, 1, 4, 15, 40)), "Sin espuma", true, "abc", null);
    }
    
    @Test
    void cancelaANombreDeQuienInicioSesion() throws Exception {
        when(compras.cancelar(1L, 7L, false)).thenReturn(new Venta(7L, 5000.0));
        when(compras.cancelar(2L, 7L, false)).thenThrow(new IllegalStateException("Ya se prepara"));
        
        mvc.perform(post("/api/ventas/1/cancelar")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ventas/1/cancelar").header("Authorization", ANA)).andExpect(status().isOk());
        mvc.perform(post("/api/ventas/2/cancelar").header("Authorization", ANA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya se prepara"));
    }
    
    @Test
    void soloLosServiciosDesvinculanUnaCuenta() throws Exception {
        String ruta = "/api/ventas/usuarios/7/desvincular";
        mvc.perform(post(ruta).servletPath(ruta).header("Authorization", JEFA)
                        .with(peticion -> {
                            peticion.setRemoteAddr("192.168.1.20");
                            return peticion;
                        }))
                .andExpect(status().isForbidden());
        verifyNoInteractions(ventas);
        
        mvc.perform(post(ruta).servletPath(ruta)).andExpect(status().isNoContent());
        verify(ventas).desvincular(7L);
    }
    
    @Test
    void lasHorasDeRetiroSeVenSinSesion() throws Exception {
        LocalDateTime ahora = LocalDateTime.of(2027, 1, 4, 15, 22);
        when(horario.ahora()).thenReturn(ahora);
        when(horario.estaAbierto(ahora)).thenReturn(true);
        when(horario.disponibles()).thenReturn(List.of(LocalDateTime.of(2027, 1, 4, 15, 40)));
        
        mvc.perform(get("/api/ventas/horas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.abierto").value(true))
                .andExpect(jsonPath("$.horas[0]").value("2027-01-04T15:40:00"));
    }
}
