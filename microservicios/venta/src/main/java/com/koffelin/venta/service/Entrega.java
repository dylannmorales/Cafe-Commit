package com.koffelin.venta.service;

/** Cómo recibe el pedido: retiro en el local, en los minutos indicados, o envío a una dirección. */
public record Entrega(Tipo tipo, Integer minutos, String direccion) {
    
    public Entrega {
        direccion = direccion == null ? null : direccion.trim();
    }
    
    public enum Tipo { RETIRO, ENVIO }
    
    private static final int MINUTOS_PREPARACION = 10;
    private static final int MINUTOS_MAXIMO = 120;
    
    /** Las versiones anteriores de la app no indican la entrega: siempre era envío. */
    public static Entrega porDefecto() {
        return new Entrega(Tipo.ENVIO, null, null);
    }
    
    public void validar() {
        if (tipo == null) {
            throw new IllegalArgumentException("Elige retiro en el local o envío");
        }
        if (minutos != null && (minutos < MINUTOS_PREPARACION || minutos > MINUTOS_MAXIMO)) {
            throw new IllegalArgumentException("La hora de retiro no es válida");
        }
        if (direccion != null && direccion.length() > 200) {
            throw new IllegalArgumentException("La dirección es demasiado larga");
        }
    }
    
    /** Aparte de validar(), porque la entrega por defecto no trae dirección. */
    public void exigirDireccion() {
        if (tipo == Tipo.ENVIO && (direccion == null || direccion.length() < 5
                || direccion.chars().noneMatch(Character::isLetter))) {
            throw new IllegalArgumentException("Escribe la dirección completa: calle, número y comuna");
        }
    }
    
    public int minutosOPreparacion() {
        return minutos == null ? MINUTOS_PREPARACION : minutos;
    }
}
