package com.koffelin.venta.producto;

import com.koffelin.venta.service.Opcion;

import java.util.List;

/** El servicio de productos solo usa el id y la cantidad; las opciones se cobran en ventas. */
public record LineaCompra(Long idProducto, Integer cantidad, List<Opcion> opciones) {
    
    public LineaCompra {
        opciones = opciones == null ? List.of() : List.copyOf(opciones);
    }
    
    public LineaCompra(Long idProducto, Integer cantidad) {
        this(idProducto, cantidad, List.of());
    }
}
