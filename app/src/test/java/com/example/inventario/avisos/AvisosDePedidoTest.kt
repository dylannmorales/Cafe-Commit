package com.example.inventario.avisos

import com.example.inventario.BuildConfig
import com.example.inventario.network.models.VentaResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assume.assumeFalse
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class AvisosDePedidoTest {
    private val pedido = VentaResponse(id = 3, idUsuario = 7, total = 1.0, tipoEntrega = "RETIRO")

    private fun a(hora: String) =
        LocalDateTime.parse("2027-01-04T$hora").atZone(ZoneId.of("America/Santiago")).toInstant().toEpochMilli()

    @Test
    fun `avisa cuando esta listo, va en camino o se cancela, y antes no`() {
        listOf("PENDIENTE", "EN_PREPARACION", "ENTREGADO").forEach { assertNull(it, avisoDe(pedido.copy(estado = it))) }
        assertEquals("Tu pedido está listo", avisoDe(pedido.copy(estado = "LISTO"))?.titulo)
        assertEquals("Tu pedido va en camino", avisoDe(pedido.copy(estado = "LISTO", tipoEntrega = "ENVIO"))?.titulo)
        assertEquals("El local canceló tu pedido", avisoDe(pedido.copy(estado = "CANCELADO"))?.titulo)
    }

    @Test
    fun `revisa seguido solo cerca de la hora y deja de hacerlo si nadie lo retira`() {
        assumeFalse("La demo revisa siempre seguido", BuildConfig.DEMO)
        val hora = "2027-01-04T15:40:00"
        assertEquals(15L, minutosHastaRevisar(hora, a("13:00")))
        assertEquals(1L, minutosHastaRevisar(hora, a("15:20")))
        assertEquals(1L, minutosHastaRevisar(null, a("15:20")))
        assertEquals(listOf(false, true), listOf(estaVencido(hora, a("18:00")), estaVencido(hora, a("19:00"))))
    }
}
