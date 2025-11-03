package com.example.inventario.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.data.AppDatabase
import com.example.inventario.data.entities.Producto
import kotlinx.coroutines.launch

class ProductoViewModel(app: Application): AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val dao = db.productoDao()
    val productos = dao.getAll()
    val categorias = db.categoriaDao().getAll()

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
}
