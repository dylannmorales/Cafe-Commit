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

/** El menú es público. Mover stock es de los otros servicios, y el resto, de administradores. */
@Component
public class SesionInterceptor implements HandlerInterceptor {
    
    private static final String RUTA_INTERNA = "/api/productos/stock/";
    
    private final SesionClient sesionClient;
    private final AccesoInterno accesoInterno;
    
    public SesionInterceptor(SesionClient sesionClient, AccesoInterno accesoInterno) {
        this.sesionClient = sesionClient;
        this.accesoInterno = accesoInterno;
    }
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.GET.matches(request.getMethod()) || HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        // getServletPath ya viene normalizada, igual que la usa Spring para elegir el método
        if (request.getServletPath().startsWith(RUTA_INTERNA)) {
            return accesoInterno.permite(request)
                    || rechazar(response, HttpServletResponse.SC_FORBIDDEN, "Acceso solo para los servicios de Café Commit");
        }
        try {
            Optional<SesionClient.UsuarioSesion> usuario =
                    sesionClient.usuario(request.getHeader(HttpHeaders.AUTHORIZATION));
            if (usuario.isEmpty()) {
                return rechazar(response, HttpServletResponse.SC_UNAUTHORIZED, "Debes iniciar sesión");
            }
            return usuario.get().esAdmin()
                    || rechazar(response, HttpServletResponse.SC_FORBIDDEN, "Solo un administrador puede cambiar productos");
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
