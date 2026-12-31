package com.koffelin.producto.repository;

import com.koffelin.producto.entity.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    
    List<Producto> findByActivoTrue();
    
    List<Producto> findByIdCategoria(Integer idCategoria);
    
    List<Producto> findByNombreContainingIgnoreCase(String nombre);
    
    boolean existsByNombreIgnoreCase(String nombre);
    
    /** Bloquea la fila hasta terminar: una venta simultánea espera y no se pierde al guardar. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> buscarParaCambiar(Long id);
    
    /** Descuenta solo si alcanza. Al ser una sola sentencia, dos compras a la vez no venden lo mismo. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Producto p set p.stock = p.stock - :cantidad where p.id = :id and p.stock >= :cantidad")
    int descontarStock(Long id, Integer cantidad);
    
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Producto p set p.stock = p.stock + :cantidad where p.id = :id")
    int sumarStock(Long id, Integer cantidad);
}

