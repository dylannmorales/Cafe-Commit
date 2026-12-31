package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProductoFormTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun abrirPantalla() = compose.setContent { ProductoFormScreen(rememberNavController()) }

    private fun guardar() = compose.onNodeWithText("Guardar").performScrollTo().performClick()

    private fun seVe(texto: String) = compose.onNodeWithText(texto).performScrollTo().assertIsDisplayed()

    @Test
    fun `guardar vacio explica que falta en cada campo`() {
        guardar()

        seVe("Escribe el nombre del producto")
        seVe("Escribe el precio")
        seVe("Escribe cuántas unidades hay. Puede ser 0")
        seVe("Elige una categoría")
        seVe("Revisa los campos marcados en rojo")
    }

    @Test
    fun `un precio muy alto se avisa y el error desaparece al corregir`() {
        compose.onNodeWithText("Precio *").performTextInput("1000000")
        guardar()
        seVe("El precio no puede superar $999.999")

        compose.onNodeWithText("Nombre *").performScrollTo().performTextInput("Mokaccino")
        compose.onNodeWithText("Escribe el nombre del producto").assertDoesNotExist()
    }
}
