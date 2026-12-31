package com.example.inventario.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private const val FORMATO_HORA = "yyyy-MM-dd'T'HH:mm:ss"

/** Horario de atención del local, en horas completas y siempre en la hora de Chile. */
enum class Horario(private val abre: Int, private val cierra: Int) {
    SEMANA(8, 20),
    FIN_DE_SEMANA(10, 18);

    val texto get() = "$abre:00 a $cierra:00"

    companion object {
        const val MINUTOS_PREPARACION = 10
        private const val CADA_MINUTOS = 10
        private const val HORAS_OFRECIDAS = 12

        fun ahora(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("America/Santiago"))

        private fun de(momento: Calendar): Horario {
            val dia = momento.get(Calendar.DAY_OF_WEEK)
            return if (dia == Calendar.SATURDAY || dia == Calendar.SUNDAY) FIN_DE_SEMANA else SEMANA
        }

        fun estaAbierto(ahora: Calendar): Boolean =
            de(ahora).let { ahora.get(Calendar.HOUR_OF_DAY) in it.abre until it.cierra }

        /** Las mismas horas que ofrece el servidor. En la app solo las usa la demo. */
        fun horasDisponibles(ahora: Calendar): List<Calendar> {
            val hora = (ahora.clone() as Calendar).apply {
                add(Calendar.SECOND, 59)
                add(Calendar.MINUTE, MINUTOS_PREPARACION)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                val sobra = get(Calendar.MINUTE) % CADA_MINUTOS
                if (sobra > 0) add(Calendar.MINUTE, CADA_MINUTOS - sobra)
            }
            if (hora.get(Calendar.HOUR_OF_DAY) >= de(hora).cierra) {
                hora.add(Calendar.DAY_OF_MONTH, 1)
                hora.alAbrir()
            } else if (hora.get(Calendar.HOUR_OF_DAY) < de(hora).abre) {
                hora.alAbrir()
            } else if (hora.get(Calendar.HOUR_OF_DAY) == de(hora).abre && hora.get(Calendar.MINUTE) < MINUTOS_PREPARACION) {
                hora.alAbrir()
            }
            return buildList {
                while (size < HORAS_OFRECIDAS && estaAbierto(hora)) {
                    add(hora.clone() as Calendar)
                    hora.add(Calendar.MINUTE, CADA_MINUTOS)
                }
            }
        }

        private fun Calendar.alAbrir() {
            set(Calendar.HOUR_OF_DAY, de(this).abre)
            set(Calendar.MINUTE, MINUTOS_PREPARACION)
        }
    }
}

/** Fecha y hora sin zona, como las envía el servidor: 2027-01-04T15:40:00 */
fun Calendar.comoTexto(): String =
    SimpleDateFormat(FORMATO_HORA, Locale.US).also { it.timeZone = timeZone }.format(time)

private val DIAS = listOf("domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado")

/** "15:40" si es el mismo día que [ahora], o "martes 8:10" si es otro. Ambas vienen del servidor. */
fun horaLegible(hora: String, ahora: String): String {
    val texto = hora.drop(11).take(5).removePrefix("0")
    if (hora.take(10) == ahora.take(10)) return texto
    val fecha = try {
        SimpleDateFormat(FORMATO_HORA, Locale.US).parse(hora) ?: return hora
    } catch (e: Exception) {
        return hora
    }
    return DIAS[Calendar.getInstance().apply { time = fecha }.get(Calendar.DAY_OF_WEEK) - 1] + " " + texto
}
