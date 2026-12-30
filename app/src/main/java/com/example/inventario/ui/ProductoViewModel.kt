package com.example.inventario.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.data.AppDatabase
import com.example.inventario.data.entities.Categoria
import com.example.inventario.data.entities.Producto
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.mensajeDeError
import com.example.inventario.network.models.ProductoRequest
import com.example.inventario.network.models.ProductoResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Normalizer

/** Categorías que crea la app, en el orden del menú. Sus ids son los mismos en el servidor. */
val CATEGORIAS = listOf("Café", "Té", "Postres", "Snacks")

fun nombreDeCategoria(idCategoria: Int): String = CATEGORIAS.getOrElse(idCategoria - 1) { "Otros" }

/** Para buscar "cafe" y encontrar "Café". */
fun String.sinTildes(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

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
                        productosServidor.forEach { dao.upsert(it.aLocal()) }
                    }
                }
            } catch (e: Exception) {
                // Si falla, usar solo BD local
            }
        }
    }

    /** Crea el producto o, si [id] ya existe en el servidor, lo cambia. [alTerminar] recibe el error, si hubo. */
    fun guardar(id: Int?, producto: ProductoRequest, alTerminar: (error: String?) -> Unit) = cambiar(alTerminar) {
        val api = RetrofitClient.productoApiService
        val respuesta = if (id != null && id > 0) api.actualizarProducto(id.toLong(), producto) else api.crearProducto(producto)
        val guardado = respuesta.body()
        if (!respuesta.isSuccessful || guardado == null) {
            respuesta.mensajeDeError("No se pudo guardar el producto")
        } else {
            // Una versión anterior guardaba sin conexión con un id negativo
            if (id != null && id < 0) dao.deleteById(id)
            dao.upsert(guardado.aLocal())
            null
        }
    }

    fun eliminar(id: Int, alTerminar: (error: String?) -> Unit) = cambiar(alTerminar) {
        val respuesta = if (id > 0) RetrofitClient.productoApiService.eliminarProducto(id.toLong()) else null
        if (respuesta != null && !respuesta.isSuccessful) {
            respuesta.mensajeDeError("No se pudo eliminar el producto")
        } else {
            dao.deleteById(id)
            null
        }
    }

    private fun cambiar(alTerminar: (String?) -> Unit, cambio: suspend () -> String?) {
        viewModelScope.launch {
            alTerminar(
                try {
                    cambio()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.mensajeDeConexion()
                }
            )
        }
    }

    private fun ProductoResponse.aLocal() = Producto(
        id = id.toInt(),
        nombre = nombre,
        descripcion = descripcion ?: "",
        precio = precio,
        stock = stock ?: 0,
        idCategoria = idCategoria ?: 1,
        imagenUri = imagenUri
    )
}
