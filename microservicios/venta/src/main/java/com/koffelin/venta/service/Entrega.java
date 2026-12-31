package com.koffelin.venta.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Cómo recibe el pedido: retiro en el local o envío. {@code hora} es la de retiro; sin ella, lo antes posible.
 * El envío necesita dirección, comuna y un teléfono para quien reparte.
 */
public record Entrega(Tipo tipo, LocalDateTime hora, String direccion, String comuna, String telefono) {
    
    public enum Tipo { RETIRO, ENVIO }
    
    /** Comunas a las que llega el envío. La app muestra las mismas. */
    static final List<String> COMUNAS = List.of(
            "Santiago", "Providencia", "Ñuñoa", "Recoleta", "Independencia", "Estación Central");
    
    public Entrega {
        direccion = direccion == null ? null : direccion.trim();
        telefono = telefono == null ? null : telefono.replaceAll("[\\s-]", "").replaceFirst("^(\\+?56)(?=9\\d{8}$)", "");
    }
    
    public static Entrega retiro(LocalDateTime hora) {
        return new Entrega(Tipo.RETIRO, hora, null, null, null);
    }
    
    public void validar() {
        exigir(tipo != null, "Elige retiro en el local o envío");
        if (tipo == Tipo.RETIRO) {
            return;
        }
        exigir(direccion != null && direccion.length() >= 5 && direccion.chars().anyMatch(Character::isLetter),
                "Escribe la dirección completa: calle y número");
        exigir(direccion.length() <= 200, "La dirección es demasiado larga");
        exigir(COMUNAS.contains(comuna), "Elige una comuna con envío");
        exigir(telefono != null && telefono.matches("9\\d{8}"), "Escribe un celular de 9 dígitos que empiece con 9");
    }
    
    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalArgumentException(mensaje);
        }
    }
}
