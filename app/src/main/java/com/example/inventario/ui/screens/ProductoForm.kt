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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.ContentScale
import android.net.Uri
import coil.compose.AsyncImage
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.data.CATEGORIAS
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.network.direccionDeFoto
import com.example.inventario.network.models.ProductoRequest
import com.example.inventario.ui.nav.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductoFormScreen(navController: NavController, id: Int? = null) {
    val productoViewModel: ProductoViewModel = viewModel()
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }
    val productos by productoViewModel.productos.collectAsState(initial = emptyList())
    val original = productos.find { it.id == id }
    var expanded by remember { mutableStateOf(false) }
    var imagenUri by remember { mutableStateOf<String?>(null) }
    // Elegida en este teléfono; se sube al guardar
    var fotoNueva by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Solo al abrir: después no se pisa lo que se esté escribiendo
    LaunchedEffect(original != null) {
        original?.let {
            nombre = it.nombre
            descripcion = it.descripcion
            precio = it.precio.toLong().toString()
            stock = it.stock.toString()
            categoria = nombreDeCategoria(it.idCategoria)
            imagenUri = it.imagenUri
        }
    }

    fun terminar(fallo: String?) {
        guardando = false
        error = fallo
        if (fallo == null) navController.popBackStack()
    }

    if (confirmarEliminar && id != null) {
        Confirmar(
            titulo = "¿Eliminar $nombre?",
            texto = "Dejará de aparecer en el menú. No se puede deshacer.",
            accion = "Eliminar",
            onConfirmar = { guardando = true; productoViewModel.eliminar(id, ::terminar) },
            onCerrar = { confirmarEliminar = false }
        )
    }

    val elegirFoto = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) fotoNueva = uri
    }

    Scaffold(
        topBar = {
            BarraSuperior(if (id == null) "Agregar producto" else "Editar producto", onVolver = { navController.popBackStack() })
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
                onValueChange = { nombre = it.take(100) },
                label = { Text("Nombre *") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it.take(500) },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3
            )
            
            OutlinedTextField(
                value = precio,
                onValueChange = { precio = it.filter(Char::isDigit).take(7) },
                label = { Text("Precio *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            
            OutlinedTextField(
                value = stock,
                onValueChange = { stock = it.filter(Char::isDigit).take(5) },
                label = { Text("Stock *") },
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
                    label = { Text("Categoría *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    CATEGORIAS.forEach { cat ->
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
                    .height(180.dp)
                    .clickable { 
                        elegirFoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                    },
                colors = coloresTarjeta()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val foto = fotoNueva ?: direccionDeFoto(imagenUri)
                    if (foto != null) {
                        AsyncImage(
                            model = foto,
                            contentDescription = "Foto del producto. Toca para cambiarla",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            "Toca para elegir una foto",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
                error?.let { MensajeError(it) }
                val idCategoria = CATEGORIAS.indexOf(categoria) + 1
                val precioNumero = precio.toDoubleOrNull() ?: 0.0
                BotonPrincipal(
                    texto = "Guardar",
                    enabled = nombre.isNotBlank() && precioNumero > 0 && stock.isNotEmpty() && idCategoria > 0,
                    cargando = guardando,
                    onClick = {
                        guardando = true
                        productoViewModel.guardar(
                            id,
                            ProductoRequest(
                                nombre = nombre.trim(),
                                descripcion = descripcion.trim(),
                                precio = precioNumero,
                                idCategoria = idCategoria,
                                stock = stock.toInt(),
                                imagenUri = imagenUri
                            ),
                            fotoNueva,
                            ::terminar
                        )
                    }
                )
                BotonSecundario("Cancelar", onClick = { navController.popBackStack() })
                if (id != null) BotonPeligro("Eliminar producto", onClick = { confirmarEliminar = true })
            }
        }
    }
}
