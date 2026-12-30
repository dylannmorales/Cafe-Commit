package com.koffelin.usuarios;

import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.RecuperacionRepository;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import com.koffelin.usuarios.service.CorreoService;
import com.koffelin.usuarios.service.SesionService;
import com.koffelin.usuarios.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Recorre la recuperación completa, con la API, una base H2 y el correo simulado. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:usuarios;MODE=MariaDB",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"})
@AutoConfigureMockMvc
class RecuperarPasswordTest {
    
    private static final String ANA = "ana@example.com";
    
    @Autowired private MockMvc mvc;
    @Autowired private UsuarioService usuarioService;
    @Autowired private SesionService sesionService;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private SesionRepository sesiones;
    @Autowired private RecuperacionRepository recuperaciones;
    @Autowired private JdbcTemplate jdbc;
    @MockBean private CorreoService correo;
    
    @BeforeEach
    void registrarAna() {
        recuperaciones.deleteAll();
        sesiones.deleteAll();
        usuarios.deleteAll();
        usuarioService.registrarUsuario(new Usuario(ANA, "Ana", "antigua"));
    }
    
    private String recuperar(String email) throws Exception {
        return mvc.perform(post("/api/usuarios/recuperar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}")).andReturn().getResponse().getContentAsString();
    }
    
    private int restablecer(String codigo, String password) throws Exception {
        return mvc.perform(post("/api/usuarios/restablecer").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + ANA + "\",\"codigo\":\"" + codigo + "\",\"password\":\"" + password + "\"}"))
                .andReturn().getResponse().getStatus();
    }
    
    /** Pide un código y lo lee del último correo, que se envía en segundo plano. */
    private String pedirCodigo(int correosEsperados) throws Exception {
        recuperar(ANA);
        ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
        verify(correo, timeout(5000).times(correosEsperados)).enviar(eq(ANA), contains("código"), texto.capture());
        // El correo sale antes de confirmarse la transacción
        for (int i = 0; i < 50 && recuperaciones.count() == 0; i++) Thread.sleep(20);
        Thread.sleep(100);
        Matcher codigo = Pattern.compile("\\b\\d{6}\\b").matcher(texto.getValue());
        assertThat(codigo.find()).isTrue();
        return codigo.group();
    }
    
    private static String otro(String codigo) {
        return codigo.equals("000000") ? "000001" : "000000";
    }
    
    @Test
    void elCodigoCambiaLaPasswordUnaSolaVezYCierraLasSesiones() throws Exception {
        String sesion = "Bearer " + sesionService.abrir(usuarios.findByEmail(ANA).orElseThrow());
        String codigo = pedirCodigo(1);
        
        assertThat(restablecer(codigo, "nueva123")).isEqualTo(200);
        
        assertThat(usuarioService.login(ANA, "nueva123")).isPresent();
        assertThat(usuarioService.login(ANA, "antigua")).isEmpty();
        assertThat(sesionService.usuarioDe(sesion)).isEmpty();
        assertThat(restablecer(codigo, "otra1234")).isEqualTo(400);
        verify(correo).enviar(eq(ANA), contains("cambió"), any());
    }
    
    @Test
    void trasCincoErroresNiElCodigoCorrectoSirve() throws Exception {
        String codigo = pedirCodigo(1);
        for (int i = 0; i < 5; i++) {
            assertThat(restablecer(otro(codigo), "nueva123")).isEqualTo(400);
        }
        assertThat(restablecer(codigo, "nueva123")).isEqualTo(400);
        assertThat(usuarioService.login(ANA, "antigua")).isPresent();
    }
    
    @Test
    void unCodigoVencidoNoSirve() throws Exception {
        String codigo = pedirCodigo(1);
        jdbc.update("update recuperaciones set expira = dateadd('minute', -1, now())");
        assertThat(restablecer(codigo, "nueva123")).isEqualTo(400);
    }
    
    @Test
    void unaCuentaInexistenteRecibeLaMismaRespuestaYNingunCorreo() throws Exception {
        assertThat(recuperar("nadie@example.com")).isEqualTo(recuperar(ANA));
        verify(correo, timeout(5000)).enviar(eq(ANA), any(), any());
        verify(correo, never()).enviar(eq("nadie@example.com"), any(), any());
    }
    
    @Test
    void noSeEnviaOtroCodigoAntesDeUnMinutoNiMasDeCincoPorHora() throws Exception {
        pedirCodigo(1);
        recuperar(ANA);
        Thread.sleep(500);
        verify(correo, times(1)).enviar(eq(ANA), any(), any());
        
        jdbc.update("update recuperaciones set ultimo_envio = dateadd('minute', -2, now())");
        pedirCodigo(2);
        
        jdbc.update("update recuperaciones set ultimo_envio = dateadd('minute', -2, now()), envios = 5");
        recuperar(ANA);
        Thread.sleep(500);
        verify(correo, times(2)).enviar(eq(ANA), any(), any());
    }
    
    @Test
    void unaPasswordCortaSeRechazaSinGastarElCodigo() throws Exception {
        String codigo = pedirCodigo(1);
        assertThat(restablecer(codigo, "corta")).isEqualTo(400);
        assertThat(restablecer(codigo, "nueva123")).isEqualTo(200);
    }
}
