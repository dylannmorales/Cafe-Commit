package com.example.inventario.ui

enum class GrupoOpcion(val titulo: String) {
    TAMANO("Tamaño"),
    LECHE("Leche"),
    EXTRA("Extras")
}

/** Opciones para personalizar una bebida. El servidor usa los mismos códigos y es quien cobra. */
enum class Opcion(val grupo: GrupoOpcion, val nombre: String, val precio: Double) {
    MEDIANO(GrupoOpcion.TAMANO, "Mediano", 600.0),
    GRANDE(GrupoOpcion.TAMANO, "Grande", 1000.0),
    DESCREMADA(GrupoOpcion.LECHE, "Descremada", 0.0),
    SIN_LACTOSA(GrupoOpcion.LECHE, "Sin lactosa", 300.0),
    AVENA(GrupoOpcion.LECHE, "Avena", 500.0),
    SHOT_EXTRA(GrupoOpcion.EXTRA, "Shot extra", 700.0),
    VAINILLA(GrupoOpcion.EXTRA, "Vainilla", 500.0),
    CARAMELO(GrupoOpcion.EXTRA, "Caramelo", 500.0);

    companion object {
        /** Lee los códigos de un pedido; ignora los que esta versión de la app no conoce. */
        fun desdeCodigos(codigos: List<String>?): List<Opcion> =
            codigos.orEmpty().mapNotNull { codigo -> entries.find { it.name == codigo } }

        /** No se puede repetir una opción, ni elegir dos tamaños o dos leches. */
        fun combinacionValida(opciones: List<Opcion>): Boolean =
            opciones.groupBy { if (it.grupo == GrupoOpcion.EXTRA) it else it.grupo }.values.all { it.size == 1 }
    }
}

fun List<Opcion>.precio(): Double = sumOf { it.precio }

fun List<Opcion>.descripcion(): String = joinToString(", ") { it.nombre }

fun esBebida(categoria: String?): Boolean = categoria == "Café" || categoria == "Té"
