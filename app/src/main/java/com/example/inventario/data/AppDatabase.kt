package com.example.inventario.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.inventario.data.dao.CategoriaDao
import com.example.inventario.data.dao.ProductoDao
import com.example.inventario.data.entities.Categoria
import com.example.inventario.data.entities.Producto

/** Categorías del menú, en orden. La primera tiene el id 1, igual que en el servidor. */
val CATEGORIAS = listOf("Café", "Té", "Postres", "Snacks")

/** Copia local del menú, para verlo sin conexión. */
@Database(entities = [Producto::class, Categoria::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
    abstract fun categoriaDao(): CategoriaDao

    /** Room abre la base antes de cualquier consulta, así que las categorías siempre existen primero. */
    object CrearCategorias : Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            CATEGORIAS.forEachIndexed { i, nombre ->
                db.execSQL("INSERT OR IGNORE INTO categorias (idCategoria, nombre) VALUES (?, ?)", arrayOf(i + 1, nombre))
            }
            // Una versión anterior podía crearlas dos veces
            db.execSQL(
                "DELETE FROM categorias WHERE idCategoria > ? AND idCategoria NOT IN (SELECT idCategoria FROM productos)",
                arrayOf(CATEGORIAS.size)
            )
        }
    }

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "inventario.db")
                // Todo lo local se vuelve a descargar del servidor, así que no hace falta migrar
                .fallbackToDestructiveMigration()
                .addCallback(CrearCategorias)
                .build()
                .also { INSTANCE = it }
        }
    }
}
