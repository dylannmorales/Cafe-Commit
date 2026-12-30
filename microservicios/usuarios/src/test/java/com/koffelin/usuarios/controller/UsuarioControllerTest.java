package com.koffelin.usuarios.controller;

import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.service.EliminacionService;
import com.koffelin.usuarios.service.LimiteIntentos;
import com.koffelin.usuarios.service.RecuperacionService;
import com.koffelin.usuarios.service.SesionService;
import com.koffelin.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import(LimiteIntentos.class)
class UsuarioControllerTest {
    
    private static final String ANA = "{\"email\":\"ana@koffelin.cl\",\"nombre\":\"Ana\",\"password\":\"cafe123\"}";
    
    @Autowired
    private MockMvc mvc;
    
    @MockBean
    private UsuarioService service;
    
    @MockBean
    private SesionService sesiones;
    
    @MockBean
    private EliminacionService eliminacion;
    
    @MockBean
    private RecuperacionService recuperacion;
    
    @Test
    void registroNoDevuelveLaPassword() throws Exception {
        when(service.registrarUsuario(any())).thenReturn(new Usuario("ana@koffelin.cl", "Ana", "hash"));
        
        mvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON).content(ANA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana@koffelin.cl"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
    
    @Test
    void loginDevuelveElTokenPeroNoLaPassword() throws Exception {
        when(service.login("ana@koffelin.cl", "cafe123"))
                .thenReturn(Optional.of(new Usuario("ana@koffelin.cl", "Ana", "hash")));
        when(sesiones.abrir(any())).thenReturn("token-de-ana");
        
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON).content(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.nombre").value("Ana"))
                .andExpect(jsonPath("$.token").value("token-de-ana"))
                .andExpect(jsonPath("$.usuario.password").doesNotExist());
    }
    
    @Test
    void loginIncorrectoResponde401() throws Exception {
        when(service.login(any(), any())).thenReturn(Optional.empty());
        
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON).content(ANA))
                .andExpect(status().isUnauthorized());
    }
    
    @Test
    void noSePuedenListarModificarNiBorrarUsuarios() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().is4xxClientError());
        mvc.perform(get("/api/usuarios/1")).andExpect(status().is4xxClientError());
        mvc.perform(put("/api/usuarios/1").contentType(MediaType.APPLICATION_JSON).content(ANA))
                .andExpect(status().is4xxClientError());
        mvc.perform(delete("/api/usuarios/1")).andExpect(status().is4xxClientError());
    }
    
    @Test
    void trasCincoFallosElLoginEspera() throws Exception {
        when(service.login(any(), any())).thenReturn(Optional.empty());
        String luis = "{\"email\":\"luis@koffelin.cl\",\"password\":\"mala\"}";
        
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON).content(luis))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON).content(luis))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.mensaje").exists());
    }
    
    @Test
    void sesionResponde401SinUnaSesionVigente() throws Exception {
        when(sesiones.usuarioDe(any())).thenReturn(Optional.empty());
        
        mvc.perform(get("/api/usuarios/sesion")).andExpect(status().isUnauthorized());
    }
}
