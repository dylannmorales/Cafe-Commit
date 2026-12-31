package com.example.inventario.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.inventario.R
import com.example.inventario.network.models.PagoResponse
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.ui.components.formatPrecio
import com.example.inventario.ui.screens.destino
import com.example.inventario.ui.screens.esEnvio
import com.example.inventario.ui.screens.formatFecha
import com.example.inventario.ui.screens.nombre
import com.example.inventario.ui.screens.precioTotal
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** La app no está conectada al Servicio de Impuestos Internos, así que no puede emitir boletas. */
const val AVISO_NO_ES_BOLETA = "Este comprobante no es una boleta ni un documento tributario."

/** De un pedido cancelado no hay nada que acreditar. */
fun VentaResponse.tieneComprobante() = EstadoPedido.de(estado) != EstadoPedido.CANCELADO

/** Lo que va entre los productos y el total. Sin envío ni descuento, el subtotal sería el mismo total. */
fun VentaResponse.filasDeCobro(): List<Pair<String, String>> = buildList {
    val conDescuento = descuento?.takeIf { it > 0 }
    if (conDescuento != null || esEnvio()) add("Subtotal" to formatPrecio(detalles.orEmpty().sumOf { it.precioTotal() }))
    conDescuento?.let { add("Descuento por puntos" to "-" + formatPrecio(it)) }
    if (esEnvio()) envio?.let { add("Envío" to if (it > 0) formatPrecio(it) else "Gratis") }
}

/** Sin pago en línea, se paga al recibir el pedido. */
fun formaDePago(esEnvio: Boolean) = "Pagas al ${momentoDePago(esEnvio)}, en efectivo o con tarjeta."

private fun momentoDePago(esEnvio: Boolean) = if (esEnvio) "recibirlo" else "retirar"

fun VentaResponse.pago(): String = pago?.descripcion() ?: when (EstadoPedido.de(estado)) {
    EstadoPedido.CANCELADO -> "No se cobró."
    EstadoPedido.ENTREGADO -> "Pagado al ${momentoDePago(esEnvio())}."
    else -> formaDePago(esEnvio())
}

private fun PagoResponse.descripcion(): String {
    val conTarjeta = tarjeta?.let { " terminada en $it" }.orEmpty()
    val texto = when (estado) {
        PagoResponse.PAGADO -> "Pagado con Webpay, tarjeta$conTarjeta."
        PagoResponse.POR_DEVOLVER -> "El pago se está devolviendo a la tarjeta$conTarjeta."
        PagoResponse.DEVUELTO -> "El pago se devolvió a la tarjeta$conTarjeta."
        else -> "No se cobró."
    }
    return if (prueba == true) "$texto Es una prueba: no se cobró dinero." else texto
}

/** El comprobante como imagen, angosta como un ticket: se lee en el mismo chat donde se comparte. */
class Comprobante(private val context: Context, private val pedido: VentaResponse) {
    val nombreArchivo = "cafe-commit-pedido-${pedido.id}.png"

    private val tinta = Color.BLACK
    private val gris = Color.rgb(0x6B, 0x57, 0x50)
    private val normal = letra(R.font.figtree_regular)
    private val negrita = letra(R.font.figtree_bold)
    private val titulo = letra(R.font.bricolage_bold)

    private fun letra(id: Int): Typeface = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT

    fun escribir(salida: OutputStream) {
        val imagen = Bitmap.createBitmap(ANCHO * ESCALA, dibujar(null) * ESCALA, Bitmap.Config.ARGB_8888)
        val lienzo = Canvas(imagen)
        lienzo.drawColor(Color.WHITE)
        lienzo.scale(ESCALA.toFloat(), ESCALA.toFloat())
        dibujar(lienzo)
        if (!imagen.compress(Bitmap.CompressFormat.PNG, 100, salida)) throw IOException("No se pudo crear la imagen")
    }

