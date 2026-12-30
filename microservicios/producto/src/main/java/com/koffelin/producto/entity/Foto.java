package com.koffelin.producto.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

/** Foto de un producto. Va en su propia tabla para que listar el menú no cargue las imágenes. */
@Entity
@Table(name = "fotos")
public class Foto {
    
    public static final int TAMANO_MAXIMO = 2 * 1024 * 1024;
    
    @Id
    @Column(length = 36)
    private String id;
    
    @Lob
    @Column(nullable = false, length = TAMANO_MAXIMO)
    private byte[] contenido;
    
    @Column(name = "fecha_subida", nullable = false)
    private LocalDateTime fechaSubida;
    
    protected Foto() {
    }
    
    public Foto(byte[] contenido) {
        this.id = UUID.randomUUID().toString();
        this.contenido = contenido;
        this.fechaSubida = LocalDateTime.now();
    }
    
    public String getId() {
        return id;
    }
    
    public byte[] getContenido() {
        return contenido;
    }
}
