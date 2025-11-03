package com.example.inventario.data.dao

import androidx.room.*
import com.example.inventario.data.entities.Producto
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(producto: Producto): Long

    @Query("SELECT * FROM productos ORDER BY nombre ASC")
    fun getAll(): Flow<List<Producto>>
    
    @Query("DELETE FROM productos WHERE id = :id")
    suspend fun deleteById(id: Int)
}
