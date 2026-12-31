package com.koffelin.producto.repository;

import com.koffelin.producto.entity.Producto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ProductoRepositoryTest {

    private static final LocalDate HOY = LocalDate.now(Producto.ZONA);

    @Autowired
    private ProductoRepository repository;

    @BeforeEach
    void cargarProductos() {
        repository.save(new Producto("Café Kotlin", "Espresso", 2500.0, 1, 10));
        repository.save(new Producto("Té Compiler", "Té verde", 1800.0, 2, 5));
        Producto retirado = new Producto("Café Legacy", "Descontinuado", 2000.0, 1, 0);
        retirado.setActivo(false);
        repository.save(retirado);
    }

    @Test
    @DisplayName("La lista de activos no incluye los productos retirados")
    void soloActivos() {
        assertThat(repository.findByActivoTrue())
                .extracting(Producto::getNombre)
                .containsExactlyInAnyOrder("Café Kotlin", "Té Compiler");
    }

    @Test
    @DisplayName("El filtro por categoría devuelve solo los productos de esa categoría")
    void porCategoria() {
        assertThat(repository.findByIdCategoria(2))
                .extracting(Producto::getNombre)
                .containsExactly("Té Compiler");
    }

    @Test
    @DisplayName("La búsqueda encuentra parte del nombre sin importar las mayúsculas")
    void buscarPorNombre() {
        assertThat(repository.findByNombreContainingIgnoreCase("KOTLIN"))
                .extracting(Producto::getNombre)
                .containsExactly("Café Kotlin");
        assertThat(repository.findByNombreContainingIgnoreCase("pizza")).isEmpty();
    }

    @Test
    @DisplayName("El stock se descuenta solo si alcanza")
    void descontarStock() {
        Long id = repository.findByIdCategoria(2).get(0).getId();

        assertThat(repository.descontarStock(id, 6, HOY)).isZero();
        assertThat(repository.descontarStock(id, 5, HOY)).isEqualTo(1);
        assertThat(repository.descontarStock(id, 1, HOY)).isZero();
        assertThat(repository.findById(id).orElseThrow().getStock()).isZero();
    }

    @Test
    @DisplayName("Lo agotado por hoy no se vende aunque quede stock, y mañana sí")
    void agotadoPorHoy() {
        Producto te = repository.findByIdCategoria(2).get(0);
        te.marcarAgotado(true);
        repository.saveAndFlush(te);

        assertThat(repository.descontarStock(te.getId(), 1, HOY)).isZero();
        assertThat(repository.descontarStock(te.getId(), 1, HOY.plusDays(1))).isEqualTo(1);
    }

    @Test
    @DisplayName("Editar un producto no pisa lo que se vendió mientras tanto")
    void editarNoPisaElStock() {
        Producto te = repository.findByIdCategoria(2).get(0);
        repository.descontarStock(te.getId(), 2, HOY);
        assertThat(repository.sumarStock(te.getId(), -4)).isZero();
        assertThat(repository.sumarStock(te.getId(), 10)).isEqualTo(1);
        assertThat(repository.findById(te.getId()).orElseThrow().getStock()).isEqualTo(13);
    }

    @Test
    @DisplayName("Devolver stock suma lo descontado")
    void sumarStock() {
        Long id = repository.findByIdCategoria(2).get(0).getId();

        repository.sumarStock(id, 3);

        assertThat(repository.buscarParaCambiar(id).orElseThrow().getStock()).isEqualTo(8);
        assertThat(repository.findById(id).orElseThrow().getStock()).isEqualTo(8);
    }
}
