package com.koffelin.producto.service;

public class SinStockException extends RuntimeException {
    
    public SinStockException(String mensaje) {
        super(mensaje);
    }
}
