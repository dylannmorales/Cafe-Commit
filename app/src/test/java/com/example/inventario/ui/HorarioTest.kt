package com.example.inventario.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.GregorianCalendar

class HorarioTest {
    private fun abierto(dia: Int, hora: Int, minuto: Int = 0) =
        Horario.estaAbierto(GregorianCalendar(2027, 0, dia, hora, minuto))

    @Test
    fun `abre y cierra a la hora, con otro horario el fin de semana`() {
        // 4 de enero de 2027: lunes. 9 de enero: sábado
        assertEquals(listOf(false, true, true, false), listOf(abierto(4, 7, 59), abierto(4, 8), abierto(4, 19, 59), abierto(4, 20)))
        assertEquals(listOf(false, true, false), listOf(abierto(9, 9), abierto(9, 10), abierto(9, 18)))
    }

    private fun horas(dia: Int, hora: Int, minuto: Int) =
        Horario.horasDisponibles(GregorianCalendar(2027, 0, dia, hora, minuto)).map { it.comoTexto() }

    @Test
    fun `ofrece horas redondas y al cerrar pasa al dia siguiente, igual que el servidor`() {
        val tarde = horas(4, 15, 22)
        assertEquals(listOf("2027-01-04T15:40:00", "2027-01-04T17:30:00"), listOf(tarde.first(), tarde.last()))
        assertEquals(12, tarde.size)
        assertEquals(listOf("2027-01-04T19:50:00"), horas(4, 19, 35))
        assertEquals("2027-01-05T08:10:00", horas(4, 19, 55).first())
        assertEquals("2027-01-04T08:10:00", horas(4, 3, 0).first())
        assertEquals("El sábado abre a las 10", "2027-01-09T10:10:00", horas(8, 23, 58).first())
    }

    @Test
    fun `la hora se lee como se dice, con el dia solo si no es hoy`() {
        val ahora = "2027-01-04T15:22:00"
        assertEquals("a las 15:40", cuando("2027-01-04T15:40:00", ahora))
        assertEquals("el martes a las 8:10", cuando("2027-01-05T08:10:00", ahora))
        assertEquals("martes 8:10", horaLegible("2027-01-05T08:10:00", ahora))
    }
}
