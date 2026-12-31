package com.koffelin.usuarios;

import com.koffelin.usuarios.config.AdministradorInicial;
import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import com.koffelin.usuarios.service.GestionUsuariosService;
import com.koffelin.usuarios.service.SesionService;
import com.koffelin.usuarios.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gestion;MODE=MariaDB",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"})
@AutoConfigureMockMvc
class GestionUsuariosTest {
    
    private static final String HACER_ADMIN = "{\"rol\":\"ADMIN\"}";
    private static final String HACER_CLIENTE = "{\"rol\":\"CLIENTE\"}";
    private static final String DESACTIVAR = "{\"activo\":false}";
    
    @Autowired
    private MockMvc mvc;
    
    @Autowired
    private UsuarioService usuarioService;
    
    @Autowired
    private GestionUsuariosService gestion;
    
    @Autowired
    private SesionService sesionService;
    
    @Autowired
    private UsuarioRepository usuarios;
    
    @Autowired
    private SesionRepository sesiones;
    
    private Usuario ana;
    private Usuario luis;
    private String tokenDeAna;
    private String tokenDeLuis;
    
    @BeforeEach
    void registrar() {
        sesiones.deleteAll();
        usuarios.deleteAll();
        luis = usuarioService.registrarUsuario(new Usuario("luis@koffelin.cl", "Luis", "cafe123"));
        ana = usuarioService.registrarUsuario(new Usuario("ana@koffelin.cl", "Ana", "cafe123"));
        usuarioService.hacerAdministrador(ana.getEmail());
        tokenDeAna = "Bearer " + sesionService.abrir(ana);
        tokenDeLuis = "Bearer " + sesionService.abrir(luis);
    }
    
    @Test
    void laListaVaPorNombreYSinPasswords() throws Exception {
        mvc.perform(get("/api/usuarios").header("Authorization", tokenDeAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Ana"))
                .andExpect(jsonPath("$[0].rol").value("ADMIN"))
                .andExpect(jsonPath("$[1].email").value("luis@koffelin.cl"))
                .andExpect(jsonPath("$[1].activo").value(true))
                .andExpect(jsonPath("$[1].fechaRegistro").isString())
                .andExpect(jsonPath("$[1].password").doesNotExist());
    }
    
    @Test
    void sinSerAdministradorNoSeVeNiSeCambiaNada() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios").header("Authorization", tokenDeLuis)).andExpect(status().isForbidden());
        cambiar(tokenDeLuis, luis, "rol", HACER_ADMIN).andExpect(status().isForbidden());
        cambiar(tokenDeLuis, ana, "activo", DESACTIVAR).andExpect(status().isForbidden());
        
        assertThat(actual(luis).getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(actual(ana).getActivo()).isTrue();
    }
    
    @Test
    void cambiarElRolCierraSusSesiones() throws Exception {
        cambiar(tokenDeAna, luis, "rol", HACER_ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMIN"));
        
        assertThat(actual(luis).getRol()).isEqualTo(Rol.ADMIN);
        assertThat(sesionService.usuarioDe(tokenDeLuis)).isEmpty();
        assertThat(sesionService.usuarioDe(tokenDeAna)).isPresent();
        
        // Repetir el mismo cambio no vuelve a cerrar la sesión nueva
        tokenDeLuis = "Bearer " + sesionService.abrir(luis);
        cambiar(tokenDeAna, luis, "rol", HACER_ADMIN).andExpect(status().isOk());
        assertThat(sesionService.usuarioDe(tokenDeLuis)).isPresent();
    }
    
    @Test
    void unaCuentaDesactivadaNoEntraHastaQueSeReactiva() throws Exception {
        cambiar(tokenDeAna, luis, "activo", DESACTIVAR)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        
        assertThat(sesiones.count()).isEqualTo(1);
        entrar(luis, "cafe123").andExpect(status().isForbidden()).andExpect(jsonPath("$.mensaje").isString());
        entrar(luis, "otra").andExpect(status().isUnauthorized());
        
        cambiar(tokenDeAna, luis, "activo", "{\"activo\":true}").andExpect(status().isOk());
        entrar(luis, "cafe123").andExpect(status().isOk());
    }
    
    @Test
    void nadieCambiaSuPropiaCuenta() throws Exception {
        cambiar(tokenDeAna, ana, "rol", HACER_CLIENTE).andExpect(status().isConflict());
        cambiar(tokenDeAna, ana, "activo", DESACTIVAR).andExpect(status().isConflict());
        
        assertThat(usuarioService.hayAdministrador()).isTrue();
        assertThat(sesionService.usuarioDe(tokenDeAna)).isPresent();
    }
    
    @Test
    void rechazaDatosQueNoSirven() throws Exception {
        cambiar(tokenDeAna, luis, "rol", "{\"rol\":\"JEFE\"}").andExpect(status().isBadRequest());
        cambiar(tokenDeAna, luis, "rol", "{}").andExpect(status().isBadRequest());
        cambiar(tokenDeAna, luis, "activo", "{}").andExpect(status().isBadRequest());
        mvc.perform(put("/api/usuarios/99999/rol").header("Authorization", tokenDeAna)
                .contentType(MediaType.APPLICATION_JSON).content(HACER_ADMIN)).andExpect(status().isNotFound());
    }
    
    @Test
    void siDosSeQuitanElRolALaVezQuedaUno() throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            for (int i = 0; i < 20; i++) {
                usuarioService.hacerAdministrador(ana.getEmail());
                usuarioService.hacerAdministrador(luis.getEmail());
                CyclicBarrier partida = new CyclicBarrier(2);
                List<Future<Boolean>> cambios = hilos.invokeAll(List.of(
                        quitarRol(partida, ana, luis), quitarRol(partida, luis, ana)));
                
                assertThat(List.of(cambios.get(0).get(), cambios.get(1).get())).containsExactlyInAnyOrder(true, false);
                assertThat(usuarioService.hayAdministrador()).isTrue();
            }
        } finally {
            hilos.shutdownNow();
        }
    }
    
    @Test
    void reiniciarNoDevuelveElRolAQuienSeLeQuito() {
        AdministradorInicial inicio = new AdministradorInicial(usuarioService, luis.getEmail());
        inicio.run(null);
        assertThat(actual(luis).getRol()).isEqualTo(Rol.CLIENTE);
        
        usuarios.deleteById(ana.getId());
        inicio.run(null);
        assertThat(actual(luis).getRol()).isEqualTo(Rol.ADMIN);
    }
    
    private Callable<Boolean> quitarRol(CyclicBarrier partida, Usuario quien, Usuario aQuien) {
        return () -> {
            partida.await();
            try {
                gestion.cambiarRol(quien.getId(), aQuien.getId(), Rol.CLIENTE);
                return true;
            } catch (IllegalStateException e) {
                return false;
            }
        };
    }
    
    private Usuario actual(Usuario usuario) {
        return usuarios.findById(usuario.getId()).orElseThrow();
    }
    
    private ResultActions cambiar(String token, Usuario usuario, String que, String json) throws Exception {
        return mvc.perform(put("/api/usuarios/" + usuario.getId() + "/" + que).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
    
    private ResultActions entrar(Usuario usuario, String password) throws Exception {
        return mvc.perform(post("/api/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + usuario.getEmail() + "\",\"password\":\"" + password + "\"}"));
    }
}
