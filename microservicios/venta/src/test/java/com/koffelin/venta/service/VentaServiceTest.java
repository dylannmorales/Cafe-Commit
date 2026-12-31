package com.koffelin.venta.service;

import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.repository.VentaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Prueba el servicio con una base de datos real en memoria, para comprobar también lo que queda guardado. */
@DataJpaTest
@Import(VentaService.class)
class VentaServiceTest {

    @Autowired
    private VentaService service;

    @Autowired
    private VentaRepository repository;

    @Autowired
    private TestEntityManager em;

    private Venta registrar(Long idUsuario, DetalleVenta... detalles) {
        Venta venta = new Venta();
        venta.setIdUsuario(idUsuario);
        venta.setDetalles(List.of(detalles));
        Venta guardada = service.registrarVenta(venta);
        // Vacía la memoria de JPA para que las consultas lean de la base.
        em.flush();
        em.clear();
        return guardada;
    }

    @Test
    @DisplayName("El total es la suma de los detalles más el envío")
    void calculaTotal() {
        Long id = registrar(1L, new DetalleVenta(10L, 2, 2500.0), new DetalleVenta(11L, 3, 1000.0)).getId();

        Venta venta = service.obtenerVentaPorId(id).orElseThrow();
        assertThat(venta.getTotal()).isEqualTo(10000.0);
        assertThat(venta.getEstado()).isEqualTo("PENDIENTE");
        assertThat(venta.getFechaVenta()).isNotNull();
    }

    @Test
    @DisplayName("Si la venta trae otro total, se reemplaza por el calculado")
    void ignoraTotalRecibido() {
        Venta venta = new Venta(1L, 1.0);
        venta.setDetalles(List.of(new DetalleVenta(10L, 1, 2500.0)));

        assertThat(service.registrarVenta(venta).getTotal()).isEqualTo(4500.0);
    }

    @Test
    @DisplayName("Los detalles se guardan junto con la venta")
    void guardaDetalles() {
        Long id = registrar(1L, new DetalleVenta(10L, 2, 2500.0)).getId();

        assertThat(service.obtenerVentaPorId(id).orElseThrow().getDetalles())
                .singleElement()
                .returns(10L, DetalleVenta::getIdProducto)
                .returns(2, DetalleVenta::getCantidad)
                .returns(5000.0, DetalleVenta::getSubtotal);
    }

    @Test
    @DisplayName("El historial de un usuario no incluye compras de otros")
    void ventasPorUsuario() {
        registrar(1L, new DetalleVenta(10L, 1, 1000.0));
        registrar(2L, new DetalleVenta(10L, 1, 2000.0));

        assertThat(service.obtenerVentasPorUsuario(2L))
                .singleElement()
                .returns(4000.0, Venta::getTotal);
        assertThat(service.obtenerTodasVentas()).hasSize(2);
    }

    @Test
    @DisplayName("Cambiar el estado queda guardado y se puede filtrar por él")
    void cambiaEstado() {
        Long id = registrar(1L, new DetalleVenta(10L, 1, 1000.0)).getId();
        registrar(1L, new DetalleVenta(10L, 1, 1000.0));

        service.actualizarEstadoVenta(id, Estado.LISTO);

        assertThat(service.obtenerVentasPorEstado("LISTO")).extracting(Venta::getId).containsExactly(id);
        assertThat(service.obtenerVentasPorEstado("PENDIENTE")).hasSize(1);
    }

