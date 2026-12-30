package com.example.inventario.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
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
class LoginScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun abrirPantalla() = compose.setContent { LoginScreen(rememberNavController()) }

    private fun ingresar() = compose.onNodeWithText("Ingresar").performClick()

    private fun seVe(texto: String) = compose.onNodeWithText(texto).assertIsDisplayed()

    @Test
    fun `los campos vacios muestran un error cada uno`() {
        ingresar()

        seVe("El correo es requerido")
        seVe("La contraseña es requerida")
    }

    @Test
    fun `un correo mal escrito y una clave corta no se envian`() {
        compose.onNodeWithText("Correo").performTextInput("ana.cafecommit")
        compose.onNodeWithText("Contraseña").performTextInput("12345")
        ingresar()

        seVe("El formato del correo no es válido")
        seVe("La contraseña debe tener al menos 6 caracteres")
    }

    @Test
    fun `corregir el correo borra su error`() {
        ingresar()
        compose.onNodeWithText("Correo").performTextInput("ana@example.com")

        compose.onNodeWithText("El correo es requerido").assertDoesNotExist()
        seVe("La contraseña es requerida")
    }

    @Test
    fun `la contrasena se puede mostrar y volver a ocultar`() {
        compose.onNodeWithText("Contraseña").performTextInput("cafe123")
        compose.onNodeWithText("cafe123").assertDoesNotExist()

        compose.onNodeWithText("Mostrar").performClick()
        seVe("cafe123")

        compose.onNodeWithText("Ocultar").performClick()
        compose.onNodeWithText("cafe123").assertDoesNotExist()
    }
}
