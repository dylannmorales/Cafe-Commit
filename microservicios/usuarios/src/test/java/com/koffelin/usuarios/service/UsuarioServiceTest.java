package com.koffelin.usuarios.service;

import com.koffelin.usuarios.entity.Rol;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.RecuperacionRepository;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsuarioServiceTest {
    
    private final UsuarioRepository repository = mock(UsuarioRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UsuarioService service = new UsuarioService(
            repository, mock(SesionRepository.class), mock(RecuperacionRepository.class), encoder);
    
    @BeforeEach
    void guardarDevuelveElMismoUsuario() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    
    @Test
    void registrarGuardaLaPasswordCifrada() {
        Usuario guardado = service.registrarUsuario(new Usuario("ana@koffelin.cl", "Ana", "cafe123"));
        
        assertThat(guardado.getPassword()).isNotEqualTo("cafe123");
        assertThat(encoder.matches("cafe123", guardado.getPassword())).isTrue();
    }
    
    @Test
    void registrarIgnoraElIdRecibido() {
        Usuario datos = new Usuario("ana@koffelin.cl", "Ana", "cafe123");
        datos.setId(1L);
        
        assertThat(service.registrarUsuario(datos).getId()).isNull();
    }
    
    @Test
    void registrarSiempreCreaUnCliente() {
        Usuario datos = new Usuario("ana@koffelin.cl", "Ana", "cafe123");
        datos.setRol(Rol.ADMIN);
        
        assertThat(service.registrarUsuario(datos).getRol()).isEqualTo(Rol.CLIENTE);
    }
    
    @Test
    void soloUnaCuentaRegistradaPuedeSerAdministradora() {
        Usuario ana = new Usuario("ana@koffelin.cl", "Ana", "hash");
        existe(ana);
        
        assertThat(service.hacerAdministrador("ana@koffelin.cl")).isTrue();
        assertThat(ana.getRol()).isEqualTo(Rol.ADMIN);
        assertThat(service.hacerAdministrador("nadie@koffelin.cl")).isFalse();
    }
    
    @Test
    void registrarRechazaCorreoRepetido() {
        when(repository.existsByEmail("ana@koffelin.cl")).thenReturn(true);
        
        assertThatThrownBy(() -> service.registrarUsuario(new Usuario("ana@koffelin.cl", "Ana", "cafe123")))
                .hasMessage("El email ya está registrado");
        verify(repository, never()).save(any());
    }
    
    @Test
    void registrarRechazaDatosVacios() {
        assertThatThrownBy(() -> service.registrarUsuario(new Usuario("ana@koffelin.cl", "Ana", null)))
                .hasMessageContaining("obligatorios");
    }
    
    @Test
    void registrarAceptaNombresConApostrofoYGuion() {
        when(repository.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
        for (String nombre : List.of("Bernardo O'Higgins", "Ana-María Núñez")) {
            assertThat(service.registrarUsuario(new Usuario("ana@koffelin.cl", nombre, "cafe123")).getNombre())
                    .isEqualTo(nombre);
        }
    }
    
    @Test
    void registrarRechazaDatosInvalidos() {
        for (Usuario malo : List.of(
                new Usuario("ana", "Ana", "cafe123"),
                new Usuario("ana@koffelin", "Ana", "cafe123"),
                new Usuario("ana lopez@koffelin.cl", "Ana", "cafe123"),
                new Usuario("a".repeat(100) + "@koffelin.cl", "Ana", "cafe123"),
                new Usuario("ana..lopez@koffelin.cl", "Ana", "cafe123"),
                new Usuario("ana@koffelin.cl", "Ana 123", "cafe123"),
                new Usuario("ana@koffelin.cl", "A", "cafe123"),
                new Usuario("ana@koffelin.cl", "A".repeat(101), "cafe123"),
                new Usuario("ana@koffelin.cl", "Ana", "corta"),
                new Usuario("ana@koffelin.cl", "Ana", "x".repeat(51)))) {
            assertThatThrownBy(() -> service.registrarUsuario(malo)).isInstanceOf(IllegalArgumentException.class);
        }
        verify(repository, never()).save(any());
    }
    
    @Test
    void elCorreoNoDistingueMayusculasNiEspacios() {
        assertThat(service.registrarUsuario(new Usuario(" Ana@Koffelin.CL ", "Ana", "cafe123")).getEmail())
                .isEqualTo("ana@koffelin.cl");
        
        existe(new Usuario("ana@koffelin.cl", "Ana", encoder.encode("cafe123")));
        assertThat(service.login("ANA@koffelin.cl ", "cafe123")).isPresent();
    }
    
    @Test
    void dosRegistrosSimultaneosDelMismoCorreoAvisanIgual() {
        when(repository.save(any())).thenThrow(new DataIntegrityViolationException("duplicado"));
        
        assertThatThrownBy(() -> service.registrarUsuario(new Usuario("ana@koffelin.cl", "Ana", "cafe123")))
                .hasMessage("El email ya está registrado");
    }
    
    @Test
    void loginAceptaSoloLaPasswordCorrecta() {
        existe(new Usuario("ana@koffelin.cl", "Ana", encoder.encode("cafe123")));
        
        assertThat(service.login("ana@koffelin.cl", "cafe123")).isPresent();
        assertThat(service.login("ana@koffelin.cl", "otra")).isEmpty();
        assertThat(service.login("ana@koffelin.cl", null)).isEmpty();
        assertThat(service.login("nadie@koffelin.cl", "cafe123")).isEmpty();
    }
    
    @Test
    void loginRechazaUsuarioInactivo() {
        Usuario usuario = new Usuario("ana@koffelin.cl", "Ana", encoder.encode("cafe123"));
        usuario.setActivo(false);
        existe(usuario);
        
        assertThatThrownBy(() -> service.login("ana@koffelin.cl", "cafe123"))
                .isInstanceOf(CuentaDesactivadaException.class);
        // Sin la contraseña correcta no se revela que la cuenta existe
        assertThat(service.login("ana@koffelin.cl", "otra")).isEmpty();
    }
    
    @Test
    void cifraSoloLasPasswordsAntiguas() {
        String hash = encoder.encode("te456");
        Usuario antiguo = new Usuario("ana@koffelin.cl", "Ana", "cafe123");
        Usuario nuevo = new Usuario("luis@koffelin.cl", "Luis", hash);
        when(repository.findAll()).thenReturn(List.of(antiguo, nuevo));
        
        service.cifrarPasswordsAntiguas();
        
        assertThat(encoder.matches("cafe123", antiguo.getPassword())).isTrue();
        assertThat(nuevo.getPassword()).isEqualTo(hash);
    }
    
    private void existe(Usuario usuario) {
        when(repository.findByEmail(usuario.getEmail())).thenReturn(Optional.of(usuario));
    }
}
