package com.koffelin.producto.sesion;

import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Duration;

/** Tiempos máximos al llamar a otro servicio. Sin ellos, uno que no responde deja esperando a todos. */
public final class Espera {
    
    private Espera() {
    }
    
    public static JdkClientHttpRequestFactory limitada() {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        return fabrica;
    }
}
