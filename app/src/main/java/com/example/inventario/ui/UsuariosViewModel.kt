package com.example.inventario.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.mensajeDeError
import com.example.inventario.network.models.CambioActivoRequest
import com.example.inventario.network.models.CambioRolRequest
import com.example.inventario.network.models.ROL_ADMIN
import com.example.inventario.network.models.ROL_CLIENTE
import com.example.inventario.network.models.UsuarioResponse
import com.example.inventario.utils.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.Response

/** Las cuentas registradas, para quien administra. */
class UsuariosViewModel(app: Application) : AndroidViewModel(app) {
    private val api = RetrofitClient.usuarioApiService
    private val sesion = SessionManager.getInstance(app)

    val miId = sesion.getUserId()

    /** Nulo mientras no se cargan por primera vez. */
    var usuarios by mutableStateOf<List<UsuarioResponse>?>(null)
        private set
    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    /** Cuenta que se está cambiando: sus botones esperan la respuesta. */
    var cambiando by mutableStateOf<Long?>(null)
        private set

    init {
        cargar()
    }

    fun cargar() {
        if (cargando) return
        cargando = true
        viewModelScope.launch {
            pedir("No se pudieron cargar los usuarios", { error = it }) { api.getUsuarios() }?.let {
                usuarios = it
                error = null
            }
            cargando = false
        }
    }

    fun cambiarRol(usuario: UsuarioResponse, admin: Boolean, alTerminar: (error: String?) -> Unit) =
        cambiar(usuario, alTerminar) { api.cambiarRol(it, CambioRolRequest(if (admin) ROL_ADMIN else ROL_CLIENTE)) }

    fun cambiarActivo(usuario: UsuarioResponse, activo: Boolean, alTerminar: (error: String?) -> Unit) =
        cambiar(usuario, alTerminar) { api.cambiarActivo(it, CambioActivoRequest(activo)) }

    private fun cambiar(
        usuario: UsuarioResponse,
        alTerminar: (String?) -> Unit,
        llamada: suspend (Long) -> Response<UsuarioResponse>
    ) {
        val id = usuario.id ?: return
        if (cambiando != null) return
        cambiando = id
        viewModelScope.launch {
            var fallo: String? = null
            pedir("No se pudo cambiar la cuenta", { fallo = it }) { llamada(id) }?.let { cambiado ->
                usuarios = usuarios?.map { if (it.id == id) cambiado else it }
            }
            cambiando = null
            alTerminar(fallo)
        }
    }

    private suspend fun <T> pedir(porDefecto: String, alFallar: (String) -> Unit, llamada: suspend () -> Response<T>): T? = try {
        val respuesta = llamada()
        if (respuesta.code() == 401) sesion.logout()
        if (!respuesta.isSuccessful) alFallar(respuesta.mensajeDeError(porDefecto))
        respuesta.takeIf { it.isSuccessful }?.body()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        alFallar(e.mensajeDeConexion())
        null
    }
}

enum class FiltroUsuarios(val nombre: String, val incluye: (UsuarioResponse) -> Boolean) {
    TODOS("Todos", { true }),
    CLIENTES("Clientes", { !it.esAdmin }),
    ADMINISTRADORES("Administradores", { it.esAdmin }),
    DESACTIVADOS("Desactivados", { !it.estaActiva })
}

/** Busca por nombre o correo, sin distinguir tildes ni mayúsculas. */
fun List<UsuarioResponse>.filtrar(filtro: FiltroUsuarios, busqueda: String): List<UsuarioResponse> {
    val buscado = busqueda.trim().sinTildes()
    return filter { filtro.incluye(it) && "${it.nombre} ${it.email}".sinTildes().contains(buscado) }
}

/** "2026-12-31T10:20:00" como "31/12/2026". Nulo si no viene una fecha. */
fun fechaCorta(fecha: String?): String? =
    fecha?.take(10)?.split("-")?.takeIf { it.size == 3 }?.reversed()?.joinToString("/")
