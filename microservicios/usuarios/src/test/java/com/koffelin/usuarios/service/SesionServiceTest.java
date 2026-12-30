package com.koffelin.usuarios.service;

import com.koffelin.usuarios.entity.Sesion;
import com.koffelin.usuarios.entity.Usuario;
import com.koffelin.usuarios.repository.SesionRepository;
import com.koffelin.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SesionServiceTest {
    
    private final SesionRepository sesiones = mock(SesionRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final SesionService service = new SesionService(sesiones, usuarios);
    private final Usuario ana = new Usuario("ana@koffelin.cl", "Ana", "hash");
    
    @BeforeEach
    void crearAna() {
        ana.setId(7L);
        when(usuarios.findById(7L)).thenReturn(Optional.of(ana));
    }
    
    @Test
    void elTokenAbiertoIdentificaAlUsuarioYSoloSeGuardaSuHash() {
        String token = service.abrir(ana);
        ArgumentCaptor<Sesion> guardada = ArgumentCaptor.forClass(Sesion.class);
        verify(sesiones).save(guardada.capture());
        when(sesiones.findById(guardada.getValue().getTokenHash())).thenReturn(Optional.of(guardada.getValue()));
        
        assertThat(guardada.getValue().getTokenHash()).isNotEqualTo(token);
        assertThat(service.usuarioDe("Bearer " + token)).contains(ana);
        assertThat(service.usuarioDe("Bearer otro")).isEmpty();
        assertThat(service.usuarioDe(token)).isEmpty();
        assertThat(service.usuarioDe(null)).isEmpty();
    }
    
    @Test
    void rechazaSesionVencida() {
        guardar(LocalDateTime.now().minusMinutes(1));
        
        assertThat(service.usuarioDe("Bearer t")).isEmpty();
    }
    
    @Test
    void rechazaUsuarioDesactivado() {
        guardar(LocalDateTime.now().plusDays(1));
        assertThat(service.usuarioDe("Bearer t")).contains(ana);
        
        ana.setActivo(false);
        assertThat(service.usuarioDe("Bearer t")).isEmpty();
    }
    
    private void guardar(LocalDateTime expira) {
        String hash = SesionService.hash("t");
        when(sesiones.findById(hash)).thenReturn(Optional.of(new Sesion(hash, 7L, expira)));
    }
}
