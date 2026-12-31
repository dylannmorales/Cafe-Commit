package com.example.inventario.network

import com.example.inventario.network.models.*
import com.example.inventario.ui.Cobro
import com.example.inventario.ui.EstadoPedido
import com.example.inventario.ui.GrupoOpcion
import com.example.inventario.ui.Horario
import com.example.inventario.ui.Opcion
import com.example.inventario.ui.comoTexto
import com.example.inventario.ui.esBebida
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.ui.precio
import com.example.inventario.ui.sinTildes
import com.example.inventario.utils.error
import com.example.inventario.utils.errorDeClave
import com.example.inventario.utils.errorDeCorreo
import com.example.inventario.utils.LARGO_NOTA
import com.example.inventario.utils.errorDeEnvio
import com.example.inventario.utils.errorDeNombre
import com.example.inventario.utils.soloCelular
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

private fun hoy() = Horario.ahora().comoTexto().take(10)

/**
 * Responde como los microservicios, pero con datos de ejemplo guardados en el teléfono.
 * Solo se usa en la versión "demo", para recorrer la app sin servidor.
 */
class DemoInterceptor : Interceptor {
    companion object {
        val CLIENTE = LoginRequest("cliente@example.com", "cafe123")
        val ADMIN = LoginRequest("admin@example.com", "cafe123")

        /** Dónde se guardan los datos. Sin archivo, se pierden al cerrar la app. */
        var archivo: File? = null

        /** Sin nadie que prepare los pedidos, en la demo avanzan solos hasta quedar listos. */
        private const val SEGUNDOS_EN_PREPARACION = 60
        private const val SEGUNDOS_LISTO = 120

        /** El mismo plazo del servidor para terminar un pago. */
        private const val SEGUNDOS_PARA_PAGAR = 16 * 60

        private val CUENTAS_DE_EJEMPLO = listOf(
            UsuarioResponse(null, "valentina@example.com", "Valentina Rojas", ROL_CLIENTE, true, "2026-10-05T09:12:00"),
            UsuarioResponse(null, "diego@example.com", "Diego Fuentes", ROL_CLIENTE, true, "2026-11-18T17:40:00"),
            UsuarioResponse(null, "ignacia@example.com", "Ignacia Pérez", ROL_CLIENTE, false, "2026-12-02T13:05:00")
        )

        private const val TAMANO_MAXIMO_FOTO = 2 * 1024 * 1024
        private const val FORMATO_FECHA = "yyyy-MM-dd'T'HH:mm:ss"
    }

    private data class Cuenta(val usuario: UsuarioResponse, val clave: String)

    private data class Datos(
        val menu: Int = MENU_DEMO_VERSION,
        val cuentas: List<Cuenta> = emptyList(),
        val productos: List<ProductoResponse> = MENU_DEMO,
        val ventas: List<VentaResponse> = emptyList(),
        /** Pedidos que movió el administrador: esos ya no avanzan solos. */
        val atendidas: Set<Long> = emptySet(),
        /** Día en que se marcó agotado cada producto. Al día siguiente vuelve a estar disponible. */
        val agotados: Map<Long, String> = emptyMap()
    ) {
        /** Lo que falta pagar, o no se pagó, no es un pedido. */
        val pedidos get() = ventas.filter { !it.esperaPago && !it.noPagada }
        fun estaAgotado(id: Long?) = agotados[id] == hoy()
        fun menuDeHoy() = productos.map { it.copy(agotado = estaAgotado(it.id)) }
    }

    private data class Codigo(val email: String, val valor: String, val creado: Long, val intentos: Int = 0)

    private val gson = Gson()

    private var codigo: Codigo? = null

