package com.example.inventario.ui

/** Lo que se puede elegir en una bebida. Cada producto dice cuáles admite. [base] es lo que lleva si no se elige nada. */
enum class GrupoOpcion(val titulo: String, val base: String?) {
    TAMANO("Tamaño", "Chico"),
    LECHE("Leche", "De la receta"),
    DULZOR("Dulzor", "Sin azúcar"),
    SHOT("Café extra", null),
    SABOR("Sabor", null);

    companion object {
        /** Lo que se propone al crear un producto. El servidor hace lo mismo si no recibe nada. */
        fun porDefecto(categoria: String): List<GrupoOpcion> = when (categoria) {
            "Café" -> entries
            "Té" -> listOf(TAMANO, LECHE, DULZOR)
            else -> emptyList()
        }

        fun desdeCodigos(codigos: Collection<String>?): List<GrupoOpcion> =
            entries.filter { it.name in codigos.orEmpty() }
    }
}

/** Opciones para personalizar una bebida. El servidor usa los mismos códigos y es quien cobra. */
enum class Opcion(val grupo: GrupoOpcion, val nombre: String, val precio: Double) {
    MEDIANO(GrupoOpcion.TAMANO, "Mediano", 600.0),
    GRANDE(GrupoOpcion.TAMANO, "Grande", 1000.0),
    DESCREMADA(GrupoOpcion.LECHE, "Descremada", 0.0),
    SIN_LACTOSA(GrupoOpcion.LECHE, "Sin lactosa", 300.0),
    AVENA(GrupoOpcion.LECHE, "Avena", 500.0),
    AZUCAR(GrupoOpcion.DULZOR, "Con azúcar", 0.0),
    ENDULZANTE(GrupoOpcion.DULZOR, "Con endulzante", 0.0),
    SHOT_EXTRA(GrupoOpcion.SHOT, "Shot extra", 700.0),
    VAINILLA(GrupoOpcion.SABOR, "Vainilla", 500.0),
    CARAMELO(GrupoOpcion.SABOR, "Caramelo", 500.0);

    companion object {
        /** Lee los códigos de un pedido; ignora los que esta versión de la app no conoce. */
        fun desdeCodigos(codigos: List<String>?): List<Opcion> =
            codigos.orEmpty().mapNotNull { codigo -> entries.find { it.name == codigo } }

        /** No se puede repetir una opción, ni elegir dos tamaños o dos leches. Los sabores se pueden sumar. */
        fun combinacionValida(opciones: List<Opcion>): Boolean =
            opciones.groupBy { if (it.grupo == GrupoOpcion.SABOR) it else it.grupo }.values.all { it.size == 1 }
    }
}

/** Elige una opción. En los grupos de una sola reemplaza a la anterior; en los extras, tocarla otra vez la quita. */
fun List<Opcion>.alternar(opcion: Opcion): List<Opcion> = when {
    opcion in this && opcion.grupo.base == null -> this - opcion
    opcion.grupo == GrupoOpcion.SABOR -> this + opcion
    else -> filter { it.grupo != opcion.grupo } + opcion
}

fun List<Opcion>.precio(): Double = sumOf { it.precio }

fun List<Opcion>.descripcion(): String = joinToString(", ") { it.nombre }

fun esBebida(categoria: String?): Boolean = categoria == "Café" || categoria == "Té"
