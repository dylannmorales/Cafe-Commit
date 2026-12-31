package com.example.inventario.ui

import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.avisos.AvisosDePedido
import com.example.inventario.data.AppDatabase
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.mensajeDeError
import com.example.inventario.network.models.CambioEstadoRequest
import com.example.inventario.network.models.DetalleVentaRequest
import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.network.models.VentaRequest
import com.example.inventario.network.models.HorasResponse
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.utils.SessionManager
import com.example.inventario.utils.errorDeEnvio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.Response
import java.util.UUID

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
    /** Horas para retirar o despachar. Nulo mientras no se cargan. */
    var horas by mutableStateOf<HorasResponse?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    val comprando get() = Compra.enCurso
    val errorDeCompra get() = Compra.error
    /** Aumenta con cada pedido confirmado. */
    val comprasHechas get() = Compra.hechas
    /** Pedido que se está cambiando: su botón espera, para que un doble toque no lo avance dos veces. */
    var cambiando by mutableStateOf<Long?>(null)
        private set
    private var repitiendo = false
    private var cerrado = false

    override fun onCleared() {
        cerrado = true
    }

    suspend fun cargarPedidos() {
        if (!conSesion) {
            pedidos = null
            return
        }
        pedir("Error al cargar los pedidos") { if (esAdmin) api.getTodas() else api.getVentas() }
            ?.let { lista ->
                pedidos = if (esAdmin) lista.enOrdenDeEntrega() else lista.sortedByDescending { it.id }
            }
    }

    fun cargarPuntos() {
        if (!conSesion || esAdmin) puntos = null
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

    /** Devuelve false si no se pudo. Sin horas, se puede pedir igual para lo antes posible. */
    suspend fun cargarHoras(): Boolean = try {
        api.getHoras().body()?.let { horas = it } != null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    fun avanzar(pedido: VentaResponse, estado: EstadoPedido, alTerminar: (error: String?) -> Unit) =
        cambiar(pedido, "No se pudo cambiar el pedido", alTerminar) {
            api.cambiarEstado(pedido.id, CambioEstadoRequest(estado.name, pedido.estado))
        }

    fun cancelar(pedido: VentaResponse, alTerminar: (error: String?) -> Unit) =
        cambiar(pedido, "No se pudo cancelar el pedido", alTerminar) {
            api.cancelar(pedido.id).also {
                if (it.isSuccessful && !esAdmin) AvisosDePedido.dejarDeSeguir(getApplication(), pedido.id)
            }
        }

    private fun cambiar(
        pedido: VentaResponse,
        porDefecto: String,
        alTerminar: (String?) -> Unit,
        llamada: suspend () -> Response<VentaResponse>
    ) {
        if (cambiando != null) return
        cambiando = pedido.id
        viewModelScope.launch {
            pedir(porDefecto, llamada)
            val fallo = error
            // También si falló: suele ser porque el pedido avanzó y la lista quedó atrasada
            cargarPedidos()
            cambiando = null
            alTerminar(fallo)
        }
    }

    /** Sigue aunque se cambie de pantalla: si se cortara, el pedido existiría y el carrito seguiría lleno. */
    fun comprar(entrega: EntregaRequest, usarPuntos: Boolean, nota: String = "", enLinea: Boolean = false) {
        if (comprando) return
        Compra.error = when {
            sesion.getUserId() == null -> "Debes iniciar sesión para realizar una compra"
            entrega.tipo == EntregaRequest.ENVIO -> entrega.errorDeEnvio()
            else -> null
        }
        if (Compra.error != null) return
        Compra.enCurso = true
        val comprados = CarritoManager.carritoItems.value
        val solicitud = Compra.identificar(
            VentaRequest(
                comprados.map { item ->
                    DetalleVentaRequest(item.id.toLong(), item.cantidad, item.opciones.map { it.name }.ifEmpty { null })
                },
                entrega,
                usarPuntos,
                nota.trim().ifEmpty { null },
                medioPago = if (enLinea) VentaRequest.WEBPAY else null
            )
        )
        Compra.scope.launch {
            var porPagar = false
            Compra.error = try {
                val respuesta = api.registrarVenta(solicitud)
                if (respuesta.code() == 401) sesion.logout()
                // Con un error del servidor no se sabe si el pedido alcanzó a guardarse
                if (respuesta.code() < 500) Compra.sinRespuesta = null
                if (respuesta.isSuccessful) respuesta.body()?.let {
                    porPagar = it.esperaPago
                    if (porPagar) CarritoManager.porPagar = PagoPendiente(it.id, comprados)
                    else AvisosDePedido.seguir(getApplication(), it)
                }
                if (respuesta.isSuccessful) null else respuesta.mensajeDeError("No se pudo completar la compra")
            } catch (e: Exception) {
                e.mensajeDeConexion()
            }
            if (Compra.error == null && !porPagar) {
                CarritoManager.confirmar(comprados)
                Compra.hechas++
            }
            Compra.enCurso = false
            if (cerrado) {
                val aviso = Compra.error?.let { "No se confirmó tu pedido. $it" } 
                    ?: if (porPagar) "Falta pagar tu pedido. Continúa desde el carrito" else "Tu pedido quedó confirmado"
                Toast.makeText(getApplication(), aviso, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** La compra en curso, compartida entre pantallas. */
    private object Compra {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        var enCurso by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        var hechas by mutableIntStateOf(0)

        /** Última solicitud de la que no se supo el resultado. */
        var sinRespuesta: VentaRequest? = null

        /** Reintentar lo mismo usa la misma clave, así el servidor no lo registra dos veces. */
        fun identificar(solicitud: VentaRequest): VentaRequest {
            val clave = sinRespuesta?.takeIf { it.copy(clave = null) == solicitud }?.clave ?: UUID.randomUUID().toString()
            return solicitud.copy(clave = clave).also { sinRespuesta = it }
        }
    }

    /** Vuelve a poner el pedido en el carrito con los precios de hoy. Entrega los nombres que ya no están. */
    fun repetir(pedido: VentaResponse, alTerminar: (faltantes: List<String>) -> Unit) {
        if (repitiendo) return
        repitiendo = true
        viewModelScope.launch {
            val menu = productoDao.getAll().first().associateBy { it.id }
            val faltantes = mutableListOf<String>()
            pedido.detalles.orEmpty().forEach { detalle ->
                val producto = menu[detalle.idProducto?.toInt()]
                if (producto == null || producto.disponible <= 0) {
                    faltantes += detalle.nombreProducto ?: "Un producto"
                } else {
                    CarritoManager.agregarProducto(
                        producto.id, producto.nombre, producto.precio,
                        nombreDeCategoria(producto.idCategoria), producto.imagenUri,
                        Opcion.desdeCodigos(detalle.opciones).filter { it.grupo in producto.grupos }, detalle.cantidad ?: 1
                    )
                }
            }
            alTerminar(faltantes)
            repitiendo = false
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

/** Quien atiende ve primero lo que se retira antes; los terminados quedan al final, del más nuevo al más antiguo. */
fun List<VentaResponse>.enOrdenDeEntrega(): List<VentaResponse> {
    val (terminados, porEntregar) = partition { EstadoPedido.de(it.estado).esFinal }
    return porEntregar.sortedWith(compareBy({ it.horaEntrega.orEmpty() }, { it.id })) + terminados.sortedByDescending { it.id }
}

enum class EstadoPedido(val nombre: String) {
    PENDIENTE("Recibido"),
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    val esFinal get() = this == ENTREGADO || this == CANCELADO

    fun nombrePara(esEnvio: Boolean) = if (this == LISTO) (if (esEnvio) "En camino" else "Listo para retirar") else nombre

    /** El único paso que se puede deshacer. Antes de eso el cliente todavía podría cancelar. */
    fun anterior(): EstadoPedido? = if (this == LISTO) EN_PREPARACION else null

    fun siguiente(): EstadoPedido? = if (esFinal) null else entries[ordinal + 1]

    companion object {
        /** Los pedidos antiguos usaban COMPLETADA. */
        fun de(codigo: String?): EstadoPedido =
            if (codigo == "COMPLETADA") ENTREGADO else entries.find { it.name == codigo } ?: PENDIENTE
    }
}
