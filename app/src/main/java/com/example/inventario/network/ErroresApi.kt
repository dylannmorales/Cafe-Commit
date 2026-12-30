package com.example.inventario.network

import com.example.inventario.network.models.ErrorResponse
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException

private fun Response<*>.mensajeDelServidor(): String? = try {
    Gson().fromJson(errorBody()?.string(), ErrorResponse::class.java)?.mensaje
} catch (e: Exception) {
    null
}

/** Mensaje que envió el servidor, o [porDefecto] si la respuesta no trae uno legible. */
fun Response<*>.mensajeDeError(porDefecto: String): String =
    if (code() == 401) "Tu sesión venció. Inicia sesión de nuevo." else mensajeDelServidor() ?: porDefecto

/** Igual, pero para iniciar sesión o registrarse: ahí un 401 no significa que la sesión venciera. */
fun Response<*>.mensajeDeAcceso(porDefecto: String): String = mensajeDelServidor() ?: porDefecto

fun Exception.mensajeDeConexion(): String =
    if (this is IOException) "No pudimos conectarnos. Revisa tu conexión e intenta de nuevo."
    else "Algo salió mal. Intenta de nuevo."
