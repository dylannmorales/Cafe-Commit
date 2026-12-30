package com.koffelin.venta.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "ventas")
public class Venta {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "id_usuario")
    private Long idUsuario;
    
    @Column(name = "fecha_venta")
    private LocalDateTime fechaVenta;
    
    // Nulo en las ventas anteriores a que se guardara el envío
    @Column
    private Double envio;
    
    @Column(nullable = false)
    private Double total;
    
    @Column(length = 50)
    private String estado; // PENDIENTE, COMPLETADA, CANCELADA
    
    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<DetalleVenta> detalles;
    
    // Constructores
    public Venta() {
        this.fechaVenta = LocalDateTime.now();
        this.estado = "PENDIENTE";
    }
    
    public Venta(Long idUsuario, Double total) {
        this.idUsuario = idUsuario;
        this.total = total;
        this.fechaVenta = LocalDateTime.now();
        this.estado = "PENDIENTE";
    }
    
    // Getters y Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Long getIdUsuario() {
        return idUsuario;
    }
    
    public void setIdUsuario(Long idUsuario) {
        this.idUsuario = idUsuario;
    }
    
    public LocalDateTime getFechaVenta() {
        return fechaVenta;
    }
    
    public void setFechaVenta(LocalDateTime fechaVenta) {
        this.fechaVenta = fechaVenta;
    }
    
    public Double getEnvio() {
        return envio;
    }
    
    public void setEnvio(Double envio) {
        this.envio = envio;
    }
    
    public Double getTotal() {
        return total;
    }
    
    public void setTotal(Double total) {
        this.total = total;
    }
    
    public String getEstado() {
        return estado;
    }
    
    public void setEstado(String estado) {
        this.estado = estado;
    }
    
    public List<DetalleVenta> getDetalles() {
        return detalles;
    }
    
    public void setDetalles(List<DetalleVenta> detalles) {
        this.detalles = detalles;
    }
}

