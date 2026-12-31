package com.example.inventario.network

import com.example.inventario.network.models.*
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Recorre la demo como lo haría un cliente, incluido cerrar y volver a abrir la app. */
class DemoInterceptorTest {

    @get:Rule
    val carpeta = TemporaryFolder()
    private var token: String? = null
    private val envio = EntregaRequest("ENVIO", direccion = "Los Aromos 123", comuna = "Ñuñoa", telefono = "+56 9 1234 5678")
    private lateinit var retrofit: Retrofit

    @Before
    fun abrirApp() {
        DemoInterceptor.archivo = carpeta.root.resolve("demo.json")
        val http = OkHttpClient.Builder()
            .addInterceptor { it.proceed(it.request().newBuilder().apply { token?.let { t -> header("Authorization", "Bearer $t") } }.build()) }
            .addInterceptor(DemoInterceptor()).build()
        retrofit = Retrofit.Builder().baseUrl("http://demo/").client(http).addConverterFactory(GsonConverterFactory.create()).build()
    }

    @After
    fun olvidarArchivo() { DemoInterceptor.archivo = null }

    private val usuarios get() = retrofit.create(UsuarioApiService::class.java)
    private val productos get() = retrofit.create(ProductoApiService::class.java)
    private val ventas get() = retrofit.create(VentaApiService::class.java)

    private suspend fun entrar(datos: LoginRequest) { token = usuarios.login(datos).body()!!.token }

    private suspend fun preparar(idVenta: Long) {
        val cliente = token
        entrar(DemoInterceptor.ADMIN)
        assertEquals(200, ventas.cambiarEstado(idVenta, CambioEstadoRequest("EN_PREPARACION")).code())
        token = cliente
    }

    private suspend fun comprar(cantidad: Int, opciones: List<String>? = null, puntos: Boolean = false) =
        ventas.registrarVenta(VentaRequest(listOf(DetalleVentaRequest(4, cantidad, opciones)), EntregaRequest("RETIRO"), puntos))

    @Test
    fun `el pedido, el stock y los puntos se conservan al reabrir la app`() = runBlocking {
        entrar(DemoInterceptor.CLIENTE)
        val stock = productos.getProductoById(4).body()!!.stock!!
        val venta = comprar(3, listOf("GRANDE", "AVENA")).body()!!
        assertEquals(13800.0, venta.total, 0.0)

        abrirApp()

        assertEquals(stock - 3, productos.getProductoById(4).body()!!.stock)
        assertEquals(listOf(venta.id), ventas.getVentas().body()!!.map { it.id })
        assertEquals(0, ventas.getPuntos().body()!!.disponibles)
        preparar(venta.id)
        assertEquals(138, ventas.getPuntos().body()!!.disponibles)
    }

    @Test
    fun `el pedido guarda la hora, la nota y los datos de quien lo pide`() = runBlocking {
        val horas = ventas.getHoras().body()!!.horas
        entrar(DemoInterceptor.CLIENTE)
        val linea = listOf(DetalleVentaRequest(4, 1))
        val retiro = ventas.registrarVenta(VentaRequest(linea, EntregaRequest("RETIRO", horas.last()), nota = " Sin espuma ")).body()!!
        assertEquals(listOf(horas.last(), "Camila Demo", "Sin espuma", null), retiro.run { listOf(horaEntrega, nombreCliente, nota, telefono) })

        val despacho = ventas.registrarVenta(VentaRequest(linea, envio)).body()!!
        assertEquals(listOf("Los Aromos 123", "Ñuñoa", "912345678"), despacho.run { listOf(direccion, comuna, telefono) })
    }

    @Test
    fun `lo agotado por hoy no se vende aunque quede stock`() = runBlocking {
        entrar(DemoInterceptor.CLIENTE)
        assertEquals(403, productos.marcarAgotado(4, AgotadoRequest(true)).code())
        val cliente = token
        entrar(DemoInterceptor.ADMIN)
        productos.marcarAgotado(4, AgotadoRequest(true))
        token = cliente

        assertEquals(true, productos.getProductoById(4).body()!!.agotado)
        assertEquals("Latte se agotó por hoy. Quítalo del carrito para continuar", comprar(1).mensajeDeError(""))

        entrar(DemoInterceptor.ADMIN)
        productos.marcarAgotado(4, AgotadoRequest(false))
        token = cliente
        assertEquals(201, comprar(1).code())
    }

    private suspend fun comprarEnLinea(puntos: Boolean = false) = ventas.registrarVenta(
        VentaRequest(listOf(DetalleVentaRequest(4, 2)), EntregaRequest("RETIRO"), puntos, medioPago = VentaRequest.WEBPAY)
    ).body()!!

