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
}
