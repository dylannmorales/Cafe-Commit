package com.koffelin.producto.config;

import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.repository.ProductoRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.koffelin.producto.entity.GrupoOpcion.*;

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
                new Producto("Espresso", "Corto e intenso, con crema dorada.", 1900.0, CAFE, 40)
                        .conOpciones(DULZOR, SHOT),
                new Producto("Americano", "Espresso alargado con agua caliente: suave y aromático.", 2300.0, CAFE, 40)
                        .conOpciones(TAMANO, DULZOR, SHOT, SABOR),
                new Producto("Cappuccino", "Espresso con leche vaporizada y mucha espuma.", 2900.0, CAFE, 35),
                new Producto("Latte", "Espresso con abundante leche cremosa.", 3100.0, CAFE, 35),
                new Producto("Latte helado", "Espresso y leche fría sobre hielo.", 3500.0, CAFE, 30),
                new Producto("Chocolate caliente", "Cacao, leche vaporizada y crema batida.", 3400.0, CAFE, 25)
                        .conOpciones(TAMANO, LECHE, SABOR),
                new Producto("Té verde", "Hojas de té verde, ligero y fresco.", 2000.0, TE, 30)
                        .conOpciones(TAMANO, DULZOR),
                new Producto("Té negro", "Clásico y con cuerpo, ideal para la mañana.", 2000.0, TE, 30)
                        .conOpciones(TAMANO, DULZOR),
                new Producto("Chai latte", "Té negro con canela, cardamomo y jengibre, en leche cremosa.", 3400.0, TE, 25)
                        .conOpciones(TAMANO, LECHE, DULZOR, SHOT),
                new Producto("Matcha latte", "Té verde japonés molido, batido con leche.", 3800.0, TE, 25)
                        .conOpciones(TAMANO, LECHE, DULZOR),
                new Producto("Cheesecake", "Queso crema sobre base de galleta, con frambuesa.", 3900.0, POSTRES, 12),
                new Producto("Torta de chocolate", "Húmeda e intensa, con frambuesas.", 3700.0, POSTRES, 10),
                new Producto("Brownie", "Chocolate denso, con salsa de chocolate.", 2700.0, POSTRES, 15),
                new Producto("Rollo de canela", "Masa suave con canela y glaseado de queso crema.", 2900.0, POSTRES, 14),
                new Producto("Muffin de arándanos", "Esponjoso y recién horneado.", 2200.0, POSTRES, 16),
                new Producto("Galletas con chips", "Tres galletas con chips de chocolate.", 2100.0, POSTRES, 20),
                new Producto("Croissant", "Hojaldre de mantequilla, crujiente por fuera.", 2300.0, SNACKS, 18),
                new Producto("Croissant de almendras", "Relleno de crema de almendras y azúcar flor.", 3100.0, SNACKS, 12),
                new Producto("Sándwich en baguette", "Pan crujiente con ingredientes frescos del día.", 5200.0, SNACKS, 12),
                new Producto("Tostada con palta", "Pan tostado con palta en láminas y semillas.", 4500.0, SNACKS, 12)));
    }
}
