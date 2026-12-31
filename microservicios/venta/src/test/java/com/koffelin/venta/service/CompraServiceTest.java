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
    private final CompraService service = new CompraService(productos, ventaService);
    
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
                new ProductoVendido(1L, "Café Kotlin", 2500.0, 1),
                new ProductoVendido(3L, "Croissant Debug", 2000.0, 4)));
        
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
                .thenReturn(List.of(new ProductoVendido(1L, "Café Kotlin", 2500.0, 1)));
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
        
        Venta venta = service.comprar(7L, UNO, new Entrega(Entrega.Tipo.RETIRO, 30, null), false, null);
        
        assertThat(venta.getEnvio()).isZero();
        assertThat(venta.getTotal()).isEqualTo(2500.0);
        assertThat(venta.getHoraEntrega()).isEqualTo(venta.getFechaVenta().plusMinutes(30));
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
                .thenReturn(List.of(new ProductoVendido(1L, "Croissant", 2000.0, 4)));
        List<LineaCompra> lineas = List.of(new LineaCompra(1L, 1, List.of(Opcion.AVENA)));
        
        assertThatThrownBy(() -> comprar(lineas)).hasMessage("Croissant no se puede personalizar");
        verify(productos).devolverStock(lineas);
    }
    
    @Test
    void canjearPuntosDescuentaYGastaCien() {
        cafe();
        when(ventas.puntosDisponibles(7L)).thenReturn(100);
        
        Venta venta = service.comprar(7L, UNO, Entrega.porDefecto(), true, null);
        
        assertThat(venta.getTotal()).isEqualTo(3500.0);
        assertThat(venta.getPuntosUsados()).isEqualTo(100);
        assertThat(venta.getPuntosGanados()).isEqualTo(15);
    }
    
    @Test
    void reintentarConLaMismaClaveNoCreaOtroPedido() {
        cafe();
        Venta venta = service.comprar(7L, UNO, Entrega.porDefecto(), false, "abc");
        assertThat(venta.getClave()).isEqualTo("abc");
        when(ventas.findByIdUsuarioAndClave(7L, "abc")).thenReturn(Optional.of(venta));
        
        assertThat(service.comprar(7L, UNO, Entrega.porDefecto(), false, "abc")).isSameAs(venta);
        
        verify(productos).descontarStock(any());
        verify(ventas).save(any());
    }
    
    @Test
    void sinPuntosSuficientesNoCompra() {
        when(ventas.puntosDisponibles(7L)).thenReturn(99);
        
        assertThatThrownBy(() -> service.comprar(7L, UNO, Entrega.porDefecto(), true, null))
                .hasMessage("No tienes puntos suficientes");
        verifyNoInteractions(productos);
    }
    
    private static final List<LineaCompra> UNO = List.of(new LineaCompra(1L, 1));
    
    private void cafe() {
        when(productos.descontarStock(any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Americano", 2500.0, 1)));
    }
    
    private Venta comprar(List<LineaCompra> lineas) {
        return service.comprar(7L, lineas, Entrega.porDefecto(), false, null);
    }
    
    private Venta comprarUno(double precio) {
        when(productos.descontarStock(any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Producto", precio, 1)));
        return comprar(List.of(new LineaCompra(1L, 1)));
    }
}
