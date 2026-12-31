package com.koffelin.usuarios.controller;

import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.service.GestionUsuariosService;
import com.koffelin.usuarios.service.SesionService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.function.Function;

/** Solo administradores. */
@RestController
@RequestMapping("/api/usuarios")
public class GestionUsuariosController {
    
    private final GestionUsuariosService gestionService;
    private final SesionService sesionService;
    
    public GestionUsuariosController(GestionUsuariosService gestionService, SesionService sesionService) {
        this.gestionService = gestionService;
        this.sesionService = sesionService;
    }
    
    @GetMapping
    public ResponseEntity<?> listar(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        return comoAdministrador(autorizacion, administrador -> gestionService.listar());
    }
    
    @PutMapping("/{id}/rol")
    public ResponseEntity<?> cambiarRol(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
            @PathVariable Long id,
            @RequestBody CambioRol cambio) {
        return comoAdministrador(autorizacion,
                administrador -> gestionService.cambiarRol(administrador.getId(), id, cambio.rol()));
    }
    
    @PutMapping("/{id}/activo")
    public ResponseEntity<?> cambiarActivo(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
            @PathVariable Long id,
            @RequestBody CambioActivo cambio) {
        return comoAdministrador(autorizacion,
                administrador -> gestionService.cambiarActivo(administrador.getId(), id, cambio.activo()));
    }
    
    private ResponseEntity<?> comoAdministrador(String autorizacion, Function<Usuario, Object> accion) {
        Usuario usuario = sesionService.usuarioDe(autorizacion).orElse(null);
        if (usuario == null) {
            return error(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
        }
        if (usuario.getRol() != Rol.ADMIN) {
            return error(HttpStatus.FORBIDDEN, "Solo un administrador puede gestionar usuarios");
        }
        try {
            return ResponseEntity.ok(accion.apply(usuario));
        } catch (IllegalStateException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }
    
    private ResponseEntity<?> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje));
    }
    
    public record CambioRol(Rol rol) {
    }
    
    public record CambioActivo(Boolean activo) {
    }
}
