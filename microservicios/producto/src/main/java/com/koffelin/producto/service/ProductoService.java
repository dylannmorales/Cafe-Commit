package com.koffelin.producto.service;

import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProductoService {
    
    @Autowired
    private ProductoRepository productoRepository;
    
    public Producto registrarProducto(Producto producto) {
        return productoRepository.save(producto);
    }
    
    public List<Producto> obtenerTodosProductos() {
        return productoRepository.findAll();
    }
    
    public List<Producto> obtenerProductosActivos() {
        return productoRepository.findByActivoTrue();
    }
    
    public Optional<Producto> obtenerProductoPorId(Long id) {
        return productoRepository.findById(id);
    }
    
    public List<Producto> obtenerProductosPorCategoria(Integer idCategoria) {
        return productoRepository.findByIdCategoria(idCategoria);
    }
    
    public List<Producto> buscarProductosPorNombre(String nombre) {
        return productoRepository.findByNombreContainingIgnoreCase(nombre);
    }
    
    public Producto actualizarProducto(Producto producto) {
        return productoRepository.save(producto);
    }
    
    public void eliminarProducto(Long id) {
        productoRepository.deleteById(id);
    }
    
    /**
     * Descuenta el stock de una compra completa y devuelve los productos en el mismo orden.
     * Si uno no alcanza, no se descuenta ninguno.
     */
    @Transactional
    public List<Producto> descontarStock(List<LineaCompra> lineas) {
        if (lineas == null || lineas.isEmpty()) {
            throw new IllegalArgumentException("La compra debe tener al menos un producto");
        }
        return lineas.stream().map(this::descontar).toList();
    }
    
    /** Deshace un descuento cuando la venta no se pudo guardar. */
    @Transactional
    public void devolverStock(List<LineaCompra> lineas) {
        for (LineaCompra linea : lineas) {
            productoRepository.sumarStock(linea.idProducto(), linea.cantidad());
        }
    }
    
    private Producto descontar(LineaCompra linea) {
        if (linea.idProducto() == null || linea.cantidad() == null || linea.cantidad() <= 0) {
            throw new IllegalArgumentException("Cada producto debe tener id y una cantidad mayor que cero");
        }
        int descontados = productoRepository.descontarStock(linea.idProducto(), linea.cantidad());
        Producto producto = productoRepository.findById(linea.idProducto())
                .orElseThrow(() -> new SinStockException("Un producto del carrito ya no existe"));
        if (descontados == 0) {
            throw new SinStockException(
                    "No hay stock suficiente de " + producto.getNombre() + ". Quedan " + producto.getStock());
        }
        return producto;
    }
    
    public Producto actualizarStock(Long id, Integer cantidad) {
        Optional<Producto> productoOpt = productoRepository.findById(id);
        if (productoOpt.isPresent()) {
            Producto producto = productoOpt.get();
            producto.setStock(producto.getStock() + cantidad);
            return productoRepository.save(producto);
        }
        throw new RuntimeException("Producto no encontrado");
    }
}

