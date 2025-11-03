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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

@Database(entities = [Producto::class, Categoria::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
    abstract fun categoriaDao(): CategoriaDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        @Volatile private var appContext: Context? = null
        
        fun getInstance(context: Context): AppDatabase {
            appContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "inventario.db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Seed de categorías por defecto - se ejecuta después de que la BD esté lista
                            CoroutineScope(Dispatchers.IO).launch {
                                kotlinx.coroutines.delay(200) // Esperar a que la BD esté completamente lista
                                val instancia = INSTANCE
                                if (instancia != null) {
                                    val catDao = instancia.categoriaDao()
                                    try {
                                        val lista: List<Categoria> = catDao.getAll().first()
                                        if (lista.isEmpty()) {
                                            catDao.insert(Categoria(nombre = "Café"))
                                            catDao.insert(Categoria(nombre = "Té"))
                                            catDao.insert(Categoria(nombre = "Postres"))
                                            catDao.insert(Categoria(nombre = "Snacks"))
                                        }
                                    } catch (e: Exception) {
                                        // Si hay error, insertar de todas formas (puede ser que aún no existan)
                                        try {
                                            catDao.insert(Categoria(nombre = "Café"))
                                            catDao.insert(Categoria(nombre = "Té"))
                                            catDao.insert(Categoria(nombre = "Postres"))
                                            catDao.insert(Categoria(nombre = "Snacks"))
                                        } catch (_: Exception) {}
                                    }
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
