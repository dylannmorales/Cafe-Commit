package com.koffelin.usuarios.repository;

import com.koffelin.usuarios.entity.Recuperacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RecuperacionRepository extends JpaRepository<Recuperacion, Long> {
    
    /** Bloquea la fila: así, varios intentos simultáneos no se cuentan como uno solo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Recuperacion> findByIdUsuario(Long idUsuario);
    
    void deleteByIdUsuario(Long idUsuario);
}
