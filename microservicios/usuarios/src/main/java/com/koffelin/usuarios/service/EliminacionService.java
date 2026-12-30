package com.koffelin.usuarios.service;

import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.UsuarioRepository;
import com.koffelin.usuarios.venta.VentaClient;
import org.springframework.stereotype.Service;

/** Elimina una cuenta y sus datos personales en todos los servicios. */
@Service
public class EliminacionService {
    
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final VentaClient ventaClient;
    
    public EliminacionService(
            UsuarioRepository usuarioRepository, UsuarioService usuarioService, VentaClient ventaClient) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.ventaClient = ventaClient;
    }
    
    /**
     * Primero los pedidos: si ese servicio falla, la cuenta sigue existiendo y se puede intentar de nuevo.
     * Al revés quedarían pedidos con datos de alguien que ya no puede pedir que se borren.
     */
    public void eliminar(Usuario usuario) {
        if (usuario.getRol() == Rol.ADMIN && usuarioRepository.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new IllegalStateException("Eres la única cuenta administradora. Nombra otra antes de eliminar esta");
        }
        ventaClient.desvincular(usuario.getId());
        usuarioService.borrar(usuario.getId());
    }
}
