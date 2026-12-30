package com.koffelin.venta.controller;

import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.producto.LineaCompra;
import com.koffelin.venta.producto.SinStockException;
import com.koffelin.venta.service.CompraService;
import com.koffelin.venta.service.VentaService;
import com.koffelin.venta.sesion.SesionInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/** Todas las rutas exigen sesión y trabajan solo con las ventas de quien la inició. */
@RestController
@RequestMapping("/api/ventas")
@CrossOrigin(origins = "*")
public class VentaController {
    
    private static final Logger log = LoggerFactory.getLogger(VentaController.class);
    
    @Autowired
    private VentaService ventaService;
    
    @Autowired
    private CompraService compraService;
    
    @PostMapping
    public ResponseEntity<?> registrarVenta(
            @RequestAttribute(SesionInterceptor.ID_USUARIO) Long idUsuario,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
            @RequestBody VentaRequest request) {
        try {
            Venta venta = compraService.comprar(idUsuario, request.detalles(), autorizacion);
            return ResponseEntity.status(HttpStatus.CREATED).body(venta);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (SinStockException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        } catch (RestClientException e) {
            log.error("Falló el servicio de productos al registrar una venta", e);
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
    
    private ResponseEntity<?> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje));
    }
    
    public record VentaRequest(List<LineaCompra> detalles) {
    }
}
