package com.example.inventario.avisos

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.inventario.BuildConfig
import com.example.inventario.MainActivity
import com.example.inventario.R
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.ui.EstadoPedido
import com.example.inventario.utils.SessionManager
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Avisa cuando un pedido está listo o el local lo cancela, aunque la app esté cerrada.
 *
 * El teléfono pregunta cada cierto rato, porque los avisos inmediatos necesitan un servicio externo (Firebase).
 * Con la pantalla apagada, Android puede atrasar la consulta unos minutos.
 */
object AvisosDePedido {
    private const val CANAL = "pedidos"
    private const val TRABAJO = "seguir-pedidos"
    private const val CLAVE_IDS = "ids"

    private fun prefs(context: Context) = context.getSharedPreferences("avisos", Context.MODE_PRIVATE)

    fun seguidos(context: Context): Set<Long> =
        prefs(context).getStringSet(CLAVE_IDS, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    internal fun guardarSeguidos(context: Context, ids: Set<Long>) =
        prefs(context).edit().putStringSet(CLAVE_IDS, ids.map { it.toString() }.toSet()).apply()

    fun seguir(context: Context, pedido: VentaResponse) {
        guardarSeguidos(context, seguidos(context) + pedido.id)
        try {
            programar(context, minutosHastaRevisar(pedido.horaEntrega, System.currentTimeMillis()), ExistingWorkPolicy.REPLACE)
        } catch (e: IllegalStateException) {
            // El pedido ya está hecho: sin aviso se puede seguir igual en Pedidos
            Log.w("AvisosDePedido", "No se pudo programar el aviso", e)
        }
    }

    /** Cuando lo cancela el propio cliente, no hace falta avisarle. */
    fun dejarDeSeguir(context: Context, id: Long) = guardarSeguidos(context, seguidos(context) - id)

    internal fun programar(context: Context, minutos: Long, politica: ExistingWorkPolicy) {
        // La demo responde sin conexión
        val red = if (BuildConfig.DEMO) NetworkType.NOT_REQUIRED else NetworkType.CONNECTED
        val trabajo = OneTimeWorkRequestBuilder<RevisarPedidos>()
            .setInitialDelay(minutos, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(red).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(TRABAJO, politica, trabajo)
    }

    /** Desde Android 13, la persona decide si acepta notificaciones. */
    fun faltaPermiso(context: Context) = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    internal fun mostrar(context: Context, id: Long, aviso: Aviso) {
        if (faltaPermiso(context)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CANAL, "Estado de tus pedidos", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val abrir = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.ABRIR_PEDIDOS, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_taza)
            .setColor(ContextCompat.getColor(context, R.color.marca))
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.texto)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(context, 0, abrir, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            )
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id.toInt(), notificacion)
        } catch (e: SecurityException) {
            // Quitó el permiso justo ahora
        }
    }
}

data class Aviso(val titulo: String, val texto: String)

/** Qué avisar de un pedido, o null si todavía no hay novedades. */
fun avisoDe(pedido: VentaResponse): Aviso? = when (EstadoPedido.de(pedido.estado)) {
    EstadoPedido.LISTO ->
        if (pedido.tipoEntrega == EntregaRequest.RETIRO) Aviso("Tu pedido está listo", "Pedido #${pedido.id}: pasa a buscarlo al local.")
        else Aviso("Tu pedido va en camino", "Pedido #${pedido.id}: ya salió del local.")
    EstadoPedido.CANCELADO -> Aviso("El local canceló tu pedido", "Pedido #${pedido.id}: no se preparará." + if (pedido.pago != null) " Devolvemos el pago a tu tarjeta." else "")
    else -> null
}

private const val MINUTOS_LEJOS = 15L
private const val MINUTOS_CERCA = 1L

/** Cerca de la hora se revisa seguido; si falta mucho, menos, para no gastar batería. */
fun minutosHastaRevisar(horaEntrega: String?, ahora: Long): Long {
    // En la demo los pedidos quedan listos en dos minutos, sin importar la hora elegida
    if (BuildConfig.DEMO) return MINUTOS_CERCA
    val hora = milisegundos(horaEntrega) ?: return MINUTOS_CERCA
    return if (hora - ahora > TimeUnit.MINUTES.toMillis(30)) MINUTOS_LEJOS else MINUTOS_CERCA
}

/** Un pedido que quedó olvidado en el local no se revisa para siempre. */
fun estaVencido(horaEntrega: String?, ahora: Long): Boolean =
    milisegundos(horaEntrega)?.let { ahora - it > TimeUnit.HOURS.toMillis(3) } ?: false

private fun milisegundos(hora: String?): Long? = try {
    hora?.let {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("America/Santiago") }.parse(it)?.time
    }
} catch (e: Exception) {
    null
}

class RevisarPedidos(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        val seguidos = AvisosDePedido.seguidos(context)
        // Al pedir la sesión también se carga su token
        if (seguidos.isEmpty() || !SessionManager.getInstance(context).isLoggedIn()) {
            AvisosDePedido.guardarSeguidos(context, emptySet())
            return Result.success()
        }
        val ahora = System.currentTimeMillis()
        val pedidos = try {
            val respuesta = RetrofitClient.ventaApiService.getVentas()
            if (respuesta.code() == 401) {
                AvisosDePedido.guardarSeguidos(context, emptySet())
                return Result.success()
            }
            respuesta.body()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (pedidos == null) {
            AvisosDePedido.programar(context, MINUTOS_LEJOS, ExistingWorkPolicy.APPEND_OR_REPLACE)
            return Result.success()
        }
        val propios = pedidos.filter { it.id in seguidos }
        propios.forEach { pedido -> avisoDe(pedido)?.let { AvisosDePedido.mostrar(context, pedido.id, it) } }
        val pendientes = propios.filter {
            avisoDe(it) == null && !EstadoPedido.de(it.estado).esFinal && !estaVencido(it.horaEntrega, ahora)
        }
        // Se vuelve a leer: pudo entrar un pedido nuevo mientras se consultaba
        val nuevos = AvisosDePedido.seguidos(context) - seguidos
        AvisosDePedido.guardarSeguidos(context, pendientes.map { it.id }.toSet() + nuevos)
        if (pendientes.isNotEmpty() && nuevos.isEmpty()) {
            val espera = pendientes.minOf { minutosHastaRevisar(it.horaEntrega, ahora) }
            AvisosDePedido.programar(context, espera, ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        return Result.success()
    }
}
