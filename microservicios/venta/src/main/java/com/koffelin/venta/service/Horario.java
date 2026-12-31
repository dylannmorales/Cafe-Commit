package com.koffelin.venta.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Cuándo atiende el local y a qué horas se puede entregar un pedido. Usa siempre la hora de Chile,
 * porque un servidor en internet suele estar en otra zona horaria.
 */
@Component
public class Horario {
    
    public static final ZoneId ZONA = ZoneId.of("America/Santiago");
    
    static final int MINUTOS_PREPARACION = 10;
    private static final int CADA_MINUTOS = 10;
    private static final int HORAS_OFRECIDAS = 12;
    // Quien eligió la primera hora puede tardar unos minutos en confirmar
    private static final int MINUTOS_MINIMOS = 5;
    
    private final Clock reloj;
    
    @Autowired
    public Horario() {
        this(Clock.system(ZONA));
    }
    
    Horario(Clock reloj) {
        this.reloj = reloj;
    }
    
    public LocalDateTime ahora() {
        return LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
    }
    
    public boolean estaAbierto(LocalDateTime momento) {
        return !momento.isBefore(abre(momento)) && momento.isBefore(cierra(momento));
    }
    
    /** Las próximas horas de entrega: hoy mientras queden y, si no, desde que el local vuelve a abrir. */
    public List<LocalDateTime> disponibles() {
        LocalDateTime primera = ahora().plusMinutes(MINUTOS_PREPARACION);
        LocalDateTime hora = redondear(primera);
        if (!hora.isBefore(cierra(hora))) {
            hora = abre(hora.plusDays(1)).plusMinutes(MINUTOS_PREPARACION);
        } else if (hora.isBefore(abre(hora).plusMinutes(MINUTOS_PREPARACION))) {
            hora = abre(hora).plusMinutes(MINUTOS_PREPARACION);
        }
        List<LocalDateTime> horas = new ArrayList<>();
        while (horas.size() < HORAS_OFRECIDAS && hora.isBefore(cierra(hora))) {
            horas.add(hora);
            hora = hora.plusMinutes(CADA_MINUTOS);
        }
        return horas;
    }
    
    /** La hora pedida, si todavía se puede cumplir. Sin una hora, la primera disponible. */
    LocalDateTime reservar(LocalDateTime pedida) {
        List<LocalDateTime> horas = disponibles();
        if (pedida == null) {
            return horas.get(0);
        }
        boolean posible = !pedida.isBefore(ahora().plusMinutes(MINUTOS_MINIMOS))
                && !pedida.isBefore(abre(pedida).plusMinutes(MINUTOS_PREPARACION))
                && pedida.isBefore(cierra(pedida))
                && !pedida.isAfter(horas.get(horas.size() - 1));
        if (!posible) {
            throw new IllegalArgumentException("Esa hora ya no está disponible. Elige otra");
        }
        return pedida;
    }
    
    private static LocalDateTime redondear(LocalDateTime momento) {
        LocalDateTime minuto = momento.truncatedTo(ChronoUnit.MINUTES);
        if (minuto.isBefore(momento)) {
            minuto = minuto.plusMinutes(1);
        }
        int sobra = minuto.getMinute() % CADA_MINUTOS;
        return sobra == 0 ? minuto : minuto.plusMinutes(CADA_MINUTOS - sobra);
    }
    
    private static LocalDateTime abre(LocalDateTime dia) {
        return dia.with(LocalTime.of(esFinDeSemana(dia) ? 10 : 8, 0));
    }
    
    private static LocalDateTime cierra(LocalDateTime dia) {
        return dia.with(LocalTime.of(esFinDeSemana(dia) ? 18 : 20, 0));
    }
    
    private static boolean esFinDeSemana(LocalDateTime dia) {
        return dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY;
    }
}
