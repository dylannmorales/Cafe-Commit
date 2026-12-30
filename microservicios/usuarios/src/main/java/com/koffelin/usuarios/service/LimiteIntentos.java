package com.koffelin.usuarios.service;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Frena a quien prueba contraseñas: tras 5 fallos seguidos, el correo espera 15 minutos. También cuenta
 * los correos sin cuenta, para no revelar cuáles existen. Vive en memoria, así que con varias copias
 * del servicio cada una llevaría su propia cuenta.
 */
@Component
public class LimiteIntentos {
    
    static final int MAXIMO = 5;
    static final Duration ESPERA = Duration.ofMinutes(15);
    private static final int LIMPIAR_DESDE = 10_000;
    
    private final Map<String, Fallos> fallos = new ConcurrentHashMap<>();
    private final Clock reloj;
    
    public LimiteIntentos() {
        this(Clock.systemUTC());
    }
    
    LimiteIntentos(Clock reloj) {
        this.reloj = reloj;
    }
    
    /**
     * Cuenta el intento antes de comprobar la contraseña, para que muchos a la vez no pasen el límite.
     * Devuelve false si hay que esperar.
     */
    public boolean permite(String email) {
        Instant ahora = reloj.instant();
        if (fallos.size() > LIMPIAR_DESDE) {
            fallos.values().removeIf(f -> f.vencio(ahora));
        }
        return fallos.compute(UsuarioService.normalizar(email), (clave, previo) -> {
            if (previo == null || previo.vencio(ahora)) {
                return new Fallos(1, ahora);
            }
            // Al superar el límite deja de moverse la hora: insistir no alarga la espera
            return previo.cantidad() > MAXIMO ? previo
                    : new Fallos(previo.cantidad() + 1, ahora);
        }).cantidad() <= MAXIMO;
    }
    
    /** Al entrar o al cambiar la contraseña, la cuenta parte de cero. */
    public void olvidar(String email) {
        fallos.remove(UsuarioService.normalizar(email));
    }
    
    private record Fallos(int cantidad, Instant ultimo) {
        
        boolean vencio(Instant ahora) {
            return !ahora.isBefore(ultimo.plus(ESPERA));
        }
    }
}
