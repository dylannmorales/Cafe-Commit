package com.koffelin.usuarios.controller;

import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.service.LimiteIntentos;
import com.koffelin.usuarios.service.RecuperacionService;
import com.koffelin.usuarios.service.SesionService;
import com.koffelin.usuarios.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    
    @Autowired
    private UsuarioService usuarioService;
    
    @Autowired
    private SesionService sesionService;
    
    @Autowired
    private RecuperacionService recuperacionService;
    
    @Autowired
    private LimiteIntentos limiteIntentos;
    
    @PostMapping("/registro")
    public ResponseEntity<Usuario> registrarUsuario(@RequestBody Usuario usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.registrarUsuario(usuario));
    }
    
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        String email = credenciales.get("email");
        String password = credenciales.get("password");
        
        if (email != null && !limiteIntentos.permite(email)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("mensaje",
                    "Demasiados intentos. Espera 15 minutos o recupera tu contraseña"));
        }
        Optional<Usuario> usuario = usuarioService.login(email, password);
        
        if (usuario.isPresent()) {
            limiteIntentos.olvidar(email);
            Map<String, Object> response = new HashMap<>();
            response.put("mensaje", "Login exitoso");
            response.put("usuario", usuario.get());
            response.put("token", sesionService.abrir(usuario.get()));
            return ResponseEntity.ok(response);
        } else {
            Map<String, String> error = new HashMap<>();
            error.put("mensaje", "Credenciales inválidas");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }
    
    /** Responde lo mismo exista o no la cuenta, para no revelar quién está registrado. */
    @PostMapping("/recuperar")
    public ResponseEntity<?> recuperar(@RequestBody Map<String, String> datos) {
        String email = datos.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Escribe tu correo"));
        }
        recuperacionService.solicitar(email.trim());
        return ResponseEntity.ok(Map.of("mensaje",
                "Si ese correo tiene una cuenta, te enviamos un código de 6 dígitos. Vence en 15 minutos."));
    }
    
    /** Cambia la contraseña con el código recibido por correo. No abre una sesión. */
    @PostMapping("/restablecer")
    public ResponseEntity<?> restablecer(@RequestBody Map<String, String> datos) {
        String password = datos.get("password");
        if (!UsuarioService.passwordValida(password)) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", UsuarioService.PASSWORD_INVALIDA));
        }
        if (!recuperacionService.restablecer(datos.get("email"), datos.get("codigo"), password)) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "El código no es correcto o ya venció"));
        }
        limiteIntentos.olvidar(datos.get("email"));
        return ResponseEntity.ok(Map.of("mensaje", "Tu contraseña cambió"));
    }
    
    /** Lo consultan los otros servicios para saber quién hace la petición. */
    @GetMapping("/sesion")
    public ResponseEntity<?> sesion(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        Optional<Usuario> usuario = sesionService.usuarioDe(autorizacion);
        if (usuario.isPresent()) {
            return ResponseEntity.ok(usuario.get());
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensaje", "Debes iniciar sesión"));
    }
    
    @GetMapping("/estado")
    public ResponseEntity<Map<String, String>> estado() {
        return ResponseEntity.ok(Map.of("estado", "activo"));
    }
}
