package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.models.RegistroRequest
import com.example.inventario.ui.components.PulseLogo
import com.example.inventario.R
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
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var nombreError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }
    
    val scope = rememberCoroutineScope()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Registro", 
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                }
            )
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
            // Logo de KoffeLin animado
            PulseLogo(
                logoResId = R.drawable.koffelin_logo,
                size = 150,
                durationMillis = 1800,
                minScale = 0.92f,
                maxScale = 1.08f,
                contentDescription = "Logo KoffeLin",
                modifier = Modifier.padding(bottom = 32.dp)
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
            
            // Password field
            OutlinedTextField(
                value = password,
                onValueChange = { 
                    password = it
                    passwordError = null
                    confirmPasswordError = null
                    errorMessage = null
                },
                label = { Text("Contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading,
                isError = passwordError != null,
                supportingText = passwordError?.let { 
                    { Text(text = it, color = MaterialTheme.colorScheme.error) }
                }
            )
            
            // Confirm Password field
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { 
                    confirmPassword = it
                    confirmPasswordError = null
                    errorMessage = null
                },
                label = { Text("Confirmar contraseña") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading,
                isError = confirmPasswordError != null,
                supportingText = confirmPasswordError?.let { 
                    { Text(text = it, color = MaterialTheme.colorScheme.error) }
                }
            )
            
            // Register button
            Button(
                onClick = {
                    errorMessage = null
                    successMessage = null
                    nombreError = null
                    emailError = null
                    passwordError = null
                    confirmPasswordError = null
                    
                    var hasErrors = false
                    
                    // Validación de nombre
                    if (nombre.isBlank()) {
                        nombreError = "El nombre es requerido"
                        hasErrors = true
                    } else if (nombre.trim().length < 2) {
                        nombreError = "El nombre debe tener al menos 2 caracteres"
                        hasErrors = true
                    } else if (!nombre.trim().matches(Regex("^[a-zA-ZáéíóúÁÉÍÓÚñÑüÜ\\s]+$"))) {
                        nombreError = "El nombre solo puede contener letras y espacios"
                        hasErrors = true
                    } else if (nombre.trim().length > 100) {
                        nombreError = "El nombre no puede tener más de 100 caracteres"
                        hasErrors = true
                    }
                    
                    // Validación de email
                    if (email.isBlank()) {
                        emailError = "El correo es requerido"
                        hasErrors = true
                    } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                        emailError = "El formato del correo no es válido"
                        hasErrors = true
                    }
                    
                    // Validación de contraseña
                    if (password.isBlank()) {
                        passwordError = "La contraseña es requerida"
                        hasErrors = true
                    } else if (password.length < 6) {
                        passwordError = "La contraseña debe tener al menos 6 caracteres"
                        hasErrors = true
                    } else if (password.length > 50) {
                        passwordError = "La contraseña no puede tener más de 50 caracteres"
                        hasErrors = true
                    }
                    
                    // Validación de confirmación de contraseña
                    if (confirmPassword.isBlank()) {
                        confirmPasswordError = "Debes confirmar tu contraseña"
                        hasErrors = true
                    } else if (password != confirmPassword) {
                        confirmPasswordError = "Las contraseñas no coinciden"
                        hasErrors = true
                    }
                    
                    if (hasErrors) {
                        return@Button
                    }
                    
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
                                    successMessage = "¡Registro exitoso! Redirigiendo al login..."
                                    delay(1500)
                                    navController.popBackStack()
                                } else {
                                    val errorBody = response.errorBody()?.string()
                                    errorMessage = errorBody ?: "Error al registrar usuario"
                                }
                                isLoading = false
                            }
                        } catch (e: Exception) {
                            // Cambiar al hilo principal para actualizar la UI
                            withContext(Dispatchers.Main) {
                                val errorMsg = when {
                                    e.message?.contains("Failed to connect") == true || 
                                    e.message?.contains("Unable to resolve host") == true ||
                                    e.message?.contains("Connection refused") == true -> {
                                        "No se puede conectar al servidor. Verifica que:\n" +
                                        "• El servidor esté corriendo\n" +
                                        "• Tu teléfono esté en la misma red WiFi\n" +
                                        "• La IP del servidor sea correcta (192.168.1.6)"
                                    }
                                    e.message?.contains("timeout") == true -> {
                                        "Tiempo de espera agotado. El servidor no responde."
                                    }
                                    else -> {
                                        "Error de conexión: ${e.message ?: "Error desconocido"}"
                                    }
                                }
                                errorMessage = errorMsg
                                isLoading = false
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White
                    )
                } else {
                    Text(
                        "Registrarse",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            
            // Link para volver al login
            TextButton(
                onClick = { navController.popBackStack() }
            ) {
                Text(
                    "¿Ya tienes cuenta? Inicia sesión",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}





