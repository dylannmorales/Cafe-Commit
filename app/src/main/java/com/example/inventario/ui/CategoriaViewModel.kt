package com.example.inventario.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.data.AppDatabase
import com.example.inventario.data.entities.Categoria
import kotlinx.coroutines.launch

class CategoriaViewModel(app: Application): AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).categoriaDao()
    val categorias = dao.getAll()

    fun insertar(nombre: String) {
        viewModelScope.launch {
            if (nombre.isNotBlank()) {
                dao.insert(Categoria(nombre = nombre.trim()))
            }
        }
    }
}
