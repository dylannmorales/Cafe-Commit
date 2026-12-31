package com.koffelin.venta.pago;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.UUID;

/**
 * Pago en línea de una venta. Nulo si se paga en el local.
 * De la tarjeta solo se guardan los cuatro últimos dígitos que informa Webpay: el número completo nunca pasa por aquí.
 */
@Embeddable
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Pago {
    
    /** Donde la app envía a la persona a pagar, y donde vuelve desde Webpay. No exigen sesión. */
    public static final String RUTA = "/api/ventas/pagos";
    
    // Sin el tipo, MariaDB crearía una lista cerrada que no admite estados nuevos
    @Enumerated(EnumType.STRING)
    @Column(name = "pago_estado", columnDefinition = "varchar(20)")
    private EstadoPago estado;
    
    // Al azar, porque identifica el pago en direcciones que se abren sin sesión
    @JsonIgnore
    @Column(name = "pago_referencia", length = 36, unique = true)
    private String referencia;
    
    @JsonIgnore
    @Column(name = "pago_token", length = 64, unique = true)
    private String token;
    
    @JsonIgnore
    @Column(name = "pago_formulario")
    private String formulario;
    
    @Column(name = "pago_tarjeta", length = 4)
    private String tarjeta;
    
    @Column(name = "pago_autorizacion", length = 6)
    private String autorizacion;
    
    // Verdadero en el ambiente de pruebas de Transbank: no se cobra dinero
    @Column(name = "pago_prueba")
    private Boolean prueba;
    
    protected Pago() {
    }
    
    public Pago(boolean prueba) {
        this.estado = EstadoPago.INICIADO;
        this.referencia = UUID.randomUUID().toString();
        this.prueba = prueba;
    }
    
    /** Orden de compra para Transbank: hasta 26 caracteres y sin repetirse, ni siquiera con otra base de datos. */
    @JsonIgnore
    public String getOrden() {
        return "CC" + referencia.replace("-", "").substring(0, 24);
    }
    
    /** Página que abre la app para pagar. Solo existe mientras se puede pagar. */
    public String getPagina() {
        return estado == EstadoPago.INICIADO && token != null ? RUTA + "/" + referencia : null;
    }
    
    public EstadoPago getEstado() {
        return estado;
    }
    
    public String getReferencia() {
        return referencia;
    }
    
    public String getToken() {
        return token;
    }
    
    public String getFormulario() {
        return formulario;
    }
    
    public String getTarjeta() {
        return tarjeta;
    }
    
    public String getAutorizacion() {
        return autorizacion;
    }
    
    public Boolean getPrueba() {
        return prueba;
    }
}
