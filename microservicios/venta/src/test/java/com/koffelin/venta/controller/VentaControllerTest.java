package com.koffelin.venta.controller;

import com.koffelin.venta.entity.DetalleVenta;
import com.koffelin.venta.entity.Venta;
import com.koffelin.venta.service.VentaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VentaController.class)
class VentaControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private VentaService service;

    private static Venta venta() {
        Venta venta = new Venta(3L, 5000.0);
        venta.setId(20L);
        DetalleVenta detalle = new DetalleVenta(10L, 2, 2500.0);
        detalle.setVenta(venta);
        venta.setDetalles(List.of(detalle));
        return venta;
    }

    @Test
    @DisplayName("Registrar una compra con el JSON que envía la app responde 201")
    void registrar() throws Exception {
        when(service.registrarVenta(any())).thenReturn(venta());

        mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"idUsuario":3,"detalles":[{"idProducto":10,"cantidad":2,"precio":2500.0}]}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.detalles[0].subtotal").value(5000.0))
                // La venta no se repite dentro de cada detalle, o el JSON no terminaría nunca.
                .andExpect(jsonPath("$.detalles[0].venta").doesNotExist());

        ArgumentCaptor<Venta> recibida = ArgumentCaptor.forClass(Venta.class);
        verify(service).registrarVenta(recibida.capture());
        assertThat(recibida.getValue().getIdUsuario()).isEqualTo(3L);
        assertThat(recibida.getValue().getDetalles())
                .singleElement()
                .returns(10L, DetalleVenta::getIdProducto)
                .returns(2, DetalleVenta::getCantidad)
                .returns(2500.0, DetalleVenta::getPrecioUnitario);
    }

    @ParameterizedTest
    @DisplayName("Una compra sin productos se rechaza")
    @ValueSource(strings = {"{\"idUsuario\":3}", "{\"idUsuario\":3,\"detalles\":[]}"})
    void sinDetalles(String cuerpo) throws Exception {
        mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La venta debe tener al menos un detalle"));
        verify(service, never()).registrarVenta(any());
    }

    @ParameterizedTest
    @DisplayName("Una compra sin usuario o con datos que no son números se rechaza")
    @ValueSource(strings = {
            "{\"detalles\":[{\"idProducto\":10,\"cantidad\":2,\"precio\":2500}]}",
            "{\"idUsuario\":3,\"detalles\":[{\"idProducto\":10,\"cantidad\":\"dos\",\"precio\":2500}]}"})
    void datosInvalidos(String cuerpo) throws Exception {
        mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", startsWith("Error al registrar venta: ")));
        verify(service, never()).registrarVenta(any());
    }

    @Test
    @DisplayName("Las listas consultan el filtro que corresponde a cada ruta")
    void listar() throws Exception {
        when(service.obtenerTodasVentas()).thenReturn(List.of(venta(), venta()));
        when(service.obtenerVentasPorUsuario(3L)).thenReturn(List.of(venta()));
        when(service.obtenerVentasPorEstado("PENDIENTE")).thenReturn(List.of(venta()));

        mvc.perform(get("/api/ventas")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/ventas/usuario/3")).andExpect(jsonPath("$[0].idUsuario").value(3));
        mvc.perform(get("/api/ventas/estado/PENDIENTE")).andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
    }

    @Test
    @DisplayName("Pedir una venta por id responde 200 si existe y 404 si no")
    void obtenerPorId() throws Exception {
        when(service.obtenerVentaPorId(20L)).thenReturn(Optional.of(venta()));
        when(service.obtenerVentaPorId(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/ventas/20")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(5000.0));
        mvc.perform(get("/api/ventas/99")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Cambiar el estado responde la venta, o 404 si no existe")
    void cambiarEstado() throws Exception {
        when(service.actualizarEstadoVenta(20L, "COMPLETADA")).thenReturn(venta());
        when(service.actualizarEstadoVenta(99L, "COMPLETADA")).thenThrow(new RuntimeException("Venta no encontrada"));

        mvc.perform(put("/api/ventas/20/estado").contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"COMPLETADA\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/ventas/99/estado").contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"COMPLETADA\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Venta no encontrada"));
    }

    @Test
    @DisplayName("Eliminar responde 204 y borra la venta indicada")
    void eliminar() throws Exception {
        mvc.perform(delete("/api/ventas/20")).andExpect(status().isNoContent());
        verify(service).eliminarVenta(20L);
    }
}
