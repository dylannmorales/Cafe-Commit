package com.koffelin.usuarios.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Sesión abierta. Guarda solo el hash del token: con la base no se puede suplantar a nadie. */
@Entity
@Table(name = "sesiones")
public class Sesion {
    
    @Id
    @Column(name = "token_hash", length = 64)
    private String tokenHash;
    
    @Column(name = "id_usuario", nullable = false)
    private Long idUsuario;
    
    @Column(nullable = false)
    private LocalDateTime expira;
    
    protected Sesion() {
    }
    
    public Sesion(String tokenHash, Long idUsuario, LocalDateTime expira) {
        this.tokenHash = tokenHash;
        this.idUsuario = idUsuario;
        this.expira = expira;
    }
    
    public String getTokenHash() {
        return tokenHash;
    }
    
    public Long getIdUsuario() {
        return idUsuario;
    }
    
    public LocalDateTime getExpira() {
        return expira;
    }
}
