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
    
    /** Quita los que el servidor ya no tiene. Los de id negativo los guardó sin conexión una versión anterior. */
    @Query("DELETE FROM productos WHERE id > 0 AND id NOT IN (:vigentes)")
    suspend fun quitarAusentes(vigentes: List<Int>)

    @Query("DELETE FROM productos WHERE id = :id")
    suspend fun deleteById(id: Int)
}
