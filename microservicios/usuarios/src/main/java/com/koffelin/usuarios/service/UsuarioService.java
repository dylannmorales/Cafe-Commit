package com.koffelin.usuarios.service;

import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.RecuperacionRepository;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class UsuarioService {
    
    public static final String PASSWORD_INVALIDA = "La contraseña debe tener entre 6 y 50 caracteres";
    
    public static final String EMAIL_INVALIDO = "El correo no es válido";
    
    private static final String EMAIL_REPETIDO = "El email ya está registrado";
    // Las mismas reglas que muestra la app (Validaciones.kt)
    private static final Pattern EMAIL =
            Pattern.compile("[A-Za-z0-9_%+-]+(\\.[A-Za-z0-9_%+-]+)*@([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}");
    private static final Pattern NOMBRE = Pattern.compile("[\\p{L}\\p{M}' ’-]+");
    private static final Pattern HASH_BCRYPT = Pattern.compile("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}");
    
    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;
    private final RecuperacionRepository recuperacionRepository;
    private final PasswordEncoder passwordEncoder;
    
    public UsuarioService(
            UsuarioRepository usuarioRepository,
            SesionRepository sesionRepository,
            RecuperacionRepository recuperacionRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
        this.recuperacionRepository = recuperacionRepository;
        this.passwordEncoder = passwordEncoder;
    }
    
    public Usuario registrarUsuario(Usuario datos) {
        if (estaVacio(datos.getEmail()) || estaVacio(datos.getNombre()) || estaVacio(datos.getPassword())) {
            throw new IllegalArgumentException("Correo, nombre y contraseña son obligatorios");
        }
        String email = normalizar(datos.getEmail());
        if (!emailValido(email)) {
            throw new IllegalArgumentException(EMAIL_INVALIDO);
        }
        String nombre = datos.getNombre().trim();
        if (nombre.length() > 100) {
            throw new IllegalArgumentException("El nombre admite hasta 100 caracteres");
        }
        if (!NOMBRE.matcher(nombre).matches() || nombre.chars().filter(Character::isLetter).count() < 2) {
            throw new IllegalArgumentException(
                    "El nombre debe tener al menos 2 letras, sin números ni símbolos");
        }
        if (!passwordValida(datos.getPassword())) {
            throw new IllegalArgumentException(PASSWORD_INVALIDA);
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(EMAIL_REPETIDO);
        }
        // Se crea un usuario nuevo en vez de guardar el recibido: si trajera un id,
        // save() reemplazaría la cuenta de otra persona.
        Usuario nuevo = new Usuario(
                email,
                nombre,
                passwordEncoder.encode(datos.getPassword()));
        try {
            return usuarioRepository.save(nuevo);
        } catch (DataIntegrityViolationException e) {
            // Dos registros a la vez con el mismo correo: la base acepta solo el primero
            throw new IllegalArgumentException(EMAIL_REPETIDO);
        }
    }
    
    public Optional<Usuario> login(String email, String password) {
        if (email == null || password == null) {
            return Optional.empty();
        }
        return usuarioRepository.findByEmail(normalizar(email))
                .filter(usuario -> passwordEncoder.matches(password, usuario.getPassword()))
                .map(this::exigirActiva);
    }
    
    /** Solo lo sabe quien escribió bien la contraseña: a los demás no se les revela que la cuenta existe. */
    private Usuario exigirActiva(Usuario usuario) {
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new CuentaDesactivadaException();
        }
        return usuario;
    }
    
    @Transactional
    public void cifrarPasswordsAntiguas() {
        for (Usuario usuario : usuarioRepository.findAll()) {
            if (!HASH_BCRYPT.matcher(usuario.getPassword()).matches()) {
                usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
                usuarioRepository.save(usuario);
            }
        }
    }
    
    public boolean hayAdministrador() {
        return usuarioRepository.countByRolAndActivoTrue(Rol.ADMIN) > 0;
    }
    
    /** Convierte en administrador a una cuenta que ya existe. Devuelve false si no está registrada. */
    @Transactional
    public boolean hacerAdministrador(String email) {
        Optional<Usuario> usuario = usuarioRepository.findByEmail(normalizar(email));
        usuario.ifPresent(u -> {
            u.setRol(Rol.ADMIN);
            usuarioRepository.save(u);
        });
        return usuario.isPresent();
    }
    
    /** Borra la cuenta con sus sesiones y códigos. Para eliminarla completa, usar EliminacionService. */
    @Transactional
    public void borrar(Long id) {
        sesionRepository.deleteByIdUsuario(id);
        recuperacionRepository.deleteByIdUsuario(id);
        usuarioRepository.deleteById(id);
    }
    
    /** El mismo correo con mayúsculas o espacios es la misma cuenta. */
    public static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
    
    public static boolean emailValido(String email) {
        return email != null && email.trim().length() <= 100 && EMAIL.matcher(email.trim()).matches();
    }
    
    public static boolean passwordValida(String password) {
        return password != null && !password.isBlank() && password.length() >= 6 && password.length() <= 50;
    }
    
    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
