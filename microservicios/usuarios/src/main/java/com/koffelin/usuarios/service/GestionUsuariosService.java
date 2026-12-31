package com.koffelin.usuarios.service;

import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Consumer;

/** Lo que un administrador puede hacer con las cuentas de los demás. */
@Service
public class GestionUsuariosService {
    
    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;
    
    public GestionUsuariosService(UsuarioRepository usuarioRepository, SesionRepository sesionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
    }
    
    public List<Usuario> listar() {
        return usuarioRepository.findAllByOrderByNombreAscIdAsc();
    }
    
    @Transactional
    public Usuario cambiarRol(Long idAdministrador, Long id, Rol rol) {
        if (rol == null) {
            throw new IllegalArgumentException("Falta el rol");
        }
        return cambiar(idAdministrador, id, usuario -> {
            if (usuario.getRol() != rol) {
                usuario.setRol(rol);
                sesionRepository.deleteByIdUsuario(id);
            }
        });
    }
    
    @Transactional
    public Usuario cambiarActivo(Long idAdministrador, Long id, Boolean activo) {
        if (activo == null) {
            throw new IllegalArgumentException("Falta indicar si la cuenta queda activa");
        }
        return cambiar(idAdministrador, id, usuario -> {
            usuario.setActivo(activo);
            if (!activo) {
                sesionRepository.deleteByIdUsuario(id);
            }
        });
    }
    
    /**
     * Nadie cambia su propia cuenta, así que siempre queda al menos un administrador: quien hizo el cambio.
     * Por eso se vuelve a comprobar con las cuentas bloqueadas: si dos se quitan el rol a la vez, solo uno lo logra.
     */
    private Usuario cambiar(Long idAdministrador, Long id, Consumer<Usuario> cambio) {
        if (usuarioRepository.bloquearAdministradoras().stream().noneMatch(u -> u.getId().equals(idAdministrador))) {
            throw new IllegalStateException("Ya no eres administrador");
        }
        if (id.equals(idAdministrador)) {
            throw new IllegalStateException("No puedes cambiar tu propia cuenta. Pídeselo a otro administrador");
        }
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado"));
        cambio.accept(usuario);
        return usuario;
    }
}
