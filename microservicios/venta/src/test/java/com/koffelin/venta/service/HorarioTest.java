package com.koffelin.venta.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HorarioTest {
    
    /** Horario con el reloj detenido en esa hora de Chile. El 4 de enero de 2027 es lunes. */
    static Horario a(String momento) {
        return new Horario(Clock.fixed(LocalDateTime.parse(momento).atZone(Horario.ZONA).toInstant(), Horario.ZONA));
    }
    
    @Test
    void ofreceHorasRedondasDesdeDiezMinutosMas() {
        List<LocalDateTime> horas = a("2027-01-04T15:22:00").disponibles();
        
        assertThat(horas).hasSize(12);
        assertThat(horas.get(0)).isEqualTo("2027-01-04T15:40:00");
        assertThat(horas.get(11)).isEqualTo("2027-01-04T17:30:00");
    }
    
    @Test
    void noPasaDelCierreYDespuesOfreceElDiaSiguiente() {
        assertThat(a("2027-01-04T19:35:00").disponibles())
                .containsExactly(LocalDateTime.parse("2027-01-04T19:50:00"));
        assertThat(a("2027-01-04T19:55:00").disponibles().get(0)).isEqualTo("2027-01-05T08:10:00");
        assertThat(a("2027-01-04T03:00:00").disponibles().get(0)).isEqualTo("2027-01-04T08:10:00");
        // Viernes en la noche: el sábado abre a las 10
        assertThat(a("2027-01-08T23:58:00").disponibles().get(0)).isEqualTo("2027-01-09T10:10:00");
    }
    
    @Test
    void sinHoraReservaLaPrimeraYRechazaLasQueNoSePuedenCumplir() {
        Horario horario = a("2027-01-04T15:22:00");
        
        assertThat(horario.reservar(null)).isEqualTo("2027-01-04T15:40:00");
        assertThat(horario.reservar(LocalDateTime.parse("2027-01-04T15:30:00"))).isEqualTo("2027-01-04T15:30:00");
        for (String mala : List.of("2027-01-04T15:25:00", "2027-01-04T21:00:00", "2027-01-05T09:00:00")) {
            assertThatThrownBy(() -> horario.reservar(LocalDateTime.parse(mala)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
    
    @Test
    void abreYCierraALaHora() {
        Horario horario = a("2027-01-04T15:22:00");
        
        assertThat(horario.estaAbierto(LocalDateTime.parse("2027-01-04T08:00:00"))).isTrue();
        assertThat(horario.estaAbierto(LocalDateTime.parse("2027-01-04T20:00:00"))).isFalse();
        assertThat(horario.estaAbierto(LocalDateTime.parse("2027-01-09T09:00:00"))).isFalse();
    }
}
