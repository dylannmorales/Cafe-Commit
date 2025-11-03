package com.example.inventario.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.data.AppDatabase
import com.example.inventario.data.entities.Categoria
import com.example.inventario.data.entities.Producto
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class ProductoViewModel(app: Application): AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val dao = db.productoDao()
    private val categoriaDao = db.categoriaDao()
    val productos = dao.getAll()
    val categorias = categoriaDao.getAll()

    init {
        // Asegurar que las categorías existan al inicializar
        viewModelScope.launch {
            try {
                val listaCategorias: List<Categoria> = categorias.first()
                if (listaCategorias.isEmpty()) {
                    // Insertar categorías por defecto si no existen
                    categoriaDao.insert(Categoria(nombre = "Café"))
                    categoriaDao.insert(Categoria(nombre = "Té"))
                    categoriaDao.insert(Categoria(nombre = "Postres"))
                    categoriaDao.insert(Categoria(nombre = "Snacks"))
                }
            } catch (e: Exception) {
                // Si hay error, intentar insertar de todas formas
                try {
                    categoriaDao.insert(Categoria(nombre = "Café"))
                    categoriaDao.insert(Categoria(nombre = "Té"))
                    categoriaDao.insert(Categoria(nombre = "Postres"))
                    categoriaDao.insert(Categoria(nombre = "Snacks"))
                } catch (_: Exception) {}
            }
        }
    }

    fun guardar(nombre: String, descripcion: String, precio: String, stock: Int, idCategoria: Int?, imagenUri: String?) {
        viewModelScope.launch {
            val p = precio.toDoubleOrNull()
            if (nombre.isBlank() || descripcion.isBlank() || p == null || idCategoria == null) return@launch
            dao.upsert(
                Producto(
                    nombre = nombre.trim(),
                    descripcion = descripcion.trim(),
                    precio = p,
                    stock = stock,
                    idCategoria = idCategoria,
                    imagenUri = imagenUri
                )
            )
        }
    }
    
    fun eliminar(id: Int) {
        viewModelScope.launch {
            // Los productos de BD tienen id > 1000 en la UI, pero en BD tienen su id original
            val idReal = id - 1000
            if (idReal > 0) {
                dao.deleteById(idReal)
            }
        }
    }
}
