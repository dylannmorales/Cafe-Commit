package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RegistroScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun abrirPantalla() = compose.setContent { RegistroScreen(rememberNavController()) }

    private fun escribir(campo: String, texto: String) =
        compose.onNodeWithText(campo).performTextInput(texto)

    private fun registrarse() =
        compose.onNode(hasText("Registrarse") and hasClickAction()).performClick()

    private fun seVe(texto: String) = compose.onNodeWithText(texto).assertIsDisplayed()

    @Test
    fun `los campos vacios muestran un error cada uno`() {
        registrarse()

        seVe("El nombre es requerido")
        seVe("El correo es requerido")
        seVe("La contraseña es requerida")
        seVe("Debes confirmar tu contraseña")
    }

    @Test
    fun `los datos con mal formato se rechazan`() {
        escribir("Nombre completo", "Ana123")
        escribir("Correo electrónico", "ana@")
        escribir("Contraseña", "12345")
        escribir("Confirmar contraseña", "123456")
        registrarse()

        seVe("El nombre solo puede contener letras y espacios")
        seVe("El formato del correo no es válido")
        seVe("La contraseña debe tener al menos 6 caracteres")
        seVe("Las contraseñas no coinciden")
    }

    @Test
    fun `un nombre de una letra y una clave demasiado larga se rechazan`() {
        escribir("Nombre completo", "A")
        escribir("Contraseña", "a".repeat(51))
        registrarse()

        seVe("El nombre debe tener al menos 2 caracteres")
        seVe("La contraseña no puede tener más de 50 caracteres")
    }

    @Test
    fun `un nombre con tildes y eñe es valido`() {
        escribir("Nombre completo", "Íñigo Muñoz")
        registrarse()

        compose.onNodeWithText("El nombre solo puede contener letras y espacios").assertDoesNotExist()
        seVe("El correo es requerido")
    }
}
