package com.koffelin.producto.service;

import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.repository.ProductoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository repository;

    @InjectMocks
    private ProductoService service;

    @Test
    @DisplayName("Una cantidad positiva se suma al stock que ya había")
    void reponerStock() {
        Producto cafe = new Producto("Café Kotlin", "Espresso", 2500.0, 1, 10);
        when(repository.findById(1L)).thenReturn(Optional.of(cafe));
        when(repository.save(cafe)).thenReturn(cafe);

        assertThat(service.actualizarStock(1L, 5).getStock()).isEqualTo(15);
        verify(repository).save(cafe);
    }

    @Test
    @DisplayName("Una cantidad negativa descuenta stock")
    void descontarStock() {
        Producto cafe = new Producto("Café Kotlin", "Espresso", 2500.0, 1, 10);
        when(repository.findById(1L)).thenReturn(Optional.of(cafe));
        when(repository.save(cafe)).thenReturn(cafe);

        assertThat(service.actualizarStock(1L, -4).getStock()).isEqualTo(6);
    }

    @Test
    @DisplayName("Cambiar el stock de un producto que no existe falla y no guarda nada")
    void stockDeProductoInexistente() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizarStock(99L, 1))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Producto no encontrado");
        verify(repository, never()).save(any());
    }
}