    private var datos: Datos? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        // Espera breve para que se vean los indicadores de carga, como con un servidor real
        Thread.sleep(300)
        val request = chain.request()
        if (request.url.encodedPath.startsWith(RUTA_FOTOS)) return enviarFoto(request)
        val (codigo, cuerpo) = synchronized(this) {
            val actuales = datos ?: leerDatos().also { datos = it }
            responder(request, vencerPagos(actuales))
        }
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(codigo)
            .message("Demo")
            .body((cuerpo?.let(gson::toJson) ?: "").toResponseBody("application/json".toMediaType()))
            .build()
    }

    /** Las fotos que sube el administrador quedan en el teléfono, junto a los demás datos. */
    private fun carpetaFotos(): File? = archivo?.resolveSibling("fotos")

    private fun enviarFoto(request: Request): Response {
        val foto = carpetaFotos()?.resolve(request.url.pathSegments.last())?.takeIf { it.isFile }
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(if (foto == null) 404 else 200)
            .message("Demo")
            .body((foto?.readBytes() ?: ByteArray(0)).toResponseBody("image/jpeg".toMediaType()))
            .build()
    }

    private fun subirFoto(request: Request): Pair<Int, Any?> {
        val contenido = Buffer().also { request.body?.writeTo(it) }.readByteArray()
        if (contenido.size > TAMANO_MAXIMO_FOTO) return 400 to ErrorResponse("La foto no puede pesar más de 2 MB")
        if (contenido.take(3) != listOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())) {
            return 400 to ErrorResponse("La foto debe ser una imagen JPEG")
        }
        val carpeta = carpetaFotos() ?: return 503 to ErrorResponse("La demo no puede guardar fotos")
        carpeta.mkdirs()
        val foto = carpeta.resolve("${UUID.randomUUID()}.jpg")
        foto.writeBytes(contenido)
        return 201 to FotoResponse(RUTA_FOTOS + foto.name)
    }

    private fun borrarFotosSinUso(productos: List<ProductoResponse>) {
        val enUso = productos.mapNotNull { it.imagenUri?.substringAfterLast('/') }.toSet()
        carpetaFotos()?.listFiles()?.filter { it.name !in enUso }?.forEach { it.delete() }
    }

    private fun leerDatos(): Datos {
        val guardados = try {
            archivo?.takeIf { it.exists() }?.let { gson.fromJson(it.readText(), Datos::class.java) }
        } catch (e: Exception) {
            null
        }
        return when {
            guardados == null -> Datos(cuentas = listOf(clienteDePrueba(), adminDePrueba()))
            // Una versión nueva de la app puede traer otro menú
            guardados.menu != MENU_DEMO_VERSION -> guardados.copy(menu = MENU_DEMO_VERSION, productos = MENU_DEMO)
            else -> guardados
        }.conCuentasDeEjemplo()
    }

    private fun clienteDePrueba() =
        Cuenta(UsuarioResponse(1, CLIENTE.email, "Camila Demo", ROL_CLIENTE), cifrar(CLIENTE))

    private fun adminDePrueba() =
        Cuenta(UsuarioResponse(2, ADMIN.email, "Administración", ROL_ADMIN), cifrar(ADMIN))

    /** Para que la lista de usuarios tenga a quién gestionar. Nadie puede entrar con ellas: no tienen contraseña. */
    private fun Datos.conCuentasDeEjemplo(): Datos {
        val nuevas = CUENTAS_DE_EJEMPLO.filter { ejemplo -> cuentas.none { it.usuario.email.equals(ejemplo.email, true) } }
        val ultimoId = cuentas.maxOf { it.usuario.id ?: 0 }
        return copy(cuentas = cuentas + nuevas.mapIndexed { i, usuario -> Cuenta(usuario.copy(id = ultimoId + 1 + i), "") })
    }

    private fun guardar(nuevos: Datos) {
        if (nuevos.productos != datos?.productos) borrarFotosSinUso(nuevos.productos)
        datos = nuevos
        archivo?.writeText(gson.toJson(nuevos))
    }

    private fun responder(request: Request, d: Datos): Pair<Int, Any?> {
        val ruta = request.url.encodedPath
        val id = request.url.pathSegments.firstNotNullOfOrNull { it.toLongOrNull() }
        val usuario = request.header("Authorization")?.removePrefix("Bearer demo-")?.toLongOrNull()
            ?.let { idSesion -> d.cuentas.find { it.usuario.id == idSesion }?.usuario }
            ?.takeIf { it.estaActiva }
        val esAdmin = usuario?.esAdmin == true
        val accion = "${request.method} ${ruta.replace("/$id", "/{id}")}"

        when (accion) {
            "POST /api/usuarios/salir" -> return 204 to null
            "POST /api/usuarios/registro" -> return registrar(request.leer(), d)
            "POST /api/usuarios/login" -> return iniciarSesion(request.leer(), d)
            "POST /api/usuarios/recuperar" -> return pedirCodigo(request.leer(), d)
            "POST /api/usuarios/restablecer" -> return restablecer(request.leer(), d)
            "GET /api/productos" -> return 200 to d.menuDeHoy()
            "GET /api/productos/{id}" -> return d.menuDeHoy().find { it.id == id }?.let { 200 to it } ?: (404 to null)
            "GET /api/ventas/horas" -> return 200 to horas()
        }
        if (usuario == null) return 401 to ErrorResponse("Debes iniciar sesión")
        when (accion) {
            "POST /api/usuarios/eliminar" -> return eliminarCuenta(request.leer(), usuario, d)
            "GET /api/ventas" -> return 200 to d.pedidos.filter { it.idUsuario == usuario.id }.map(::alDia)
            "GET /api/ventas/puntos" -> return 200 to PuntosResponse(puntosDe(usuario.id, d))
            "POST /api/ventas/{id}/cancelar" -> return cancelar(id, usuario, esAdmin, d)
            "GET /api/ventas/{id}" -> return d.ventas.find { it.id == id && it.idUsuario == usuario.id }
                ?.let { 200 to alDia(it) } ?: (404 to null)
            "POST /api/ventas/{id}/pago/abandonar" -> return terminarPago(id, usuario, PagoResponse.ANULADO, d)
            "POST /api/ventas/{id}/pago/simular" -> {
                val aprobado = request.url.queryParameter("aprobado") == "true"
                return terminarPago(id, usuario, if (aprobado) PagoResponse.PAGADO else PagoResponse.RECHAZADO, d)
            }
            "POST /api/ventas" -> return registrarVenta(request.leer(), usuario, d)
        }
        if (!esAdmin) return 403 to ErrorResponse("Solo un administrador puede hacer este cambio")
        return when (accion) {
            "GET /api/usuarios" -> 200 to d.cuentas.map { it.usuario.copy(activo = it.usuario.estaActiva) }
                .sortedWith(compareBy({ it.nombre.sinTildes() }, { it.id }))
            "PUT /api/usuarios/{id}/rol" -> {
                val rol = request.leer<CambioRolRequest>().rol
                if (rol != ROL_ADMIN && rol != ROL_CLIENTE) return 400 to ErrorResponse("Falta el rol")
                cambiarUsuario(id, usuario, d) { it.copy(rol = rol) }
            }
            "PUT /api/usuarios/{id}/activo" -> {
                val activo = request.leer<CambioActivoRequest>().activo
                cambiarUsuario(id, usuario, d) { it.copy(activo = activo) }
            }
            "GET /api/ventas/todas" -> 200 to d.pedidos.map(::alDia)
            "PUT /api/ventas/{id}/estado" -> cambiarEstado(id, request.leer(), d)
            "POST /api/productos/fotos" -> subirFoto(request)
            "POST /api/productos" -> crearProducto(request.leer(), d)
            "PUT /api/productos/{id}" -> actualizarProducto(id, request.leer(), d)
            "PUT /api/productos/{id}/agotado" -> marcarAgotado(id, request.leer(), d)
            "DELETE /api/productos/{id}" -> {
                if (d.productos.none { it.id == id }) return 404 to ErrorResponse("Producto no encontrado")
                guardar(d.copy(productos = d.productos.filter { it.id != id }))
                204 to null
            }
            else -> 404 to null
        }
    }

    /** Como nadie cambia su propia cuenta, siempre queda al menos un administrador. */
    private fun cambiarUsuario(
        id: Long?, administrador: UsuarioResponse, d: Datos, cambio: (UsuarioResponse) -> UsuarioResponse
    ): Pair<Int, Any?> {
        if (id == administrador.id) {
            return 409 to ErrorResponse("No puedes cambiar tu propia cuenta. Pídeselo a otro administrador")
        }
        val actual = d.cuentas.find { it.usuario.id == id } ?: return 404 to ErrorResponse("Usuario no encontrado")
        val cambiado = cambio(actual.usuario)
        guardar(d.copy(cuentas = d.cuentas.map { if (it.usuario.id == id) it.copy(usuario = cambiado) else it }))
        return 200 to cambiado
    }

    private fun crearProducto(solicitud: ProductoRequest, d: Datos): Pair<Int, Any?> {
        errorDeProducto(solicitud, null, d)?.let { return 400 to ErrorResponse(it) }
        // La hora como id: así no se pisa con los productos del menú
        val nuevo = solicitud.conId(System.currentTimeMillis() / 1000)
        guardar(d.copy(productos = d.productos + nuevo))
        return 201 to nuevo
    }

    private fun actualizarProducto(id: Long?, solicitud: ProductoRequest, d: Datos): Pair<Int, Any?> {
        val actual = d.productos.find { it.id == id } ?: return 404 to ErrorResponse("Producto no encontrado")
        errorDeProducto(solicitud, actual, d)?.let { return 400 to ErrorResponse(it) }
        // Como el servidor: se aplica la diferencia, para no borrar lo vendido mientras se editaba
        val stock = solicitud.stockAnterior?.let { (actual.stock ?: 0) + solicitud.stock - it } ?: solicitud.stock
        if (stock < 0) return 400 to ErrorResponse("Se vendieron unidades mientras editabas. Quedan ${actual.stock}")
        val cambiado = solicitud.copy(stock = stock).conId(actual.id)
        guardar(d.copy(productos = d.productos.map { if (it.id == id) cambiado else it }))
        return 200 to cambiado
    }

    private fun marcarAgotado(id: Long?, cambio: AgotadoRequest, d: Datos): Pair<Int, Any?> {
        val producto = d.productos.find { it.id == id } ?: return 404 to ErrorResponse("Producto no encontrado")
        guardar(d.copy(agotados = if (cambio.agotado) d.agotados + (producto.id to hoy()) else d.agotados - producto.id))
        return 200 to producto.copy(agotado = cambio.agotado)
    }

    private fun horas(): HorasResponse {
        val ahora = Horario.ahora()
        return HorasResponse(
            ahora.comoTexto(), Horario.estaAbierto(ahora), Horario.horasDisponibles(ahora).map { it.comoTexto() }
        )
    }

    private fun errorDeProducto(solicitud: ProductoRequest, actual: ProductoResponse?, d: Datos): String? {
        solicitud.error()?.let { return it }
        val nombre = solicitud.nombre.trim()
        val repetido = !nombre.equals(actual?.nombre, ignoreCase = true) &&
            d.productos.any { it.nombre.equals(nombre, ignoreCase = true) }
        return if (repetido) "Ya existe un producto con ese nombre" else null
    }

    private fun registrar(recibida: RegistroRequest, d: Datos): Pair<Int, Any?> {
        val solicitud = recibida.copy(email = recibida.email.trim(), nombre = recibida.nombre.trim())
        val error = errorDeCorreo(solicitud.email) ?: errorDeNombre(solicitud.nombre) ?: errorDeClave(solicitud.password)
        if (error != null) return 400 to ErrorResponse(error)
        if (d.cuentas.any { it.usuario.email.equals(solicitud.email, ignoreCase = true) }) {
            return 400 to ErrorResponse("El email ya está registrado")
        }
        val usuario = UsuarioResponse(
            d.cuentas.maxOf { it.usuario.id ?: 0 } + 1, solicitud.email, solicitud.nombre, ROL_CLIENTE,
            activo = true, fechaRegistro = Horario.ahora().comoTexto()
        )
        val cuenta = Cuenta(usuario, cifrar(LoginRequest(solicitud.email, solicitud.password)))
        guardar(d.copy(cuentas = d.cuentas + cuenta))
        return 201 to usuario
    }

    private fun iniciarSesion(solicitud: LoginRequest, d: Datos): Pair<Int, Any?> {
        val cuenta = d.cuentas.find { it.usuario.email.equals(solicitud.email, ignoreCase = true) }
        // Los botones "Probar como..." siguen funcionando aunque se cambie la contraseña de esa cuenta
        val esDePrueba = solicitud == CLIENTE || solicitud == ADMIN
        if (cuenta == null || (!esDePrueba && cuenta.clave != cifrar(solicitud))) {
            return 401 to ErrorResponse("Correo o contraseña incorrectos")
        }
        if (!cuenta.usuario.estaActiva) {
            return 403 to ErrorResponse("Tu cuenta está desactivada. Habla con el local para volver a usarla")
        }
        return 200 to LoginResponse("Login exitoso", cuenta.usuario, token = "demo-${cuenta.usuario.id}")
    }

    /** La demo no envía correos: muestra el código en la pantalla. */
    private fun pedirCodigo(solicitud: RecuperarRequest, d: Datos): Pair<Int, Any?> {
        errorDeCorreo(solicitud.email)?.let { return 400 to ErrorResponse(it) }
        val cuenta = d.cuentas.find { it.usuario.email.equals(solicitud.email, ignoreCase = true) && it.usuario.estaActiva }
            ?: return 200 to MensajeResponse("Si ese correo tiene una cuenta, te enviamos un código de 6 dígitos.")
        val nuevo = Codigo(cuenta.usuario.email, "%06d".format(SecureRandom().nextInt(1_000_000)), System.currentTimeMillis())
        codigo = nuevo
        return 200 to MensajeResponse("Esta demo no envía correos. Tu código es ${nuevo.valor}")
    }

    private fun restablecer(solicitud: RestablecerRequest, d: Datos): Pair<Int, Any?> {
        errorDeClave(solicitud.password)?.let { return 400 to ErrorResponse(it) }
        val vigente = codigo?.takeIf {
            it.email.equals(solicitud.email, ignoreCase = true) && it.intentos < 5 &&
                System.currentTimeMillis() - it.creado < 15 * 60_000
        }
        if (vigente == null || vigente.valor != solicitud.codigo) {
            codigo = vigente?.copy(intentos = vigente.intentos + 1)
            return 400 to ErrorResponse("El código no es correcto o ya venció")
        }
        codigo = null
        val clave = cifrar(LoginRequest(vigente.email, solicitud.password))
        guardar(d.copy(cuentas = d.cuentas.map { if (it.usuario.email == vigente.email) it.copy(clave = clave) else it }))
        return 200 to MensajeResponse("Tu contraseña cambió")
    }

    private fun eliminarCuenta(solicitud: EliminarCuentaRequest, usuario: UsuarioResponse, d: Datos): Pair<Int, Any?> {
        val cuenta = d.cuentas.first { it.usuario.id == usuario.id }
        if (cuenta.clave != cifrar(LoginRequest(usuario.email, solicitud.password))) {
            return 403 to ErrorResponse("La contraseña no es correcta")
        }
        if (usuario.esAdmin && d.cuentas.count { it.usuario.esAdmin && it.usuario.estaActiva } <= 1) {
            return 409 to ErrorResponse("Eres la única cuenta administradora. Nombra otra antes de eliminar esta")
        }
        // El servidor también espera la entrega, pero en la demo nadie entrega los pedidos listos
        val enCurso = d.ventas.any { !it.noPagada && it.idUsuario == usuario.id && EstadoPedido.de(alDia(it).estado) < EstadoPedido.LISTO }
        if (enCurso) return 409 to ErrorResponse("Tienes un pedido en curso. Cancélalo o espera a que se entregue")
        val otras = d.cuentas.filter { it.usuario.id != usuario.id }
        guardar(d.copy(
            // Los botones "Probar como..." deben seguir funcionando, así que esas cuentas vuelven a empezar
            cuentas = when (usuario.email) {
                CLIENTE.email -> otras + clienteDePrueba()
                ADMIN.email -> otras + adminDePrueba()
                else -> otras
            },
            ventas = d.ventas.map { if (it.idUsuario == usuario.id) it.sinDatosPersonales() else it }
        ))
        return 204 to null
    }

    private fun VentaResponse.sinDatosPersonales() =
        copy(idUsuario = 0, direccion = null, comuna = null, telefono = null, nombreCliente = null, nota = null, pago = pago?.copy(tarjeta = null))

    /** Suficiente para una demo local; el servidor real usa BCrypt. */
    private fun cifrar(datos: LoginRequest): String =
        MessageDigest.getInstance("SHA-256")
            .digest("${datos.email.lowercase()}:${datos.password}".toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun puntosDe(idUsuario: Long?, d: Datos): Int =
        d.ventas.filter { it.idUsuario == idUsuario && !it.noPagada }.map(::alDia).sumOf {
            when (EstadoPedido.de(it.estado)) {
                EstadoPedido.CANCELADO -> 0
                // Se ganan al empezar a prepararlo, cuando el cliente ya no lo puede cancelar
                EstadoPedido.PENDIENTE -> -(it.puntosUsados ?: 0)
                else -> (it.puntosGanados ?: 0) - (it.puntosUsados ?: 0)
            }
        }.coerceAtLeast(0)

    private fun errorDeVenta(solicitud: VentaRequest, d: Datos): String? {
        if (solicitud.detalles.isEmpty()) return "La venta debe tener al menos un detalle"
        solicitud.detalles.forEach { linea ->
            if (linea.cantidad <= 0) return "Cada detalle debe tener producto y una cantidad mayor que cero"
            val opciones = Opcion.desdeCodigos(linea.opciones)
            if (opciones.size != linea.opciones.orEmpty().size || !Opcion.combinacionValida(opciones)) {
                return "Las opciones elegidas no se pueden combinar"
            }
            val producto = d.productos.find { it.id == linea.idProducto }
            if (producto != null && opciones.any { it.grupo.name !in producto.gruposAdmitidos() }) {
                return "${producto.nombre} no admite esas opciones"
            }
        }
        if (solicitud.nota.orEmpty().trim().length > LARGO_NOTA) return "La nota admite hasta $LARGO_NOTA caracteres"
        val entrega = solicitud.entrega
        val error = when (entrega?.tipo) {
            EntregaRequest.ENVIO -> entrega.errorDeEnvio()
            EntregaRequest.RETIRO -> null
            else -> "Elige retiro en el local o envío"
        }
        return error ?: "Esa hora ya no está disponible. Elige otra"
            .takeIf { entrega?.hora != null && entrega.hora !in horas().horas }
    }

    private fun ProductoResponse.gruposAdmitidos(): List<String> =
        opciones ?: GrupoOpcion.porDefecto(nombreDeCategoria(idCategoria ?: 0)).map { it.name }

    /** Las mismas reglas del servidor: stock, precio del menú, opciones, entrega y puntos. */
    private fun registrarVenta(solicitud: VentaRequest, usuario: UsuarioResponse, d: Datos): Pair<Int, Any?> {
        errorDeVenta(solicitud, d)?.let { return 400 to ErrorResponse(it) }
        val usarPuntos = solicitud.usarPuntos == true
        if (usarPuntos && puntosDe(usuario.id, d) < Cobro.PUNTOS_POR_CANJE) {
            return 400 to ErrorResponse("No tienes puntos suficientes")
        }
        val pedidas = solicitud.detalles.groupBy { it.idProducto }.mapValues { (_, l) -> l.sumOf { it.cantidad } }
        pedidas.forEach { (idProducto, cantidad) ->
            val producto = d.productos.find { it.id == idProducto }
                ?: return 409 to ErrorResponse("Un producto del carrito ya no existe")
            if (d.estaAgotado(idProducto)) {
                return 409 to ErrorResponse("${producto.nombre} se agotó por hoy. Quítalo del carrito para continuar")
            }
            val stock = producto.stock ?: 0
            if (stock < cantidad) {
                return 409 to ErrorResponse("No hay stock suficiente de ${producto.nombre}. Quedan $stock")
            }
        }
        val detalles = solicitud.detalles.mapIndexed { i, linea ->
            val producto = d.productos.first { it.id == linea.idProducto }
            val precio = producto.precio + Opcion.desdeCodigos(linea.opciones).precio()
            DetalleVentaResponse(
                id = i + 1L,
                idProducto = producto.id,
                nombreProducto = producto.nombre,
                opciones = linea.opciones,
                cantidad = linea.cantidad,
                precioUnitario = precio,
                subtotal = precio * linea.cantidad
            )
        }
        val entrega = solicitud.entrega ?: return 400 to ErrorResponse("Elige retiro en el local o envío")
        val esEnvio = entrega.tipo == EntregaRequest.ENVIO
        val cobro = Cobro.calcular(
            detalles.sumOf { it.subtotal ?: 0.0 }, !esEnvio, usarPuntos
        )
        val enLinea = solicitud.medioPago == VentaRequest.WEBPAY
        if (enLinea && cobro.total < Cobro.PAGO_MINIMO) return 400 to ErrorResponse(Cobro.ERROR_PAGO_MINIMO)
        val venta = VentaResponse(
            id = (d.ventas.maxOfOrNull { it.id } ?: 0L) + 1L,
            idUsuario = usuario.id ?: 0,
            fechaVenta = Horario.ahora().comoTexto(),
            envio = cobro.envio,
            total = cobro.total,
            estado = if (enLinea) VentaResponse.POR_PAGAR else EstadoPedido.PENDIENTE.name,
            tipoEntrega = entrega.tipo,
            horaEntrega = entrega.hora ?: horas().horas.first(),
            direccion = entrega.direccion?.trim().takeIf { esEnvio },
            comuna = entrega.comuna.takeIf { esEnvio },
            telefono = entrega.telefono?.let(::soloCelular).takeIf { esEnvio },
            nombreCliente = usuario.nombre,
            nota = solicitud.nota?.trim()?.ifEmpty { null },
            descuento = cobro.descuento,
            puntosGanados = cobro.puntosGanados,
            puntosUsados = if (usarPuntos) Cobro.PUNTOS_POR_CANJE else null,
            detalles = detalles,
            pago = if (enLinea) PagoResponse(PagoResponse.INICIADO, prueba = true) else null
        )
        guardar(d.copy(
            productos = d.productos.map { it.copy(stock = (it.stock ?: 0) - (pedidas[it.id] ?: 0)) },
            ventas = d.ventas + venta
        ))
        return 201 to venta
    }

    private fun cambiarEstado(id: Long?, cambio: CambioEstadoRequest, d: Datos): Pair<Int, Any?> {
        if (EstadoPedido.entries.none { it.name == cambio.estado } || cambio.estado == EstadoPedido.CANCELADO.name) {
            return 400 to ErrorResponse("Falta el estado. Para cancelar, usa /cancelar")
        }
        val venta = d.ventas.find { it.id == id } ?: return 404 to null
        if (venta.esperaPago || venta.noPagada) return 409 to ErrorResponse("Este pedido no está pagado")
        val actual = EstadoPedido.de(alDia(venta).estado)
        val nuevo = EstadoPedido.de(cambio.estado)
        val vigente = cambio.desde == null || EstadoPedido.de(cambio.desde) == actual
        val deshace = cambio.desde != null && nuevo == actual.anterior()
        if (!vigente || actual.esFinal || !(nuevo > actual || deshace)) {
            return 409 to ErrorResponse("El pedido ya cambió. Revisa su estado actual")
        }
        val cambiada = venta.copy(estado = cambio.estado)
        guardar(d.copy(
            ventas = d.ventas.map { if (it.id == id) cambiada else it },
            atendidas = d.atendidas + cambiada.id
        ))
        return 200 to cambiada
    }

    private fun cancelar(id: Long?, usuario: UsuarioResponse, esAdmin: Boolean, d: Datos): Pair<Int, Any?> {
        val venta = d.ventas.find { it.id == id && (esAdmin || it.idUsuario == usuario.id) }
            ?: return 404 to ErrorResponse("Pedido no encontrado")
        if (venta.esperaPago || venta.noPagada) return 409 to ErrorResponse("Este pedido no está pagado")
        val actual = EstadoPedido.de(alDia(venta).estado)
        if (actual.esFinal) return 409 to ErrorResponse("El pedido ya cambió. Revisa su estado actual")
        if (!esAdmin && actual != EstadoPedido.PENDIENTE) {
            return 409 to ErrorResponse("Ya estamos preparando tu pedido, así que no se puede cancelar")
        }
        val cancelada = venta.copy(
            estado = EstadoPedido.CANCELADO.name, pago = venta.pago?.copy(estado = PagoResponse.DEVUELTO)
        )
        guardar(d.cerrar(cancelada))
        return 200 to cancelada
    }

    /** Reemplaza la venta y devuelve su stock. */
    private fun Datos.cerrar(venta: VentaResponse): Datos {
        val devueltas = venta.detalles.orEmpty().groupBy { it.idProducto }
            .mapValues { (_, l) -> l.sumOf { it.cantidad ?: 0 } }
        return copy(
            productos = productos.map { it.copy(stock = (it.stock ?: 0) + (devueltas[it.id] ?: 0)) },
            ventas = ventas.map { if (it.id == venta.id) venta else it }
        )
    }

    /** Hace de Transbank: decide cómo termina el pago. Si ya había terminado, no cambia nada. */
    private fun terminarPago(id: Long?, usuario: UsuarioResponse, resultado: String, d: Datos): Pair<Int, Any?> {
        val venta = d.ventas.find { it.id == id && it.idUsuario == usuario.id }
            ?: return 404 to ErrorResponse("Pago no encontrado")
        if (!venta.esperaPago) return 200 to alDia(venta)
        if (resultado != PagoResponse.PAGADO) {
            val cerrada = venta.sinPagar(resultado)
            guardar(d.cerrar(cerrada))
            return 200 to cerrada
        }
        val pagada = venta.copy(
            estado = EstadoPedido.PENDIENTE.name,
            fechaVenta = Horario.ahora().comoTexto(),
            pago = PagoResponse(resultado, tarjeta = "6623", autorizacion = "1213", prueba = true)
        )
        guardar(d.copy(ventas = d.ventas.map { if (it.id == id) pagada else it }))
        return 200 to pagada
    }

    private fun VentaResponse.sinPagar(motivo: String) =
        copy(estado = VentaResponse.NO_PAGADO, pago = pago?.copy(estado = motivo))

    private fun vencerPagos(d: Datos): Datos {
        val vencidas = d.ventas.filter { it.esperaPago && (segundosDesde(it) ?: 0) >= SEGUNDOS_PARA_PAGAR }
        if (vencidas.isEmpty()) return d
        return vencidas.fold(d) { datos, venta -> datos.cerrar(venta.sinPagar(PagoResponse.VENCIDO)) }.also(::guardar)
    }

    private fun segundosDesde(venta: VentaResponse): Long? =
        venta.fechaVenta?.let { formato().parse(it) }?.time?.let { (System.currentTimeMillis() - it) / 1000 }

    private fun alDia(venta: VentaResponse): VentaResponse {
        if (venta.esperaPago || venta.noPagada) return venta
        if (EstadoPedido.de(venta.estado).esFinal || datos?.atendidas?.contains(venta.id) == true) return venta
        val segundos = segundosDesde(venta) ?: return venta
        val automatico = when {
            segundos >= SEGUNDOS_LISTO -> EstadoPedido.LISTO
            segundos >= SEGUNDOS_EN_PREPARACION -> EstadoPedido.EN_PREPARACION
            else -> EstadoPedido.PENDIENTE
        }
        return venta.copy(estado = maxOf(automatico, EstadoPedido.de(venta.estado)).name)
    }

    private fun formato() = SimpleDateFormat(FORMATO_FECHA, Locale.US).apply { timeZone = Horario.ahora().timeZone }

    private fun ProductoRequest.conId(id: Long): ProductoResponse {
        val categoria = nombreDeCategoria(idCategoria)
        // La comida no se personaliza, aunque el producto haya sido antes una bebida
        val grupos = if (esBebida(categoria)) opciones ?: GrupoOpcion.porDefecto(categoria).map { it.name } else emptyList()
        return ProductoResponse(id, nombre.trim(), descripcion.trim(), precio, idCategoria, stock, imagenUri, opciones = grupos)
    }

    private inline fun <reified T> Request.leer(): T {
        val buffer = Buffer()
        body?.writeTo(buffer)
        return gson.fromJson(buffer.readUtf8(), T::class.java)
    }
}
