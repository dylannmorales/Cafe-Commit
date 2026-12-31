package com.example.inventario.utils

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Productos favoritos de cada persona, guardados en el teléfono. */
class Favoritos(context: Context) {
    companion object {
        /** Al iniciar sesión, suma los que se marcaron antes de tener una. */
        fun conservarSinSesion(context: Context) {
            val prefs = context.getSharedPreferences("favoritos", Context.MODE_PRIVATE)
            val sinSesion = prefs.getStringSet("usuario_null", emptySet()).orEmpty()
            val clave = "usuario_${SessionManager.getInstance(context).getUserId()}"
            if (sinSesion.isEmpty() || clave == "usuario_null") return
            val propios = prefs.getStringSet(clave, emptySet()).orEmpty()
            prefs.edit().putStringSet(clave, propios + sinSesion).remove("usuario_null").apply()
        }
    }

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
