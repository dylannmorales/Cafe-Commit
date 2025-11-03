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

@Database(entities = [Producto::class, Categoria::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
    abstract fun categoriaDao(): CategoriaDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context, AppDatabase::class.java, "inventario.db")
                    .fallbackToDestructiveMigration()
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Seed de categorías por defecto
                            CoroutineScope(Dispatchers.IO).launch {
                                val instancia = getInstance(context)
                                val catDao = instancia.categoriaDao()
                                catDao.insert(Categoria(nombre = "Café"))
                                catDao.insert(Categoria(nombre = "Té"))
                                catDao.insert(Categoria(nombre = "Postres"))
                                catDao.insert(Categoria(nombre = "Snacks"))
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
