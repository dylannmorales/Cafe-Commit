package com.example.inventario.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.R
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.models.ProductoResponse
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.CoffeeBackground
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.CarritoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Modelo de datos para la UI
data class Producto(
    val id: Long,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val categoria: String,
    val stock: Int = 0,
    val imagenUri: String? = null
)

// Mapeo de IDs de categoría a nombres legibles
private fun categoriasLabel(idCategoria: Int?): String = when (idCategoria) {
    1 -> "Café"
    2 -> "Té"
    3 -> "Postres"
    4 -> "Snacks"
    else -> "Otros"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductosScreen(navController: NavController) {
    var searchQuery by remember { mutableStateOf("") }
    var productos by remember { mutableStateOf<List<Producto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val scope = rememberCoroutineScope()
    
    // Cargar productos del microservicio
    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                val response = RetrofitClient.productoApiService.obtenerTodosProductos()
                if (response.isSuccessful && response.body() != null) {
                    productos = response.body()!!.map { productoResponse ->
                        Producto(
                            id = productoResponse.id ?: 0L,
                            nombre = productoResponse.nombre,
                            descripcion = productoResponse.descripcion ?: "",
                            precio = productoResponse.precio,
                            categoria = categoriasLabel(productoResponse.idCategoria),
                            stock = productoResponse.stock ?: 0,
                            imagenUri = productoResponse.imagenUri
                        )
                    }
                    errorMessage = null
                } else {
                    errorMessage = "Error al cargar productos"
                }
            } catch (e: Exception) {
                errorMessage = "Error de conexión: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Productos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                ),
                actions = {
                    Button(
                        onClick = { navController.navigate(Routes.AGREGAR_PRODUCTO) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF2D1B1A)
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Agregar Producto",
                            modifier = Modifier.size(18.dp),
                            tint = Color(0xFF2D1B1A)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Agregar",
                            color = Color(0xFF2D1B1A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            CoffeeBackground()
            
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                // Mensaje de error
                errorMessage?.let { error ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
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
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filtro / Búsqueda", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLabelColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val productosFiltrados = productos.filter { 
                            it.nombre.contains(searchQuery, ignoreCase = true) ||
                            it.categoria.contains(searchQuery, ignoreCase = true)
                        }
                        
                        if (productosFiltrados.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "No hay productos disponibles",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(productosFiltrados) { producto ->
                                var mostrarMensaje by remember { mutableStateOf(false) }
                                
                                if (mostrarMensaje) {
                                    LaunchedEffect(Unit) {
                                        kotlinx.coroutines.delay(2000)
                                        mostrarMensaje = false
                                    }
                                }
                                
                                ProductoItem(
                                    producto = producto,
                                    mostrarAgregado = mostrarMensaje,
                                    onAddToCart = { 
                                        CarritoManager.agregarProducto(
                                            producto.id.toInt(),
                                            producto.nombre,
                                            producto.precio
                                        )
                                        mostrarMensaje = true
                                    },
                                    onDelete = {
                                        scope.launch(Dispatchers.IO) {
                                            try {
                                                RetrofitClient.productoApiService.eliminarProducto(producto.id)
                                                // Recargar productos
                                                val response = RetrofitClient.productoApiService.obtenerTodosProductos()
                                                if (response.isSuccessful && response.body() != null) {
                                                    productos = response.body()!!.map { productoResponse ->
                                                        Producto(
                                                            id = productoResponse.id ?: 0L,
                                                            nombre = productoResponse.nombre,
                                                            descripcion = productoResponse.descripcion ?: "",
                                                            precio = productoResponse.precio,
                                                            categoria = categoriasLabel(productoResponse.idCategoria),
                                                            stock = productoResponse.stock ?: 0,
                                                            imagenUri = productoResponse.imagenUri
                                                        )
                                                    }
                                                }
                                            } catch (e: Exception) {
                                                errorMessage = "Error al eliminar producto: ${e.message}"
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductoItem(
    producto: Producto,
    mostrarAgregado: Boolean = false,
    onAddToCart: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.cafe_kotlin), // Placeholder
                contentDescription = producto.nombre,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = producto.nombre,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = producto.descripcion,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$${producto.precio.toInt()}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = producto.categoria,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Stock: ${producto.stock}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddToCart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mostrarAgregado) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            Color(0xFF4A2C2A)
                    )
                ) {
                    Text(
                        if (mostrarAgregado) "✓ Agregado" else "Agregar +",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4A2C2A)
                    )
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Eliminar",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
