package com.koffelin.venta.service;

import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.pago.EstadoPago;
import com.koffelin.venta.repository.DetalleVentaRepository;
import com.koffelin.venta.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class VentaService {
    
    // Las mismas reglas que muestra el carrito de la app
    private static final double COSTO_ENVIO = 2000.0;
    private static final double ENVIO_GRATIS_DESDE = 10000.0;
    
    private static final List<String> EN_CURSO =
            List.of(
            Venta.POR_PAGAR, Estado.PENDIENTE.name(), Estado.EN_PREPARACION.name(), Estado.LISTO.name());
    
    @Autowired
    private VentaRepository ventaRepository;
    
    @Autowired
    private DetalleVentaRepository detalleVentaRepository;
    
    @Transactional
    public Venta registrarVenta(Venta venta) {
        calcularCobro(venta);
        
        // Establecer la relación bidireccional antes de guardar
        if (venta.getDetalles() != null) {
            for (DetalleVenta detalle : venta.getDetalles()) {
                detalle.setVenta(venta);
            }
        }
        
        // Guardar la venta (con cascade, los detalles se guardarán automáticamente)
        Venta ventaGuardada = ventaRepository.save(venta);
        
        return ventaGuardada;
    }
    
    /** Subtotal, envío, descuento, puntos y total, según los detalles. */
    void calcularCobro(Venta venta) {
        if (venta.getDetalles() != null && !venta.getDetalles().isEmpty()) {
            double subtotal = venta.getDetalles().stream()
                    .mapToDouble(DetalleVenta::getSubtotal)
                    .sum();
            boolean retiro = Entrega.Tipo.RETIRO.name().equals(venta.getTipoEntrega());
            double envio = retiro || subtotal > ENVIO_GRATIS_DESDE ? 0.0 : COSTO_ENVIO;
            double descuento = venta.getDescuento() == null ? 0.0 : Math.min(venta.getDescuento(), subtotal);
            venta.setEnvio(envio);
            venta.setDescuento(descuento);
            venta.setPuntosGanados(Puntos.ganados(subtotal - descuento));
            venta.setTotal(subtotal - descuento + envio);
        }
    }
    
    /** Falso si ya no esperaba el pago. */
    boolean cerrarSinPago(Long id, EstadoPago motivo) {
        return ventaRepository.cerrarSinPago(id, motivo) == 1;
    }
    
    public List<Venta> obtenerTodasVentas() {
        return ventaRepository.pedidos();
    }
    
    public Optional<Venta> obtenerVentaPorId(Long id) {
        return ventaRepository.findById(id);
    }
    
    public Optional<Venta> buscarPorClave(Long idUsuario, String clave) {
        return ventaRepository.findByIdUsuarioAndClave(idUsuario, clave);
    }
    
    public List<Venta> obtenerVentasPorUsuario(Long idUsuario) {
        return ventaRepository.pedidosDe(idUsuario);
    }
    
    public List<Venta> obtenerVentasPorEstado(String estado) {
        return ventaRepository.findByEstado(estado);
    }
    
    public int puntosDisponibles(Long idUsuario) {
        return Math.max(0, ventaRepository.puntosDisponibles(idUsuario));
    }
    
    /** Avanza un pedido. No cambia uno entregado o cancelado. */
    @Transactional
    public Venta actualizarEstadoVenta(Long id, Estado nuevo) {
        return actualizarEstadoVenta(id, null, nuevo);
    }
    
    /** Con {@code desde}, el estado que veía quien lo cambia, también se puede deshacer un "listo" marcado por error. */
    @Transactional
    public Venta actualizarEstadoVenta(Long id, Estado desde, Estado nuevo) {
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Venta no encontrada"));
        exigirPedido(venta);
        Estado actual = Estado.de(venta.getEstado());
        boolean permitido = desde == null ? actual.puedePasarA(nuevo)
                : desde == actual && (actual.puedePasarA(nuevo) || actual.puedeVolverA(nuevo));
        if (!permitido
                || ventaRepository.cambiarEstado(id, venta.getEstado(), nuevo.name()) == 0) {
            throw new IllegalStateException("El pedido ya cambió. Revisa su estado actual");
        }
        return ventaRepository.findById(id).orElseThrow();
    }
    
    /** El cliente cancela los suyos antes de que se preparen; un administrador, cualquiera sin entregar. */
    @Transactional
    public Venta cancelar(Long id, Long idUsuario, boolean esAdmin) {
        Venta venta = ventaRepository.findById(id)
                .filter(v -> esAdmin || idUsuario.equals(v.getIdUsuario()))
                .orElseThrow(() -> new NoSuchElementException("Pedido no encontrado"));
        exigirPedido(venta);
        Estado actual = Estado.de(venta.getEstado());
        if (!esAdmin && (actual == Estado.EN_PREPARACION || actual == Estado.LISTO)) {
            throw new IllegalStateException("Ya estamos preparando tu pedido, así que no se puede cancelar");
        }
        actualizarEstadoVenta(id, Estado.CANCELADO);
        // Junto con la cancelación: si el servicio se detiene ahora, igual se sabe que hay que devolver el dinero
        ventaRepository.cambiarPago(id, EstadoPago.PAGADO, EstadoPago.POR_DEVOLVER);
        return ventaRepository.findById(id).orElseThrow();
    }
    
    /** Mientras falta el pago, y si nunca se pagó, no hay un pedido que preparar ni cancelar. */
    private static void exigirPedido(Venta venta) {
        if (venta.esperaPago() || Venta.NO_PAGADO.equals(venta.getEstado())) {
            throw new IllegalStateException("Este pedido no está pagado");
        }
    }
    
    /** Quita los datos personales de los pedidos de una cuenta que se va a eliminar. */
    @Transactional
    public void desvincular(Long idUsuario) {
        if (ventaRepository.existsByIdUsuarioAndEstadoIn(idUsuario, EN_CURSO)) {
            throw new IllegalStateException("Tienes un pedido en curso. Cancélalo o espera a que se entregue");
        }
        ventaRepository.desvincular(idUsuario);
    }
    
    public void eliminarVenta(Long id) {
        ventaRepository.deleteById(id);
    }
}

