package com.koffelin.venta.sesion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Optional;

@Component
public class SesionInterceptor implements HandlerInterceptor {
    
    /** Atributo de la petición con el id del usuario que inició sesión. */
    public static final String ID_USUARIO = "idUsuarioSesion";
    
    /** Atributo con true si quien inició sesión administra el local. */
    public static final String ES_ADMIN = "esAdminSesion";
    
    private final SesionClient sesionClient;
    
    public SesionInterceptor(SesionClient sesionClient) {
        this.sesionClient = sesionClient;
    }
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        try {
            Optional<SesionClient.UsuarioSesion> usuario =
                    sesionClient.usuario(request.getHeader(HttpHeaders.AUTHORIZATION));
            if (usuario.isPresent()) {
                request.setAttribute(ID_USUARIO, usuario.get().id());
                request.setAttribute(ES_ADMIN, usuario.get().esAdmin());
                return true;
            }
            return rechazar(response, HttpServletResponse.SC_UNAUTHORIZED, "Debes iniciar sesión");
        } catch (RestClientException e) {
            return rechazar(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "No se pudo comprobar la sesión. Intenta de nuevo");
        }
    }
    
    private boolean rechazar(HttpServletResponse response, int estado, String mensaje) throws IOException {
        response.setStatus(estado);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
        return false;
    }
}
