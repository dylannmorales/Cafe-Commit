package com.koffelin.venta.repository;

import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.pago.EstadoPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {
    
    /** Las que nunca llegaron a ser un pedido, porque falta pagarlas o no se pagaron, no se muestran. */
    @Query("select v from Venta v where v.idUsuario = :idUsuario and v.estado not in ('POR_PAGAR', 'NO_PAGADO')")
    List<Venta> pedidosDe(@Param("idUsuario") Long idUsuario);
    
    @Query("select v from Venta v where v.estado not in ('POR_PAGAR', 'NO_PAGADO')")
    List<Venta> pedidos();
    
    Optional<Venta> findByIdUsuarioAndClave(Long idUsuario, String clave);
    
    List<Venta> findByFechaVentaBetween(LocalDateTime fechaInicio, LocalDateTime fechaFin);
    
    List<Venta> findByEstado(String estado);
    
    /**
     * Los puntos se ganan cuando el pedido empieza a prepararse y ya no lo puede cancelar el cliente:
     * si no, se podrían canjear y después cancelar la compra que los dio.
     */
    @Query("""
            select coalesce(sum(case when v.estado in ('PENDIENTE', 'POR_PAGAR') then 0 else v.puntosGanados end), 0)
                 - coalesce(sum(v.puntosUsados), 0)
            from Venta v where v.idUsuario = :idUsuario and v.estado not in ('CANCELADO', 'NO_PAGADO')""")
    int puntosDisponibles(@Param("idUsuario") Long idUsuario);
    
    boolean existsByIdUsuarioAndEstadoIn(Long idUsuario, Collection<String> estados);
    
    /** El local conserva sus ventas, pero ya no se sabe de quién eran. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Venta v set v.idUsuario = null, v.nombreCliente = null, v.telefono = null,
                v.direccion = null, v.comuna = null, v.nota = null, v.pago.tarjeta = null
            where v.idUsuario = :idUsuario""")
    void desvincular(@Param("idUsuario") Long idUsuario);
    
    /** Cambia el estado solo si nadie lo cambió antes. Devuelve 0 si ya era otro. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Venta v set v.estado = :nuevo where v.id = :id and v.estado = :anterior")
    int cambiarEstado(@Param("id") Long id, @Param("anterior") String anterior, @Param("nuevo") String nuevo);
    
    Optional<Venta> findByPagoToken(String token);
    
    Optional<Venta> findByPagoReferencia(String referencia);
    
    List<Venta> findByPagoEstado(EstadoPago estado);
    
    List<Venta> findByEstadoAndFechaVentaBefore(String estado, LocalDateTime limite);
    
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Venta v set v.pago.token = :token, v.pago.formulario = :formulario where v.id = :id")
    void guardarToken(@Param("id") Long id, @Param("token") String token, @Param("formulario") String formulario);
    
    /** El pedido llega al local recién ahora, así que esta es su fecha. Devuelve 0 si ya no esperaba el pago. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Venta v set v.estado = 'PENDIENTE', v.fechaVenta = :fecha, v.pago.estado = 'PAGADO',
                v.pago.tarjeta = :tarjeta, v.pago.autorizacion = :autorizacion
            where v.id = :id and v.estado = 'POR_PAGAR'""")
    int recibirPagada(
            @Param("id") Long id, @Param("tarjeta") String tarjeta, @Param("autorizacion") String autorizacion,
            @Param("fecha") LocalDateTime fecha);
    
    /** Suelta la clave de la compra, para que la app pueda reintentarla como un pedido nuevo. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Venta v set v.estado = 'NO_PAGADO', v.pago.estado = :motivo, v.clave = null
            where v.id = :id and v.estado = 'POR_PAGAR'""")
    int cerrarSinPago(@Param("id") Long id, @Param("motivo") EstadoPago motivo);
    
    /** Se pagó una venta que ya estaba cerrada. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Venta v set v.pago.estado = 'POR_DEVOLVER'
            where v.id = :id and v.estado = 'NO_PAGADO' and v.pago.estado <> 'DEVUELTO'""")
    int devolverSinPedido(@Param("id") Long id);
    
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Venta v set v.pago.estado = :nuevo where v.id = :id and v.pago.estado = :anterior")
    int cambiarPago(
            @Param("id") Long id, @Param("anterior") EstadoPago anterior, @Param("nuevo") EstadoPago nuevo);
}

