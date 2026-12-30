package com.koffelin.venta.service;

/** Avance de un pedido, en orden. Un pedido cancelado o entregado ya no cambia. */
public enum Estado {
    PENDIENTE, EN_PREPARACION, LISTO, ENTREGADO, CANCELADO;
    
    /** Las ventas antiguas usaban COMPLETADA. */
    static Estado de(String codigo) {
        return "COMPLETADA".equals(codigo) ? ENTREGADO : valueOf(codigo);
    }
    
    boolean puedePasarA(Estado nuevo) {
        return this != ENTREGADO && this != CANCELADO && nuevo.ordinal() > ordinal();
    }
}
