package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.inventario.BuildConfig
import com.example.inventario.network.DemoInterceptor
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeAcceso
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.models.LoginRequest
import com.example.inventario.ui.components.BotonPrincipal
import com.example.inventario.ui.components.BotonSecundario
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.CampoClave
import com.example.inventario.ui.components.LogoConNombre
import com.example.inventario.ui.components.MensajeError
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.irAPestana
import com.example.inventario.ui.nav.cerrar
import com.example.inventario.utils.Favoritos
import com.example.inventario.utils.SessionManager
import com.example.inventario.utils.errorDeClave
import com.example.inventario.utils.errorDeCorreo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.Context
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current
    val sessionManager = remember { SessionManager.getInstance(context) }
    val scope = rememberCoroutineScope()
    
    fun ingresar(datos: LoginRequest) {
        errorMessage = null
        isLoading = true
        
        scope.launch(Dispatchers.IO) {
            try {
                val response = RetrofitClient.usuarioApiService.login(
                    datos
                )
                
                // Cambiar al hilo principal para actualizar la UI
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && response.body() != null) {
                        val loginResponse = response.body()!!
                        if (loginResponse.usuario != null) {
                            val usuario = loginResponse.usuario!!
                            // Guardar sesión del usuario
                            usuario.id?.let { userId ->
                                sessionManager.saveUserSession(
                                    userId,
                                    usuario.email,
                                    usuario.nombre,
                                    loginResponse.token,
                                    usuario.rol
                                )
                            }
                            Favoritos.conservarSinSesion(context)
                            // Vuelve a donde estaba, por ejemplo, al carrito
                            if (usuario.rol == "ADMIN") navController.irAPestana(Routes.INICIO)
                            else navController.cerrar(Routes.LOGIN)
                        } else {
                            errorMessage = loginResponse.mensaje ?: "Credenciales inválidas"
                        }
                    } else {
                        errorMessage = response.mensajeDeAcceso("No se pudo iniciar sesión")
                    }
                    isLoading = false
                }
            } catch (e: Exception) {
                // Cambiar al hilo principal para actualizar la UI
                withContext(Dispatchers.Main) {
                    errorMessage = e.mensajeDeConexion()
                    isLoading = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            BarraSuperior("Iniciar sesión", onVolver = { navController.cerrar(Routes.LOGIN) })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo de Café Commit animado
            LogoConNombre(
                size = 130,
                modifier = Modifier.padding(bottom = 24.dp)
            )
            
            // Mensaje de error
            errorMessage?.let { error ->
                MensajeError(error, Modifier.padding(bottom = 16.dp))
            }
            
            // Email field
            OutlinedTextField(
                value = email,
                onValueChange = { 
                    email = it
                    emailError = null
                    errorMessage = null
                },
                label = { Text("Correo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = MaterialTheme.shapes.small,
                enabled = !isLoading,
                isError = emailError != null,
                supportingText = emailError?.let { 
                    { Text(text = it, color = MaterialTheme.colorScheme.error) }
                }
            )
            
            CampoClave(
                valor = password,
                onCambiar = {
                    password = it
                    passwordError = null
                    errorMessage = null
                },
                error = passwordError,
                enabled = !isLoading
            )
            TextButton(
                onClick = { navController.navigate(Routes.recuperar(email.trim())) },
                modifier = Modifier.align(Alignment.End).padding(bottom = 8.dp)
            ) {
                Text("¿Olvidaste tu contraseña?")
            }
            
            // Login button
            BotonPrincipal(
                onClick = {
                    errorMessage = null
                    emailError = errorDeCorreo(email)
                    passwordError = errorDeClave(password)
                    if (emailError != null || passwordError != null) return@BotonPrincipal
                    
                    ingresar(LoginRequest(email.trim(), password))
                },
                texto = "Ingresar",
                cargando = isLoading,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Enlaces
            TextButton(onClick = { navController.navigate(Routes.REGISTRO) }) {
                Text("¿No tienes cuenta? Regístrate")
            }
            if (BuildConfig.DEMO) {
                Text(
                    "Versión de demostración",
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
                BotonSecundario("Probar como cliente", onClick = { ingresar(DemoInterceptor.CLIENTE) })
                Spacer(modifier = Modifier.height(8.dp))
                BotonSecundario("Probar como administrador", onClick = { ingresar(DemoInterceptor.ADMIN) })
            }
        }
    }
}
