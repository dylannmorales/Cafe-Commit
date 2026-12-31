package com.koffelin.usuarios.repository;

import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    
    Optional<Usuario> findByEmail(String email);
    
    boolean existsByEmail(String email);
    
    long countByRolAndActivoTrue(Rol rol);
    
    List<Usuario> findAllByOrderByNombreAscIdAsc();
    
    /** Las deja bloqueadas hasta terminar la transacción, para que dos cambios no se crucen. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.rol = com.koffelin.usuarios.entity.Rol.ADMIN and u.activo = true order by u.id")
    List<Usuario> bloquearAdministradoras();
}

