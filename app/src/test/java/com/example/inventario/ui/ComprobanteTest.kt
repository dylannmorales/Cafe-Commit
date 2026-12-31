package com.example.inventario.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import com.example.inventario.network.models.DetalleVentaResponse
import com.example.inventario.network.models.PagoResponse
import com.example.inventario.network.models.VentaResponse
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComprobanteTest {
    private val retiro = VentaResponse(
        id = 20, idUsuario = 7, fechaVenta = "2026-01-15T10:30:00", total = 6000.0, estado = "ENTREGADO", tipoEntrega = "RETIRO",
        nombreCliente = "Ana Soto", detalles = listOf(
            DetalleVentaResponse(nombreProducto = "Latte", cantidad = 2, subtotal = 6000.0, opciones = listOf("GRANDE", "AVENA"))
        )
    )

    @Test
    fun `el subtotal aparece solo si algo cambia el total`() {
        assertEquals(emptyList<Pair<String, String>>(), retiro.filasDeCobro())
        assertEquals(
            listOf("Subtotal" to "\$6.000", "Descuento por puntos" to "-\$1.000", "Envío" to "\$2.000"),
            retiro.copy(tipoEntrega = "ENVIO", descuento = 1000.0, envio = 2000.0, total = 7000.0).filasDeCobro()
        )
        assertEquals("Envío" to "Gratis", retiro.copy(tipoEntrega = "ENVIO", envio = 0.0).filasDeCobro().last())
    }

    @Test
    fun `solo dice pagado cuando se entrego, y un cancelado no tiene comprobante`() {
        assertEquals("Pagado al retirar.", retiro.pago())
        assertEquals("Pagas al recibirlo, en efectivo o con tarjeta.", retiro.copy(estado = "LISTO", tipoEntrega = "ENVIO").pago())
        assertTrue(retiro.tieneComprobante())
        assertFalse(retiro.copy(estado = "CANCELADO").tieneComprobante())
    }

    @Test
    fun `lo pagado en linea dice con que tarjeta y si fue una prueba`() {
        val pagado = retiro.copy(estado = "PENDIENTE", pago = PagoResponse("PAGADO", tarjeta = "6623"))
        assertEquals("Pagado con Webpay, tarjeta terminada en 6623.", pagado.pago())
        assertEquals(
            "El pago se devolvió a la tarjeta terminada en 6623. Es una prueba: no se cobró dinero.",
            pagado.copy(estado = "CANCELADO", pago = PagoResponse("DEVUELTO", tarjeta = "6623", prueba = true)).pago()
        )
    }

    @Test
    fun `la pagina crece con los productos y todo queda dentro`() {
        val contexto = RuntimeEnvironment.getApplication()
        val corto = Comprobante(contexto, retiro)
        val largo = Comprobante(contexto, retiro.copy(detalles = List(12) { retiro.detalles!!.first() }))
        val alto = largo.dibujar(null)
        assertTrue(alto > corto.dibujar(null))

        val imagen = Bitmap.createBitmap(Comprobante.ANCHO, alto, Bitmap.Config.ARGB_8888)
        largo.dibujar(Canvas(imagen))
        fun filaConTinta(y: Int) = (0 until imagen.width).any { imagen.getPixel(it, y) != 0 }
        assertTrue("El aviso final se dibuja", (alto - 50 until alto - 20).any(::filaConTinta))
        assertFalse("Queda margen abajo", (alto - 15 until alto).any(::filaConTinta))
    }

    @Test
    fun `se guarda como una imagen nitida y con fondo blanco`() {
        val salida = ByteArrayOutputStream()
        Comprobante(RuntimeEnvironment.getApplication(), retiro).escribir(salida)
        val imagen = BitmapFactory.decodeByteArray(salida.toByteArray(), 0, salida.size())
        assertEquals(Comprobante.ANCHO * 3, imagen.width)
        assertEquals(Color.WHITE, imagen.getPixel(0, 0))
    }
}
