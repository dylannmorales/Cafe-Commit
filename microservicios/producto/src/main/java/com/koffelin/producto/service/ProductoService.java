package com.koffelin.producto.service;

import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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

