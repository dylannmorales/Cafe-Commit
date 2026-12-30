package com.koffelin.producto.controller;

import com.koffelin.producto.service.ProductoService;
import com.koffelin.producto.service.SinStockException;
import com.koffelin.producto.sesion.SesionClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductoController.class)
class ProductoSesionTest {
    
    @Autowired
    private MockMvc mvc;
    
    @MockBean
    private SesionClient sesiones;
    
    @MockBean
    private ProductoService productos;
    
    @Test
    void elMenuSeVeSinSesion() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isOk());
    }
    
    @Test
    void borrarExigeSesion() throws Exception {
        mvc.perform(delete("/api/productos/1")).andExpect(status().isUnauthorized());
        verify(productos, never()).eliminarProducto(any());
        
        when(sesiones.idUsuario("Bearer ana")).thenReturn(Optional.of(7L));
        mvc.perform(delete("/api/productos/1").header("Authorization", "Bearer ana"))
                .andExpect(status().isNoContent());
    }
    
    @Test
    void sinStockResponde409ConElMotivo() throws Exception {
        when(sesiones.idUsuario("Bearer ana")).thenReturn(Optional.of(7L));
        when(productos.descontarStock(any())).thenThrow(new SinStockException("No hay stock"));
        
        mvc.perform(post("/api/productos/stock/descontar").header("Authorization", "Bearer ana")
                        .contentType(MediaType.APPLICATION_JSON).content("[{\"idProducto\":1,\"cantidad\":2}]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No hay stock"));
    }
}
