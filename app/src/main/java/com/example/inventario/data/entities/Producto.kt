package com.example.inventario.data.entities

import androidx.room.*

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
    @ColumnInfo(name = "stock") val stock: Int = 0
)
