package com.example.inventario.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.inventario.R
import com.example.inventario.network.direccionDeFoto

/** Foto representativa de cada categoría. */
@DrawableRes
fun imagenDeCategoria(categoria: String?): Int = when (categoria) {
    "Café" -> R.drawable.cafe_kotlin
    "Té" -> R.drawable.tecompiler
    "Postres" -> R.drawable.tortabinary
    "Snacks" -> R.drawable.croissantdebug
    else -> R.drawable.logo_cafe_commit
}

/**
 * Foto de los productos del menú, buscada por nombre; el resto usa la de su categoría.
 * Incluye los nombres del menú anterior, que pueden seguir en la base de datos.
 */
@DrawableRes
fun imagenDeProducto(nombre: String, categoria: String? = null): Int =
    when (nombre.trim().lowercase()) {
        "espresso" -> R.drawable.espresso
        "americano", "café kotlin" -> R.drawable.cafe_kotlin
        "cappuccino", "cappuccino code" -> R.drawable.capuccinocode
        "latte", "latte java" -> R.drawable.lattejava
        "latte helado" -> R.drawable.latte_helado
        "chocolate caliente" -> R.drawable.chocolate_caliente
        "té verde", "té compiler" -> R.drawable.tecompiler
        "té negro" -> R.drawable.te_negro
        "chai latte" -> R.drawable.chai_latte
        "matcha latte" -> R.drawable.matcha_latte
        "cheesecake" -> R.drawable.cheesecake
        "torta de chocolate", "torta binary" -> R.drawable.tortabinary
        "brownie" -> R.drawable.brownie
        "rollo de canela" -> R.drawable.rollo_canela
        "muffin de arándanos", "muffin python" -> R.drawable.muffinpython
        "galletas con chips" -> R.drawable.galletas_chips
        "croissant", "croissant debug" -> R.drawable.croissantdebug
        "croissant de almendras" -> R.drawable.croissant_almendras
        "sándwich en baguette", "sandwich function" -> R.drawable.sandwichfunction
        "tostada con palta" -> R.drawable.tostada_palta
        else -> imagenDeCategoria(categoria)
    }

/** Muestra la foto que subió el administrador. Si no hay, o mientras carga, usa la predeterminada. */
@Composable
fun ProductoImagen(
    nombre: String,
    categoria: String?,
    imagenUri: String?,
    modifier: Modifier = Modifier
) {
    val predeterminada = painterResource(id = imagenDeProducto(nombre, categoria))
    AsyncImage(
        model = direccionDeFoto(imagenUri),
        contentDescription = nombre,
        modifier = modifier,
        placeholder = predeterminada,
        error = predeterminada,
        fallback = predeterminada,
        contentScale = ContentScale.Crop
    )
}
