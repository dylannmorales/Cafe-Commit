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

        fun del(momento: Calendar): Horario {
            val dia = momento.get(Calendar.DAY_OF_WEEK)
            return if (dia == Calendar.SATURDAY || dia == Calendar.SUNDAY) FIN_DE_SEMANA else SEMANA
        }

        fun estaAbierto(ahora: Calendar): Boolean =
            del(ahora).let { ahora.get(Calendar.HOUR_OF_DAY) in it.abre until it.cierra }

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
            if (hora.get(Calendar.HOUR_OF_DAY) >= del(hora).cierra) {
                hora.add(Calendar.DAY_OF_MONTH, 1)
                hora.alAbrir()
            } else if (hora.get(Calendar.HOUR_OF_DAY) < del(hora).abre) {
                hora.alAbrir()
            } else if (hora.get(Calendar.HOUR_OF_DAY) == del(hora).abre && hora.get(Calendar.MINUTE) < MINUTOS_PREPARACION) {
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
            set(Calendar.HOUR_OF_DAY, del(this).abre)
            set(Calendar.MINUTE, MINUTOS_PREPARACION)
        }
    }
}

/** Fecha y hora sin zona, como las envía el servidor: 2027-01-04T15:40:00 */
fun Calendar.comoTexto(): String =
    SimpleDateFormat(FORMATO_HORA, Locale.US).also { it.timeZone = timeZone }.format(time)

private val DIAS = listOf("domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado")

/** Nulo si [hora] es del mismo día que [ahora]; si no, el nombre del día. */
private fun otroDia(hora: String, ahora: String): String? {
    if (hora.take(10) == ahora.take(10)) return null
    return try {
        val fecha = SimpleDateFormat(FORMATO_HORA, Locale.US).parse(hora)
        fecha?.let { DIAS[Calendar.getInstance().apply { time = it }.get(Calendar.DAY_OF_WEEK) - 1] }
    } catch (e: Exception) {
        null
    }
}

private fun horaYMinutos(hora: String) = hora.drop(11).take(5).removePrefix("0")

/** "15:40" si es hoy, o "martes 8:10" si es otro día. */
fun horaLegible(hora: String, ahora: String = Horario.ahora().comoTexto()): String =
    listOfNotNull(otroDia(hora, ahora), horaYMinutos(hora)).joinToString(" ")

/** Para seguir una frase: "a las 15:40" o "el martes a las 8:10". */
fun cuando(hora: String, ahora: String = Horario.ahora().comoTexto()): String =
    listOfNotNull(otroDia(hora, ahora)?.let { "el $it" }, "a las ${horaYMinutos(hora)}").joinToString(" ")
