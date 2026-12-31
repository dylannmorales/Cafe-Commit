package com.example.inventario.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.inventario.ui.EstadoPedido

private val PASOS = EstadoPedido.entries - EstadoPedido.CANCELADO

/** Más grande que esto, los cuatro nombres no caben en una fila. */
private const val ESCALA_CON_NOMBRES = 1.2f

/** Un punto del historial: lleno si ya pasó, con un halo si está en curso y vacío si falta. */
private fun DrawScope.punto(centro: Offset, paso: EstadoPedido, actual: EstadoPedido, color: Color, pendiente: Color, fondo: Color) {
    val radio = 9.dp.toPx()
    if (paso == actual) drawCircle(color.copy(alpha = 0.3f), radio + 4.dp.toPx(), centro)
    val falta = paso > actual
    drawCircle(if (paso < actual) color else fondo, radio, centro)
    drawCircle(if (falta) pendiente else color, radio - 1.5.dp.toPx(), centro, style = Stroke(3.dp.toPx()))
}

/** El avance como un historial de commits, igual que el vapor del logo. Para la tarjeta de Inicio. */
@Composable
fun AvanceCorto(actual: EstadoPedido, esEnvio: Boolean, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.tertiary
    val texto = MaterialTheme.colorScheme.onTertiaryContainer
    val pendiente = texto.copy(alpha = 0.4f)
    val fondo = MaterialTheme.colorScheme.tertiaryContainer
    val conNombres = LocalDensity.current.fontScale <= ESCALA_CON_NOMBRES

    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = actual.nombrePara(esEnvio) },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            val tramo = size.width / PASOS.size
            fun centro(i: Int) = Offset(tramo * (i + 0.5f), size.height / 2)
            for (i in 1..PASOS.lastIndex) {
                drawLine(if (PASOS[i] <= actual) color else pendiente, centro(i - 1), centro(i), 3.dp.toPx())
            }
            PASOS.forEachIndexed { i, paso -> punto(centro(i), paso, actual, color, pendiente, fondo) }
        }
        if (conNombres) Row {
            PASOS.forEach { paso ->
                Text(
                    when (paso) {
                        EstadoPedido.EN_PREPARACION -> "Preparando"
                        EstadoPedido.LISTO -> if (esEnvio) "En camino" else "Listo"
                        else -> paso.nombre
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (paso == actual) FontWeight.Bold else FontWeight.Normal,
                    color = if (paso == actual) texto else texto.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Text(
                actual.nombrePara(esEnvio),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

/** El mismo historial, hacia abajo y con el detalle de cada paso. */
@Composable
fun AvanceCompleto(actual: EstadoPedido, esEnvio: Boolean, detalle: (EstadoPedido) -> String?, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val pendiente = MaterialTheme.colorScheme.outline
    val linea = MaterialTheme.colorScheme.outlineVariant
    val fondo = MaterialTheme.colorScheme.surface

    Column(modifier) {
        PASOS.forEach { paso ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Canvas(Modifier.width(28.dp).fillMaxHeight()) {
                    // Cada fila dibuja su mitad de la línea, y así calza aunque el texto sea más alto
                    val centro = Offset(size.width / 2, 12.dp.toPx())
                    val grosor = 4.dp.toPx()
                    if (paso != PASOS.first()) {
                        drawLine(if (paso <= actual) color else linea, centro.copy(y = 0f), centro, grosor)
                    }
                    if (paso != PASOS.last()) {
                        drawLine(if (paso < actual) color else linea, centro, centro.copy(y = size.height), grosor)
                    }
                    punto(centro, paso, actual, color, pendiente, fondo)
                }
                Column(Modifier.padding(bottom = if (paso == PASOS.last()) 0.dp else 14.dp)) {
                    Text(
                        paso.nombrePara(esEnvio),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (paso == actual) FontWeight.Bold else FontWeight.Medium,
                        color = if (paso <= actual) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    detalle(paso)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
