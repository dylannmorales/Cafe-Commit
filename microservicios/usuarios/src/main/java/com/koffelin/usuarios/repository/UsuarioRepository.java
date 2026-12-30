package com.koffelin.usuarios.repository;

import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    
    Optional<Usuario> findByEmail(String email);
    
    boolean existsByEmail(String email);
    
    long countByRolAndActivoTrue(Rol rol);
}

