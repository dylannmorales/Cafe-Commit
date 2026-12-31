package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.EntregaElegida
import com.example.inventario.ui.nav.Routes
import com.example.inventario.utils.SessionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarritoScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val items get() = CarritoManager.carritoItems.value

    @Before
    fun prepararCarrito() {
        SessionManager.getInstance(ApplicationProvider.getApplicationContext()).logout()
        CarritoManager.limpiarCarrito()
        CarritoManager.entrega = EntregaElegida()
        CarritoManager.agregarProducto(1, "Café Kotlin", 6000.0)
        compose.setContent {
            val nav = rememberNavController()
            NavHost(nav, startDestination = Routes.CARRITO) {
                composable(Routes.CARRITO) { CarritoScreen(nav) }
                composable(Routes.LOGIN) { LoginScreen(nav) }
            }
        }
    }

    @Test
    fun `aumentar la cantidad actualiza el resumen y el envio pasa a gratis`() {
        compose.onNodeWithText("Envío").performClick()
        compose.onNodeWithText("\$2.000").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("\$8.000", substring = true).assertIsDisplayed()

        compose.onNodeWithContentDescription("Aumentar").performScrollTo().performClick()

        compose.onNodeWithText("Gratis").performScrollTo().assertIsDisplayed()
        assertEquals(2, items.single().cantidad)
    }

    @Test
    fun `con una unidad se puede eliminar, pero no disminuir`() {
        compose.onNodeWithContentDescription("Disminuir").assertDoesNotExist()
        compose.onNodeWithContentDescription("Aumentar").performClick()
        compose.onNodeWithContentDescription("Eliminar").assertDoesNotExist()

        compose.onNodeWithContentDescription("Disminuir").performClick()

        assertEquals(1, items.single().cantidad)
        compose.onNodeWithContentDescription("Eliminar").assertIsDisplayed()
    }

    @Test
    fun `quitar el ultimo producto oculta el boton de pago`() {
        compose.onNodeWithContentDescription("Eliminar").performClick()

        assertTrue(items.isEmpty())
        compose.onNodeWithText("Confirmar pedido", substring = true).assertDoesNotExist()
    }

    @Test
    fun `sin iniciar sesion se pide entrar y el carrito se conserva`() {
        compose.onNodeWithText("Confirmar pedido", substring = true).performClick()

        compose.onNodeWithText("Iniciar sesión").assertIsDisplayed()
        assertEquals(1, items.size)
    }

    @Test
    fun `el envio pide una direccion completa antes de continuar`() {
        compose.onNodeWithText("Envío").performClick()
        compose.onNodeWithText("Confirmar pedido", substring = true).performClick()
        compose.onNodeWithText("Escribe la dirección de envío").assertIsDisplayed()

        compose.onNodeWithText("Dirección").performScrollTo().performTextInput("123")
        compose.onNodeWithText("Escribe la dirección completa: calle y número").assertIsDisplayed()

        compose.onNodeWithText("Dirección").performTextInput(" Av. Central")
        compose.onNodeWithText("Elige una comuna con envío").assertIsDisplayed()

        compose.onNodeWithText("Comuna").performScrollTo().performClick()
        compose.onNodeWithText("Ñuñoa").performClick()
        compose.onNodeWithText("Escribe un celular de 9 dígitos que empiece con 9").assertIsDisplayed()

        compose.onNodeWithText("Celular").performScrollTo().performTextInput("+56 9 1234 5678")
        compose.onNodeWithText("Confirmar pedido", substring = true).performClick()
        compose.onNodeWithText("Iniciar sesión").assertIsDisplayed()
    }

    @Test
    fun `dice como se paga segun la entrega`() {
        compose.onNodeWithText("Pagas al retirar, en efectivo o con tarjeta.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Envío").performScrollTo().performClick()
        compose.onNodeWithText("Pagas al recibirlo, en efectivo o con tarjeta.").performScrollTo().assertIsDisplayed()

        compose.onNodeWithContentDescription("Webpay").performScrollTo().performClick()
        compose.onNodeWithText("La app no ve los datos de tu tarjeta.", substring = true).assertExists()
        compose.onNodeWithText("Ir a pagar").assertIsDisplayed()
    }

    @Test
    fun `un producto eliminado por error se puede recuperar`() {
        compose.onNodeWithContentDescription("Eliminar").performClick()
        compose.onNodeWithText("Deshacer").performClick()

        compose.runOnIdle { assertEquals("Café Kotlin", items.single().nombre) }
    }
}
