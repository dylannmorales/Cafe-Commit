package com.koffelin.usuarios;

import com.koffelin.usuarios.entity.Recuperacion;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.RecuperacionRepository;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import com.koffelin.usuarios.service.SesionService;
import com.koffelin.usuarios.service.UsuarioService;
import com.koffelin.usuarios.venta.VentaClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:eliminar;MODE=MariaDB",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"})
@AutoConfigureMockMvc
class EliminarCuentaTest {
    
    @Autowired
    private MockMvc mvc;
    
    @Autowired
    private UsuarioService usuarioService;
    
    @Autowired
    private SesionService sesionService;
    
    @Autowired
    private UsuarioRepository usuarios;
    
    @Autowired
    private SesionRepository sesiones;
    
    @Autowired
    private RecuperacionRepository recuperaciones;
    
    @MockBean
    private VentaClient ventas;
    
    private Usuario ana;
    private String token;
    
    @BeforeEach
    void registrar() {
        sesiones.deleteAll();
        recuperaciones.deleteAll();
        usuarios.deleteAll();
        // Un correo por prueba, porque el límite de intentos sigue en memoria
        ana = usuarioService.registrarUsuario(new Usuario("ana" + System.nanoTime() + "@koffelin.cl", "Ana", "cafe123"));
        token = "Bearer " + sesionService.abrir(ana);
        recuperaciones.save(new Recuperacion(ana.getId(), "hash", LocalDateTime.now()));
    }
    
    @Test
    void borraLaCuentaSusSesionesYSusCodigos() throws Exception {
        eliminar("cafe123").andExpect(status().isNoContent());
        
        verify(ventas).desvincular(ana.getId());
        assertThat(usuarios.count()).isZero();
        assertThat(sesiones.count()).isZero();
        assertThat(recuperaciones.count()).isZero();
        eliminar("cafe123").andExpect(status().isUnauthorized());
    }
    
    @Test
    void salirCierraSoloEsaSesion() throws Exception {
        sesionService.abrir(ana);
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/usuarios/salir").header("Authorization", token)).andExpect(status().isNoContent());
        }
        mvc.perform(post("/api/usuarios/salir")).andExpect(status().isNoContent());
        
        assertThat(sesionService.usuarioDe(token)).isEmpty();
        assertThat(sesiones.count()).isEqualTo(1);
    }
    
    @Test
    void sinLaPasswordCorrectaNoBorraNada() throws Exception {
        for (int i = 0; i < 5; i++) {
            eliminar("otra").andExpect(status().isForbidden());
        }
        eliminar("cafe123").andExpect(status().isTooManyRequests());
        
        verifyNoInteractions(ventas);
        assertThat(usuarios.count()).isEqualTo(1);
    }
    
    @Test
    void conUnPedidoEnCursoOSinElServicioDeVentasConservaLaCuenta() throws Exception {
        doThrow(new IllegalStateException("Tienes un pedido en curso")).when(ventas).desvincular(any());
        eliminar("cafe123").andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Tienes un pedido en curso"));
        
        doThrow(new ResourceAccessException("sin conexión")).when(ventas).desvincular(any());
        eliminar("cafe123").andExpect(status().isServiceUnavailable());
        
        assertThat(usuarios.count()).isEqualTo(1);
    }
    
    @Test
    void laUnicaCuentaAdministradoraNoSePuedeEliminar() throws Exception {
        usuarioService.hacerAdministrador(ana.getEmail());
        eliminar("cafe123").andExpect(status().isConflict());
        verifyNoInteractions(ventas);
        
        Usuario luis = usuarioService.registrarUsuario(new Usuario("luis@koffelin.cl", "Luis", "cafe123"));
        usuarioService.hacerAdministrador(luis.getEmail());
        eliminar("cafe123").andExpect(status().isNoContent());
    }
    
    private ResultActions eliminar(String password) throws Exception {
        return mvc.perform(post("/api/usuarios/eliminar").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"" + password + "\"}"));
    }
}
