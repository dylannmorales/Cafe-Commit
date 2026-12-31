package com.koffelin.venta.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Opciones para personalizar una bebida. La app muestra los mismos códigos y precios. */
public enum Opcion {
    MEDIANO(Grupo.TAMANO, 600),
    GRANDE(Grupo.TAMANO, 1000),
    DESCREMADA(Grupo.LECHE, 0),
    SIN_LACTOSA(Grupo.LECHE, 300),
    AVENA(Grupo.LECHE, 500),
    AZUCAR(Grupo.DULZOR, 0),
    ENDULZANTE(Grupo.DULZOR, 0),
    SHOT_EXTRA(Grupo.SHOT, 700),
    VAINILLA(Grupo.SABOR, 500),
    CARAMELO(Grupo.SABOR, 500);
    
    /** Cada producto dice qué grupos admite: a un té no se le agrega un shot de café. */
    public enum Grupo { TAMANO, LECHE, DULZOR, SHOT, SABOR }
    
    private final Grupo grupo;
    private final double precio;
    
    Opcion(Grupo grupo, double precio) {
        this.grupo = grupo;
        this.precio = precio;
    }
    
    public Grupo grupo() {
        return grupo;
    }
    
    public static double precioDe(List<Opcion> opciones) {
        return opciones.stream().mapToDouble(opcion -> opcion.precio).sum();
    }
    
    /** No se puede repetir una opción, ni elegir dos tamaños o dos leches. Los sabores se pueden sumar. */
    public static boolean combinacionValida(List<Opcion> opciones) {
        Set<Object> elegidas = new HashSet<>();
        return opciones.stream().allMatch(o -> elegidas.add(o.grupo == Grupo.SABOR ? o : o.grupo));
    }
}
