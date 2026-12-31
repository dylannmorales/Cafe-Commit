package com.koffelin.venta.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "ventas", uniqueConstraints = @UniqueConstraint(columnNames = {"id_usuario", "clave"}))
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
    private String estado; // PENDIENTE, EN_PREPARACION, LISTO, ENTREGADO
    
    // RETIRO o ENVIO. Los campos de entrega y puntos son nulos en las ventas antiguas
    @Column(name = "tipo_entrega")
    private String tipoEntrega;
    
    @Column(name = "hora_entrega")
    private LocalDateTime horaEntrega;
    
    @Column(name = "direccion")
    private String direccion;
    
    @Column(name = "descuento")
    private Double descuento;
    
    @Column(name = "puntos_ganados")
    private Integer puntosGanados;
    
    @Column(name = "puntos_usados")
    private Integer puntosUsados;
    
    // La genera la app en cada compra, para que un reintento no cree otro pedido
    @JsonIgnore
    @Column(length = 36)
    private String clave;
    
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
    
    public String getTipoEntrega() {
        return tipoEntrega;
    }
    
    public void setTipoEntrega(String tipoEntrega) {
        this.tipoEntrega = tipoEntrega;
    }
    
    public LocalDateTime getHoraEntrega() {
        return horaEntrega;
    }
    
    public void setHoraEntrega(LocalDateTime horaEntrega) {
        this.horaEntrega = horaEntrega;
    }
    
    public String getDireccion() {
        return direccion;
    }
    
    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }
    
    public Double getDescuento() {
        return descuento;
    }
    
    public void setDescuento(Double descuento) {
        this.descuento = descuento;
    }
    
    public Integer getPuntosGanados() {
        return puntosGanados;
    }
    
    public void setPuntosGanados(Integer puntosGanados) {
        this.puntosGanados = puntosGanados;
    }
    
    public Integer getPuntosUsados() {
        return puntosUsados;
    }
    
    public void setPuntosUsados(Integer puntosUsados) {
        this.puntosUsados = puntosUsados;
    }
    
    public String getClave() {
        return clave;
    }
    
    public void setClave(String clave) {
        this.clave = clave;
    }
    
    public List<DetalleVenta> getDetalles() {
        return detalles;
    }
    
    public void setDetalles(List<DetalleVenta> detalles) {
        this.detalles = detalles;
    }
}

