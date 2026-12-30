package com.example.inventario.network

import com.example.inventario.network.models.DetalleVentaResponse
import com.example.inventario.network.models.ErrorResponse
import com.example.inventario.network.models.LoginRequest
import com.example.inventario.network.models.LoginResponse
import com.example.inventario.network.models.ProductoRequest
import com.example.inventario.network.models.ProductoResponse
import com.example.inventario.network.models.RegistroRequest
import com.example.inventario.network.models.UsuarioResponse
import com.example.inventario.network.models.VentaRequest
import com.example.inventario.network.models.VentaResponse
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Responde como los microservicios, pero con datos de ejemplo guardados en memoria.
 * Solo se usa en la versión "demo", para recorrer la app sin servidor.
 * Los datos creados se pierden al cerrar la app.
 */
class DemoInterceptor : Interceptor {
    private val gson = Gson()

    private val usuarios = mutableListOf<UsuarioResponse>()
    private val productos = mutableListOf(
        ProductoResponse(1, "Café Kotlin", "Café negro inspirado en Kotlin", 2500.0, 1, 10),
        ProductoResponse(2, "Té Compiler", "Té verde que compila ideas", 2000.0, 2, 15),
        ProductoResponse(3, "Croissant Debug", "Croissant que arregla bugs", 2000.0, 4, 8),
        ProductoResponse(4, "Sandwich Function", "Sandwich que siempre retorna", 4500.0, 4, 12),
        ProductoResponse(5, "Torta Binary", "Torta de chocolate en código binario", 3500.0, 3, 5),
        ProductoResponse(6, "Cappuccino Code", "Café con espuma de código", 2800.0, 1, 20),
        ProductoResponse(7, "Latte Java", "Café con leche estilo Java", 3000.0, 1, 18),
        ProductoResponse(8, "Muffin Python", "Muffin que siempre funciona", 2200.0, 3, 7),
        ProductoResponse(9, "Mocha Merge", "Chocolate y café sin conflictos", 2700.0, 1, 20),
        ProductoResponse(10, "Brownie Backend", "Con nueces, servido desde la demo", 1800.0, 3, 15)
    )
    private val ventas = mutableListOf(
        VentaResponse(
            id = 1, idUsuario = 1, fechaVenta = "2026-12-01T10:30:00", envio = 2000.0, total = 9200.0, estado = "COMPLETADA",
            detalles = listOf(
                DetalleVentaResponse(1, 9, "Mocha Merge", 2, precioUnitario = 2700.0, subtotal = 5400.0),
                DetalleVentaResponse(2, 10, "Brownie Backend", 1, precioUnitario = 1800.0, subtotal = 1800.0)
            )
        )
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        // Espera breve para que se vean los indicadores de carga, como con un servidor real
        Thread.sleep(600)
        val request = chain.request()
        val (codigo, cuerpo) = synchronized(this) { responder(request) }
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(codigo)
            .message("Demo")
            .body((cuerpo?.let(gson::toJson) ?: "").toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun responder(request: Request): Pair<Int, Any?> {
        val ruta = request.url.encodedPath
        val id = request.url.pathSegments.last().toLongOrNull()
        return when ("${request.method} ${if (id == null) ruta else ruta.substringBeforeLast('/')}") {
            "POST /api/usuarios/registro" -> 201 to registrar(request.leer())
            "POST /api/usuarios/login" -> 200 to iniciarSesion(request.leer())
            "GET /api/productos" -> if (id == null) 200 to productos else productoPorId(id)
            "POST /api/productos" -> 201 to crearProducto(request.leer())
            "PUT /api/productos" -> actualizarProducto(id, request.leer())
            "DELETE /api/productos" -> {
                productos.removeAll { it.id == id }
                204 to null
            }
            "GET /api/ventas" -> 200 to ventas
            "POST /api/ventas" -> registrarVenta(request.leer())
            else -> 404 to null
        }
    }

    private fun registrar(datos: RegistroRequest): UsuarioResponse =
        UsuarioResponse(
            usuarios.size + 1L, datos.email, datos.nombre,
            rol = if (datos.email.startsWith("admin")) "ADMIN" else "CLIENTE"
        ).also { usuarios.add(it) }

    /** Acepta cualquier correo y contraseña. Si el correo empieza con "admin", entra como administrador. */
    private fun iniciarSesion(datos: LoginRequest): LoginResponse {
        val usuario = usuarios.find { it.email == datos.email }
            ?: registrar(RegistroRequest(datos.email, datos.email.substringBefore('@'), datos.password))
        return LoginResponse("Login exitoso", usuario, token = "demo")
    }

    private fun productoPorId(id: Long): Pair<Int, Any?> =
        productos.find { it.id == id }?.let { 200 to it } ?: (404 to null)

    /** Usa la hora como id: la app conserva los productos en el teléfono y así no se pisan al reabrirla. */
    private fun crearProducto(datos: ProductoRequest): ProductoResponse =
        datos.conId(System.currentTimeMillis() / 1000).also { productos.add(it) }

    private fun actualizarProducto(id: Long?, datos: ProductoRequest): Pair<Int, Any?> {
        val posicion = productos.indexOfFirst { it.id == id }
        if (posicion < 0) return 404 to null
        productos[posicion] = datos.conId(productos[posicion].id)
        return 200 to productos[posicion]
    }

    /** Las mismas reglas del servidor: descuenta el stock, usa el precio del menú y suma el envío. */
    private fun registrarVenta(datos: VentaRequest): Pair<Int, Any?> {
        datos.detalles.forEach { d ->
            val producto = productos.find { it.id == d.idProducto }
                ?: return 409 to ErrorResponse("Un producto del carrito ya no existe")
            val stock = producto.stock ?: 0
            if (stock < d.cantidad) {
                return 409 to ErrorResponse("No hay stock suficiente de ${producto.nombre}. Quedan $stock")
            }
        }
        val detalles = datos.detalles.mapIndexed { i, d ->
            val posicion = productos.indexOfFirst { it.id == d.idProducto }
            val producto = productos[posicion]
            productos[posicion] = producto.copy(stock = (producto.stock ?: 0) - d.cantidad)
            DetalleVentaResponse(
                id = i + 1L,
                idProducto = producto.id,
                nombreProducto = producto.nombre,
                cantidad = d.cantidad,
                precioUnitario = producto.precio,
                subtotal = producto.precio * d.cantidad
            )
        }
        val subtotal = detalles.sumOf { it.subtotal ?: 0.0 }
        val envio = if (subtotal > 10000) 0.0 else 2000.0
        val venta = VentaResponse(
            id = ventas.size + 1L,
            idUsuario = 1,
            fechaVenta = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()),
            envio = envio,
            total = subtotal + envio,
            estado = "PENDIENTE",
            detalles = detalles
        )
        ventas.add(venta)
        return 201 to venta
    }

    private fun ProductoRequest.conId(id: Long) =
        ProductoResponse(id, nombre, descripcion, precio, idCategoria, stock, imagenUri)

    private inline fun <reified T> Request.leer(): T {
        val buffer = Buffer()
        body?.writeTo(buffer)
        return gson.fromJson(buffer.readUtf8(), T::class.java)
    }
}
