package com.example.inventario.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.inventario.BuildConfig
import java.io.ByteArrayOutputStream

/** Ruta de las fotos en el servicio de productos, seguida del id de cada una. */
const val RUTA_FOTOS = "/api/productos/fotos/"

private const val LADO_MAXIMO = 1024
private const val CALIDAD = 85

/**
 * Dirección desde donde se carga la foto de un producto, o null si no tiene. El servidor guarda solo
 * la ruta, así la foto se sigue viendo aunque el servidor cambie de dirección.
 */
fun direccionDeFoto(imagenUri: String?): String? = when {
    imagenUri.isNullOrBlank() -> null
    imagenUri.startsWith(RUTA_FOTOS) -> BuildConfig.URL_PRODUCTOS.trimEnd('/') + imagenUri
    // La guardó una versión anterior: solo se puede abrir en el teléfono donde se eligió
    imagenUri.startsWith("content:") -> imagenUri
    else -> null
}

/** Achica la foto elegida y la deja derecha, en JPEG. Devuelve null si no se puede leer. */
suspend fun prepararFoto(context: Context, uri: Uri): ByteArray? {
    val pedido = ImageRequest.Builder(context)
        .data(uri)
        .size(LADO_MAXIMO)
        .scale(Scale.FIT)
        // Sin esto, una foto chica se agranda hasta el máximo
        .precision(Precision.INEXACT)
        .allowHardware(false)
        .build()
    val original = context.imageLoader.execute(pedido).drawable?.toBitmap() ?: return null
    // JPEG no tiene transparencia: sin este fondo, lo transparente queda negro
    val conFondo = Bitmap.createBitmap(original.width, original.height, Bitmap.Config.ARGB_8888)
    Canvas(conFondo).apply {
        drawColor(Color.WHITE)
        drawBitmap(original, 0f, 0f, null)
    }
    return ByteArrayOutputStream().also { conFondo.compress(Bitmap.CompressFormat.JPEG, CALIDAD, it) }.toByteArray()
}
