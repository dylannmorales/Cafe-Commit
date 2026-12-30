package com.koffelin.usuarios.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LimiteIntentosTest {
    
    private static final Instant INICIO = Instant.parse("2026-01-02T03:04:05Z");
    
    private final Clock reloj = mock(Clock.class);
    private final LimiteIntentos limite = new LimiteIntentos(reloj);
    
    @BeforeEach
    void agotarIntentos() {
        when(reloj.instant()).thenReturn(INICIO);
        for (int i = 0; i < LimiteIntentos.MAXIMO; i++) {
            assertThat(limite.permite("ana@koffelin.cl")).isTrue();
        }
    }
    
    @Test
    void frenaSoloAEseCorreoAunqueCambienLasMayusculas() {
        assertThat(limite.permite("ANA@koffelin.cl")).isFalse();
        assertThat(limite.permite("luis@koffelin.cl")).isTrue();
    }
    
    @Test
    void insistirNoAlargaLaEspera() {
        limite.permite("ana@koffelin.cl");
        when(reloj.instant()).thenReturn(INICIO.plus(Duration.ofMinutes(14)));
        assertThat(limite.permite("ana@koffelin.cl")).isFalse();
        
        when(reloj.instant()).thenReturn(INICIO.plus(LimiteIntentos.ESPERA));
        assertThat(limite.permite("ana@koffelin.cl")).isTrue();
    }
    
    @Test
    void entrarOCambiarLaPasswordParteDeCero() {
        limite.permite("ana@koffelin.cl");
        limite.olvidar("ana@koffelin.cl");
        assertThat(limite.permite("ana@koffelin.cl")).isTrue();
    }
}
