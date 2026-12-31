package com.koffelin.usuarios.service;

import com.koffelin.usuarios.entity.Sesion;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class SesionService {
    
    private static final String PREFIJO = "Bearer ";
    private static final int DIAS_DE_DURACION = 30;
    
    private final SecureRandom random = new SecureRandom();
    private final SesionRepository sesionRepository;
    private final UsuarioRepository usuarioRepository;
    
    public SesionService(SesionRepository sesionRepository, UsuarioRepository usuarioRepository) {
        this.sesionRepository = sesionRepository;
        this.usuarioRepository = usuarioRepository;
    }
    
    /** Abre una sesión y devuelve el token, que no se vuelve a mostrar. */
    @Transactional
    public String abrir(Usuario usuario) {
        LocalDateTime ahora = LocalDateTime.now();
        sesionRepository.deleteByExpiraBefore(ahora);
        
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesionRepository.save(new Sesion(hash(token), usuario.getId(), ahora.plusDays(DIAS_DE_DURACION)));
        return token;
    }
    
    /** Usuario activo dueño de la cabecera "Authorization: Bearer ...", si la sesión sigue vigente. */
    public Optional<Usuario> usuarioDe(String autorizacion) {
        if (autorizacion == null || !autorizacion.startsWith(PREFIJO)) {
            return Optional.empty();
        }
        return sesionRepository.findById(hash(autorizacion.substring(PREFIJO.length())))
                .filter(sesion -> sesion.getExpira().isAfter(LocalDateTime.now()))
                .flatMap(sesion -> usuarioRepository.findById(sesion.getIdUsuario()))
                .filter(usuario -> Boolean.TRUE.equals(usuario.getActivo()));
    }
    
    /** Cierra solo esa sesión. Si ya no existía, no pasa nada. */
    @Transactional
    public void cerrar(String autorizacion) {
        if (autorizacion != null && autorizacion.startsWith(PREFIJO)) {
            sesionRepository.deleteById(hash(autorizacion.substring(PREFIJO.length())));
        }
    }
    
    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
