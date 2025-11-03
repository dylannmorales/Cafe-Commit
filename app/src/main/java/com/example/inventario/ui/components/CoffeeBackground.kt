package com.example.inventario.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Colores para el fondo minimalista
private val CoffeeGradientStart = Color(0xFFF5E6D3) // CreamBeige
private val CoffeeGradientEnd = Color(0xFFFDF7F0)   // LightCream
private val CoffeeAccent = Color(0xFFD4C4B0).copy(alpha = 0.15f) // MediumBeige con opacidad
private val CoffeeDark = Color(0xFF6B4E3D).copy(alpha = 0.08f) // CoffeeLightBrown con opacidad

@Composable
fun CoffeeBackground(
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Degradado de fondo principal
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Gradiente suave
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CoffeeGradientStart,
                        CoffeeGradientEnd,
                        CoffeeGradientStart
                    ),
                    startY = 0f,
                    endY = size.height
                )
            )
            
            // Patrones sutiles de granos de café abstractos
            drawCoffeeBeansPattern()
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCoffeeBeansPattern() {
    val beanSize = 40f
    val spacing = 120f
    
    // Dibujar granos de café abstractos en un patrón
    for (x in 0..(size.width.toInt() / spacing.toInt())) {
        for (y in 0..(size.height.toInt() / spacing.toInt())) {
            val offsetX = x * spacing + (if (y % 2 == 0) spacing / 2 else 0f)
            val offsetY = y * spacing
            
            // Grano de café abstracto (forma ovalada)
            drawOval(
                color = CoffeeAccent,
                topLeft = Offset(offsetX, offsetY),
                size = Size(beanSize, beanSize * 1.5f)
            )
            
            // Línea divisoria sutil (como la ranura del grano)
            drawLine(
                color = CoffeeDark,
                start = Offset(offsetX + beanSize / 2, offsetY + beanSize * 0.3f),
                end = Offset(offsetX + beanSize / 2, offsetY + beanSize * 1.2f),
                strokeWidth = 2f
            )
        }
    }
    
    // Patrón de puntos sutiles adicionales
    val dotSpacing = 80f
    for (x in 0..(size.width.toInt() / dotSpacing.toInt())) {
        for (y in 0..(size.height.toInt() / dotSpacing.toInt())) {
            if ((x + y) % 3 == 0) { // Patrón espaciado
                drawCircle(
                    color = CoffeeDark,
                    radius = 3f,
                    center = Offset(x * dotSpacing + 30f, y * dotSpacing + 30f)
                )
            }
        }
    }
}

