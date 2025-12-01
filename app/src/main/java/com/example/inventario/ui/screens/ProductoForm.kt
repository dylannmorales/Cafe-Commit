package com.example.inventario.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.models.ProductoRequest
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.nav.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgregarProductoScreen(navController: NavController) {
    val context = LocalContext.current
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var imagenUri by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val scope = rememberCoroutineScope()
    
    // Mapeo de categorías
    val categorias = listOf("Café", "Té", "Postres", "Snacks", "Otros")
    val categoriaIdMap = mapOf(
        "Café" to 1,
        "Té" to 2,
        "Postres" to 3,
        "Snacks" to 4,
        "Otros" to 5
    )

    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        imagenUri = uri?.toString()
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Agregar producto", 
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mensaje de error
            errorMessage?.let { error ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
            
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it; errorMessage = null },
                label = { Text("Nombre *") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                isError = nombre.isEmpty(),
                enabled = !isLoading
            )
            
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3,
                enabled = !isLoading
            )
            
            OutlinedTextField(
                value = precio,
                onValueChange = { precio = it; errorMessage = null },
                label = { Text("Precio *") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                isError = precio.isEmpty(),
                enabled = !isLoading
            )
            
            OutlinedTextField(
                value = stock,
                onValueChange = { stock = it },
                label = { Text("Stock") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading
            )
            
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    readOnly = true,
                    value = categoria.ifEmpty { "Seleccionar categoría" },
                    onValueChange = {},
                    label = { Text("Categoría *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isLoading
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    categorias.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                categoria = cat
                                expanded = false
                            }
                        )
                    }
                }
            }
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clickable(enabled = !isLoading) { pickImageLauncher.launch("image/*") },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (imagenUri != null) {
                            val bmp = remember(imagenUri) {
                                try {
                                    context.contentResolver.openInputStream(Uri.parse(imagenUri)).use { input ->
                                        if (input != null) BitmapFactory.decodeStream(input) else null
                                    }
                                } catch (_: Exception) { null }
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(), 
                                    contentDescription = "Imagen seleccionada",
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        } else {
                            Text(
                                "Toca para seleccionar imagen",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        errorMessage = null
                        
                        // Validaciones
                        if (nombre.isBlank()) {
                            errorMessage = "El nombre es requerido"
                            return@Button
                        }
                        if (precio.isBlank()) {
                            errorMessage = "El precio es requerido"
                            return@Button
                        }
                        val precioNum = precio.toDoubleOrNull()
                        if (precioNum == null || precioNum <= 0) {
                            errorMessage = "El precio debe ser un número válido mayor a 0"
                            return@Button
                        }
                        if (categoria.isBlank()) {
                            errorMessage = "La categoría es requerida"
                            return@Button
                        }
                        
                        isLoading = true
                        
                        scope.launch(Dispatchers.IO) {
                            try {
                                val productoRequest = ProductoRequest(
                                    nombre = nombre.trim(),
                                    descripcion = descripcion.trim().takeIf { it.isNotBlank() },
                                    precio = precioNum,
                                    idCategoria = categoriaIdMap[categoria],
                                    imagenUri = imagenUri,
                                    stock = stock.toIntOrNull() ?: 0
                                )
                                
                                val response = RetrofitClient.productoApiService.crearProducto(productoRequest)
                                
                                if (response.isSuccessful && response.body() != null) {
                                    // Producto creado exitosamente
                                    withContext(Dispatchers.Main) {
                                        navController.popBackStack()
                                    }
                                } else {
                                    val errorBody = response.errorBody()?.string()
                                    errorMessage = errorBody ?: "Error al crear producto"
                                }
                            } catch (e: Exception) {
                                errorMessage = "Error de conexión: ${e.message}"
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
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
                            "Guardar",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                OutlinedButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isLoading
                ) {
                    Text(
                        "Cancelar",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
