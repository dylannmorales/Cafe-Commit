package com.koffelin.venta.producto;

import com.koffelin.venta.service.Opcion;

import java.util.List;

/** Nombre, precio y grupos de opciones vigentes del producto, según el servicio de productos. */
public record ProductoVendido(Long id, String nombre, Double precio, List<String> opciones) {
    
    public boolean admite(Opcion opcion) {
        return opciones != null && opciones.contains(opcion.grupo().name());
    }
}
