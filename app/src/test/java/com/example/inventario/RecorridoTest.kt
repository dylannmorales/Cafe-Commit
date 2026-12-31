package com.example.inventario

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.inventario.avisos.AvisosDePedido
import com.example.inventario.avisos.RevisarPedidos
import com.example.inventario.network.DemoInterceptor
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.models.*
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.EntregaElegida
import com.example.inventario.utils.SessionManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import java.util.logging.Handler
import java.util.logging.LogRecord
import java.util.logging.Logger

/** Recorre la versión demo como una persona: toques dobles, cambios de pantalla y teléfono girado. Se ejecuta con testDemoUnitTest. */
@RunWith(RobolectricTestRunner::class)
class RecorridoTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var app: ActivityScenario<MainActivity>

    @Before
    fun abrir() {
        assumeTrue("Necesita la demo, que responde sin servidor", BuildConfig.DEMO)
        SessionManager.getInstance(RuntimeEnvironment.getApplication()).logout()
        CarritoManager.limpiarCarrito()
        CarritoManager.entrega = EntregaElegida()
        CarritoManager.porPagar = null
        WorkManagerTestInitHelper.initializeTestWorkManager(RuntimeEnvironment.getApplication())
        compose.mainClock.autoAdvance = false
        app = ActivityScenario.launch(MainActivity::class.java)
        esperar()
    }

    /** Sin esto la prueba espera a que terminen las animaciones, pero el reloj ya no avanza. */
    @After
    fun cerrar() {
        if (::app.isInitialized) app.close()
    }

    @Test
    fun `volver dos veces seguidas no deja la app en blanco`() {
        abrirDestacado("Cheesecake")
        repeat(2) { tocar(compose.onNodeWithContentDescription("Volver"), espera = false) }
        esperar()
        boton("Cheesecake").assertExists()
    }

    @Test
    fun `agregar dos veces seguidas agrega una sola vez`() {
        abrirDestacado("Cheesecake")
        repeat(2) { tocar(boton("Agregar"), espera = false) }
        esperar()
        assertEquals(1, CarritoManager.cantidadTotal())
        boton("Cheesecake").assertExists()
    }

    @Test
    fun `el pedido termina aunque se cambie de pantalla`() {
        entrar("cliente")
        val antes = pedidos().size
        CarritoManager.agregarProducto(11, "Cheesecake", 3900.0, "Postres")
        pestana("Carrito")
        val demo = RetrofitClient.okHttpClient.interceptors.first { it is DemoInterceptor }
        val servidorLento = Thread { synchronized(demo) { Thread.sleep(3000) } }.apply { start() }
        Thread.sleep(100)
        tocar(boton("Confirmar pedido"), espera = false)
        pestana("Inicio")
        assertEquals("Se vació antes de confirmar", 1, CarritoManager.cantidadTotal())
        CarritoManager.agregarProducto(13, "Brownie", 2700.0, "Postres")
        servidorLento.join()
        esperar()
        assertEquals(antes + 1, pedidos().size)
        assertEquals("Lo agregado después se conserva", listOf(13), CarritoManager.carritoItems.value.map { it.id })
        compose.onNodeWithText("Favoritos de la casa").assertExists()
    }

    @Test
    fun `pedir de nuevo dos veces seguidas no duplica y al confirmar se ven los pedidos`() {
        entrar("cliente")
        CarritoManager.agregarProducto(11, "Cheesecake", 3900.0, "Postres")
        pestana("Carrito")
        tocar(boton("Confirmar pedido"))
        esperar()
        assertEquals(0, CarritoManager.cantidadTotal())
        repeat(2) { tocar(boton("Pedido #"), espera = false) }
        esperar()
        bajar()
        repeat(2) { tocar(boton("Pedir de nuevo"), espera = false) }
        esperar()
        assertEquals(1, CarritoManager.cantidadTotal())
    }

    @Test
    fun `un pedido se abre, se comparte su comprobante y se cancela desde el detalle`() {
        val id = unicoPedido()
        entrar("cliente")
        fun estadoVisto() = pedidos().first { it.id == id }.estado
        pestana("Pedidos")
        repeat(2) { tocar(boton("Pedido #$id"), espera = false) }
        esperar()
        bajar()
        repeat(2) { tocar(boton("Compartir comprobante"), espera = false) }
        esperar()
        val aplicacion = Shadows.shadowOf(RuntimeEnvironment.getApplication())
        val enviar = aplicacion.nextStartedActivity.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals("image/png", enviar.type)
        assertTrue(enviar.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!.path!!.endsWith("cafe-commit-pedido-$id.png"))
        assertNull("Un doble toque comparte una vez", aplicacion.nextStartedActivity)

        bajar()
        compose.onNodeWithText("Puedes cancelarlo hasta que empecemos a prepararlo.").assertExists()
        tocar(boton("Cancelar pedido"))
        assertEquals("PENDIENTE", estadoVisto())
        tocar(compose.onAllNodes(hasText("Cancelar pedido") and hasClickAction()).onLast())
        assertEquals("CANCELADO", estadoVisto())
        compose.onNodeWithText("Compartir comprobante").assertDoesNotExist()

        repeat(2) { tocar(compose.onNodeWithContentDescription("Volver"), espera = false) }
        esperar()
        compose.onNodeWithText("Anteriores").assertExists()
    }

    @Test
    fun `pagar en linea conserva el carrito hasta que se aprueba`() {
        entrar("cliente")
        CarritoManager.agregarProducto(11, "Cheesecake", 3900.0, "Postres")
        val antes = pedidos().size
        fun irAPagar() {
            bajar()
            tocar(compose.onNodeWithContentDescription("Webpay"))
            tocar(boton("Ir a pagar"))
            esperar()
        }
        pestana("Carrito")
        irAPagar()
        tocar(boton("Rechazar el pago"))
        compose.onNodeWithText("El banco rechazó el pago").assertExists()
        assertEquals(1, CarritoManager.cantidadTotal())
        assertNull(CarritoManager.porPagar)
        tocar(boton("Volver al carrito"))

        irAPagar()
        tocar(compose.onNodeWithContentDescription("Volver"))
        compose.onNodeWithText("Ir a pagar").assertDoesNotExist()
        // Android puede cerrar la app mientras se paga: el pago pendiente se recupera
        CarritoManager.iniciar(RuntimeEnvironment.getApplication())
        app.recreate()
        esperar()
        tocar(boton("Continuar con el pago"))
        repeat(2) { tocar(boton("Aprobar el pago"), espera = false) }
        esperar()
        compose.onNodeWithText("Pago aprobado").assertExists()
        assertEquals(0, CarritoManager.cantidadTotal())
        assertEquals(antes + 1, pedidos().size)
        tocar(boton("Ver mi pedido"))
        boton("Pedido #").assertExists()
    }

    @Test
    fun `la direccion se conserva al cambiar de pestana y se borra al cerrar sesion`() {
        entrar("cliente")
        CarritoManager.agregarProducto(11, "Cheesecake", 3900.0, "Postres")
        pestana("Carrito")
        tocar(boton("Envío"))
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Los Aromos 123")
        pestana("Menú")
        pestana("Carrito")
        assertEquals("Los Aromos 123", campos().first())
        pestana("Cuenta")
        tocar(boton("Cerrar sesión"))
        tocar(compose.onAllNodes(hasText("Cerrar sesión") and hasClickAction()).onLast())
        assertEquals(EntregaElegida(), CarritoManager.entrega)
        assertNull(RetrofitClient.token)
    }

    @Test
    fun `los favoritos marcados sin sesion siguen al entrar`() {
        abrirDestacado("Cheesecake")
        val marcar = compose.onAllNodesWithContentDescription("Agregar a favoritos")
        if (marcar.fetchSemanticsNodes().isNotEmpty()) tocar(marcar.onFirst())
        tocar(compose.onNodeWithContentDescription("Volver"))
        entrar("cliente")
        tocar(boton("Mis favoritos"))
        boton("Cheesecake").assertExists()
    }

    @Test
    fun `girar el telefono conserva lo escrito y guardar no borra lo vendido`() {
        entrar("administrador")
        pestana("Menú")
        tocar(boton("Cappuccino"))
        val stock = stockDe(3)
        compose.onAllNodes(hasSetTextAction())[1].performTextReplacement("Con canela")
        avanzar(200)
        app.recreate()
        esperar()
        assertEquals("Con canela", campos()[1])

        comoCliente { comprar(3, 5) }
        boton("Guardar").performSemanticsAction(SemanticsActions.OnClick)
        esperar()
        assertEquals(stock - 5, stockDe(3))
    }

    @Test
    fun `entregar se confirma y un listo por error se deshace`() {
        val id = unicoPedido()
        entrar("administrador")
        pestana("Pedidos")
        repeat(2) { tocar(boton("Empezar a preparar"), espera = false) }
        esperar()
        assertEquals("Un doble toque avanza un solo paso", "EN_PREPARACION", estado(id))
        tocar(boton("Marcar listo"))
        tocar(boton("Volver a: en preparación"))
        assertEquals("EN_PREPARACION", estado(id))
        tocar(boton("Marcar listo"))
        tocar(boton("Marcar entregado"))
        assertEquals("LISTO", estado(id))
        // El de la confirmación, no el del pedido
        tocar(compose.onAllNodes(hasText("Marcar entregado") and hasClickAction()).onLast())
        assertEquals("ENTREGADO", estado(id))
    }

    @Test
    fun `una bebida se cambia desde el carrito`() {
        CarritoManager.agregarProducto(4, "Latte", 3100.0, "Café", cantidad = 2)
        pestana("Carrito")
        tocar(boton("Latte"))
        tocar(boton("Grande"))
        tocar(boton("Guardar"))
        assertEquals(listOf("4:GRANDE" to 2), CarritoManager.carritoItems.value.map { it.clave to it.cantidad })
        boton("Confirmar pedido").assertExists()
    }

    @Test
    fun `lo que el administrador marca agotado no se puede agregar`() {
        entrar("administrador")
        pestana("Menú")
        tocar(compose.onAllNodes(isToggleable()).onFirst())
        val agotado = runBlocking { RetrofitClient.productoApiService.getProductos().body()!!.single { it.agotado == true } }
        tocar(compose.onAllNodes(isToggleable()).onFirst())
        assertFalse(runBlocking { RetrofitClient.productoApiService.getProductoById(agotado.id).body()!!.agotado!! })
    }

    @Test
    fun `el administrador da un rol y desactiva una cuenta tras confirmar`() {
        entrar("administrador")
        pestana("Cuenta")
        repeat(2) { tocar(boton("Usuarios"), espera = false) }
        esperar()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("diego")
        avanzar(200)
        tocar(boton("Diego Fuentes"))
        tocar(boton("Hacer administrador"))
        assertFalse("Falta confirmar", diego().esAdmin)
        tocar(compose.onAllNodes(hasText("Hacer administrador") and hasClickAction()).onLast())
        assertTrue(diego().esAdmin)
        tocar(boton("Quitar rol de administrador"))
        tocar(compose.onAllNodes(hasText("Quitar rol") and hasClickAction()).onLast())
        assertFalse(diego().esAdmin)

        tocar(boton("Desactivar cuenta"))
        tocar(compose.onNode(hasText("Desactivar") and hasClickAction()))
        assertFalse(diego().estaActiva)
        tocar(boton("Reactivar cuenta"))
        assertTrue(diego().estaActiva)

        repeat(2) { tocar(compose.onNodeWithContentDescription("Volver"), espera = false) }
        esperar()
        boton("Cerrar sesión").assertExists()
    }

    @Test
    fun `avisa una sola vez cuando el pedido esta listo`() {
        val contexto = RuntimeEnvironment.getApplication()
        Shadows.shadowOf(contexto).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val avisos = Shadows.shadowOf(contexto.getSystemService(android.app.NotificationManager::class.java))
        entrar("cliente")
        val pedido = comprar(14, 1)
        AvisosDePedido.seguir(contexto, pedido)
        fun revisar() = runBlocking { TestListenableWorkerBuilder<RevisarPedidos>(contexto).build().doWork() }

        revisar()
        assertEquals("Todavía no hay nada que avisar", 0, avisos.size())
        assertEquals(setOf(pedido.id), AvisosDePedido.seguidos(contexto))

        comoAdministrador { RetrofitClient.ventaApiService.cambiarEstado(pedido.id, CambioEstadoRequest("LISTO")) }
        revisar()
        assertEquals("Tu pedido está listo", avisos.allNotifications.single().extras.getString("android.title"))
        assertTrue(AvisosDePedido.seguidos(contexto).isEmpty())
    }

    @Test
    fun `los pedidos no se consultan con la app minimizada`() {
        entrar("cliente")
        pestana("Pedidos")
        var consultas = 0
        val registro = Logger.getLogger("okhttp3.OkHttpClient")
        val contador = object : Handler() {
            override fun publish(linea: LogRecord) { if ("--> GET" in linea.message && "ventas" in linea.message) consultas++ }
            override fun flush() = Unit
            override fun close() = Unit
        }
        registro.addHandler(contador)
        repeat(2) { avanzar(5000); esperar() }
        assertTrue("A la vista sí se actualizan", consultas > 0)
        app.moveToState(Lifecycle.State.CREATED)
        esperar()
        consultas = 0
        repeat(2) { avanzar(5000); esperar() }
        registro.removeHandler(contador)
        assertEquals(0, consultas)
    }

    private fun boton(texto: String) = compose.onAllNodes(hasText(texto, substring = true) and hasClickAction()).onFirst()

    private fun campos() = compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes()
        .mapNotNull { it.config.getOrNull(SemanticsProperties.EditableText)?.text }

    private fun tocar(nodo: SemanticsNodeInteraction, espera: Boolean = true) {
        // Si la pantalla ya se cerró, el segundo toque no encuentra el botón, igual que en el teléfono
        if (!espera && runCatching { nodo.assertExists() }.isFailure) return
        nodo.performTouchInput { down(center) }
        avanzar(48)
        nodo.performTouchInput { up() }
        avanzar(48)
        if (espera) esperar()
    }

    private fun pestana(nombre: String) = tocar(
        compose.onNode(hasText(nombre) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasClickAction())
    )

    private fun abrirDestacado(nombre: String) {
        boton(nombre).performScrollTo()
        avanzar(200)
        tocar(boton(nombre))
    }

    private fun entrar(como: String) {
        pestana("Cuenta")
        tocar(boton("Iniciar sesión"))
        boton("Probar como $como").performScrollTo()
        avanzar(200)
        tocar(boton("Probar como $como"))
    }

    /** Hasta el final de la pantalla. performScrollTo no termina con el reloj detenido si hay que desplazarse. */
    private fun bajar() {
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 5000f) }
        avanzar(1000)
    }

    private fun avanzar(ms: Int) = repeat(ms / 16) {
        compose.mainClock.advanceTimeBy(16)
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    /** La demo responde en otro hilo, en unos 300 ms. */
    private fun esperar() {
        repeat(8) { Thread.sleep(100); avanzar(16) }
        avanzar(600)
    }

    private fun diego() = runBlocking {
        RetrofitClient.usuarioApiService.getUsuarios().body()!!.single { it.email == "diego@example.com" }
    }

    private fun pedidos() = runBlocking { RetrofitClient.ventaApiService.getVentas().body()!! }
    private fun estado(id: Long) = runBlocking { RetrofitClient.ventaApiService.getTodas().body()!!.first { it.id == id }.estado }
    private fun stockDe(id: Long) = runBlocking { RetrofitClient.productoApiService.getProductoById(id).body()!!.stock!! }
    private fun comprar(id: Long, cantidad: Int) = runBlocking {
        val solicitud = VentaRequest(listOf(DetalleVentaRequest(id, cantidad)), EntregaRequest(EntregaRequest.RETIRO))
        RetrofitClient.ventaApiService.registrarVenta(solicitud).body()!!
    }

    /** Deja un solo pedido por entregar, porque la demo se comparte entre pruebas. */
    private fun unicoPedido(): Long {
        comoAdministrador {
            RetrofitClient.ventaApiService.getTodas().body()!!.filter { it.estado !in setOf("ENTREGADO", "CANCELADO") }
                .forEach { RetrofitClient.ventaApiService.cancelar(it.id) }
        }
        return comoCliente { comprar(14, 1).id }
    }

    private fun comoAdministrador(accion: suspend () -> Unit) {
        val anterior = RetrofitClient.token
        RetrofitClient.token = "demo-2"
        runBlocking { accion() }
        RetrofitClient.token = anterior
    }

    private fun <T> comoCliente(accion: () -> T): T {
        val anterior = RetrofitClient.token
        RetrofitClient.token = "demo-1"
        return accion().also { RetrofitClient.token = anterior }
    }
}
