package com.koffelin.producto.controller;

import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.service.LineaCompra;
import com.koffelin.producto.service.ProductoService;
import com.koffelin.producto.service.SinStockException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {
    
    @Autowired
    private ProductoService productoService;
    
    @PostMapping
    public ResponseEntity<Producto> registrarProducto(@RequestBody Producto producto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.registrarProducto(producto));
    }
    
    @GetMapping
    public ResponseEntity<List<Producto>> obtenerTodosProductos() {
        List<Producto> productos = productoService.obtenerTodosProductos();
        return ResponseEntity.ok(productos);
    }
    
    @GetMapping("/activos")
    public ResponseEntity<List<Producto>> obtenerProductosActivos() {
        List<Producto> productos = productoService.obtenerProductosActivos();
        return ResponseEntity.ok(productos);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtenerProductoPorId(@PathVariable Long id) {
        Optional<Producto> producto = productoService.obtenerProductoPorId(id);
        return producto.map(ResponseEntity::ok)
                      .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/categoria/{idCategoria}")
    public ResponseEntity<List<Producto>> obtenerProductosPorCategoria(@PathVariable Integer idCategoria) {
        List<Producto> productos = productoService.obtenerProductosPorCategoria(idCategoria);
        return ResponseEntity.ok(productos);
    }
    
    @GetMapping("/buscar")
    public ResponseEntity<List<Producto>> buscarProductosPorNombre(@RequestParam String nombre) {
        List<Producto> productos = productoService.buscarProductosPorNombre(nombre);
        return ResponseEntity.ok(productos);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<Producto> actualizarProducto(@PathVariable Long id, @RequestBody Producto producto) {
        producto.setId(id);
        Producto productoActualizado = productoService.actualizarProducto(producto);
        return ResponseEntity.ok(productoActualizado);
    }
    
    /** Lo usa el servicio de ventas al registrar una compra. */
    @PostMapping("/stock/descontar")
    public ResponseEntity<?> descontarStock(@RequestBody List<LineaCompra> lineas) {
        try {
            return ResponseEntity.ok(productoService.descontarStock(lineas));
        } catch (SinStockException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", e.getMessage()));
        }
    }
    
    @PostMapping("/stock/devolver")
    public ResponseEntity<Void> devolverStock(@RequestBody List<LineaCompra> lineas) {
        productoService.devolverStock(lineas);
        return ResponseEntity.noContent().build();
    }
    
    @PutMapping("/{id}/stock")
    public ResponseEntity<Producto> actualizarStock(@PathVariable Long id, @RequestBody Map<String, Integer> request) {
        return ResponseEntity.ok(productoService.actualizarStock(id, request.get("cantidad")));
    }
    
    /** Un clic desde el menú cuando algo se acaba. */
    @PutMapping("/{id}/agotado")
    public ResponseEntity<Producto> marcarAgotado(@PathVariable Long id, @RequestBody Agotado cambio) {
        return ResponseEntity.ok(productoService.marcarAgotado(id, cambio.agotado()));
    }
    
    public record Agotado(boolean agotado) {
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarProducto(@PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }
}

