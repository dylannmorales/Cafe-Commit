package com.koffelin.venta.pago;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.producto.ProductoClient;
import com.koffelin.venta.producto.ProductoVendido;
import com.koffelin.venta.repository.VentaRepository;
import com.koffelin.venta.sesion.SesionClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Recorre el pago con la base de datos y las rutas reales. Solo Transbank y los otros servicios son simulados. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pagos;MODE=MariaDB;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class PagoTest {
    
    private static final TransbankFalso transbank = new TransbankFalso();
    private static final String RETORNO = "/api/ventas/pagos/retorno";
    
    @DynamicPropertySource
    static void usarTransbankFalso(DynamicPropertyRegistry propiedades) {
        propiedades.add("webpay.url", transbank::url);
    }
    
    @Autowired
    private MockMvc mvc;
    
    @Autowired
    private VentaRepository ventas;
    
    @Autowired
    private PagoService pagos;
    
    @MockBean
    private SesionClient sesiones;
    
    @MockBean
    private ProductoClient productos;
    
    @BeforeEach
    void preparar() {
        ventas.deleteAll();
        transbank.reiniciar();
        when(sesiones.usuario("ana")).thenReturn(Optional.of(new SesionClient.UsuarioSesion(7L, "Ana", "CLIENTE")));
        when(sesiones.usuario("beto")).thenReturn(Optional.of(new SesionClient.UsuarioSesion(8L, "Beto", "CLIENTE")));
        when(sesiones.usuario("jefa")).thenReturn(Optional.of(new SesionClient.UsuarioSesion(1L, "Jefa", "ADMIN")));
        when(productos.descontarStock(any())).thenReturn(List.of(new ProductoVendido(1L, "Latte", 3000.0, List.of())));
    }
    
    @Test
    void elPedidoLlegaAlLocalRecienCuandoSePaga() throws Exception {
        JsonNode venta = comprar();
        assertThat(venta.at("/estado").asText()).isEqualTo("POR_PAGAR");
        assertThat(venta.at("/pago/token").isMissingNode()).isTrue();
        assertThat(transbank.solicitud.get("amount").asInt()).isEqualTo(6000);
        assertThat(transbank.solicitud.get("buy_order").asText()).hasSizeLessThanOrEqualTo(26);
        assertThat(transbank.solicitud.get("return_url").asText()).isEqualTo("http://localhost" + RETORNO);
        assertThat(pedidosDe("ana")).isEmpty();
        assertThat(leer(como("jefa", get("/api/ventas/todas")))).isEmpty();
        
        mvc.perform(get(venta.at("/pago/pagina").asText()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"" + transbank.token + "\"")));
        volver("token_ws", transbank.token, "Pago aprobado");
        
        JsonNode pagada = pedidosDe("ana").get(0);
        assertThat(pagada.at("/estado").asText()).isEqualTo("PENDIENTE");
        assertThat(pagada.at("/pago/estado").asText()).isEqualTo("PAGADO");
        assertThat(pagada.at("/pago/tarjeta").asText()).isEqualTo("6623");
        assertThat(pagada.at("/pago/pagina").isMissingNode()).isTrue();
    }
    
    @Test
    void recargarLaVueltaNoConfirmaDosVeces() throws Exception {
        comprar();
        volver("token_ws", transbank.token, "Pago aprobado");
        volver("token_ws", transbank.token, "Pago aprobado");
        
        assertThat(transbank.llamadas).containsOnlyOnce("PUT/{token}");
        assertThat(pedidosDe("ana")).hasSize(1);
    }
    
    @Test
    void siElBancoRechazaVuelveElStockUnaVez() throws Exception {
        JsonNode venta = comprar();
        transbank.elBancoRechaza = true;
        volver("token_ws", transbank.token, "El banco rechazó el pago");
        volver("token_ws", transbank.token, "El banco rechazó el pago");
        
        assertThat(estadoDe(venta)).isEqualTo("NO_PAGADO RECHAZADO");
        assertThat(pedidosDe("ana")).isEmpty();
        verify(productos, times(1)).devolverStock(any());
    }
    
    @Test
    void anularODejarVencerElFormularioNoConfirmaElPago() throws Exception {
        JsonNode anulada = comprar();
        volver("TBK_TOKEN", transbank.token, "No se hizo el pago");
        assertThat(estadoDe(anulada)).isEqualTo("NO_PAGADO ANULADO");
        
        JsonNode vencida = comprar();
        volver("TBK_ID_SESION", transbank.solicitud.get("session_id").asText(), "No se hizo el pago");
        assertThat(estadoDe(vencida)).isEqualTo("NO_PAGADO VENCIDO");
        
        assertThat(transbank.llamadas).doesNotContain("PUT/{token}");
        verify(productos, times(2)).devolverStock(any());
    }
    
    @Test
    void siSePierdeLaRespuestaAlConfirmarSePreguntaElEstado() throws Exception {
        JsonNode venta = comprar();
        transbank.pierdeLaRespuesta = true;
        volver("token_ws", transbank.token, "Pago aprobado");
        
        assertThat(estadoDe(venta)).isEqualTo("PENDIENTE PAGADO");
    }
    
    @Test
    void conTransbankCaidoElPagoQuedaEnEsperaYSeResuelveDespues() throws Exception {
        JsonNode venta = comprar();
        transbank.caido = true;
        volver("token_ws", transbank.token, "Estamos comprobando tu pago");
        como("ana", post("/api/ventas/" + venta.get("id") + "/pago/abandonar")).andExpect(status().isServiceUnavailable());
        assertThat(estadoDe(venta)).isEqualTo("POR_PAGAR INICIADO");
        
        // Alcanzó a confirmarse, aunque aquí no se supo
        transbank.caido = false;
        transbank.estado = "AUTHORIZED";
        pagos.revisarPendientes();
        assertThat(estadoDe(venta)).as("Todavía está dentro del plazo").isEqualTo("POR_PAGAR INICIADO");
        envejecer(venta);
        pagos.revisarPendientes();
        assertThat(estadoDe(venta)).isEqualTo("PENDIENTE PAGADO");
    }
    
    @Test
    void loQueNadieTerminoDePagarVenceYDevuelveElStock() throws Exception {
        JsonNode venta = comprar();
        envejecer(venta);
        pagos.revisarPendientes();
        pagos.revisarPendientes();
        
        assertThat(estadoDe(venta)).isEqualTo("NO_PAGADO VENCIDO");
        verify(productos, times(1)).devolverStock(any());
        // Volver después de vencido no confirma, así que no se cobra
        volver("token_ws", transbank.token, "No se hizo el pago");
        assertThat(transbank.llamadas).doesNotContain("PUT/{token}");
    }
    
    @Test
    void siSeAbandonaMientrasSePagaSeDevuelveElDinero() throws Exception {
        JsonNode venta = comprar();
        Venta enEspera = ventas.findByPagoToken(transbank.token).orElseThrow();
        transbank.alConfirmar = () -> ventas.cerrarSinPago(enEspera.getId(), EstadoPago.ANULADO);
        volver("token_ws", transbank.token, "El pago se devuelve a tu tarjeta");
        
        assertThat(estadoDe(venta)).isEqualTo("NO_PAGADO DEVUELTO");
        assertThat(transbank.estado).isEqualTo("REVERSED");
    }
    
    @Test
    void cancelarUnPedidoPagadoDevuelveElDineroYReintentaSiFalla() throws Exception {
        JsonNode venta = comprar();
        volver("token_ws", transbank.token, "Pago aprobado");
        transbank.caido = true;
        como("ana", post("/api/ventas/" + venta.get("id") + "/cancelar")).andExpect(status().isOk());
        assertThat(estadoDe(venta)).isEqualTo("CANCELADO POR_DEVOLVER");
        
        // La devolución se hace, pero se pierde la respuesta. Después no se devuelve de nuevo
        transbank.caido = false;
        transbank.pierdeLaRespuesta = true;
        pagos.revisarPendientes();
        assertThat(estadoDe(venta)).isEqualTo("CANCELADO POR_DEVOLVER");
        transbank.llamadas.clear();
        pagos.revisarPendientes();
        assertThat(estadoDe(venta)).isEqualTo("CANCELADO DEVUELTO");
        assertThat(transbank.llamadas).containsExactly("GET/{token}");
    }
    
    @Test
    void unPedidoSinPagarNoSePreparaNiSeCancela() throws Exception {
        String ruta = "/api/ventas/" + comprar().get("id");
        como("jefa", put(ruta + "/estado").contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"LISTO\"}"))
                .andExpect(status().isConflict());
        como("ana", post(ruta + "/cancelar")).andExpect(status().isConflict());
        verify(productos, never()).devolverStock(any());
    }
    
    @Test
    void reintentarLaMismaCompraNoCreaOtroCobro() throws Exception {
        JsonNode primera = comprar();
        assertThat(comprar().get("id")).isEqualTo(primera.get("id"));
        assertThat(transbank.llamadas).containsExactly("POST");
        
        // Después de anular, la misma compra se puede intentar otra vez
        volver("TBK_TOKEN", transbank.token, "No se hizo el pago");
        assertThat(comprar().get("id")).isNotEqualTo(primera.get("id"));
    }
    
    @Test
    void siTransbankNoRespondeAlComprarNoSeReservaNada() throws Exception {
        transbank.caido = true;
        pedir().andExpect(status().isServiceUnavailable());
        verify(productos).devolverStock(any());
        
        transbank.caido = false;
        assertThat(comprar().at("/estado").asText()).isEqualTo("POR_PAGAR");
    }
    
    @Test
    void cadaPersonaSoloAbandonaSusPagos() throws Exception {
        JsonNode venta = comprar();
        String ruta = "/api/ventas/" + venta.get("id") + "/pago/abandonar";
        mvc.perform(post(ruta)).andExpect(status().isUnauthorized());
        como("beto", post(ruta)).andExpect(status().isNotFound());
        assertThat(leer(como("ana", post(ruta))).at("/estado").asText()).isEqualTo("NO_PAGADO");
    }
    
    @Test
    void unaVueltaDesconocidaNoCambiaNada() throws Exception {
        mvc.perform(get(RETORNO)).andExpect(status().isNotFound());
        mvc.perform(get(RETORNO).param("token_ws", "inventado")).andExpect(status().isNotFound());
        mvc.perform(get("/api/ventas/pagos/inventado")).andExpect(status().isNotFound());
        assertThat(transbank.llamadas).isEmpty();
    }
    
    private ResultActions pedir() throws Exception {
        return como("ana", post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("""
                {"detalles":[{"idProducto":1,"cantidad":2}],"entrega":{"tipo":"RETIRO"},
                 "clave":"abc","medioPago":"WEBPAY"}"""));
    }
    
    private JsonNode comprar() throws Exception {
        return leer(pedir().andExpect(status().isCreated()));
    }
    
    private ResultActions como(
            String quien, MockHttpServletRequestBuilder peticion) throws Exception {
        return mvc.perform(peticion.header("Authorization", quien));
    }
    
    private JsonNode leer(ResultActions respuesta) throws Exception {
        return new ObjectMapper().readTree(respuesta.andReturn().getResponse().getContentAsByteArray());
    }
    
    private JsonNode pedidosDe(String quien) throws Exception {
        return leer(como(quien, get("/api/ventas")));
    }
    
    private String estadoDe(JsonNode venta) throws Exception {
        JsonNode actual = leer(como("ana", get("/api/ventas/" + venta.get("id"))));
        return actual.at("/estado").asText() + " " + actual.at("/pago/estado").asText();
    }
    
    private void volver(String parametro, String valor, String titulo) throws Exception {
        mvc.perform(get(RETORNO).param(parametro, valor))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<h1>" + titulo + "</h1>")));
    }
    
    private void envejecer(JsonNode venta) {
        Venta guardada = ventas.findById(venta.get("id").asLong()).orElseThrow();
        guardada.setFechaVenta(guardada.getFechaVenta().minus(PagoService.PLAZO).minusMinutes(1));
        ventas.save(guardada);
    }
}
