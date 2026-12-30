package com.koffelin.venta.producto;

/** Nombre, precio y categoría vigentes del producto, según el servicio de productos. */
public record ProductoVendido(Long id, String nombre, Double precio, Integer idCategoria) {
    
    private static final int CAFE = 1;
    private static final int TE = 2;
    
    public boolean esBebida() {
        return idCategoria != null && (idCategoria == CAFE || idCategoria == TE);
    }
}
