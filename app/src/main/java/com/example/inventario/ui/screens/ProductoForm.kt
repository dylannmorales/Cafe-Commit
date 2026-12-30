package com.example.inventario.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.components.coloresTarjeta
import com.example.inventario.ui.components.BotonSecundario
import com.example.inventario.ui.components.BotonPrincipal
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.nav.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgregarProductoScreen(navController: NavController) {
    val productoViewModel: ProductoViewModel = viewModel()
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var imagenUri by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val pickImageLauncher = rememberLauncherForActivityResult(OpenDocument()) { uri: Uri? ->
        uri?.let {
            // Tomar permisos persistentes para la URI
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Si falla, continuar de todas formas
            }
            imagenUri = it.toString()
        }
    }
    
    val categoriasDb by productoViewModel.categorias.collectAsState(initial = emptyList())
    val categorias = remember(categoriasDb) { categoriasDb.map { it.nombre }.distinct() }
    val categoriaNombre = categoria
    
    Scaffold(
        topBar = {
            BarraSuperior("Agregar producto", onVolver = { navController.popBackStack() })
        },
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre *") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3
            )
            
            OutlinedTextField(
                value = precio,
                onValueChange = { precio = it },
                label = { Text("Precio *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            
            OutlinedTextField(
                value = stock,
                onValueChange = { stock = it },
                label = { Text("Stock") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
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
                    label = { Text("Categoría") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    if (categorias.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No hay categorías disponibles") },
                            onClick = { expanded = false }
                        )
                    } else {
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
            }
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clickable { 
                        pickImageLauncher.launch(arrayOf("image/*"))
                    },
                colors = coloresTarjeta()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (imagenUri != null) {
                            val context = LocalContext.current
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
            
                BotonPrincipal(
                    texto = "Guardar",
                    enabled = nombre.isNotBlank() && precio.isNotBlank() && categoria.isNotBlank(),
                    onClick = {
                        // Mapear nombre de categoría a ID que espera el servidor (1-4)
                        val idCategoria = when (categoriaNombre) {
                            "Café" -> 1
                            "Té" -> 2
                            "Postres" -> 3
                            "Snacks" -> 4
                            else -> categoriasDb.firstOrNull { it.nombre == categoriaNombre }?.idCategoria
                        }
                        val stockNum = stock.toIntOrNull() ?: 0
                        if (idCategoria != null && nombre.isNotBlank() && precio.isNotBlank()) {
                            productoViewModel.guardar(
                                nombre = nombre,
                                descripcion = descripcion,
                                precio = precio,
                                stock = stockNum,
                                idCategoria = idCategoria,
                                imagenUri = imagenUri
                            )
                            navController.popBackStack()
                        }
                    }
                )
                BotonSecundario("Cancelar", onClick = { navController.popBackStack() })
            }
        }
    }
}
