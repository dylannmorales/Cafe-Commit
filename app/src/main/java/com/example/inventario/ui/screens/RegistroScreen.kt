package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeAcceso
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.models.RegistroRequest
import com.example.inventario.ui.components.BotonPrincipal
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.CampoClave
import com.example.inventario.ui.components.LogoConNombre
import com.example.inventario.utils.errorDeClave
import com.example.inventario.utils.errorDeCorreo
import com.example.inventario.utils.errorDeNombre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(navController: NavController) {
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var nombreError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val scope = rememberCoroutineScope()
    
    Scaffold(
        topBar = {
            BarraSuperior("Crear cuenta", onVolver = { navController.cerrar(Routes.REGISTRO) })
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
                size = 110,
                modifier = Modifier.padding(bottom = 24.dp)
            )
            
            // Mensaje de error
            errorMessage?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            
            // Mensaje de éxito
            successMessage?.let { success ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = success,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            
            // Nombre field
            OutlinedTextField(
                value = nombre,
                onValueChange = { 
                    nombre = it
                    nombreError = null
                    errorMessage = null
                },
                label = { Text("Nombre completo") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading,
                isError = nombreError != null,
                supportingText = nombreError?.let { 
                    { Text(text = it, color = MaterialTheme.colorScheme.error) }
                }
            )
            
            // Email field
            OutlinedTextField(
                value = email,
                onValueChange = { 
                    email = it
                    emailError = null
                    errorMessage = null
                },
                label = { Text("Correo electrónico") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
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
                ayuda = "Al menos 6 caracteres",
                error = passwordError,
                enabled = !isLoading,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Register button
            BotonPrincipal(
                onClick = {
                    errorMessage = null
                    successMessage = null
                    nombreError = errorDeNombre(nombre)
                    emailError = errorDeCorreo(email)
                    passwordError = errorDeClave(password)
                    if (nombreError != null || emailError != null || passwordError != null) return@BotonPrincipal
                    
                    isLoading = true
                    
                    scope.launch(Dispatchers.IO) {
                        try {
                            val response = RetrofitClient.usuarioApiService.registrarUsuario(
                                RegistroRequest(
                                    email = email.trim(),
                                    nombre = nombre.trim(),
                                    password = password
                                )
                            )
                            
                            // Cambiar al hilo principal para actualizar la UI
                            withContext(Dispatchers.Main) {
                                if (response.isSuccessful && response.body() != null) {
                                    // Registro exitoso
                                    successMessage = "Cuenta creada. Ahora inicia sesión."
                                    delay(1500)
                                    navController.cerrar(Routes.REGISTRO)
                                } else {
                                    errorMessage = response.mensajeDeAcceso("No se pudo crear la cuenta")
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
                },
                texto = "Registrarse",
                cargando = isLoading,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Link para volver al login
            TextButton(
                onClick = { navController.cerrar(Routes.REGISTRO) }
            ) {
                Text(
                    "¿Ya tienes cuenta? Inicia sesión",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}





