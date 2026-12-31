package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeAcceso
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.models.MensajeResponse
import com.example.inventario.network.models.RecuperarRequest
import com.example.inventario.network.models.RestablecerRequest
import com.example.inventario.ui.components.*
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar
import com.example.inventario.utils.SessionManager
import com.example.inventario.utils.errorDeClave
import com.example.inventario.utils.errorDeCodigo
import com.example.inventario.utils.errorDeCorreo
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.Response

private enum class Paso { CORREO, CODIGO, LISTO }

private const val ESPERA_REENVIO = 60

/** Recuperar la contraseña: pedir un código al correo y, con él, crear una nueva. */
@Composable
fun RecuperarScreen(navController: NavController, emailInicial: String = "") {
    var paso by rememberSaveable { mutableStateOf(Paso.CORREO) }
    var email by rememberSaveable { mutableStateOf(emailInicial) }
    var codigo by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var aviso by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var codigoError by remember { mutableStateOf<String?>(null) }
    var claveError by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }
    var espera by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val api = RetrofitClient.usuarioApiService

    LaunchedEffect(espera) {
        if (espera > 0) {
            delay(1000)
            espera--
        }
    }

    fun enviar(alTerminar: (String) -> Unit, llamada: suspend () -> Response<MensajeResponse>) {
        error = null
        cargando = true
        scope.launch {
            try {
                val respuesta = llamada()
                val cuerpo = respuesta.body()
                if (respuesta.isSuccessful && cuerpo != null) alTerminar(cuerpo.mensaje)
                else error = respuesta.mensajeDeAcceso("No pudimos completar el cambio. Intenta de nuevo.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.mensajeDeConexion()
            } finally {
                cargando = false
            }
        }
    }

    fun pedirCodigo() {
        emailError = errorDeCorreo(email)
        if (emailError != null) return
        enviar({ aviso = it; codigo = ""; codigoError = null; espera = ESPERA_REENVIO; paso = Paso.CODIGO }) {
            api.pedirCodigo(RecuperarRequest(email.trim()))
        }
    }

    fun cambiarClave() {
        codigoError = errorDeCodigo(codigo)
        claveError = errorDeClave(clave)
        if (codigoError == null && claveError == null) enviar({ paso = Paso.LISTO }) {
            api.restablecer(RestablecerRequest(email.trim(), codigo, clave))
        }
    }

    Scaffold(
        topBar = { BarraSuperior("Recuperar contraseña", onVolver = { navController.cerrar(Routes.RECUPERAR) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (paso) {
                Paso.CORREO -> {
                    Explicacion("¿Olvidaste tu contraseña?", "Escribe el correo de tu cuenta y te enviaremos un código para crear una nueva.")
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; emailError = null; error = null },
                        label = { Text("Correo") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !cargando,
                        isError = emailError != null,
                        supportingText = emailError?.let { { Text(it) } }
                    )
                    error?.let { MensajeError(it) }
                    BotonPrincipal("Enviar código", onClick = ::pedirCodigo, cargando = cargando)
                }
                Paso.CODIGO -> {
                    Explicacion("Crea una contraseña nueva", aviso)
                    OutlinedTextField(
                        value = codigo,
                        onValueChange = { texto -> codigo = texto.filter(Char::isDigit).take(6); codigoError = null; error = null },
                        label = { Text("Código de 6 dígitos") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !cargando,
                        isError = codigoError != null,
                        supportingText = codigoError?.let { { Text(it) } }
                    )
                    CampoClave(
                        valor = clave,
                        onCambiar = { clave = it; claveError = null; error = null },
                        etiqueta = "Contraseña nueva",
                        ayuda = "Al menos 6 caracteres",
                        error = claveError,
                        enabled = !cargando
                    )
                    error?.let { MensajeError(it) }
                    BotonPrincipal("Cambiar contraseña", onClick = ::cambiarClave, cargando = cargando)
                    TextButton(onClick = ::pedirCodigo, enabled = !cargando && espera == 0) {
                        Text(if (espera > 0) "Pedir otro código en $espera s" else "Pedir otro código")
                    }
                    TextButton(onClick = { paso = Paso.CORREO; error = null }, enabled = !cargando) {
                        Text("Usar otro correo")
                    }
                }
                Paso.LISTO -> {
                    Explicacion("Tu contraseña cambió", "Cerramos las sesiones que tenías abiertas. Ingresa con tu contraseña nueva.")
                    BotonPrincipal("Iniciar sesión", onClick = {
                        // Desde Mi cuenta había una sesión abierta, que ya no sirve
                        SessionManager.getInstance(context).logout()
                        navController.cerrar(Routes.RECUPERAR)
                        if (navController.currentDestination?.route != Routes.LOGIN) navController.navigate(Routes.LOGIN)
                    })
                }
            }
        }
    }
}

@Composable
private fun Explicacion(titulo: String, texto: String) {
    Text(titulo, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text(texto, fontSize = 16.sp, lineHeight = 24.sp)
}
