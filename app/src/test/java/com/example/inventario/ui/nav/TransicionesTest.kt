package com.example.inventario.ui.nav

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import com.example.inventario.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** Lo que puede variar un color por redondeo al mezclar dos pantallas iguales. */
private const val REDONDEO = 3

/** Al cambiar de pantalla, las barras y el fondo no pueden aclararse ni un cuadro: eso se ve como un parpadeo. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TransicionesTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `en modo claro no parpadea`() = recorrer()

    @Test
    @Config(qualifiers = "+night")
    fun `en modo oscuro no parpadea`() = recorrer()

    private fun recorrer() {
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val quieta = colores()

        cambiar("Inicio a Cuenta", quieta) { pestana("Cuenta") }
        cambiar("Cuenta a Carrito", quieta) { pestana("Carrito") }
        cambiar("Carrito a Inicio", quieta) { pestana("Inicio") }
        cambiar("Inicio a Cuenta otra vez", quieta) { pestana("Cuenta") }
        // Estas dos pantallas no tienen barra inferior, así que ahí solo se miran la superior y el fondo
        cambiar("Cuenta a Nosotros", quieta.take(2)) {
            compose.onNode(hasText("Nosotros y nuestro local")).performClick()
        }
        cambiar("Nosotros a Cuenta", quieta.take(2)) {
            compose.onNode(hasContentDescription("Volver")).performClick()
        }
    }

    private fun pestana(nombre: String) {
        compose.onNode(hasText(nombre) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
    }

    private fun cambiar(cambio: String, esperados: List<Int>, accion: () -> Unit) {
        accion()
        val peor = (1..60).maxOf {
            compose.mainClock.advanceTimeByFrame()
            colores().zip(esperados, ::diferencia).max()
        }
        assertTrue("$cambio: un color cambió $peor de 255", peor <= REDONDEO)
    }

    private fun diferencia(uno: Int, otro: Int) = listOf(Color::red, Color::green, Color::blue)
        .maxOf { canal -> abs(canal(uno) - canal(otro)) }

    /** Barra superior, fondo y barra inferior, medidos en el borde izquierdo, donde no hay contenido. */
    private fun colores(): List<Int> = compose.runOnIdle {
        val vista: View = compose.activity.window.decorView
        val imagen = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
        vista.draw(Canvas(imagen))
        listOf(10, vista.height / 2, vista.height - 10).map { imagen.getPixel(2, it) }
    }
}
