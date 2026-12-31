package com.koffelin.producto.controller;

import com.koffelin.producto.entity.Producto;
import com.koffelin.producto.service.ProductoService;
import com.koffelin.producto.sesion.AccesoInterno;
import com.koffelin.producto.sesion.SesionClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductoController.class)
@Import(AccesoInterno.class)
class ProductoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ProductoService service;

    @MockBean
    private SesionClient sesiones;

    @BeforeEach
    void iniciarSesion() {
        when(sesiones.usuario(any())).thenReturn(Optional.of(new SesionClient.UsuarioSesion(1L, "ADMIN")));
    }

    private static Producto cafe() {
        Producto producto = new Producto("Café Kotlin", "Espresso", 2500.0, 1, 10);
        producto.setId(7L);
        return producto;
    }

    @Test
    @DisplayName("Crear un producto lee todos los campos del JSON y responde 201")
    void crear() throws Exception {
        when(service.registrarProducto(any())).thenReturn(cafe());

        mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Café Kotlin","descripcion":"Espresso","precio":2500,"idCategoria":1,"stock":10,"imagenUri":"cafe.png"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7));

        ArgumentCaptor<Producto> recibido = ArgumentCaptor.forClass(Producto.class);
        verify(service).registrarProducto(recibido.capture());
        assertThat(recibido.getValue())
                .returns("Café Kotlin", Producto::getNombre)
                .returns("Espresso", Producto::getDescripcion)
                .returns(2500.0, Producto::getPrecio)
                .returns(1, Producto::getIdCategoria)
                .returns(10, Producto::getStock)
                .returns("cafe.png", Producto::getImagenUri)
                .returns(true, Producto::getActivo);
    }

    @Test
    @DisplayName("Si no se puede guardar, responde 400 con un mensaje")
    void crearConError() throws Exception {
        when(service.registrarProducto(any())).thenThrow(new IllegalArgumentException("El precio no es válido"));

        mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El precio no es válido"));
    }

    @Test
    @DisplayName("Un JSON ilegible o un id que no es número responde 400 sin mostrar detalles internos")
    void datosIlegibles() throws Exception {
        mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("{\"precio\":\"gratis\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Los datos enviados no tienen el formato esperado"));
        mvc.perform(get("/api/productos/abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Las listas consultan el filtro que corresponde a cada ruta")
    void listar() throws Exception {
        when(service.obtenerTodosProductos()).thenReturn(List.of(cafe(), cafe()));
        when(service.obtenerProductosActivos()).thenReturn(List.of(cafe()));
        when(service.obtenerProductosPorCategoria(3)).thenReturn(List.of(cafe()));
        when(service.buscarProductosPorNombre("kotlin")).thenReturn(List.of(cafe()));

        mvc.perform(get("/api/productos")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/productos/activos")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/productos/categoria/3")).andExpect(jsonPath("$[0].nombre").value("Café Kotlin"));
        mvc.perform(get("/api/productos/buscar").param("nombre", "kotlin")).andExpect(jsonPath("$[0].id").value(7));
    }

    @Test
    @DisplayName("Pedir un producto por id responde 200 si existe y 404 si no")
    void obtenerPorId() throws Exception {
        when(service.obtenerProductoPorId(7L)).thenReturn(Optional.of(cafe()));
        when(service.obtenerProductoPorId(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/productos/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precio").value(2500.0));
        mvc.perform(get("/api/productos/99")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Al actualizar manda el id de la ruta, no el del cuerpo")
    void actualizar() throws Exception {
        when(service.actualizarProducto(any())).thenAnswer(llamada -> llamada.getArgument(0));

        mvc.perform(put("/api/productos/7").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":1,\"nombre\":\"Café Java\",\"precio\":3000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.nombre").value("Café Java"));
    }

    @Test
    @DisplayName("Cambiar el stock responde el producto actualizado, o 404 si no existe")
    void actualizarStock() throws Exception {
        when(service.actualizarStock(7L, 5)).thenReturn(cafe());
        when(service.actualizarStock(99L, 5)).thenThrow(new NoSuchElementException("Producto no encontrado"));

        mvc.perform(put("/api/productos/7/stock").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(10));
        mvc.perform(put("/api/productos/99/stock").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":5}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Producto no encontrado"));
    }

    @Test
    @DisplayName("Eliminar responde 204 y borra el producto indicado")
    void eliminar() throws Exception {
        mvc.perform(delete("/api/productos/7")).andExpect(status().isNoContent());
        verify(service).eliminarProducto(7L);
    }

    @Test
    @DisplayName("Marcar como agotado, y el menú lo informa con las opciones de cada bebida")
    void agotado() throws Exception {
        Producto cafe = cafe();
        cafe.marcarAgotado(true);
        when(service.marcarAgotado(7L, true)).thenReturn(cafe);

        mvc.perform(put("/api/productos/7/agotado").contentType(MediaType.APPLICATION_JSON).content("{\"agotado\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.agotado").value(true))
                .andExpect(jsonPath("$.opciones.length()").value(5))
                .andExpect(jsonPath("$.stockAnterior").doesNotExist());
    }
}
