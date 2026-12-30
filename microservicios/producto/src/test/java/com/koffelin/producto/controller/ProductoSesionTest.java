package com.koffelin.producto.controller;

import com.koffelin.producto.service.ProductoService;
import com.koffelin.producto.service.SinStockException;
import com.koffelin.producto.sesion.AccesoInterno;
import com.koffelin.producto.sesion.SesionClient;
import com.koffelin.producto.sesion.SesionClient.UsuarioSesion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductoController.class)
@Import(AccesoInterno.class)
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
    void soloUnAdministradorCambiaProductos() throws Exception {
        when(sesiones.usuario("Bearer ana")).thenReturn(Optional.of(new UsuarioSesion(7L, "CLIENTE")));
        when(sesiones.usuario("Bearer jefa")).thenReturn(Optional.of(new UsuarioSesion(1L, "ADMIN")));
        
        mvc.perform(delete("/api/productos/1")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/productos/1").header("Authorization", "Bearer ana"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/productos/1/stock").header("Authorization", "Bearer ana")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":50}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(productos);
        
        mvc.perform(delete("/api/productos/1").header("Authorization", "Bearer jefa"))
                .andExpect(status().isNoContent());
    }
    
    @Test
    void sinClaveSoloLosServiciosLocalesMuevenStock() throws Exception {
        mvc.perform(descontar()).andExpect(status().isOk());
        mvc.perform(descontar().with(desde("192.168.1.20"))).andExpect(status().isForbidden());
        mvc.perform(descontar().header("X-Forwarded-For", "8.8.8.8")).andExpect(status().isForbidden());
    }
    
    @Test
    void sinStockResponde409ConElMotivo() throws Exception {
        when(productos.descontarStock(any())).thenThrow(new SinStockException("No hay stock"));
        
        mvc.perform(descontar())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No hay stock"));
    }
    
    private MockHttpServletRequestBuilder descontar() {
        return post("/api/productos/stock/descontar")
                .servletPath("/api/productos/stock/descontar")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[{\"idProducto\":1,\"cantidad\":2}]");
    }
    
    private RequestPostProcessor desde(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }
}
