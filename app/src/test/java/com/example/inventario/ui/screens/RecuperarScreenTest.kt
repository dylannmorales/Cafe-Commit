package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.compose.rememberNavController
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RecuperarScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun abrirPantalla() = compose.setContent { RecuperarScreen(rememberNavController(), "ana@example.com") }

    @Test
    fun `trae el correo escrito al iniciar sesion y rechaza uno mal escrito`() {
        compose.onNodeWithText("ana@example.com").assertIsDisplayed()

        compose.onNodeWithText("Correo").performTextReplacement("ana@")
        compose.onNodeWithText("Enviar código").performClick()

        compose.onNodeWithText("Escribe un correo válido, como nombre@correo.cl").assertIsDisplayed()
        compose.onNodeWithText("Código de 6 dígitos").assertDoesNotExist()
    }
}
