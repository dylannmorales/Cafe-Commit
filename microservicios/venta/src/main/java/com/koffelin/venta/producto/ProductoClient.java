package com.koffelin.venta.producto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Descuenta y devuelve stock en el servicio de productos, con la sesión de quien compra. */
@Component
public class ProductoClient {
    
    private final RestClient productos;
    
    public ProductoClient(@Value("${servicios.producto.url}") String url) {
        this.productos = RestClient.create(url);
    }
    
    public List<ProductoVendido> descontarStock(List<LineaCompra> lineas, String autorizacion) {
        try {
            return List.of(productos.post()
                    .uri("/api/productos/stock/descontar")
                    .header(HttpHeaders.AUTHORIZATION, autorizacion)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(lineas)
                    .retrieve()
                    .body(ProductoVendido[].class));
        } catch (HttpClientErrorException.Conflict e) {
            throw new SinStockException(e.getResponseBodyAs(Error.class).mensaje());
        }
    }
    
    public void devolverStock(LineaCompra linea, String autorizacion) {
        productos.put()
                .uri("/api/productos/{id}/stock", linea.idProducto())
                .header(HttpHeaders.AUTHORIZATION, autorizacion)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cantidad", linea.cantidad()))
                .retrieve()
                .toBodilessEntity();
    }
    
    private record Error(String mensaje) {
    }
}
