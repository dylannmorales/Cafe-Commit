package com.koffelin.venta.service;

import com.koffelin.venta.entity.Venta;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CompraServiceTest {
    
    private static final String SESION = "Bearer t";
    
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
        when(productos.descontarStock(lineas, SESION)).thenReturn(List.of(
                new ProductoVendido(1L, "Café Kotlin", 2500.0),
                new ProductoVendido(3L, "Croissant Debug", 2000.0)));
        
        Venta venta = service.comprar(7L, lineas, SESION);
        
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
    void sinStockNoGuardaLaVenta() {
        when(productos.descontarStock(any(), any())).thenThrow(new SinStockException("No hay stock"));
        
        assertThatThrownBy(() -> service.comprar(7L, List.of(new LineaCompra(1L, 1)), SESION))
                .isInstanceOf(SinStockException.class);
        verify(ventas, never()).save(any());
        verify(productos, never()).devolverStock(any(), any());
    }
    
    @Test
    void siFallaElGuardadoDevuelveElStock() {
        LineaCompra linea = new LineaCompra(1L, 2);
        when(productos.descontarStock(any(), any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Café Kotlin", 2500.0)));
        when(ventas.save(any())).thenThrow(new IllegalStateException("sin base"));
        
        assertThatThrownBy(() -> service.comprar(7L, List.of(linea), SESION)).hasMessage("sin base");
        verify(productos).devolverStock(linea, SESION);
    }
    
    @Test
    void rechazaCantidadesInvalidasSinTocarElStock() {
        assertThatThrownBy(() -> service.comprar(7L, List.of(new LineaCompra(1L, -5)), SESION))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.comprar(7L, List.of(), SESION))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(productos);
    }
    
    private Venta comprarUno(double precio) {
        when(productos.descontarStock(any(), any()))
                .thenReturn(List.of(new ProductoVendido(1L, "Producto", precio)));
        return service.comprar(7L, List.of(new LineaCompra(1L, 1)), SESION);
    }
}
