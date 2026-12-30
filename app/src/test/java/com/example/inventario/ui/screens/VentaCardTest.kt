package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.inventario.network.models.DetalleVentaResponse
import com.example.inventario.network.models.VentaResponse
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VentaCardTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `muestra fecha, total y detalle de la venta`() {
        compose.setContent {
            VentaCard(
                VentaResponse(
                    id = 20, idUsuario = 7, fechaVenta = "2026-01-15T10:30:00", envio = 2000.0, total = 10000.0,
                    detalles = listOf(
                        DetalleVentaResponse(idProducto = 10, cantidad = 2, precioUnitario = 2500.0),
                        DetalleVentaResponse(idProducto = 11, nombreProducto = "Té Compiler", cantidad = 3, precioUnitario = 900.0, subtotal = 3000.0)
                    )
                )
            )
        }

        listOf(
            "Pedido #20", "15/01/2026 10:30", "\$10.000", "\$2.000",
            "Producto #10 x2", "\$5.000", // sin subtotal del servidor: se calcula
            "Té Compiler x3", "\$3.000"
        ).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `una fecha que no se puede leer se muestra tal cual`() {
        assertEquals("ayer", formatFecha("ayer"))
        assertEquals("", formatFecha(""))
    }
}