    @Test
    fun `un pago aprobado se convierte en pedido, y al cancelarlo se devuelve`() = runBlocking {
        entrar(DemoInterceptor.CLIENTE)
        val stock = productos.getProductoById(4).body()!!.stock!!
        val venta = comprarEnLinea()
        assertTrue(venta.esperaPago)
        assertEquals("Reservado mientras se paga", stock - 2, productos.getProductoById(4).body()!!.stock)
        assertTrue(ventas.getVentas().body()!!.isEmpty())
        assertEquals("Este pedido no está pagado", ventas.cancelar(venta.id).mensajeDeError(""))

        abrirApp()
        val pagada = ventas.simularPago(venta.id, true).body()!!
        assertEquals(listOf("PENDIENTE", "PAGADO", "6623"), pagada.run { listOf(estado, pago?.estado, pago?.tarjeta) })
        assertEquals("Pagar dos veces no cambia nada", "PAGADO", ventas.simularPago(venta.id, false).body()!!.pago!!.estado)
        assertEquals(listOf(venta.id), ventas.getVentas().body()!!.map { it.id })

        assertEquals("DEVUELTO", ventas.cancelar(venta.id).body()!!.pago!!.estado)
        assertEquals(stock, productos.getProductoById(4).body()!!.stock)
    }

    @Test
    fun `un pago rechazado o abandonado devuelve el stock y los puntos, y no deja pedido`() = runBlocking {
        entrar(DemoInterceptor.CLIENTE)
        preparar(comprar(4).body()!!.id)
        val stock = productos.getProductoById(4).body()!!.stock!!

        val rechazada = comprarEnLinea(puntos = true)
        assertEquals("No se pueden canjear dos veces", 24, ventas.getPuntos().body()!!.disponibles)
        assertEquals("RECHAZADO", ventas.simularPago(rechazada.id, false).body()!!.pago!!.estado)
        assertTrue(ventas.abandonarPago(comprarEnLinea().id).body()!!.noPagada)

        assertEquals(124, ventas.getPuntos().body()!!.disponibles)
        assertEquals(stock, productos.getProductoById(4).body()!!.stock)
        assertEquals(1, ventas.getVentas().body()!!.size)
        entrar(DemoInterceptor.ADMIN)
        assertEquals(1, ventas.getTodas().body()!!.size)
        assertEquals(404, ventas.getVenta(rechazada.id).code())
    }

    @Test
    fun `canjear puntos descuenta y sin puntos se rechaza`() = runBlocking {
        entrar(DemoInterceptor.CLIENTE)
        assertEquals("No tienes puntos suficientes", comprar(1, puntos = true).mensajeDeError(""))

        preparar(comprar(4).body()!!.id)
        val canje = comprar(1, puntos = true).body()!!
        assertEquals(2100.0, canje.total, 0.0)
        assertEquals(124 - 100, ventas.getPuntos().body()!!.disponibles)

        ventas.cancelar(canje.id)
        assertEquals(124, ventas.getPuntos().body()!!.disponibles)
    }

    @Test
    fun `cancelar devuelve el stock una sola vez y no se puede si ya se prepara`() = runBlocking {
        entrar(DemoInterceptor.CLIENTE)
        val stock = productos.getProductoById(4).body()!!.stock!!
        val pedido = comprar(3).body()!!

        assertEquals("CANCELADO", ventas.cancelar(pedido.id).body()!!.estado)
        assertEquals(409, ventas.cancelar(pedido.id).code())
        assertEquals(stock, productos.getProductoById(4).body()!!.stock)

        val otro = comprar(1).body()!!
        preparar(otro.id)
        assertEquals(409, ventas.cancelar(otro.id).code())

        entrar(DemoInterceptor.ADMIN)
        assertEquals(200, ventas.cancelar(otro.id).code())
        assertEquals(409, ventas.cambiarEstado(otro.id, CambioEstadoRequest("LISTO")).code())
    }

    @Test
    fun `una clave equivocada no entra y cada persona ve solo sus pedidos`() = runBlocking {
        assertEquals(401, usuarios.login(LoginRequest(DemoInterceptor.CLIENTE.email, "otra")).code())
        entrar(DemoInterceptor.CLIENTE)
        val pedido = comprar(1).body()!!
        assertEquals(403, ventas.getTodas().code())

        usuarios.registrarUsuario(RegistroRequest("ana@example.com", "Ana", "secreta"))
        entrar(LoginRequest("ana@example.com", "secreta"))
        assertTrue(ventas.getVentas().body()!!.isEmpty())

        entrar(DemoInterceptor.ADMIN)
        ventas.cambiarEstado(pedido.id, CambioEstadoRequest("ENTREGADO"))
        assertEquals("ENTREGADO", ventas.getTodas().body()!!.single().estado)
    }

