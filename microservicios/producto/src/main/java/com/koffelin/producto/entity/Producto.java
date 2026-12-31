package com.koffelin.producto.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;import org.hibernate.annotations.DynamicUpdate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Solo guarda las columnas que cambiaron: así editar un producto no pisa el stock que se vende mientras tanto. */
@Entity
@DynamicUpdate
@Table(name = "productos")
public class Producto {
    
    public static final ZoneId ZONA = ZoneId.of("America/Santiago");
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 100)
    private String nombre;
    
    @Column(length = 500)
    private String descripcion;
    
    @Column(nullable = false)
    private Double precio;
    
    @Column(name = "id_categoria")
    private Integer idCategoria;
    
    @Column(name = "imagen_uri", length = 500)
    private String imagenUri;
    
    @Column(nullable = false)
    private Integer stock = 0;
    
    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;
    
    @Column(name = "activo")
    private Boolean activo = true;
    
    // Último día en que se marcó como agotado. Al día siguiente vuelve a estar disponible sin hacer nada
    @JsonIgnore
    @Column(name = "agotado_el")
    private LocalDate agotadoEl;
    
    // Grupos de opciones que admite, separados por comas. Nulo en los productos anteriores a que se guardara
    @JsonIgnore
    @Column(name = "opciones", length = 100)
    private String opciones;
    
    // Stock que veía quien editó el producto: se guarda la diferencia, no el número escrito
    @Transient
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Integer stockAnterior;
    
    // Constructores
    public Producto() {
        this.fechaRegistro = LocalDateTime.now();
        this.activo = true;
    }
    
    public Producto(String nombre, String descripcion, Double precio, Integer idCategoria, Integer stock) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.idCategoria = idCategoria;
        this.stock = stock;
        this.fechaRegistro = LocalDateTime.now();
        this.activo = true;
    }
    
    public Producto conOpciones(GrupoOpcion... grupos) {
        setListaOpciones(List.of(grupos));
        return this;
    }
    
    public boolean isAgotado() {
        return LocalDate.now(ZONA).equals(agotadoEl);
    }
    
    public void marcarAgotado(boolean agotado) {
        this.agotadoEl = agotado ? LocalDate.now(ZONA) : null;
    }
    
    @JsonProperty("opciones")
    public List<GrupoOpcion> getListaOpciones() {
        if (opciones == null) {
            return GrupoOpcion.porDefecto(idCategoria);
        }
        return Arrays.stream(opciones.split(",")).filter(o -> !o.isEmpty()).map(GrupoOpcion::valueOf).toList();
    }
    
    @JsonProperty("opciones")
    public void setListaOpciones(List<GrupoOpcion> grupos) {
        this.opciones = grupos == null ? null
                : grupos.stream().distinct().map(Enum::name).collect(Collectors.joining(","));
    }
    
    public Integer getStockAnterior() {
        return stockAnterior;
    }
    
    public void setStockAnterior(Integer stockAnterior) {
        this.stockAnterior = stockAnterior;
    }
    
    // Getters y Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getNombre() {
        return nombre;
    }
    
    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
    
    public String getDescripcion() {
        return descripcion;
    }
    
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
    
    public Double getPrecio() {
        return precio;
    }
    
    public void setPrecio(Double precio) {
        this.precio = precio;
    }
    
    public Integer getIdCategoria() {
        return idCategoria;
    }
    
    public void setIdCategoria(Integer idCategoria) {
        this.idCategoria = idCategoria;
    }
    
    public String getImagenUri() {
        return imagenUri;
    }
    
    public void setImagenUri(String imagenUri) {
        this.imagenUri = imagenUri;
    }
    
    public Integer getStock() {
        return stock;
    }
    
    public void setStock(Integer stock) {
        this.stock = stock;
    }
    
    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }
    
    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
    
    public Boolean getActivo() {
        return activo;
    }
    
    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}