    @Test
    @DisplayName("Solo un pedido listo vuelve a preparación, y solo si sigue como se veía")
    void deshaceUnListoMarcadoPorError() {
        Long id = registrar(1L, new DetalleVenta(10L, 1, 1000.0)).getId();
        assertThatThrownBy(() -> service.actualizarEstadoVenta(id, Estado.EN_PREPARACION, Estado.LISTO))
                .isInstanceOf(IllegalStateException.class);
        service.actualizarEstadoVenta(id, Estado.PENDIENTE, Estado.LISTO);
        assertThatThrownBy(() -> service.actualizarEstadoVenta(id, Estado.PENDIENTE, Estado.EN_PREPARACION))
                .isInstanceOf(IllegalStateException.class);

        assertThat(service.actualizarEstadoVenta(id, Estado.LISTO, Estado.EN_PREPARACION).getEstado())
                .isEqualTo("EN_PREPARACION");
        assertThatThrownBy(() -> service.actualizarEstadoVenta(id, Estado.EN_PREPARACION, Estado.PENDIENTE))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cambiar el estado de una venta que no existe falla")
    void estadoDeVentaInexistente() {
        assertThatThrownBy(() -> service.actualizarEstadoVenta(999L, Estado.LISTO))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Venta no encontrada");
    }

    @Test
    @DisplayName("Eliminar una venta borra también sus detalles")
    void eliminaConDetalles() {
        Long id = registrar(1L, new DetalleVenta(10L, 1, 1000.0)).getId();

        service.eliminarVenta(id);
        em.flush();

        assertThat(repository.findById(id)).isEmpty();
        Long detalles = em.getEntityManager()
                .createQuery("select count(d) from DetalleVenta d", Long.class).getSingleResult();
        assertThat(detalles).isZero();
    }

    @Test
    @DisplayName("El subtotal se recalcula al cambiar la cantidad o el precio")
    void recalculaSubtotal() {
        DetalleVenta detalle = new DetalleVenta();
        detalle.setCantidad(2);
        assertThat(detalle.getSubtotal()).isNull();

        detalle.setPrecioUnitario(1500.0);
        assertThat(detalle.getSubtotal()).isEqualTo(3000.0);

        detalle.setCantidad(3);
        assertThat(detalle.getSubtotal()).isEqualTo(4500.0);
    }

    @Test
    @DisplayName("Los puntos disponibles son los ganados menos los usados, por persona")
    void puntosDisponibles() {
        assertThat(service.puntosDisponibles(1L)).isZero();
        Long id = registrar(1L, new DetalleVenta(10L, 1, 12000.0)).getId();
        assertThat(service.puntosDisponibles(1L)).isZero();
        service.actualizarEstadoVenta(id, Estado.EN_PREPARACION);
        registrar(2L, new DetalleVenta(10L, 1, 5000.0));
        Venta canje = new Venta(1L, 0.0);
        canje.setDetalles(List.of(new DetalleVenta(10L, 1, 3000.0)));
        canje.setDescuento(1000.0);
        canje.setPuntosUsados(100);
        Long idCanje = service.registrarVenta(canje).getId();

        assertThat(service.puntosDisponibles(1L)).isEqualTo(120 - 100);

        service.cancelar(idCanje, 1L, false);
        assertThat(service.puntosDisponibles(1L)).isEqualTo(120);
    }

    @Test
    @DisplayName("El cliente cancela solo sus pedidos y antes de que se preparen")
    void cancelaAntesDePreparar() {
        Long id = registrar(1L, new DetalleVenta(10L, 1, 1000.0)).getId();
        assertThatThrownBy(() -> service.cancelar(id, 2L, false)).hasMessage("Pedido no encontrado");

        assertThat(service.cancelar(id, 1L, false).getEstado()).isEqualTo("CANCELADO");
        assertThatThrownBy(() -> service.cancelar(id, 1L, false)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.actualizarEstadoVenta(id, Estado.LISTO))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("En preparación solo cancela un administrador, y un pedido entregado nadie")
    void cancelaElAdministrador() {
        Long id = registrar(1L, new DetalleVenta(10L, 1, 1000.0)).getId();
        service.actualizarEstadoVenta(id, Estado.EN_PREPARACION);
        assertThatThrownBy(() -> service.cancelar(id, 1L, false)).hasMessageContaining("preparando");
        assertThat(service.cancelar(id, 9L, true).getEstado()).isEqualTo("CANCELADO");

        Long entregado = registrar(1L, new DetalleVenta(10L, 1, 1000.0)).getId();
        service.actualizarEstadoVenta(entregado, Estado.ENTREGADO);
        assertThatThrownBy(() -> service.cancelar(entregado, 9L, true)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Al eliminar una cuenta, sus pedidos quedan sin dueño ni dirección, y los de otros no cambian")
    void desvinculaLosPedidos() {
        Venta venta = new Venta();
        venta.setIdUsuario(1L);
        venta.setDireccion("Calle Falsa 123");
        venta.setDetalles(List.of(new DetalleVenta(10L, 1, 1000.0)));
        Long id = service.registrarVenta(venta).getId();
        registrar(2L, new DetalleVenta(10L, 1, 1000.0));
        for (Estado enCurso : List.of(Estado.EN_PREPARACION, Estado.LISTO)) {
            assertThatThrownBy(() -> service.desvincular(1L)).hasMessageContaining("pedido en curso");
            service.actualizarEstadoVenta(id, enCurso);
        }
        assertThatThrownBy(() -> service.desvincular(1L)).isInstanceOf(IllegalStateException.class);
        service.actualizarEstadoVenta(id, Estado.ENTREGADO);

        service.desvincular(1L);

        assertThat(service.obtenerVentaPorId(id).orElseThrow())
                .returns(null, Venta::getIdUsuario)
                .returns(null, Venta::getDireccion)
                .returns(3000.0, Venta::getTotal);
        assertThat(service.obtenerVentasPorUsuario(2L)).hasSize(1);
    }
}