    @Test
    fun `el codigo cambia la contrasena una sola vez`() = runBlocking {
        usuarios.registrarUsuario(RegistroRequest("ana@example.com", "Ana", "antigua"))
        val codigo = usuarios.pedirCodigo(RecuperarRequest("ana@example.com")).body()!!.mensaje.takeLast(6)

        assertEquals(400, usuarios.restablecer(RestablecerRequest("ana@example.com", "x", "nueva123")).code())
        assertEquals(200, usuarios.restablecer(RestablecerRequest("ana@example.com", codigo, "nueva123")).code())
        assertEquals(400, usuarios.restablecer(RestablecerRequest("ana@example.com", codigo, "otra1234")).code())

        assertEquals(401, usuarios.login(LoginRequest("ana@example.com", "antigua")).code())
        assertEquals(200, usuarios.login(LoginRequest("ana@example.com", "nueva123")).code())
    }

    @Test
    fun `la foto que sube el administrador se ve al reabrir la app y se borra con el producto`() = runBlocking {
        val foto = byteArrayOf(-1, -40, -1, 3).toRequestBody("image/jpeg".toMediaType())
        entrar(DemoInterceptor.CLIENTE)
        assertEquals(403, productos.subirFoto(foto).code())

        entrar(DemoInterceptor.ADMIN)
        val ruta = productos.subirFoto(foto).body()!!.imagenUri
        val nuevo = productos.crearProducto(ProductoRequest("Mokaccino", "", 3200.0, 1, 5, ruta)).body()!!
        abrirApp()
        assertEquals(ruta, productos.getProductoById(nuevo.id).body()!!.imagenUri)
        assertEquals(listOf<Byte>(-1, -40, -1, 3), descargar(ruta).body!!.bytes().toList())

        productos.eliminarProducto(nuevo.id)
        assertEquals(404, descargar(ruta).code)
    }

    @Test
    fun `rechaza los mismos datos que el servidor`() = runBlocking {
        listOf(
            RegistroRequest("ana@", "Ana", "cafe123"),
            RegistroRequest("ana@example.com", "Ana 123", "cafe123"),
            RegistroRequest("ana@example.com", "Ana", "corta")
        ).forEach { assertEquals(it.toString(), 400, usuarios.registrarUsuario(it).code()) }

        entrar(DemoInterceptor.CLIENTE)
        val stock = productos.getProductoById(4).body()!!.stock
        val linea = DetalleVentaRequest(4, 1)
        val retiro = EntregaRequest("RETIRO")
        listOf(
            VentaRequest(emptyList(), retiro),
            VentaRequest(listOf(linea.copy(cantidad = 0)), retiro),
            VentaRequest(listOf(linea.copy(opciones = listOf("AVENA", "DESCREMADA"))), retiro),
            VentaRequest(listOf(linea.copy(opciones = listOf("PERLAS"))), retiro),
            VentaRequest(listOf(linea), EntregaRequest("RETIRO", "2027-01-04T03:00:00")),
            VentaRequest(listOf(linea)),
            VentaRequest(listOf(linea), retiro, nota = "a".repeat(141)),
            VentaRequest(listOf(DetalleVentaRequest(7, 1, listOf("SHOT_EXTRA"))), retiro),
            VentaRequest(listOf(DetalleVentaRequest(11, 1, listOf("GRANDE"))), retiro),
            VentaRequest(listOf(linea), envio.copy(direccion = " ")),
            VentaRequest(listOf(linea), envio.copy(comuna = "Arica")),
            VentaRequest(listOf(linea), envio.copy(telefono = "12345"))
        ).forEach { assertEquals(it.toString(), 400, ventas.registrarVenta(it).code()) }
        assertEquals(stock, productos.getProductoById(4).body()!!.stock)

        val pedido = comprar(1).body()!!
        entrar(DemoInterceptor.ADMIN)
        assertEquals(400, ventas.cambiarEstado(pedido.id, CambioEstadoRequest("CANCELADO")).code())

        val bueno = ProductoRequest("Mokaccino", "", 3200.0, 1, 5)
        listOf(
            bueno.copy(nombre = " "), bueno.copy(precio = 0.0), bueno.copy(precio = 1_000_000.0),
            bueno.copy(stock = -1), bueno.copy(idCategoria = 0),
            bueno.copy(nombre = productos.getProductoById(4).body()!!.nombre.uppercase())
        ).forEach { assertEquals(it.toString(), 400, productos.crearProducto(it).code()) }
        assertEquals(404, productos.actualizarProducto(99_999, bueno).code())
        assertEquals(404, productos.eliminarProducto(99_999).code())
        val creado = productos.crearProducto(bueno).body()!!
        assertEquals(200, productos.actualizarProducto(creado.id, bueno.copy(stock = 9)).code())
    }

