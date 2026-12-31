package com.example.inventario.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inventario.data.AppDatabase
import com.example.inventario.data.CATEGORIAS
import com.example.inventario.data.entities.Producto
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.mensajeDeError
import com.example.inventario.network.models.AgotadoRequest
import com.example.inventario.network.models.ProductoRequest
import com.example.inventario.network.models.ProductoResponse
import com.example.inventario.network.prepararFoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.Normalizer

fun nombreDeCategoria(idCategoria: Int): String = CATEGORIAS.getOrElse(idCategoria - 1) { "Otros" }

/** Para buscar "cafe" y encontrar "Café". */
fun String.sinTildes(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

/** Cómo va la descarga del menú. Con [FALLO] se sigue mostrando la copia guardada en el teléfono. */
enum class EstadoMenu { CARGANDO, LISTO, FALLO }

class ProductoViewModel(app: Application): AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).productoDao()

    /** Parte con el último menú leído, para que cada pantalla se dibuje completa desde el primer cuadro. */
    val productos = dao.getAll()
        .onEach { ultimoMenu = it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), ultimoMenu)

    private val _estadoMenu = MutableStateFlow(EstadoMenu.CARGANDO)
    val estadoMenu = _estadoMenu.asStateFlow()

    init {
        cargarProductosDelServidor()
    }

    fun cargarProductosDelServidor() {
        _estadoMenu.value = EstadoMenu.CARGANDO
        viewModelScope.launch {
            _estadoMenu.value = try {
                val menu = RetrofitClient.productoApiService.getProductos().body()
                if (menu == null) {
                    EstadoMenu.FALLO
                } else {
                    dao.quitarAusentes(menu.map { it.id.toInt() })
                    menu.forEach { dao.upsert(it.aLocal()) }
                    EstadoMenu.LISTO
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                EstadoMenu.FALLO
            }
        }
    }

    /**
     * Crea el producto o, si [id] ya existe en el servidor, lo cambia. Si se eligió una [foto] del teléfono,
     * la sube antes. [alTerminar] recibe el error, si hubo.
     */
    fun guardar(id: Int?, datos: ProductoRequest, foto: Uri?, alTerminar: (error: String?) -> Unit) = cambiar(alTerminar) {
        val api = RetrofitClient.productoApiService
        var producto = datos
        if (foto != null) {
            val jpeg = prepararFoto(getApplication(), foto) ?: return@cambiar "No se pudo leer la foto. Elige otra."
            val subida = api.subirFoto(jpeg.toRequestBody("image/jpeg".toMediaType()))
            val imagenUri = subida.body()?.imagenUri ?: return@cambiar subida.mensajeDeError("No se pudo subir la foto")
            producto = datos.copy(imagenUri = imagenUri)
        }
        val respuesta = if (id != null && id > 0) api.actualizarProducto(id.toLong(), producto) else api.crearProducto(producto)
        val guardado = respuesta.body()
        if (!respuesta.isSuccessful || guardado == null) {
            respuesta.mensajeDeError("No se pudo guardar el producto")
        } else {
            // Una versión anterior guardaba sin conexión con un id negativo
            if (id != null && id < 0) dao.deleteById(id)
            dao.upsert(guardado.aLocal())
            null
        }
    }

    fun marcarAgotado(id: Int, agotado: Boolean, alTerminar: (error: String?) -> Unit) = cambiar(alTerminar) {
        val respuesta = RetrofitClient.productoApiService.marcarAgotado(id.toLong(), AgotadoRequest(agotado))
        respuesta.body()?.let { dao.upsert(it.aLocal()); null } ?: respuesta.mensajeDeError("No se pudo cambiar el producto")
    }

    fun eliminar(id: Int, alTerminar: (error: String?) -> Unit) = cambiar(alTerminar) {
        val respuesta = if (id > 0) RetrofitClient.productoApiService.eliminarProducto(id.toLong()) else null
        if (respuesta != null && !respuesta.isSuccessful) {
            respuesta.mensajeDeError("No se pudo eliminar el producto")
        } else {
            dao.deleteById(id)
            null
        }
    }

    private fun cambiar(alTerminar: (String?) -> Unit, cambio: suspend () -> String?) {
        viewModelScope.launch {
            alTerminar(
                try {
                    cambio()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.mensajeDeConexion()
                }
            )
        }
    }

    private fun ProductoResponse.aLocal() = Producto(
        id = id.toInt(),
        nombre = nombre,
        descripcion = descripcion ?: "",
        precio = precio,
        stock = stock ?: 0,
        idCategoria = idCategoria ?: 1,
        imagenUri = imagenUri,
        agotado = agotado == true,
        opciones = opciones.orEmpty().joinToString(",")
    )

    private companion object {
        /** Cada pantalla crea su propio ViewModel; esto es lo que comparten. */
        @Volatile
        var ultimoMenu = emptyList<Producto>()
    }
}
