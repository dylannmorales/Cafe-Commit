package com.koffelin.venta.controller;

import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.service.VentaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/ventas")
@CrossOrigin(origins = "*")
public class VentaController {
    
    @Autowired
    private VentaService ventaService;
    
    @PostMapping
    public ResponseEntity<?> registrarVenta(@RequestBody Map<String, Object> request) {
        try {
            // Extraer datos del request
            Long idUsuario = Long.valueOf(request.get("idUsuario").toString());
            
            // Crear nueva venta
            Venta venta = new Venta();
            venta.setIdUsuario(idUsuario);
            
            // Procesar detalles de venta
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> detallesRequest = (List<Map<String, Object>>) request.get("detalles");
            
            if (detallesRequest == null || detallesRequest.isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("mensaje", "La venta debe tener al menos un detalle");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            
            List<DetalleVenta> detalles = new ArrayList<>();
            for (Map<String, Object> detalleMap : detallesRequest) {
                Long idProducto = Long.valueOf(detalleMap.get("idProducto").toString());
                Integer cantidad = Integer.valueOf(detalleMap.get("cantidad").toString());
                Double precio = Double.valueOf(detalleMap.get("precio").toString());
                
                // Crear detalle con precioUnitario (el precio que viene de la app)
                DetalleVenta detalle = new DetalleVenta(idProducto, cantidad, precio);
                detalles.add(detalle);
            }
            
            venta.setDetalles(detalles);
            
            Venta nuevaVenta = ventaService.registrarVenta(venta);
            return ResponseEntity.status(HttpStatus.CREATED).body(nuevaVenta);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("mensaje", "Error al registrar venta: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }
    
    @GetMapping
    public ResponseEntity<List<Venta>> obtenerTodasVentas() {
        List<Venta> ventas = ventaService.obtenerTodasVentas();
        return ResponseEntity.ok(ventas);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Venta> obtenerVentaPorId(@PathVariable Long id) {
        Optional<Venta> venta = ventaService.obtenerVentaPorId(id);
        return venta.map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<Venta>> obtenerVentasPorUsuario(@PathVariable Long idUsuario) {
        List<Venta> ventas = ventaService.obtenerVentasPorUsuario(idUsuario);
        return ResponseEntity.ok(ventas);
    }
    
    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<Venta>> obtenerVentasPorEstado(@PathVariable String estado) {
        List<Venta> ventas = ventaService.obtenerVentasPorEstado(estado);
        return ResponseEntity.ok(ventas);
    }
    
    @PutMapping("/{id}/estado")
    public ResponseEntity<?> actualizarEstadoVenta(@PathVariable Long id, @RequestBody Map<String, String> request) {
        try {
            String estado = request.get("estado");
            Venta venta = ventaService.actualizarEstadoVenta(id, estado);
            return ResponseEntity.ok(venta);
        } catch (RuntimeException e) {
            Map<String, String> error = new HashMap<>();
            error.put("mensaje", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarVenta(@PathVariable Long id) {
        ventaService.eliminarVenta(id);
        return ResponseEntity.noContent().build();
    }
}

