package com.example.inventario.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categorias")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val idCategoria: Int = 0,
    @ColumnInfo(name = "nombre") val nombre: String
)
