package com.koffelin.venta.controller;

import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.pago.MedioPago;
import com.koffelin.venta.pago.Pago;
import com.koffelin.venta.pago.PagoService;
import com.koffelin.venta.pago.WebpayClient;
import com.koffelin.venta.producto.LineaCompra;
import com.koffelin.venta.producto.SinStockException;
import com.koffelin.venta.service.CompraService;
import com.koffelin.venta.service.Entrega;
import com.koffelin.venta.service.Estado;
import com.koffelin.venta.service.Horario;
import com.koffelin.venta.service.VentaService;
import com.koffelin.venta.sesion.SesionInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Todas las rutas exigen sesión, salvo la interna y la de horas. Cada persona ve solo sus ventas, salvo los administradores. */
@RestController
@RequestMapping("/api/ventas")
public class VentaController {
    
    private static final Logger log = LoggerFactory.getLogger(VentaController.class);
    
    @Autowired
    private VentaService ventaService;
    
    @Autowired
    private CompraService compraService;
    
    @Autowired
    private Horario horario;
    
    @Autowired
    private PagoService pagoService;
    
    @Autowired
    private WebpayClient webpay;
    
    /** Dirección pública de este servicio. Vacía, se usa la misma con que lo llamó la app. */
    @Value("${webpay.retorno}")
    private String direccionPublica;
    
    /** A qué horas se puede retirar. Lo calcula el servidor para no depender del reloj de cada teléfono. */
    @GetMapping("/horas")
    public HorasDisponibles obtenerHoras() {
        LocalDateTime ahora = horario.ahora();
        return new HorasDisponibles(ahora, horario.estaAbierto(ahora), horario.disponibles());
    }
    
    public record HorasDisponibles(LocalDateTime ahora, boolean abierto, List<LocalDateTime> horas) {
    }
    
    /** Con medioPago WEBPAY, la venta queda POR_PAGAR y su pago trae la página que debe abrir la app. */
    @PostMapping
    public ResponseEntity<?> registrarVenta(
            @RequestAttribute(SesionInterceptor.ID_USUARIO) Long idUsuario,
            @RequestAttribute(value = SesionInterceptor.NOMBRE_USUARIO, required = false) String nombre,
            @RequestBody VentaRequest request) {
        try {
            boolean enLinea = request.medioPago() == MedioPago.WEBPAY;
            Venta venta = compraService.comprar(
                    idUsuario,
                    nombre,
                    request.detalles(),
                    request.entrega(),
                    request.nota(),
                    Boolean.TRUE.equals(request.usarPuntos()),
                    request.clave(),
                    enLinea ? new Pago(webpay.esDePrueba()) : null);
            return ResponseEntity.status(HttpStatus.CREATED).body(pagoService.iniciar(venta, retorno()));
        } catch (SinStockException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        } catch (RestClientException e) {
            log.error("Falló el servicio de productos o el de pagos al registrar una venta", e);
            return error(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo completar la compra. Intenta de nuevo");
        }
    }
    
    @GetMapping
    public ResponseEntity<List<Venta>> obtenerMisVentas(
            @RequestAttribute(SesionInterceptor.ID_USUARIO) Long idUsuario) {
        return ResponseEntity.ok(ventaService.obtenerVentasPorUsuario(idUsuario));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Venta> obtenerVentaPorId(
            @RequestAttribute(SesionInterceptor.ID_USUARIO) Long idUsuario, @PathVariable Long id) {
        return ventaService.obtenerVentaPorId(id)
                .filter(venta -> idUsuario.equals(venta.getIdUsuario()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/puntos")
    public ResponseEntity<?> obtenerMisPuntos(@RequestAttribute(SesionInterceptor.ID_USUARIO) Long idUsuario) {
        return ResponseEntity.ok(Map.of("disponibles", ventaService.puntosDisponibles(idUsuario)));
    }
    
    /** Pedidos de todos los clientes, para quien atiende el local. */
    @GetMapping("/todas")
    public ResponseEntity<?> obtenerTodas(@RequestAttribute(SesionInterceptor.ES_ADMIN) boolean esAdmin) {
        if (!esAdmin) {
            return error(HttpStatus.FORBIDDEN, "Solo un administrador puede ver todos los pedidos");
        }
        return ResponseEntity.ok(ventaService.obtenerTodasVentas());
    }
    
    @PutMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(
            @RequestAttribute(SesionInterceptor.ES_ADMIN) boolean esAdmin,
            @PathVariable Long id, @RequestBody CambioEstado cambio) {
        if (!esAdmin) {
            return error(HttpStatus.FORBIDDEN, "Solo un administrador puede cambiar un pedido");
        }
        if (cambio.estado() == null || cambio.estado() == Estado.CANCELADO) {
            return error(HttpStatus.BAD_REQUEST, "Falta el estado. Para cancelar, usa /cancelar");
        }
        try {
            return ResponseEntity.ok(ventaService.actualizarEstadoVenta(id, cambio.desde(), cambio.estado()));
        } catch (IllegalStateException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }
    
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelar(
            @RequestAttribute(SesionInterceptor.ID_USUARIO) Long idUsuario,
            @RequestAttribute(SesionInterceptor.ES_ADMIN) boolean esAdmin,
            @PathVariable Long id) {
        try {
            return ResponseEntity.ok(pagoService.devolver(compraService.cancelar(id, idUsuario, esAdmin)));
        } catch (IllegalStateException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }
    
    /** Deja de esperar el pago y repone el stock. Si en realidad sí se pagó, responde con el pedido recibido. */
    @PostMapping("/{id}/pago/abandonar")
    public ResponseEntity<?> abandonarPago(
            @RequestAttribute(SesionInterceptor.ID_USUARIO) Long idUsuario, @PathVariable Long id) {
        try {
            return ResponseEntity.ok(pagoService.abandonar(id, idUsuario));
        } catch (RestClientException e) {
            log.error("No se pudo consultar el pago de la venta {}", id, e);
            return error(HttpStatus.SERVICE_UNAVAILABLE, "No pudimos comprobar tu pago. Intenta de nuevo");
        }
    }
    
    private String retorno() {
        String base = direccionPublica.isBlank()
                ? ServletUriComponentsBuilder.fromCurrentContextPath().toUriString() : direccionPublica;
        return base + Pago.RUTA + "/retorno";
    }
    
    /** Solo para el servicio de usuarios, antes de eliminar una cuenta. */
    @PostMapping("/usuarios/{idUsuario}/desvincular")
    public ResponseEntity<?> desvincular(@PathVariable Long idUsuario) {
        try {
            ventaService.desvincular(idUsuario);
            return ResponseEntity.noContent().build();
        } catch (IllegalStateException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }
    
    public record CambioEstado(Estado estado, Estado desde) {
    }
    
    private ResponseEntity<?> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje));
    }
    
    public record VentaRequest(
            List<LineaCompra> detalles, Entrega entrega, Boolean usarPuntos, String nota, String clave,
            MedioPago medioPago) {
    }
}
