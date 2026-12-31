package com.example.inventario.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.avisos.AvisosDePedido
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.mensajeDeError
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.utils.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.Response

/** Sigue un pago en línea. Cómo terminó lo dice siempre el servidor, nunca la vuelta desde el navegador. */
class PagoViewModel(app: Application) : AndroidViewModel(app) {
    private val api = RetrofitClient.ventaApiService

    /** Nula mientras no se carga. */
    var venta by mutableStateOf<VentaResponse?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var trabajando by mutableStateOf(false)
        private set

    suspend fun consultar(id: Long) = pedir("No pudimos comprobar tu pago") { api.getVenta(id) }

    /** El servidor pregunta primero a Transbank: si en realidad se pagó, el pedido sigue. */
    fun abandonar(id: Long) = accion("No se pudo anular el pago") { api.abandonarPago(id) }

    /** Solo en la demo. */
    fun simular(id: Long, aprobado: Boolean) = accion("No se pudo simular el pago") { api.simularPago(id, aprobado) }

    private fun accion(porDefecto: String, llamada: suspend () -> Response<VentaResponse>) {
        if (trabajando) return
        trabajando = true
        viewModelScope.launch {
            pedir(porDefecto, llamada)
            trabajando = false
        }
    }

    private suspend fun pedir(porDefecto: String, llamada: suspend () -> Response<VentaResponse>) {
        try {
            val respuesta = llamada()
            if (respuesta.code() == 401) SessionManager.getInstance(getApplication()).logout()
            // Es de otra cuenta, o el servidor ya no la tiene: no queda nada que esperar
            if (respuesta.code() == 404) CarritoManager.porPagar = null
            error = if (respuesta.isSuccessful) null else respuesta.mensajeDeError(porDefecto)
            respuesta.body()?.let(::recibir)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.mensajeDeConexion()
        }
    }

    private fun recibir(nueva: VentaResponse) {
        // Una consulta que salió antes de pagar puede llegar después
        if (venta?.esperaPago == false && nueva.esperaPago) return
        venta = nueva
        val pendiente = CarritoManager.porPagar?.takeIf { it.idVenta == nueva.id && !nueva.esperaPago } ?: return
        CarritoManager.porPagar = null
        if (!nueva.noPagada) {
            CarritoManager.confirmar(pendiente.comprados)
            AvisosDePedido.seguir(getApplication(), nueva)
        }
    }
}
