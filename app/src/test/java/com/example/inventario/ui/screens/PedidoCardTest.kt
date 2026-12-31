package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.example.inventario.network.models.DetalleVentaResponse
import com.example.inventario.network.models.VentaResponse
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PedidoCardTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `muestra fecha, total y detalle de la venta`() {
        compose.setContent {
            PedidoCard(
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
            "2 Producto #10", "\$5.000", // sin subtotal del servidor: se calcula
            "3 Té Compiler", "\$3.000"
        ).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `una fecha que no se puede leer se muestra tal cual`() {
        assertEquals("ayer", formatFecha("ayer"))
        assertEquals("", formatFecha(""))
    }

    @Test
    fun `un retiro listo lo dice y muestra la hora y las opciones`() {
        compose.setContent {
            PedidoCard(
                VentaResponse(
                    id = 3, idUsuario = 7, fechaVenta = "2026-01-15T10:30:00", horaEntrega = "2026-01-15T10:50:00",
                    total = 4600.0, estado = "LISTO", tipoEntrega = "RETIRO",
                    detalles = listOf(
                        DetalleVentaResponse(idProducto = 1, nombreProducto = "Latte", cantidad = 1, subtotal = 4600.0, opciones = listOf("GRANDE", "AVENA"))
                    )
                )
            )
        }

        // Lo dice el título y también el paso del avance
        compose.onAllNodesWithText("Listo para retirar").assertCountEquals(2)
        listOf("A las 10:50", "Grande, Avena").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("Envío").assertDoesNotExist()
    }

    @Test
    fun `mientras se prepara, el titulo dice a que hora estara`() {
        val pedido = VentaResponse(id = 3, idUsuario = 7, horaEntrega = "2026-01-15T10:50:00", total = 4600.0, estado = "EN_PREPARACION")

        assertEquals("Retira a las 10:50", pedido.copy(tipoEntrega = "RETIRO").titular())
        assertEquals("Sale a las 10:50", pedido.copy(tipoEntrega = "ENVIO").titular())
        assertEquals("En camino", pedido.copy(tipoEntrega = "ENVIO", estado = "LISTO").titular())
        assertEquals("En preparación", pedido.copy(horaEntrega = null).titular())
    }
}
