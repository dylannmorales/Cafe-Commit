package com.example.inventario.utils

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Productos favoritos de cada persona, guardados en el teléfono. */
class Favoritos(context: Context) {
    private val prefs = context.getSharedPreferences("favoritos", Context.MODE_PRIVATE)
    private val clave = "usuario_${SessionManager.getInstance(context).getUserId()}"

    var ids by mutableStateOf(prefs.getStringSet(clave, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet())
        private set

    fun borrar() {
        ids = emptySet()
        prefs.edit().remove(clave).apply()
    }

    fun alternar(id: Int) {
        ids = if (id in ids) ids - id else ids + id
        prefs.edit().putStringSet(clave, ids.map { it.toString() }.toSet()).apply()
    }
}
