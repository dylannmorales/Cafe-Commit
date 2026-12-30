package com.koffelin.producto.sesion;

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
        this.usuarios = RestClient.create(url);
    }
    
    public Optional<Long> idUsuario(String autorizacion) {
        if (autorizacion == null) {
            return Optional.empty();
        }
        try {
            UsuarioSesion usuario = usuarios.get()
                    .uri("/api/usuarios/sesion")
                    .header(HttpHeaders.AUTHORIZATION, autorizacion)
                    .retrieve()
                    .body(UsuarioSesion.class);
            return Optional.ofNullable(usuario).map(UsuarioSesion::id);
        } catch (HttpClientErrorException.Unauthorized e) {
            return Optional.empty();
        }
    }
    
    private record UsuarioSesion(Long id) {
    }
}
