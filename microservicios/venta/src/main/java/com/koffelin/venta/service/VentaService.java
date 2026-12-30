package com.koffelin.venta.service;

import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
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
    
    @Autowired
    private VentaRepository ventaRepository;
    
    @Autowired
    private DetalleVentaRepository detalleVentaRepository;
    
    @Transactional
    public Venta registrarVenta(Venta venta) {
        // Calcular total si hay detalles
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
    
    public List<Venta> obtenerTodasVentas() {
        return ventaRepository.findAll();
    }
    
    public Optional<Venta> obtenerVentaPorId(Long id) {
        return ventaRepository.findById(id);
    }
    
    public List<Venta> obtenerVentasPorUsuario(Long idUsuario) {
        return ventaRepository.findByIdUsuario(idUsuario);
    }
    
    public List<Venta> obtenerVentasPorEstado(String estado) {
        return ventaRepository.findByEstado(estado);
    }
    
    public int puntosDisponibles(Long idUsuario) {
        return ventaRepository.puntosDisponibles(idUsuario);
    }
    
    public Venta actualizarEstadoVenta(Long id, String estado) {
        Optional<Venta> ventaOpt = ventaRepository.findById(id);
        if (ventaOpt.isPresent()) {
            Venta venta = ventaOpt.get();
            venta.setEstado(estado);
            return ventaRepository.save(venta);
        }
        throw new NoSuchElementException("Venta no encontrada");
    }
    
    public void eliminarVenta(Long id) {
        ventaRepository.deleteById(id);
    }
}

