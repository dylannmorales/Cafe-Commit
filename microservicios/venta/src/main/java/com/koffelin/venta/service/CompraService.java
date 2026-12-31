package com.koffelin.venta.service;

import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.pago.EstadoPago;
import com.koffelin.venta.pago.Pago;
import com.koffelin.venta.producto.LineaCompra;
import com.koffelin.venta.producto.ProductoClient;
import com.koffelin.venta.producto.ProductoVendido;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Compra completa: descuenta el stock, toma los precios del menú y guarda la venta. */
@Service
public class CompraService {
    
    private static final Logger log = LoggerFactory.getLogger(CompraService.class);
    
    private static final int NOTA_MAXIMA = 140;
    
    /** Lo mínimo que se cobra en línea. Con puntos, un pedido puede quedar en cero. */
    private static final double PAGO_MINIMO = 50;
    
    private final ProductoClient productoClient;
    private final VentaService ventaService;
    private final Horario horario;
    
    public CompraService(ProductoClient productoClient, VentaService ventaService, Horario horario) {
        this.productoClient = productoClient;
        this.ventaService = ventaService;
        this.horario = horario;
    }
    
    /**
     * Sincronizado para que dos compras simultáneas no canjeen los mismos puntos. Con una clave que ya se
     * usó devuelve ese pedido: la app reintenta así cuando no alcanzó a recibir la respuesta.
     * Con {@code pago}, el pedido queda a la espera de que se pague en línea.
     */
    public synchronized Venta comprar(
            Long idUsuario, String nombre, List<LineaCompra> lineas, Entrega entrega, String nota, boolean usarPuntos,
            String clave, Pago pago) {
        if (clave != null) {
            if (clave.isBlank() || clave.length() > 36) {
                throw new IllegalArgumentException("La clave de la compra no es válida");
            }
            Optional<Venta> anterior = ventaService.buscarPorClave(idUsuario, clave);
            if (anterior.isPresent()) {
                return anterior.get();
            }
        }
        validar(lineas);
        if (entrega == null) {
            throw new IllegalArgumentException("Elige retiro en el local o envío");
        }
        entrega.validar();
        String notaLimpia = nota == null || nota.isBlank() ? null : nota.trim();
        if (notaLimpia != null && notaLimpia.length() > NOTA_MAXIMA) {
            throw new IllegalArgumentException("La nota admite hasta " + NOTA_MAXIMA + " caracteres");
        }
        LocalDateTime hora = horario.reservar(entrega.hora());
        if (usarPuntos && ventaService.puntosDisponibles(idUsuario) < Puntos.POR_CANJE) {
            throw new IllegalArgumentException("No tienes puntos suficientes");
        }
        List<ProductoVendido> productos = productoClient.descontarStock(lineas);
        try {
            List<DetalleVenta> detalles = new ArrayList<>();
            for (int i = 0; i < lineas.size(); i++) {
                ProductoVendido producto = productos.get(i);
                List<Opcion> opciones = lineas.get(i).opciones();
                if (!opciones.stream().allMatch(producto::admite)) {
                    throw new IllegalArgumentException(producto.nombre() + " no admite esas opciones");
                }
                DetalleVenta detalle = new DetalleVenta(
                        producto.id(), lineas.get(i).cantidad(), producto.precio() + Opcion.precioDe(opciones));
                detalle.setListaOpciones(opciones.stream().map(Enum::name).toList());
                detalle.setNombreProducto(producto.nombre());
                detalles.add(detalle);
            }
            Venta venta = new Venta();
            venta.setIdUsuario(idUsuario);
            venta.setNombreCliente(nombre);
            venta.setFechaVenta(horario.ahora());
            venta.setClave(clave);
            venta.setDetalles(detalles);
            venta.setTipoEntrega(entrega.tipo().name());
            venta.setHoraEntrega(hora);
            venta.setNota(notaLimpia);
            if (entrega.tipo() == Entrega.Tipo.ENVIO) {
                venta.setDireccion(entrega.direccion());
                venta.setComuna(entrega.comuna());
                venta.setTelefono(entrega.telefono());
            }
            if (usarPuntos) {
                venta.setPuntosUsados(Puntos.POR_CANJE);
                venta.setDescuento(Puntos.DESCUENTO);
            }
            if (pago != null) {
                venta.setPago(pago);
                venta.setEstado(Venta.POR_PAGAR);
            }
            ventaService.calcularCobro(venta);
            if (pago != null && venta.getTotal() < PAGO_MINIMO) {
                throw new IllegalArgumentException("El total es muy bajo para pagar en línea. Elige pagar en el local");
            }
            return ventaService.registrarVenta(venta);
        } catch (RuntimeException e) {
            devolverStock(lineas);
            throw e;
        }
    }
    
    /** Cancela y repone el stock. Como el cambio de estado ocurre una sola vez, el stock también. */
    public Venta cancelar(Long id, Long idUsuario, boolean esAdmin) {
        Venta venta = ventaService.cancelar(id, idUsuario, esAdmin);
        devolverStock(venta);
        return venta;
    }
    
    /** El pago en línea no se hizo: repone el stock, también una sola vez. */
    public Venta cerrarSinPago(Venta venta, EstadoPago motivo) {
        if (ventaService.cerrarSinPago(venta.getId(), motivo)) {
            devolverStock(venta);
        }
        return ventaService.obtenerVentaPorId(venta.getId()).orElseThrow();
    }
    
    private void devolverStock(Venta venta) {
        devolverStock(venta.getDetalles().stream()
                .map(detalle -> new LineaCompra(detalle.getIdProducto(), detalle.getCantidad()))
                .toList());
    }
    
    private void validar(List<LineaCompra> lineas) {
        if (lineas == null || lineas.isEmpty()) {
            throw new IllegalArgumentException("La venta debe tener al menos un detalle");
        }
        for (LineaCompra linea : lineas) {
            if (linea == null || linea.idProducto() == null || linea.cantidad() == null || linea.cantidad() <= 0) {
                throw new IllegalArgumentException("Cada detalle debe tener producto y una cantidad mayor que cero");
            }
            if (!Opcion.combinacionValida(linea.opciones())) {
                throw new IllegalArgumentException("Las opciones elegidas no se pueden combinar");
            }
        }
    }
    
    // El stock vive en otro servicio, así que no se deshace solo si falla el guardado de la venta
    private void devolverStock(List<LineaCompra> lineas) {
        try {
            productoClient.devolverStock(lineas);
        } catch (RuntimeException e) {
            log.error("No se pudo devolver el stock de {}", lineas, e);
        }
    }
}
