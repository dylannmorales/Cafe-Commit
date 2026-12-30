package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.inventario.network.models.LoginRequest
import com.example.inventario.ui.components.PulseLogo
import com.example.inventario.utils.SessionManager
import com.example.inventario.R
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
    var rememberMe by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current
    val sessionManager = remember { SessionManager.getInstance(context) }
    val scope = rememberCoroutineScope()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Login", 
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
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
            
            // Email field
            OutlinedTextField(
                value = email,
                onValueChange = { 
                    email = it
                    emailError = null
                    errorMessage = null
                },
                label = { Text("Correo") },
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
            
            // Remember me switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    enabled = !isLoading
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Recordarme")
            }
            
            // Login button
            Button(
                onClick = {
                    errorMessage = null
                    emailError = null
                    passwordError = null
                    
                    var hasErrors = false
                    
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
                    }
                    
                    if (hasErrors) {
                        return@Button
                    }
                    
                    isLoading = true
                    
                    scope.launch(Dispatchers.IO) {
                        try {
                            val response = RetrofitClient.usuarioApiService.login(
                                LoginRequest(
                                    email = email.trim(),
                                    password = password
                                )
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
                                        // Login exitoso - navegar a inicio
                                        navController.navigate("inicio") {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    } else {
                                        errorMessage = loginResponse.mensaje ?: "Credenciales inválidas"
                                    }
                                } else {
                                    val errorBody = response.errorBody()?.string()
                                    errorMessage = errorBody ?: "Error al iniciar sesión"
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
                        "Ingresar",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            
            // Links row: Olvidaste contraseña y Registrarte
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { /* TODO: Implementar recuperación de contraseña */ }
                ) {
                    Text(
                        "¿Olvidaste tu contraseña?",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp
                    )
                }
                
                TextButton(
                    onClick = { navController.navigate("registro") }
                ) {
                    Text(
                        "Registrarte",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
