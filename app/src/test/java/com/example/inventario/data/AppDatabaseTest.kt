package com.example.inventario.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.inventario.data.entities.Categoria
import com.example.inventario.data.entities.Producto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Prueba las consultas de Room en una base en memoria. */
@RunWith(RobolectricTestRunner::class)
class AppDatabaseTest {

    private lateinit var db: AppDatabase
    private var idCafe = 0

    @Before
    fun crearBase() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        idCafe = db.categoriaDao().insert(Categoria(nombre = "Café")).toInt()
    }

    @After
    fun cerrarBase() = db.close()

    private fun producto(id: Int, nombre: String, precio: Double = 1000.0, categoria: Int = idCafe) =
        Producto(id = id, nombre = nombre, descripcion = "", precio = precio, idCategoria = categoria)

    @Test
    fun `los productos y categorias salen en orden alfabetico`() = runBlocking {
        db.productoDao().upsert(producto(1, "Mocha"))
        db.productoDao().upsert(producto(2, "Americano"))
        db.categoriaDao().insert(Categoria(nombre = "Bebidas"))

        assertEquals(listOf("Americano", "Mocha"), db.productoDao().getAll().first().map { it.nombre })
        assertEquals(listOf("Bebidas", "Café"), db.categoriaDao().getAll().first().map { it.nombre })
    }

    @Test
    fun `guardar un producto con el mismo id lo reemplaza`() = runBlocking {
        db.productoDao().upsert(producto(1, "Mocha", precio = 2000.0))
        db.productoDao().upsert(producto(1, "Mocha", precio = 2300.0))

        assertEquals(listOf(2300.0), db.productoDao().getAll().first().map { it.precio })
    }

    @Test
    fun `eliminar borra solo el producto indicado`() = runBlocking {
        db.productoDao().upsert(producto(1, "Mocha"))
        db.productoDao().upsert(producto(2, "Americano"))

        db.productoDao().deleteById(1)

        assertEquals(listOf(2), db.productoDao().getAll().first().map { it.id })
    }

    @Test
    fun `no se puede guardar un producto en una categoria que no existe`() {
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { db.productoDao().upsert(producto(1, "Mocha", categoria = 999)) }
        }
    }

    @Test
    fun `las categorias tienen los ids del servidor y se quitan las repetidas sin perder productos`() = runBlocking {
        val contexto = ApplicationProvider.getApplicationContext<android.content.Context>()
        fun abrir() = Room.databaseBuilder(contexto, AppDatabase::class.java, "prueba.db")
            .addCallback(AppDatabase.CrearCategorias).build()

        val primera = abrir()
        assertEquals(CATEGORIAS, primera.categoriaDao().getAll().first().sortedBy { it.idCategoria }.map { it.nombre })
        primera.categoriaDao().insert(Categoria(nombre = "Café"))
        val usada = primera.categoriaDao().insert(Categoria(nombre = "Té")).toInt()
        primera.productoDao().upsert(producto(1, "Mocha", categoria = usada))
        primera.close()

        val segunda = abrir()
        assertEquals(listOf(1, 2, 3, 4, usada), segunda.categoriaDao().getAll().first().map { it.idCategoria }.sorted())
        assertEquals(1, segunda.productoDao().getAll().first().size)
        segunda.close()
    }
}
