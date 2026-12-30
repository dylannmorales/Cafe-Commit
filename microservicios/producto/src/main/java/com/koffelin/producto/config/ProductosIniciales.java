package com.koffelin.producto.config;

import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.repository.ProductoRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Carga el menú inicial solo si la tabla está vacía. Antes estaba escrito en la app y sus ids
 * se confundían con los de la base al registrar una venta.
 */
@Component
public class ProductosIniciales implements ApplicationRunner {
    
    // Categorías que crea la app: 1 Café, 2 Té, 3 Postres, 4 Snacks
    private static final int CAFE = 1;
    private static final int TE = 2;
    private static final int POSTRES = 3;
    private static final int SNACKS = 4;
    
    private final ProductoRepository productoRepository;
    
    public ProductosIniciales(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }
    
    @Override
    public void run(ApplicationArguments args) {
        if (productoRepository.count() > 0) {
            return;
        }
        productoRepository.saveAll(List.of(
                new Producto("Café Kotlin", "Café negro inspirado en Kotlin", 2500.0, CAFE, 10),
                new Producto("Té Compiler", "Té verde que compila ideas", 2000.0, TE, 15),
                new Producto("Croissant Debug", "Croissant que arregla bugs", 2000.0, SNACKS, 8),
                new Producto("Sandwich Function", "Sandwich que siempre retorna", 4500.0, SNACKS, 12),
                new Producto("Torta Binary", "Torta de chocolate en código binario", 3500.0, POSTRES, 5),
                new Producto("Cappuccino Code", "Café con espuma de código", 2800.0, CAFE, 20),
                new Producto("Latte Java", "Café con leche estilo Java", 3000.0, CAFE, 18),
                new Producto("Muffin Python", "Muffin que siempre funciona", 2200.0, POSTRES, 7)));
    }
}
