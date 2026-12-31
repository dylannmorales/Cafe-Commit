package com.koffelin.producto.service;

import com.koffelin.producto.entity.GrupoOpcion;
import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.repository.ProductoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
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

    @Mock
    private FotoService fotos;

    @InjectMocks
    private ProductoService service;

    @Test
    @DisplayName("Una cantidad positiva se suma al stock que ya había")
    void reponerStock() {
        Producto cafe = new Producto("Café Kotlin", "Espresso", 2500.0, 1, 10);
        when(repository.buscarParaCambiar(1L)).thenReturn(Optional.of(cafe));
        when(repository.save(cafe)).thenReturn(cafe);

        assertThat(service.actualizarStock(1L, 5).getStock()).isEqualTo(15);
        verify(repository).save(cafe);
    }

    @Test
    @DisplayName("Una cantidad negativa descuenta stock")
    void descontarStock() {
        Producto cafe = new Producto("Café Kotlin", "Espresso", 2500.0, 1, 10);
        when(repository.buscarParaCambiar(1L)).thenReturn(Optional.of(cafe));
        when(repository.save(cafe)).thenReturn(cafe);

        assertThat(service.actualizarStock(1L, -4).getStock()).isEqualTo(6);
    }

    @Test
    @DisplayName("Cambiar el stock de un producto que no existe falla y no guarda nada")
    void stockDeProductoInexistente() {
        when(repository.buscarParaCambiar(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizarStock(99L, 1))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Producto no encontrado");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("El stock no puede quedar bajo cero ni cambiar sin una cantidad")
    void stockInvalido() {
        when(repository.buscarParaCambiar(1L)).thenReturn(Optional.of(new Producto("Latte", "", 3100.0, 1, 3)));

        assertThatThrownBy(() -> service.actualizarStock(1L, -4)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.actualizarStock(1L, null)).isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("No se guarda un producto sin nombre, con precio, stock o categoría imposibles")
    void rechazaDatosInvalidos() {
        for (Producto malo : List.of(
                new Producto(" ", "", 3100.0, 1, 3),
                new Producto("x".repeat(101), "", 3100.0, 1, 3),
                new Producto("Latte", "x".repeat(501), 3100.0, 1, 3),
                new Producto("Latte", "", -1.0, 1, 3),
                new Producto("Latte", "", null, 1, 3),
                new Producto("Latte", "", Double.NaN, 1, 3),
                new Producto("Latte", "", 3100.0, 9, 3),
                new Producto("123", "", 3100.0, 1, 3),
                new Producto("Latte", "", 3100.0, 1, 100_000),
                new Producto("Latte", "", 3100.0, 1, -1))) {
            assertThatThrownBy(() -> service.registrarProducto(malo)).isInstanceOf(IllegalArgumentException.class);
        }
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("No se repite el nombre de otro producto, pero sí se puede conservar el propio")
    void nombreRepetido() {
        Producto latte = new Producto("Latte", "", 3100.0, 1, 3);
        when(repository.existsByNombreIgnoreCase("Moka")).thenReturn(true);
        when(repository.buscarParaCambiar(7L)).thenReturn(Optional.of(latte));
        when(repository.save(latte)).thenReturn(latte);

        assertThatThrownBy(() -> service.registrarProducto(new Producto(" Moka ", "", 3100.0, 1, 3)))
                .hasMessage("Ya existe un producto con ese nombre");
        Producto datos = new Producto("Moka", "", 3100.0, 1, 3);
        datos.setId(7L);
        assertThatThrownBy(() -> service.actualizarProducto(datos)).isInstanceOf(IllegalArgumentException.class);

        datos.setNombre("LATTE");
        assertThat(service.actualizarProducto(datos).getNombre()).isEqualTo("LATTE");
    }

    @Test
    @DisplayName("Crear un producto con un id recibido no reemplaza al que ya existe")
    void crearIgnoraElId() {
        Producto latte = new Producto("Latte", "", 3100.0, 1, 3);
        latte.setId(7L);
        when(repository.save(latte)).thenReturn(latte);

        assertThat(service.registrarProducto(latte).getId()).isNull();
    }

    @Test
    @DisplayName("Editar conserva la fecha de registro y si está activo")
    void editarConservaLoQueNoSeEdita() {
        LocalDateTime fecha = LocalDateTime.of(2026, 1, 2, 3, 4);
        Producto guardado = new Producto("Latte", "", 3100.0, 1, 3);
        guardado.setFechaRegistro(fecha);
        guardado.setActivo(false);
        when(repository.buscarParaCambiar(7L)).thenReturn(Optional.of(guardado));
        when(repository.save(guardado)).thenReturn(guardado);
        Producto datos = new Producto("Latte grande", "Más leche", 3500.0, 1, 8);
        datos.setId(7L);

        assertThat(service.actualizarProducto(datos))
                .returns("Latte grande", Producto::getNombre)
                .returns(3500.0, Producto::getPrecio)
                .returns(8, Producto::getStock)
                .returns(fecha, Producto::getFechaRegistro)
                .returns(false, Producto::getActivo);
    }

    @Test
    @DisplayName("Editar no borra lo vendido mientras el formulario estaba abierto")
    void editarConservaLasVentas() {
        Producto guardado = new Producto("Latte", "", 3100.0, 1, 30);
        when(repository.buscarParaCambiar(7L)).thenReturn(Optional.of(guardado));
        when(repository.save(guardado)).thenReturn(guardado);
        Producto datos = new Producto("Latte", "Otra", 3100.0, 1, 35);
        datos.setId(7L);
        datos.setStockAnterior(35);
        assertThat(service.actualizarProducto(datos).getStock()).isEqualTo(30);

        datos.setStock(45);
        assertThat(service.actualizarProducto(datos).getStock()).isEqualTo(40);

        datos.setStockAnterior(90);
        assertThatThrownBy(() -> service.actualizarProducto(datos)).hasMessageContaining("Quedan 40");
    }

    @Test
    @DisplayName("Editar o eliminar un producto que no existe avisa y no crea otro")
    void inexistente() {
        Producto datos = new Producto("Latte", "", 3100.0, 1, 3);
        datos.setId(99L);

        assertThatThrownBy(() -> service.actualizarProducto(datos)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> service.eliminarProducto(99L)).isInstanceOf(NoSuchElementException.class);
        verify(repository, never()).save(any());
        verify(repository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Cada bebida guarda qué se le puede elegir, y la comida nada")
    void opcionesPorProducto() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        Producto te = new Producto("Té rojo", "", 2000.0, 2, 3).conOpciones(GrupoOpcion.DULZOR);
        assertThat(service.registrarProducto(te).getListaOpciones()).containsExactly(GrupoOpcion.DULZOR);
        assertThat(new Producto("Moka", "", 3000.0, 1, 3).getListaOpciones()).contains(GrupoOpcion.SHOT);
        Producto pan = new Producto("Pan", "", 2000.0, 4, 3).conOpciones(GrupoOpcion.LECHE);
        assertThat(service.registrarProducto(pan).getListaOpciones()).isEmpty();
    }
}
