package com.koffelin.venta.sesion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/** Pregunta al servicio de usuarios a quién pertenece una sesión. */
@Component
public class SesionClient {
    
    private final RestClient usuarios;
    
    public SesionClient(@Value("${servicios.usuarios.url}") String url) {
        this.usuarios = RestClient.builder().baseUrl(url).requestFactory(Espera.limitada()).build();
    }
    
    public Optional<UsuarioSesion> usuario(String autorizacion) {
        if (autorizacion == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(usuarios.get()
                    .uri("/api/usuarios/sesion")
                    .header(HttpHeaders.AUTHORIZATION, autorizacion)
                    .retrieve()
                    .body(UsuarioSesion.class));
        } catch (HttpClientErrorException.Unauthorized e) {
            return Optional.empty();
        }
    }
    
    public record UsuarioSesion(Long id, String nombre, String rol) {
        
        public boolean esAdmin() {
            return "ADMIN".equals(rol);
        }
    }
}
