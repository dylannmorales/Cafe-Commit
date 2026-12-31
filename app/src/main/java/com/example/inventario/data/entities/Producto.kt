package com.example.inventario.data.entities

import androidx.room.*
import com.example.inventario.ui.GrupoOpcion

@Entity(
    tableName = "productos",
    foreignKeys = [
        ForeignKey(
            entity = Categoria::class,
            parentColumns = ["idCategoria"],
            childColumns = ["idCategoria"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["idCategoria"])]
)
data class Producto(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "nombre") val nombre: String,
    @ColumnInfo(name = "descripcion") val descripcion: String,
    @ColumnInfo(name = "precio") val precio: Double,
    @ColumnInfo(name = "idCategoria") val idCategoria: Int,
    @ColumnInfo(name = "imagenUri") val imagenUri: String? = null,
    @ColumnInfo(name = "stock") val stock: Int = 0,
    @ColumnInfo(name = "agotado") val agotado: Boolean = false,
    /** Grupos de opciones que admite, separados por comas. */
    @ColumnInfo(name = "opciones") val opciones: String = ""
) {
    /** Lo que se puede vender hoy. [stock] es lo que hay guardado, y solo le importa al administrador. */
    val disponible: Int get() = if (agotado) 0 else stock

    val grupos: List<GrupoOpcion> get() = GrupoOpcion.desdeCodigos(opciones.split(","))
}
