package com.example.inventario.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inventario.R

private val ColorVapor = Color(0xFFC47F3B)
private const val DURACION_MS = 4000

// Medidas en la cuadrícula de 108x108 de logo_taza.xml
private const val CUADRICULA = 108f
private const val GROSOR = 3.2f
private const val RADIO_COMMIT = 4f

private val tronco = Path().apply {
    moveTo(44f, 48f)
    lineTo(44f, 22f)
}
private val rama = Path().apply {
    moveTo(44f, 42f)
    cubicTo(44f, 36f, 57f, 40f, 57f, 31f)
}

/**
 * Logo de Café Commit: el vapor de la taza se dibuja como un historial de commits.
 * Con las animaciones del teléfono desactivadas, queda el dibujo completo.
 */
@Composable
fun LogoAnimado(
    modifier: Modifier = Modifier,
    size: Int = 150
) {
    val transicion = rememberInfiniteTransition(label = "vapor")
    val avance by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DURACION_MS, easing = LinearEasing)),
        label = "avance"
    )

    Box(modifier = modifier.size(size.dp)) {
        Image(
            painter = painterResource(id = R.drawable.logo_taza),
            contentDescription = "Logo de ${stringResource(R.string.app_name)}",
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            scale(this.size.width / CUADRICULA, pivot = Offset.Zero) { vapor(avance) }
        }
    }
}

/** Logo animado con el nombre de la cafetería debajo. */
@Composable
fun LogoConNombre(
    modifier: Modifier = Modifier,
    size: Int = 150
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LogoAnimado(size = size)
        Text(
            text = stringResource(R.string.app_name),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

private fun DrawScope.vapor(avance: Float) {
    // Al empezar cada vuelta se desvanece el dibujo anterior
    if (avance < 0.1f) {
        dibujarVapor(alpha = 1f - avance / 0.1f) { _, _ -> 1f }
    } else {
        dibujarVapor(alpha = 1f) { desde, hasta -> ((avance - desde) / (hasta - desde)).coerceIn(0f, 1f) }
    }
}

private fun DrawScope.dibujarVapor(alpha: Float, tramo: (Float, Float) -> Float) {
    trazo(tronco, tramo(0.12f, 0.45f), alpha)
    trazo(rama, tramo(0.25f, 0.5f), alpha)
    commit(Offset(44f, 42f), tramo(0.18f, 0.28f), alpha)
    commit(Offset(44f, 22f), tramo(0.42f, 0.52f), alpha)
    commit(Offset(57f, 31f), tramo(0.48f, 0.58f), alpha)
}

private fun DrawScope.trazo(camino: Path, avance: Float, alpha: Float) {
    if (avance == 0f) return
    val medida = PathMeasure().apply { setPath(camino, false) }
    val visible = Path()
    medida.getSegment(0f, medida.length * avance, visible, true)
    drawPath(visible, ColorVapor, alpha, Stroke(GROSOR, cap = StrokeCap.Round))
}

private fun DrawScope.commit(centro: Offset, avance: Float, alpha: Float) {
    drawCircle(ColorVapor, RADIO_COMMIT * avance, centro, alpha)
}
