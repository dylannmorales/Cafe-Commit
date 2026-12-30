package com.example.inventario.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.inventario.R

/** Foto representativa de cada categoría. */
@DrawableRes
fun imagenDeCategoria(categoria: String?): Int = when (categoria) {
    "Café" -> R.drawable.cafe_kotlin
    "Té" -> R.drawable.tecompiler
    "Postres" -> R.drawable.tortabinary
    "Snacks" -> R.drawable.croissantdebug
    else -> R.drawable.logo_cafe_commit
}

/** Foto de los productos del menú, buscada por nombre; el resto usa la de su categoría. */
@DrawableRes
fun imagenDeProducto(nombre: String, categoria: String? = null): Int =
    when (nombre.trim().lowercase()) {
        "café kotlin" -> R.drawable.cafe_kotlin
        "té compiler" -> R.drawable.tecompiler
        "croissant debug" -> R.drawable.croissantdebug
        "sandwich function" -> R.drawable.sandwichfunction
        "torta binary" -> R.drawable.tortabinary
        "cappuccino code" -> R.drawable.capuccinocode
        "latte java" -> R.drawable.lattejava
        "muffin python" -> R.drawable.muffinpython
        else -> imagenDeCategoria(categoria)
    }

/** Muestra la foto elegida por el usuario y, si no hay o no se puede leer, la predeterminada. */
@Composable
fun ProductoImagen(
    nombre: String,
    categoria: String?,
    imagenUri: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap = remember(imagenUri) {
        if (imagenUri.isNullOrBlank()) {
            null
        } else {
            try {
                context.contentResolver.openInputStream(Uri.parse(imagenUri))?.use { input ->
                    BitmapFactory.decodeStream(input)
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = nombre,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Image(
            painter = painterResource(id = imagenDeProducto(nombre, categoria)),
            contentDescription = nombre,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    }
}
