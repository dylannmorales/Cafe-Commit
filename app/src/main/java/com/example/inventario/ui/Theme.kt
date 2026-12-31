package com.example.inventario.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inventario.R

/*
 * Cómo se reparten los colores:
 *  - primary, el cobre del logo: botones, lo elegido y el avance. Nada más lo usa.
 *  - primaryContainer, cobre suave: fondo de lo elegido y de las acciones secundarias.
 *  - tertiaryContainer, el marrón de la marca: solo el pedido en curso.
 *  - surface, tarjetas y barras; surfaceVariant, buscador, cantidades y selectores.
 */
private val Marca = Color(0xFF4A2C2A)
private val CremaTexto = Color(0xFFFFF6EC)

private val ColoresClaros = lightColorScheme(
    primary = Color(0xFFA8500F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBE8D6),
    onPrimaryContainer = Color(0xFF241716),
    secondary = Color(0xFFA8500F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBE8D6),
    onSecondaryContainer = Color(0xFFA8500F),
    tertiary = Color(0xFFE89A50),
    onTertiary = Color(0xFF241716),
    tertiaryContainer = Marca,
    onTertiaryContainer = CremaTexto,
    background = Color(0xFFF8F6F4),
    onBackground = Color(0xFF241716),
    surface = Color.White,
    onSurface = Color(0xFF241716),
    surfaceVariant = Color(0xFFEFEAE5),
    onSurfaceVariant = Color(0xFF6B5750),
    surfaceTint = Color.White,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF85716A),
    outlineVariant = Color(0xFFE0D7D0),
    inverseSurface = Color(0xFF241716),
    inverseOnSurface = Color(0xFFF7EFE9),
    inversePrimary = Color(0xFFF2A65E),
    surfaceDim = Color(0xFFEFEAE5),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFEFEAE5)
)

private val ColoresOscuros = darkColorScheme(
    primary = Color(0xFFF2A65E),
    onPrimary = Color(0xFF2B1503),
    primaryContainer = Color(0xFF45290F),
    onPrimaryContainer = Color(0xFFF7EFE9),
    secondary = Color(0xFFF2A65E),
    onSecondary = Color(0xFF2B1503),
    secondaryContainer = Color(0xFF45290F),
    onSecondaryContainer = Color(0xFFF2A65E),
    tertiary = Color(0xFFF2A65E),
    onTertiary = Color(0xFF2B1503),
    tertiaryContainer = Color(0xFF3E2624),
    onTertiaryContainer = CremaTexto,
    background = Color(0xFF151010),
    onBackground = Color(0xFFF7EFE9),
    surface = Color(0xFF221918),
    onSurface = Color(0xFFF7EFE9),
    surfaceVariant = Color(0xFF302523),
    onSurfaceVariant = Color(0xFFC6B4AA),
    surfaceTint = Color(0xFF221918),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF9C877D),
    outlineVariant = Color(0xFF43342F),
    inverseSurface = Color(0xFFF7EFE9),
    inverseOnSurface = Color(0xFF241716),
    inversePrimary = Color(0xFFA8500F),
    surfaceDim = Color(0xFF151010),
    surfaceBright = Color(0xFF302523),
    surfaceContainerLowest = Color(0xFF151010),
    surfaceContainerLow = Color(0xFF221918),
    surfaceContainer = Color(0xFF221918),
    surfaceContainerHigh = Color(0xFF221918),
    surfaceContainerHighest = Color(0xFF302523)
)

private val Bricolage = FontFamily(Font(R.font.bricolage_bold, FontWeight.Bold))

private val Figtree = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold)
)

private fun titulo(tamano: Int, alto: Int) =
    TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = tamano.sp, lineHeight = alto.sp)

/** Todas las cifras ocupan el mismo ancho, así los precios quedan alineados. */
private fun texto(tamano: Int, alto: Int, peso: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Figtree, fontWeight = peso, fontSize = tamano.sp, lineHeight = alto.sp, fontFeatureSettings = "tnum")

private val Letras = Typography(
    displayLarge = titulo(48, 54),
    displayMedium = titulo(40, 46),
    displaySmall = titulo(34, 40),
    headlineLarge = titulo(32, 38),
    /** Nombre de la pantalla. */
    headlineMedium = titulo(30, 36),
    headlineSmall = titulo(24, 30),
    titleLarge = titulo(22, 28),
    /** Nombre de una sección. */
    titleMedium = titulo(19, 24),
    /** Nombre de un producto. */
    titleSmall = texto(17, 22, FontWeight.Bold),
    bodyLarge = texto(16, 22),
    bodyMedium = texto(15, 21),
    bodySmall = texto(14, 19),
    labelLarge = texto(16, 22, FontWeight.Bold),
    labelMedium = texto(13, 17, FontWeight.Medium),
    labelSmall = texto(12, 16, FontWeight.Medium)
)

/** Las esquinas de 14 son de controles y fotos; las de 20, de tarjetas. */
private val Formas = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun InventarioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ColoresOscuros else ColoresClaros,
        shapes = Formas,
        typography = Letras,
        content = content
    )
}
