package com.koffelin.venta.service;

import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.producto.LineaCompra;
import com.koffelin.venta.producto.ProductoClient;
import com.koffelin.venta.producto.ProductoVendido;
import com.koffelin.venta.producto.SinStockException;
import com.koffelin.venta.repository.DetalleVentaRepository;
import com.koffelin.venta.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CompraServiceTest {
    
    private final ProductoClient productos = mock(ProductoClient.class);
    private final VentaRepository ventas = mock(VentaRepository.class);
    private final VentaService ventaService = new VentaService();
    // Lunes 4 de enero de 2027, 15:22 en Chile
    private final Horario horario = HorarioTest.a("2027-01-04T15:22:00");
    private final CompraService service = new CompraService(productos, ventaService, horario);
    
    @BeforeEach
    void preparar() {
        ReflectionTestUtils.setField(ventaService, "ventaRepository", ventas);
        ReflectionTestUtils.setField(ventaService, "detalleVentaRepository", mock(DetalleVentaRepository.class));
        when(ventas.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    
    @Test
    void usaElPrecioDelMenuYSumaElEnvio() {
        List<LineaCompra> lineas = List.of(new LineaCompra(1L, 2), new LineaCompra(3L, 1));
        when(productos.descontarStock(lineas)).thenReturn(List.of(
                new ProductoVendido(1L, "Café Kotlin", 2500.0, TODAS),
                new ProductoVendido(3L, "Croissant Debug", 2000.0, List.of())));
        
        Venta venta = comprar(lineas);
        
        assertThat(venta.getIdUsuario()).isEqualTo(7L);
        assertThat(venta.getEnvio()).isEqualTo(2000.0);
        assertThat(venta.getTotal()).isEqualTo(9000.0);
        assertThat(venta.getDetalles()).extracting("idProducto").containsExactly(1L, 3L);
        assertThat(venta.getDetalles()).extracting("nombreProducto")
                .containsExactly("Café Kotlin", "Croissant Debug");
    }
    
    @Test
    void elEnvioEsGratisSoloSobreDiezMil() {
        assertThat(comprarUno(10000.0).getEnvio()).isEqualTo(2000.0);
        assertThat(comprarUno(10001.0).getEnvio()).isZero();
        assertThat(comprarUno(10001.0).getTotal()).isEqualTo(10001.0);
    }
    
    @Test
    void cancelarDevuelveElStockUnaSolaVez() {
        Venta venta = new Venta(7L, 5000.0);
        venta.setDetalles(List.of(new DetalleVenta(1L, 2, 2500.0)));
        when(ventas.findById(1L)).thenReturn(Optional.of(venta));
        when(ventas.cambiarEstado(1L, "PENDIENTE", "CANCELADO")).thenReturn(1, 0);
        
        service.cancelar(1L, 7L, false);
        assertThatThrownBy(() -> service.cancelar(1L, 7L, false)).isInstanceOf(IllegalStateException.class);
        
        verify(productos, times(1)).devolverStock(List.of(new LineaCompra(1L, 2)));
    }
    
    @Test
    void sinStockNoGuardaLaVenta() {
        when(productos.descontarStock(any())).thenThrow(new SinStockException("No hay stock"));
        
        assertThatThrownBy(() -> comprar(List.of(new LineaCompra(1L, 1))))
                .isInstanceOf(SinStockException.class);
        verify(ventas, never()).save(any());
        verify(productos, never()).devolverStock(any());
    }
    
    @Test
    void siFallaElGuardadoDevuelveElStock() {
        LineaCompra linea = new LineaCompra(1L, 2);
        when(productos.descontarStock(any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Café Kotlin", 2500.0, TODAS)));
        when(ventas.save(any())).thenThrow(new IllegalStateException("sin base"));
        
        assertThatThrownBy(() -> comprar(List.of(linea))).hasMessage("sin base");
        verify(productos).devolverStock(List.of(linea));
    }
    
    @Test
    void rechazaCantidadesInvalidasSinTocarElStock() {
        assertThatThrownBy(() -> comprar(List.of(new LineaCompra(1L, -5))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> comprar(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(productos);
    }
    
    @Test
    void elRetiroNoCobraEnvioYCalculaLaHora() {
        cafe();
        
        Venta venta = service.comprar(7L, "Ana Díaz", UNO, Entrega.retiro(LocalDateTime.of(2027, 1, 4, 16, 0)), "  Sin espuma ", false, null, null);
        
        assertThat(venta.getEnvio()).isZero();
        assertThat(venta.getTotal()).isEqualTo(2500.0);
        assertThat(venta.getHoraEntrega()).isEqualTo("2027-01-04T16:00:00");
        assertThat(venta.getFechaVenta()).isEqualTo("2027-01-04T15:22:00");
        assertThat(venta.getNombreCliente()).isEqualTo("Ana Díaz");
        assertThat(venta.getNota()).isEqualTo("Sin espuma");
    }
    
    @Test
    void sumaElPrecioDeLasOpciones() {
        cafe();
        
        Venta venta = comprar(List.of(new LineaCompra(1L, 2, List.of(Opcion.GRANDE, Opcion.AVENA))));
        
        assertThat(venta.getDetalles().get(0).getSubtotal()).isEqualTo(8000.0);
        assertThat(venta.getDetalles().get(0).getListaOpciones()).containsExactly("GRANDE", "AVENA");
    }
    
    @Test
    void rechazaDosTamanosSinTocarElStock() {
        LineaCompra linea = new LineaCompra(1L, 1, List.of(Opcion.MEDIANO, Opcion.GRANDE));
        
        assertThatThrownBy(() -> comprar(List.of(linea))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(productos);
    }
    
    @Test
    void noPersonalizaComidaYDevuelveElStock() {
        when(productos.descontarStock(any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Croissant", 2000.0, List.of())));
        List<LineaCompra> lineas = List.of(new LineaCompra(1L, 1, List.of(Opcion.AVENA)));
        
        assertThatThrownBy(() -> comprar(lineas)).hasMessage("Croissant no admite esas opciones");
        verify(productos).devolverStock(lineas);
    }
    
    @Test
    void canjearPuntosDescuentaYGastaCien() {
        cafe();
        when(ventas.puntosDisponibles(7L)).thenReturn(100);
        
        Venta venta = service.comprar(7L, "Ana Díaz", UNO, ENVIO, null, true, null, null);
        
        assertThat(venta.getTotal()).isEqualTo(3500.0);
        assertThat(venta.getPuntosUsados()).isEqualTo(100);
        assertThat(venta.getPuntosGanados()).isEqualTo(15);
    }
    
    @Test
    void reintentarConLaMismaClaveNoCreaOtroPedido() {
        cafe();
        Venta venta = service.comprar(7L, "Ana", UNO, ENVIO, null, false, "abc", null);
        assertThat(venta.getClave()).isEqualTo("abc");
        when(ventas.findByIdUsuarioAndClave(7L, "abc")).thenReturn(Optional.of(venta));
        
        assertThat(service.comprar(7L, "Ana", UNO, ENVIO, null, false, "abc", null)).isSameAs(venta);
        
        verify(productos).descontarStock(any());
        verify(ventas).save(any());
    }
    
    @Test
    void sinPuntosSuficientesNoCompra() {
        when(ventas.puntosDisponibles(7L)).thenReturn(99);
        
        assertThatThrownBy(() -> service.comprar(7L, "Ana Díaz", UNO, ENVIO, null, true, null, null))
                .hasMessage("No tienes puntos suficientes");
        verifyNoInteractions(productos);
    }
    
    @Test
    void unTeNoAdmiteUnShotDeCafe() {
        when(productos.descontarStock(any()))
                .thenReturn(List.of(new ProductoVendido(7L, "Té verde", 2000.0, List.of("TAMANO", "DULZOR"))));
        
        assertThatThrownBy(() -> comprar(List.of(new LineaCompra(7L, 1, List.of(Opcion.SHOT_EXTRA)))))
                .hasMessage("Té verde no admite esas opciones");
        assertThat(comprar(List.of(new LineaCompra(7L, 1, List.of(Opcion.GRANDE, Opcion.AZUCAR)))).getTotal())
                .isEqualTo(5000.0);
    }
    
    @Test
    void elEnvioExigeDireccionComunaYCelular() {
        for (Entrega mala : List.of(
                envio("12", "Santiago", "912345678"),
                envio("Moneda 970", "Valparaíso", "912345678"),
                envio("Moneda 970", "Santiago", "22345678"),
                new Entrega(null, null, null, null, null))) {
            assertThatThrownBy(() -> service.comprar(7L, "Ana", UNO, mala, null, false, null, null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> service.comprar(7L, "Ana", UNO, null, null, false, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(productos);
        assertThat(envio("Moneda 970", "Santiago", "+56 9 1234 5678").telefono()).isEqualTo("912345678");
    }
    
    @Test
    void unaHoraQueYaPasoNoTocaElStock() {
        Entrega tarde = Entrega.retiro(LocalDateTime.of(2027, 1, 4, 15, 0));
        
        assertThatThrownBy(() -> service.comprar(7L, "Ana", UNO, tarde, null, false, null, null))
                .hasMessage("Esa hora ya no está disponible. Elige otra");
        verifyNoInteractions(productos);
    }
    
    private static final List<String> TODAS = List.of("TAMANO", "LECHE", "DULZOR", "SHOT", "SABOR");
    private static final Entrega ENVIO = envio("Moneda 970", "Santiago", "912345678");
    
    private static Entrega envio(String direccion, String comuna, String telefono) {
        return new Entrega(Entrega.Tipo.ENVIO, null, direccion, comuna, telefono);
    }
    
    private static final List<LineaCompra> UNO = List.of(new LineaCompra(1L, 1));
    
    private void cafe() {
        when(productos.descontarStock(any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Americano", 2500.0, TODAS)));
    }
    
    private Venta comprar(List<LineaCompra> lineas) {
        return service.comprar(7L, "Ana Díaz", lineas, ENVIO, null, false, null, null);
    }
    
    private Venta comprarUno(double precio) {
        when(productos.descontarStock(any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Producto", precio, TODAS)));
        return comprar(List.of(new LineaCompra(1L, 1)));
    }
}
