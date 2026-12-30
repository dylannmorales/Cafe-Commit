package com.koffelin.venta.producto;

public class SinStockException extends RuntimeException {
    
    public SinStockException(String mensaje) {
        super(mensaje);
    }
}
