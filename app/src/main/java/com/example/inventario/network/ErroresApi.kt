package com.example.inventario.network

import com.example.inventario.network.models.ErrorResponse
import com.google.gson.Gson
import retrofit2.Response

/** Mensaje que envió el servidor, o [porDefecto] si la respuesta no trae uno legible. */
fun Response<*>.mensajeDeError(porDefecto: String): String {
    if (code() == 401) return "Tu sesión venció. Inicia sesión de nuevo."
    return try {
        Gson().fromJson(errorBody()?.string(), ErrorResponse::class.java)?.mensaje
    } catch (e: Exception) {
        null
    } ?: porDefecto
}
