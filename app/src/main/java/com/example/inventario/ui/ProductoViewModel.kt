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

class ProductoViewModel(app: Application): AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val dao = db.productoDao()
    private val categoriaDao = db.categoriaDao()
    val productos = dao.getAll()
    val categorias = categoriaDao.getAll()

    init {
        // Inicializar categorías por defecto si no existen
        viewModelScope.launch {
            try {
                val listaCategorias: List<Categoria> = categorias.first()
                if (listaCategorias.isEmpty()) {
                    categoriaDao.insert(Categoria(nombre = "Café"))
                    categoriaDao.insert(Categoria(nombre = "Té"))
                    categoriaDao.insert(Categoria(nombre = "Postres"))
                    categoriaDao.insert(Categoria(nombre = "Snacks"))
                }
            } catch (e: Exception) {
                // Fallback: insertar categorías aunque haya error al leer
                try {
                    categoriaDao.insert(Categoria(nombre = "Café"))
                    categoriaDao.insert(Categoria(nombre = "Té"))
                    categoriaDao.insert(Categoria(nombre = "Postres"))
                    categoriaDao.insert(Categoria(nombre = "Snacks"))
                } catch (_: Exception) {}
            }
        }
        
        // Cargar productos del servidor al iniciar
        cargarProductosDelServidor()
    }
    
    fun cargarProductosDelServidor() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val response = RetrofitClient.productoApiService.getProductos()
                    if (response.isSuccessful && response.body() != null) {
                        val productosServidor = response.body()!!
                        // Sincronizar con BD local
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
                // Generar un ID temporal negativo para productos locales no sincronizados
                dao.upsert(
                    Producto(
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
            // Convertir id de UI (id > 1000) al id real de BD
            val idReal = id - 1000
            if (idReal > 0) {
                try {
                    // Eliminar del servidor
                    withContext(Dispatchers.IO) {
                        RetrofitClient.productoApiService.eliminarProducto(idReal.toLong())
                    }
                    // Eliminar de la BD local
                    dao.deleteById(idReal)
                } catch (e: Exception) {
                    // Si falla el servidor, eliminar solo de BD local
                    dao.deleteById(idReal)
                }
            }
        }
    }
}
