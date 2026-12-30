package com.koffelin.usuarios.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Código vigente para recuperar una contraseña. Hay uno por cuenta: pedir otro anula el anterior. */
@Entity
@Table(name = "recuperaciones")
public class Recuperacion {
    
    private static final int MINUTOS_DE_VIGENCIA = 15;
    private static final int INTENTOS_POR_CODIGO = 5;
    private static final int ENVIOS_POR_HORA = 5;
    
    @Id
    @Column(name = "id_usuario")
    private Long idUsuario;
    
    // Solo el hash BCrypt, igual que las contraseñas
    @Column(name = "codigo_hash", nullable = false)
    private String codigoHash;
    
    @Column(nullable = false)
    private LocalDateTime expira;
    
    @Column(nullable = false)
    private int intentos;
    
    @Column(nullable = false)
    private int envios;
    
    @Column(name = "primer_envio", nullable = false)
    private LocalDateTime primerEnvio;
    
    @Column(name = "ultimo_envio", nullable = false)
    private LocalDateTime ultimoEnvio;
    
    protected Recuperacion() {
    }
    
    public Recuperacion(Long idUsuario, String codigoHash, LocalDateTime ahora) {
        this.idUsuario = idUsuario;
        this.primerEnvio = ahora;
        renovar(codigoHash, ahora);
    }
    
    /** Un código por minuto y cinco por hora: evita llenar un correo ajeno y probar códigos sin fin. */
    public boolean puedeRenovarse(LocalDateTime ahora) {
        boolean otraHora = primerEnvio.plusHours(1).isBefore(ahora);
        return !ultimoEnvio.plusMinutes(1).isAfter(ahora) && (otraHora || envios < ENVIOS_POR_HORA);
    }
    
    public void renovar(String codigoHash, LocalDateTime ahora) {
        if (primerEnvio.plusHours(1).isBefore(ahora)) {
            primerEnvio = ahora;
            envios = 0;
        }
        this.codigoHash = codigoHash;
        this.expira = ahora.plusMinutes(MINUTOS_DE_VIGENCIA);
        this.intentos = 0;
        this.ultimoEnvio = ahora;
        envios++;
    }
    
    public boolean admiteIntentos(LocalDateTime ahora) {
        return intentos < INTENTOS_POR_CODIGO && expira.isAfter(ahora);
    }
    
    public void contarIntento() {
        intentos++;
    }
    
    public String getCodigoHash() {
        return codigoHash;
    }
}
