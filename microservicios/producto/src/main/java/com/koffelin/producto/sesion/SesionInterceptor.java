package com.koffelin.producto.sesion;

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
    
    private final SesionClient sesionClient;
    
    public SesionInterceptor(SesionClient sesionClient) {
        this.sesionClient = sesionClient;
    }
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.GET.matches(request.getMethod()) || HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true; // El menú se puede ver sin sesión
        }
        try {
            Optional<Long> idUsuario = sesionClient.idUsuario(request.getHeader(HttpHeaders.AUTHORIZATION));
            if (idUsuario.isPresent()) {
                request.setAttribute(ID_USUARIO, idUsuario.get());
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
