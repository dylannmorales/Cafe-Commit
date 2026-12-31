package com.example.inventario.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.inventario.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SessionManager private constructor(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        RetrofitClient.token = prefs.getString(KEY_TOKEN, null)
    }

    companion object {
        private const val PREFS_NAME = "KoffeLinSession"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_TOKEN = "token"
        private const val KEY_ROL = "rol"

        @Volatile
        private var INSTANCE: SessionManager? = null

        fun getInstance(context: Context): SessionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SessionManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    fun saveUserSession(userId: Long, email: String, nombre: String, token: String?, rol: String?) {
        prefs.edit().apply {
            putLong(KEY_USER_ID, userId)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_USER_NAME, nombre)
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_TOKEN, token)
            putString(KEY_ROL, rol)
            apply()
        }
        RetrofitClient.token = token
    }

    fun getUserId(): Long? {
        return if (isLoggedIn()) {
            val userId = prefs.getLong(KEY_USER_ID, -1)
            if (userId != -1L) userId else null
        } else {
            null
        }
    }

    fun getUserEmail(): String? {
        return if (isLoggedIn()) {
            prefs.getString(KEY_USER_EMAIL, null)
        } else {
            null
        }
    }

    fun getUserName(): String? {
        return if (isLoggedIn()) {
            prefs.getString(KEY_USER_NAME, null)
        } else {
            null
        }
    }

    // Solo decide qué botones se muestran: el servidor comprueba el rol en cada cambio
    fun esAdmin(): Boolean {
        return isLoggedIn() && prefs.getString(KEY_ROL, null) == "ADMIN"
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    /** Cierra la sesión también en el servidor. Sin conexión, allá vence sola. */
    fun cerrarSesion() {
        val token = RetrofitClient.token
        logout()
        if (token != null) CoroutineScope(Dispatchers.IO).launch {
            try {
                RetrofitClient.usuarioApiService.salir("Bearer $token")
            } catch (e: Exception) {
                Log.w("SessionManager", "No se pudo cerrar la sesión en el servidor", e)
            }
        }
    }

    /** Olvida la sesión en el teléfono. */
    fun logout() {
        prefs.edit().clear().apply()
        RetrofitClient.token = null
    }
}





