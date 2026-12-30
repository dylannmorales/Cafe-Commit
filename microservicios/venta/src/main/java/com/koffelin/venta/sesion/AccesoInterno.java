package com.koffelin.venta.sesion;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Reconoce las peticiones de los otros servicios, por ejemplo cuando usuarios elimina una cuenta. */
@Component
public class AccesoInterno {
    
    public static final String CABECERA = "X-Clave-Interna";
    
    private final String clave;
    
    public AccesoInterno(@Value("${servicios.clave}") String clave) {
        this.clave = clave;
    }
    
    public boolean permite(HttpServletRequest request) {
        if (clave.isBlank()) {
            return esLocal(request);
        }
        String recibida = request.getHeader(CABECERA);
        return recibida != null && MessageDigest.isEqual(
                recibida.getBytes(StandardCharsets.UTF_8), clave.getBytes(StandardCharsets.UTF_8));
    }
    
    // Un proxy en el mismo computador también parece local, pero agrega estas cabeceras
    private boolean esLocal(HttpServletRequest request) {
        if (request.getHeader("X-Forwarded-For") != null || request.getHeader("Forwarded") != null) {
            return false;
        }
        try {
            return InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }
}
