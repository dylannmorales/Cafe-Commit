package com.example.inventario.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.data.AppDatabase
import com.example.inventario.data.entities.Categoria
import com.example.inventario.data.entities.Producto
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.models.ProductoRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Categorías que crea la app, en el orden del menú. Sus ids son los mismos en el servidor. */
val CATEGORIAS = listOf("Café", "Té", "Postres", "Snacks")

fun nombreDeCategoria(idCategoria: Int): String = CATEGORIAS.getOrElse(idCategoria - 1) { "Otros" }

class ProductoViewModel(app: Application): AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val dao = db.productoDao()
    private val categoriaDao = db.categoriaDao()
    val productos = dao.getAll()
    val categorias = categoriaDao.getAll()

    private val categoriasMutex = Mutex()

    init {
        cargarProductosDelServidor()
    }

    // Los productos dependen de su categoría en la BD local, así que deben existir antes de sincronizar
    private suspend fun asegurarCategorias() = categoriasMutex.withLock {
        if (categoriaDao.getAll().first().isEmpty()) {
            CATEGORIAS.forEach {
                categoriaDao.insert(Categoria(nombre = it))
            }
        }
    }
    
    fun cargarProductosDelServidor() {
        viewModelScope.launch {
            try {
                asegurarCategorias()
                withContext(Dispatchers.IO) {
                    val response = RetrofitClient.productoApiService.getProductos()
                    if (response.isSuccessful && response.body() != null) {
                        val productosServidor = response.body()!!
                        // Sincronizar con BD local
                        dao.quitarAusentes(productosServidor.map { it.id.toInt() })
                        productosServidor.forEach { productoResponse ->
                            dao.upsert(
                                Producto(
                                    id = productoResponse.id.toInt(),
                                    nombre = productoResponse.nombre,
                                    descripcion = productoResponse.descripcion ?: "",
                                    precio = productoResponse.precio,
                                    stock = productoResponse.stock ?: 0,
                                    idCategoria = productoResponse.idCategoria ?: 1,
                                    imagenUri = productoResponse.imagenUri
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                // Si falla, usar solo BD local
            }
        }
    }

    fun guardar(nombre: String, descripcion: String, precio: String, stock: Int, idCategoria: Int?, imagenUri: String?) {
        viewModelScope.launch {
            val p = precio.toDoubleOrNull()
            if (nombre.isBlank() || p == null || idCategoria == null) return@launch
            
            // Guardar en el servidor primero
            try {
                withContext(Dispatchers.IO) {
                    val productoRequest = ProductoRequest(
                        nombre = nombre.trim(),
                        descripcion = descripcion.trim(),
                        precio = p,
                        idCategoria = idCategoria,
                        stock = stock,
                        imagenUri = imagenUri
                    )
                    val response = RetrofitClient.productoApiService.crearProducto(productoRequest)
                    if (response.isSuccessful && response.body() != null) {
                        // Si se guardó en el servidor, también guardar en la BD local
                        val productoResponse = response.body()!!
                        dao.upsert(
                            Producto(
                                id = productoResponse.id.toInt(),
                                nombre = productoResponse.nombre,
                                descripcion = productoResponse.descripcion ?: descripcion.trim(),
                                precio = productoResponse.precio,
                                stock = productoResponse.stock ?: stock,
                                idCategoria = productoResponse.idCategoria ?: idCategoria,
                                imagenUri = productoResponse.imagenUri ?: imagenUri
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Si falla el servidor, guardar solo en BD local como respaldo
                // ID negativo: así no se confunde con el de un producto del servidor
                val idLocal = minOf(dao.menorId() ?: 0, 0) - 1
                dao.upsert(
                    Producto(
                        id = idLocal,
                        nombre = nombre.trim(),
                        descripcion = descripcion.trim(),
                        precio = p,
                        stock = stock,
                        idCategoria = idCategoria,
                        imagenUri = imagenUri // Asegurar que se guarde la imagenUri
                    )
                )
            }
        }
    }
    
    fun eliminar(id: Int) {
        viewModelScope.launch {
            // Los productos sin sincronizar (id negativo) solo existen en la BD local
            if (id > 0) {
                try {
                    withContext(Dispatchers.IO) {
                        RetrofitClient.productoApiService.eliminarProducto(id.toLong())
                    }
                } catch (e: Exception) {
                    // Si falla el servidor, eliminar solo de BD local
                }
            }
            dao.deleteById(id)
        }
    }
}