    private fun descargar(ruta: String) =
        retrofit.callFactory().newCall(Request.Builder().url("http://demo$ruta").build()).execute()

    @Test
    fun `eliminar la cuenta pide la contrasena, espera los pedidos en curso y borra los datos`() = runBlocking {
        val ana = LoginRequest("ana@example.com", "latte456")
        usuarios.registrarUsuario(RegistroRequest(ana.email, "Ana", ana.password))
        entrar(ana)
        val pedido = comprar(1).body()!!

        assertEquals(403, usuarios.eliminarCuenta(EliminarCuentaRequest("otra")).code())
        assertEquals(409, usuarios.eliminarCuenta(EliminarCuentaRequest(ana.password)).code())
        ventas.cancelar(pedido.id)
        assertEquals(204, usuarios.eliminarCuenta(EliminarCuentaRequest(ana.password)).code())

        assertEquals(401, ventas.getVentas().code())
        assertEquals(401, usuarios.login(ana).code())
        entrar(DemoInterceptor.ADMIN)
        assertEquals(listOf(0L to null), ventas.getTodas().body()!!.map { it.idUsuario to it.nombreCliente })
        assertEquals(409, usuarios.eliminarCuenta(EliminarCuentaRequest(DemoInterceptor.ADMIN.password)).code())
    }

    @Test
    fun `al eliminar la cuenta de prueba se puede volver a probar como cliente`() = runBlocking {
        entrar(DemoInterceptor.CLIENTE)
        ventas.cancelar(comprar(1).body()!!.id)
        assertEquals(204, usuarios.eliminarCuenta(EliminarCuentaRequest(DemoInterceptor.CLIENTE.password)).code())

        entrar(DemoInterceptor.CLIENTE)
        assertTrue(ventas.getVentas().body()!!.isEmpty())
    }

    @Test
    fun `solo un administrador ve y cambia las cuentas de los demas`() = runBlocking {
        val ana = LoginRequest("ana@example.com", "latte456")
        val id = usuarios.registrarUsuario(RegistroRequest(ana.email, "Ana", ana.password)).body()!!.id!!
        assertEquals(401, usuarios.getUsuarios().code())
        entrar(ana)
        assertEquals(403, usuarios.getUsuarios().code())
        assertEquals(403, usuarios.cambiarRol(id, CambioRolRequest(ROL_ADMIN)).code())
        val tokenDeAna = token

        entrar(DemoInterceptor.ADMIN)
        assertEquals(listOf("Administración", "Ana"), usuarios.getUsuarios().body()!!.take(2).map { it.nombre })
        assertEquals(400, usuarios.cambiarRol(id, CambioRolRequest("JEFE")).code())
        assertEquals(404, usuarios.cambiarActivo(99_999, CambioActivoRequest(false)).code())
        assertEquals("Nadie cambia su propia cuenta", 409, usuarios.cambiarRol(2, CambioRolRequest(ROL_CLIENTE)).code())

        assertEquals(false, usuarios.cambiarActivo(id, CambioActivoRequest(false)).body()!!.activo)
        abrirApp()
        assertEquals(403, usuarios.login(ana).code())
        assertEquals(401, usuarios.login(ana.copy(password = "otra1234")).code())
        val tokenDelAdministrador = token
        token = tokenDeAna
        assertEquals("Su sesión abierta deja de servir", 401, ventas.getVentas().code())

        token = tokenDelAdministrador
        usuarios.cambiarActivo(id, CambioActivoRequest(true))
        usuarios.cambiarRol(id, CambioRolRequest(ROL_ADMIN))
        entrar(ana)
        assertEquals(200, usuarios.getUsuarios().code())
    }

    @Test
    fun `con otro administrador se puede eliminar la cuenta de prueba y volver a probarla`() = runBlocking {
        entrar(DemoInterceptor.ADMIN)
        usuarios.cambiarRol(1, CambioRolRequest(ROL_ADMIN))
        assertEquals(204, usuarios.eliminarCuenta(EliminarCuentaRequest(DemoInterceptor.ADMIN.password)).code())

        entrar(DemoInterceptor.ADMIN)
        assertEquals(200, usuarios.getUsuarios().code())
    }
}
