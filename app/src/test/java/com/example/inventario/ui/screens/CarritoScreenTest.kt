package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.inventario.ui.CarritoManager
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
        CarritoManager.agregarProducto(1, "Café Kotlin", 6000.0)
        compose.setContent { CarritoScreen(rememberNavController()) }
    }

    @Test
    fun `aumentar la cantidad actualiza el resumen y el envio pasa a gratis`() {
        compose.onNodeWithText("\$2.000").assertIsDisplayed()
        compose.onNodeWithText("\$8.000").assertIsDisplayed()

        compose.onNodeWithContentDescription("Aumentar").performClick()

        compose.onNodeWithText("Gratis").assertIsDisplayed()
        assertEquals(2, items.single().cantidad)
    }

    @Test
    fun `disminuir no baja de una unidad`() {
        compose.onNodeWithContentDescription("Disminuir").performClick()

        assertEquals(1, items.single().cantidad)
    }

    @Test
    fun `quitar el ultimo producto oculta el boton de pago`() {
        compose.onNodeWithContentDescription("Eliminar").performClick()

        assertTrue(items.isEmpty())
        compose.onNodeWithText("Pagar").assertDoesNotExist()
    }

    @Test
    fun `sin iniciar sesion no se puede pagar y el carrito se conserva`() {
        compose.onNodeWithText("Pagar").performClick()

        compose.onNodeWithText("Debes iniciar sesión para realizar una compra").assertIsDisplayed()
        assertEquals(1, items.size)
    }
}
