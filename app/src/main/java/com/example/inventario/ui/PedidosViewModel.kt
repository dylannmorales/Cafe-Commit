package com.example.inventario.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.data.AppDatabase
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.mensajeDeError
import com.example.inventario.network.models.CambioEstadoRequest
import com.example.inventario.network.models.DetalleVentaRequest
import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.network.models.VentaRequest
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.utils.SessionManager
import com.example.inventario.utils.errorDeDireccion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.Response

/** Compras, historial y puntos de quien inició sesión; para un administrador, los pedidos de todos. */
class PedidosViewModel(app: Application) : AndroidViewModel(app) {
    private val api = RetrofitClient.ventaApiService
    private val sesion = SessionManager.getInstance(app)
    private val productoDao = AppDatabase.getInstance(app).productoDao()

    val esAdmin get() = sesion.esAdmin()
    val conSesion get() = sesion.isLoggedIn()

    /** Nulo mientras no se cargan por primera vez. */
    var pedidos by mutableStateOf<List<VentaResponse>?>(null)
        private set
    var puntos by mutableStateOf<Int?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var comprando by mutableStateOf(false)
        private set

    suspend fun cargarPedidos() {
        if (!conSesion) {
            pedidos = null
            return
        }
        pedir("Error al cargar los pedidos") { if (esAdmin) api.getTodas() else api.getVentas() }
            ?.let { lista ->
                // Quien atiende ve primero lo que falta por entregar
                pedidos = lista.sortedWith(
                    compareBy<VentaResponse> { esAdmin && EstadoPedido.de(it.estado).esFinal }.thenByDescending { it.id }
                )
            }
    }

    fun cargarPuntos() {
        if (!conSesion) puntos = null
        else viewModelScope.launch {
            // Los puntos son un complemento: si no cargan, no se muestran
            puntos = try {
                api.getPuntos().body()?.disponibles
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

    fun avanzar(pedido: VentaResponse, estado: EstadoPedido, alTerminar: (error: String?) -> Unit) =
        cambiar("No se pudo cambiar el pedido", alTerminar) {
            api.cambiarEstado(pedido.id, CambioEstadoRequest(estado.name))
        }

    fun cancelar(pedido: VentaResponse, alTerminar: (error: String?) -> Unit) =
        cambiar("No se pudo cancelar el pedido", alTerminar) { api.cancelar(pedido.id) }

    private fun cambiar(porDefecto: String, alTerminar: (String?) -> Unit, llamada: suspend () -> Response<VentaResponse>) {
        viewModelScope.launch {
            pedir(porDefecto, llamada)
            val fallo = error
            // También si falló: suele ser porque el pedido avanzó y la lista quedó atrasada
            cargarPedidos()
            alTerminar(fallo)
        }
    }

    fun comprar(entrega: EntregaRequest, usarPuntos: Boolean, alTerminar: () -> Unit) {
        error = when {
            sesion.getUserId() == null -> "Debes iniciar sesión para realizar una compra"
            entrega.tipo == EntregaRequest.ENVIO -> errorDeDireccion(entrega.direccion)
            else -> null
        }
        if (error != null || comprando) return
        comprando = true
        viewModelScope.launch {
            val detalles = CarritoManager.carritoItems.value.map { item ->
                DetalleVentaRequest(
                    item.id.toLong(), item.cantidad, item.opciones.map { it.name }.ifEmpty { null }
                )
            }
            val venta = pedir("No se pudo completar la compra") {
                api.registrarVenta(VentaRequest(detalles, entrega, usarPuntos))
            }
            comprando = false
            if (venta != null) {
                CarritoManager.limpiarCarrito()
                alTerminar()
            }
        }
    }

    /** Vuelve a poner el pedido en el carrito con los precios de hoy. Entrega los nombres que ya no están. */
    fun repetir(pedido: VentaResponse, alTerminar: (faltantes: List<String>) -> Unit) {
        viewModelScope.launch {
            val menu = productoDao.getAll().first().associateBy { it.id }
            val faltantes = mutableListOf<String>()
            pedido.detalles.orEmpty().forEach { detalle ->
                val producto = menu[detalle.idProducto?.toInt()]
                if (producto == null || producto.stock <= 0) {
                    faltantes += detalle.nombreProducto ?: "Un producto"
                } else {
                    CarritoManager.agregarProducto(
                        producto.id, producto.nombre, producto.precio,
                        nombreDeCategoria(producto.idCategoria), producto.imagenUri,
                        Opcion.desdeCodigos(detalle.opciones), detalle.cantidad ?: 1
                    )
                }
            }
            alTerminar(faltantes)
        }
    }

    private suspend fun <T> pedir(porDefecto: String, llamada: suspend () -> Response<T>): T? = try {
        val respuesta = llamada()
        // Sesión vencida o cerrada al cambiar la contraseña: el carrito se conserva
        if (respuesta.code() == 401) sesion.logout()
        error = if (respuesta.isSuccessful) null else respuesta.mensajeDeError(porDefecto)
        respuesta.takeIf { it.isSuccessful }?.body()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        error = e.mensajeDeConexion()
        null
    }
}

enum class EstadoPedido(val nombre: String) {
    PENDIENTE("Recibido"),
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    val esFinal get() = this == ENTREGADO || this == CANCELADO

    fun nombrePara(esEnvio: Boolean) = if (this == LISTO) (if (esEnvio) "En camino" else "Listo para retirar") else nombre

    fun siguiente(): EstadoPedido? = if (esFinal) null else entries[ordinal + 1]

    companion object {
        /** Los pedidos antiguos usaban COMPLETADA. */
        fun de(codigo: String?): EstadoPedido =
            if (codigo == "COMPLETADA") ENTREGADO else entries.find { it.name == codigo } ?: PENDIENTE
    }
}
