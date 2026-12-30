package com.koffelin.venta.producto;

import com.koffelin.venta.sesion.Espera;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Descuenta y devuelve stock en el servicio de productos. */
@Component
public class ProductoClient {
    
    private final RestClient productos;
    
    public ProductoClient(
            @Value("${servicios.producto.url}") String url, @Value("${servicios.clave}") String clave) {
        this.productos = RestClient.builder()
                .baseUrl(url)
                .requestFactory(Espera.limitada())
                .defaultHeader("X-Clave-Interna", clave)
                .build();
    }
    
    public List<ProductoVendido> descontarStock(List<LineaCompra> lineas) {
        try {
            return List.of(productos.post()
                    .uri("/api/productos/stock/descontar")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(lineas)
                    .retrieve()
                    .body(ProductoVendido[].class));
        } catch (HttpClientErrorException.Conflict e) {
            throw new SinStockException(e.getResponseBodyAs(Error.class).mensaje());
        }
    }
    
    public void devolverStock(List<LineaCompra> lineas) {
        productos.post()
                .uri("/api/productos/stock/devolver")
                .contentType(MediaType.APPLICATION_JSON)
                .body(lineas)
                .retrieve()
                .toBodilessEntity();
    }
    
    private record Error(String mensaje) {
    }
}
