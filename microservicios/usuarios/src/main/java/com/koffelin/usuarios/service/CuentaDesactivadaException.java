package com.koffelin.usuarios.service;

public class CuentaDesactivadaException extends RuntimeException {
    
    public CuentaDesactivadaException() {
        super("Tu cuenta está desactivada. Habla con el local para volver a usarla");
    }
}
