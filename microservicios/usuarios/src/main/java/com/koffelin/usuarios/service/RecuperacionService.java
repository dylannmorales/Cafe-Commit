package com.koffelin.usuarios.service;

import com.koffelin.usuarios.entity.Recuperacion;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.RecuperacionRepository;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

/** Recuperar la contraseña con un código de un solo uso, según las recomendaciones de OWASP. */
@Service
public class RecuperacionService {
    
    private final SecureRandom random = new SecureRandom();
    private final UsuarioRepository usuarioRepository;
    private final RecuperacionRepository recuperacionRepository;
    private final SesionRepository sesionRepository;
    private final PasswordEncoder passwordEncoder;
    private final CorreoService correoService;
    private final String hashSinCuenta;
    
    public RecuperacionService(
            UsuarioRepository usuarioRepository,
            RecuperacionRepository recuperacionRepository,
            SesionRepository sesionRepository,
            PasswordEncoder passwordEncoder,
            CorreoService correoService) {
        this.usuarioRepository = usuarioRepository;
        this.recuperacionRepository = recuperacionRepository;
        this.sesionRepository = sesionRepository;
        this.passwordEncoder = passwordEncoder;
        this.correoService = correoService;
        this.hashSinCuenta = passwordEncoder.encode("sin cuenta");
    }
    
    /** En segundo plano: si no, la demora de la respuesta revelaría si la cuenta existe. */
    @Async
    @Transactional
    public void solicitar(String email) {
        Usuario usuario = usuarioActivo(email).orElse(null);
        if (usuario == null) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now();
        Optional<Recuperacion> anterior = recuperacionRepository.findByIdUsuario(usuario.getId());
        if (anterior.isPresent() && !anterior.get().puedeRenovarse(ahora)) {
            return;
        }
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        String hash = passwordEncoder.encode(codigo);
        anterior.ifPresentOrElse(
                recuperacion -> recuperacion.renovar(hash, ahora),
                () -> recuperacionRepository.save(new Recuperacion(usuario.getId(), hash, ahora)));
        correoService.enviar(usuario.getEmail(), "Tu código de Café Commit",
                "Hola, " + usuario.getNombre() + ":\n\nTu código para crear una contraseña nueva es " + codigo
                        + ". Vence en 15 minutos.\n\nSi no lo pediste, ignora este correo: tu contraseña no cambió.");
    }
    
    /** Cambia la contraseña y cierra todas las sesiones. Devuelve false si el código no sirve. */
    @Transactional
    public boolean restablecer(String email, String codigo, String password) {
        LocalDateTime ahora = LocalDateTime.now();
        Usuario usuario = usuarioActivo(email).orElse(null);
        Recuperacion recuperacion = usuario == null ? null
                : recuperacionRepository.findByIdUsuario(usuario.getId())
                        .filter(r -> r.admiteIntentos(ahora))
                        .orElse(null);
        String intento = codigo == null ? "" : codigo;
        if (recuperacion == null) {
            // Tarda lo mismo que comprobar un código real
            passwordEncoder.matches(intento, hashSinCuenta);
            return false;
        }
        recuperacion.contarIntento();
        if (!passwordEncoder.matches(intento, recuperacion.getCodigoHash())) {
            return false;
        }
        usuario.setPassword(passwordEncoder.encode(password));
        recuperacionRepository.delete(recuperacion);
        sesionRepository.deleteByIdUsuario(usuario.getId());
        correoService.enviar(usuario.getEmail(), "Tu contraseña de Café Commit cambió",
                "Hola, " + usuario.getNombre() + ":\n\nTu contraseña cambió y cerramos tus sesiones abiertas."
                        + "\n\nSi no fuiste tú, recupera tu contraseña desde la app cuanto antes.");
        return true;
    }
    
    private Optional<Usuario> usuarioActivo(String email) {
        return email == null ? Optional.empty()
                : usuarioRepository.findByEmail(UsuarioService.normalizar(email)).filter(u -> Boolean.TRUE.equals(u.getActivo()));
    }
}
