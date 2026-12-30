package com.example.inventario.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta de colores inspirada en el logo de Café Commit
private val CoffeeBrown = Color(0xFF4A2C2A)      // Marrón oscuro del fondo del logo
private val CoffeeLightBrown = Color(0xFF6B4E3D)  // Marrón medio
private val CreamBeige = Color(0xFFF5E6D3)       // Beige claro/crema de la taza
private val LightCream = Color(0xFFFDF7F0)       // Beige muy claro
private val MediumBeige = Color(0xFFD4C4B0)     // Beige medio de las líneas de código
private val DarkBrown = Color(0xFF2D1B1A)       // Marrón muy oscuro para texto

private val CafeCommitLightColorScheme = lightColorScheme(
    primary = CoffeeBrown,
    onPrimary = CreamBeige,
    primaryContainer = CoffeeLightBrown,
    onPrimaryContainer = LightCream,
    secondary = MediumBeige,
    onSecondary = DarkBrown,
    secondaryContainer = CreamBeige,
    onSecondaryContainer = CoffeeBrown,
    tertiary = CoffeeLightBrown,
    onTertiary = LightCream,
    tertiaryContainer = MediumBeige,
    onTertiaryContainer = DarkBrown,
    background = LightCream,
    onBackground = DarkBrown,
    surface = LightCream,
    onSurface = DarkBrown,
    surfaceVariant = CreamBeige,
    onSurfaceVariant = CoffeeBrown,
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF8C7361),
    outlineVariant = CreamBeige,
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF313033),
    inverseOnSurface = Color(0xFFF4EFF4),
    inversePrimary = MediumBeige,
    surfaceDim = Color(0xFFDDD6D0),
    surfaceBright = Color(0xFFFFFBF7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F0EA),
    surfaceContainer = Color(0xFFF1EAE4),
    surfaceContainerHigh = Color(0xFFEBE4DE),
    surfaceContainerHighest = Color(0xFFE5DED8)
)

private val CafeCommitDarkColorScheme = darkColorScheme(
    primary = MediumBeige,
    onPrimary = DarkBrown,
    primaryContainer = CoffeeLightBrown,
    onPrimaryContainer = LightCream,
    secondary = CreamBeige,
    onSecondary = CoffeeBrown,
    secondaryContainer = CoffeeLightBrown,
    onSecondaryContainer = LightCream,
    tertiary = MediumBeige,
    onTertiary = DarkBrown,
    tertiaryContainer = CoffeeLightBrown,
    onTertiaryContainer = LightCream,
    background = DarkBrown,
    onBackground = LightCream,
    surface = DarkBrown,
    onSurface = LightCream,
    surfaceVariant = CoffeeBrown,
    onSurfaceVariant = CreamBeige,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFFA89484),
    outlineVariant = CoffeeBrown,
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE6E1E5),
    inverseOnSurface = Color(0xFF313033),
    inversePrimary = CoffeeBrown,
    surfaceDim = Color(0xFF1A1614),
    surfaceBright = Color(0xFF413C38),
    surfaceContainerLowest = Color(0xFF141210),
    surfaceContainerLow = Color(0xFF1F1B19),
    surfaceContainer = Color(0xFF231F1D),
    surfaceContainerHigh = Color(0xFF2E2927),
    surfaceContainerHighest = Color(0xFF393431)
)

@Composable
fun InventarioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        CafeCommitDarkColorScheme
    } else {
        CafeCommitLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
