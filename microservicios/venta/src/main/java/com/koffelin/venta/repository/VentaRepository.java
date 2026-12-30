package com.koffelin.venta.repository;

import com.koffelin.venta.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {
    
    List<Venta> findByIdUsuario(Long idUsuario);
    
    List<Venta> findByFechaVentaBetween(LocalDateTime fechaInicio, LocalDateTime fechaFin);
    
    List<Venta> findByEstado(String estado);
    
    @Query("select coalesce(sum(v.puntosGanados), 0) - coalesce(sum(v.puntosUsados), 0) from Venta v where v.idUsuario = :idUsuario")
    int puntosDisponibles(@Param("idUsuario") Long idUsuario);
}

