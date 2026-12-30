package com.koffelin.venta.service;

/** Programa de puntos: 1 punto por cada $100 en productos; 100 puntos descuentan $1.000. */
public final class Puntos {
    
    public static final int POR_CANJE = 100;
    public static final double DESCUENTO = 1000.0;
    private static final double PESOS_POR_PUNTO = 100.0;
    
    private Puntos() {
    }
    
    public static int ganados(double pagadoEnProductos) {
        return (int) (pagadoEnProductos / PESOS_POR_PUNTO);
    }
}
