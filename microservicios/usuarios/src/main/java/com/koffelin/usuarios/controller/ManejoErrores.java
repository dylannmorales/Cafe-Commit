package com.koffelin.usuarios.controller;

import com.koffelin.usuarios.service.CuentaDesactivadaException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;
import java.util.NoSuchElementException;

/** Da a todos los errores previstos la misma forma: un código HTTP y un "mensaje" que la app puede mostrar. */
@RestControllerAdvice
public class ManejoErrores {
    
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> datosInvalidos(IllegalArgumentException e) {
        return Map.of("mensaje", e.getMessage());
    }
    
    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> noExiste(NoSuchElementException e) {
        return Map.of("mensaje", e.getMessage());
    }
    
    @ExceptionHandler(CuentaDesactivadaException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> desactivada(CuentaDesactivadaException e) {
        return Map.of("mensaje", e.getMessage());
    }
    
    /** El detalle de estas excepciones nombra clases internas, así que no se envía. */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> ilegible(Exception e) {
        return Map.of("mensaje", "Los datos enviados no tienen el formato esperado");
    }
}