    /** Lo guarda en la memoria temporal de la app y devuelve cómo compartir ese único archivo. */
    fun paraCompartir(): Intent {
        val carpeta = File(context.cacheDir, "comprobantes")
        // Tiene datos personales: no se acumulan los anteriores
        carpeta.deleteRecursively()
        if (!carpeta.mkdirs()) throw IOException("No se pudo crear $carpeta")
        val archivo = File(carpeta, nombreArchivo)
        archivo.outputStream().use(::escribir)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.archivos", archivo)
        val enviar = Intent(Intent.ACTION_SEND)
            .setType(TIPO)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        enviar.clipData = ClipData.newRawUri(null, uri)
        return Intent.createChooser(enviar, "Compartir comprobante")
    }

    fun guardarEn(uri: Uri) {
        val salida = context.contentResolver.openOutputStream(uri) ?: throw IOException("No se pudo abrir $uri")
        salida.use(::escribir)
    }

    /** Dibuja de arriba hacia abajo y devuelve el alto usado. Sin [lienzo] solo mide. */
    internal fun dibujar(lienzo: Canvas?): Int {
        var y = MARGEN

        fun texto(contenido: String, tamano: Float = 11f, tipo: Typeface = normal, color: Int = tinta, valor: String? = null) {
            val pincel = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = tamano
                typeface = tipo
                this.color = color
                fontFeatureSettings = "tnum"
            }
            val anchoValor = valor?.let { pincel.measureText(it) + SEPARACION } ?: 0f
            val parrafo = StaticLayout.Builder
                .obtain(contenido, 0, contenido.length, pincel, (ANCHO - 2 * MARGEN - anchoValor).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            lienzo?.let {
                it.save()
                it.translate(MARGEN, y)
                parrafo.draw(it)
                it.restore()
                if (valor != null) it.drawText(valor, ANCHO - MARGEN - pincel.measureText(valor), y + parrafo.getLineBaseline(0), pincel)
            }
            y += parrafo.height + 3
        }

        fun linea() {
            y += 7
            val pincel = Paint().apply { color = Color.rgb(0xE0, 0xD7, 0xD0); strokeWidth = 1f }
            lienzo?.drawLine(MARGEN, y, ANCHO - MARGEN, y, pincel)
            y += 10
        }

        ContextCompat.getDrawable(context, R.drawable.logo_cafe_commit)?.let { logo ->
            if (lienzo != null) {
                lienzo.save()
                lienzo.translate(ANCHO - MARGEN - LOGO, y)
                logo.setBounds(0, 0, LOGO, LOGO)
                logo.draw(lienzo)
                lienzo.restore()
            }
        }
        texto(context.getString(R.string.app_name), 20f, titulo)
        texto("Comprobante del pedido #${pedido.id}", tipo = negrita)
        texto(formatFecha(pedido.fechaVenta ?: pedido.fecha ?: ""), color = gris)
        linea()
        pedido.nombreCliente?.let { texto("A nombre de $it") }
        texto(if (pedido.esEnvio()) "Envío" + pedido.destino()?.let { " a $it" }.orEmpty() else "Retiro en el local")
        linea()
        pedido.detalles.orEmpty().forEach { detalle ->
            texto("${detalle.cantidad ?: 1} ${detalle.nombre()}", valor = formatPrecio(detalle.precioTotal()))
            Opcion.desdeCodigos(detalle.opciones).takeIf { it.isNotEmpty() }?.let { texto(it.descripcion(), 9.5f, color = gris) }
        }
        linea()
        pedido.filasDeCobro().forEach { (nombre, valor) -> texto(nombre, color = gris, valor = valor) }
        texto("Total", 14f, negrita, valor = formatPrecio(pedido.total))
        texto(pedido.pago())
        linea()
        texto(AVISO_NO_ES_BOLETA, 9.5f, color = gris)
        return (y + MARGEN).toInt()
    }

    companion object {
        const val TIPO = "image/png"

        internal const val ANCHO = 300

        /** Las medidas se dibujan al triple para que el texto se vea nítido al ampliar. */
        private const val ESCALA = 3
        private const val MARGEN = 24f
        private const val SEPARACION = 12f
        private const val LOGO = 48
    }
}
