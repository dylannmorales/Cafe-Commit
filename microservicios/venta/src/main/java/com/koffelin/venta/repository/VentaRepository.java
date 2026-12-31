package com.koffelin.venta.repository;

import com.koffelin.venta.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {
    
    List<Venta> findByIdUsuario(Long idUsuario);
    
    Optional<Venta> findByIdUsuarioAndClave(Long idUsuario, String clave);
    
    List<Venta> findByFechaVentaBetween(LocalDateTime fechaInicio, LocalDateTime fechaFin);
    
    List<Venta> findByEstado(String estado);
    
    /**
     * Los puntos se ganan cuando el pedido empieza a prepararse y ya no lo puede cancelar el cliente:
     * si no, se podrían canjear y después cancelar la compra que los dio.
     */
    @Query("""
            select coalesce(sum(case when v.estado = 'PENDIENTE' then 0 else v.puntosGanados end), 0)
                 - coalesce(sum(v.puntosUsados), 0)
            from Venta v where v.idUsuario = :idUsuario and v.estado <> 'CANCELADO'""")
    int puntosDisponibles(@Param("idUsuario") Long idUsuario);
    
    boolean existsByIdUsuarioAndEstadoIn(Long idUsuario, Collection<String> estados);
    
    /** El local conserva sus ventas, pero ya no se sabe de quién eran. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Venta v set v.idUsuario = null, v.nombreCliente = null, v.telefono = null,
                v.direccion = null, v.comuna = null, v.nota = null
            where v.idUsuario = :idUsuario""")
    void desvincular(@Param("idUsuario") Long idUsuario);
    
    /** Cambia el estado solo si nadie lo cambió antes. Devuelve 0 si ya era otro. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Venta v set v.estado = :nuevo where v.id = :id and v.estado = :anterior")
    int cambiarEstado(@Param("id") Long id, @Param("anterior") String anterior, @Param("nuevo") String nuevo);
}

