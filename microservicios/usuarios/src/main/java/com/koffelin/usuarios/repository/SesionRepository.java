package com.koffelin.usuarios.repository;

import com.koffelin.usuarios.entity.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface SesionRepository extends JpaRepository<Sesion, String> {
    
    void deleteByExpiraBefore(LocalDateTime fecha);
    
    void deleteByIdUsuario(Long idUsuario);
}
