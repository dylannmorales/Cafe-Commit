package com.example.inventario.ui

import java.util.Calendar

/** Horario de atención del local, en horas completas. */
enum class Horario(private val abre: Int, private val cierra: Int) {
    SEMANA(8, 20),
    FIN_DE_SEMANA(10, 18);

    val texto get() = "$abre:00 a $cierra:00"

    companion object {
        fun del(dia: Calendar): Horario = when (dia.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY, Calendar.SUNDAY -> FIN_DE_SEMANA
            else -> SEMANA
        }

        fun estaAbierto(ahora: Calendar): Boolean {
            val horario = del(ahora)
            return ahora.get(Calendar.HOUR_OF_DAY) in horario.abre until horario.cierra
        }
    }
}
