package com.koffelin.usuarios.venta;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/** Avisa al servicio de ventas que una cuenta se va a eliminar. */
@Component
public class VentaClient {
    
    private final RestClient ventas;
    
    public VentaClient(@Value("${servicios.venta.url}") String url, @Value("${servicios.clave}") String clave) {
        // Sin tiempos máximos, un servicio que no responde dejaría esperando a la app
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        this.ventas = RestClient.builder()
                .baseUrl(url)
                .requestFactory(fabrica)
                .defaultHeader("X-Clave-Interna", clave)
                .build();
    }
    
    /** Quita los datos personales de sus pedidos. Falla con IllegalStateException si tiene uno en curso. */
    public void desvincular(Long idUsuario) {
        try {
            ventas.post().uri("/api/ventas/usuarios/{id}/desvincular", idUsuario).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.Conflict e) {
            throw new IllegalStateException(e.getResponseBodyAs(Error.class).mensaje());
        }
    }
    
    private record Error(String mensaje) {
    }
}
