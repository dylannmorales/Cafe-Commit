package com.koffelin.producto.entity;

import java.util.List;

/** Lo que el cliente puede elegir en una bebida. Ventas y la app usan los mismos códigos. */
public enum GrupoOpcion {
    TAMANO, LECHE, DULZOR, SHOT, SABOR;
    
    private static final int CAFE = 1;
    private static final int TE = 2;
    
    public static boolean esBebida(Integer idCategoria) {
        return idCategoria != null && (idCategoria == CAFE || idCategoria == TE);
    }
    
    /** Para los productos que no lo indican: todo en un café, sin shot ni sabor en un té y nada en la comida. */
    static List<GrupoOpcion> porDefecto(Integer idCategoria) {
        if (!esBebida(idCategoria)) {
            return List.of();
        }
        return idCategoria == CAFE ? List.of(values()) : List.of(TAMANO, LECHE, DULZOR);
    }
}
