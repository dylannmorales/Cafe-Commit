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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.CoffeeBackground
import com.example.inventario.ui.nav.Routes
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.inventario.ui.ProductoViewModel
data class Producto(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val categoria: String,
    val stock: Int = 0
)

private fun categoriasLabel(idCategoria: Int): String = when (idCategoria) {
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
    var sortBy by remember { mutableStateOf("Nombre") }
    val productoVm: ProductoViewModel = viewModel()
    val productosDb by productoVm.productos.collectAsState(initial = emptyList())
    
    // Datos simulados de productos
    val productos = remember(productosDb, searchQuery) {
        (listOf(
            Producto(1, "Café Kotlin", "Café negro inspirado en Kotlin", 2500.0, "Café", 10),
            Producto(2, "Té Compiler", "Té verde que compila ideas", 2000.0, "Té", 15),
            Producto(3, "Croissant Debug", "Croissant que arregla bugs", 2000.0, "Snacks", 8),
            Producto(4, "Sandwich Function", "Sandwich que siempre retorna", 4500.0, "Snacks", 12),
            Producto(5, "Torta Binary", "Torta de chocolate en código binario", 3500.0, "Postres", 5),
            Producto(6, "Cappuccino Code", "Café con espuma de código", 2800.0, "Café", 20),
            Producto(7, "Latte Java", "Café con leche estilo Java", 3000.0, "Café", 18),
            Producto(8, "Muffin Python", "Muffin que siempre funciona", 2200.0, "Postres", 7)
        ) + productosDb.map { p ->
            Producto(
                id = 1000 + p.id,
                nombre = p.nombre,
                descripcion = p.descripcion,
                precio = p.precio,
                categoria = categoriasLabel(p.idCategoria),
                stock = p.stock
            )
        })
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.inventario.ui.components.AnimatedLogo()
                        Text(
                            "Productos", 
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    }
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
                            contentColor = Color(0xFF2D1B1A) // DarkBrown más oscuro para mejor contraste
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
                            color = Color(0xFF2D1B1A), // DarkBrown más oscuro para mejor contraste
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
            // Fondo minimalista
            CoffeeBackground()
            
            // Contenido
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
            // Barra de búsqueda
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
            
            // Ordenar por
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Ordenar por: ",
                    color = Color(0xFF2D1B1A), // DarkBrown más oscuro para mejor contraste
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
                Text(
                    sortBy,
                    color = Color(0xFF4A2C2A), // CoffeeBrown para mejor contraste
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            
            // Lista de productos
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(productos.filter { 
                    it.nombre.contains(searchQuery, ignoreCase = true) ||
                    it.categoria.contains(searchQuery, ignoreCase = true)
                }) { producto ->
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
                        productoVm = productoVm,
                        onAddToCart = { 
                            com.example.inventario.ui.CarritoManager.agregarProducto(
                                producto.id,
                                producto.nombre,
                                producto.precio
                            )
                            mostrarMensaje = true
                        }
                    )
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
    productoVm: ProductoViewModel,
    onAddToCart: () -> Unit
) {
    val esProductoDeBD = producto.id > 1000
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
            // Imagen del producto
            Image(
                painter = painterResource(
                    id = when {
                        producto.id <= 8 -> when(producto.id) {
                            1 -> R.drawable.cafe_kotlin
                            2 -> R.drawable.tecompiler
                            3 -> R.drawable.croissantdebug
                            4 -> R.drawable.sandwichfunction
                            5 -> R.drawable.tortabinary
                            6 -> R.drawable.capuccinocode
                            7 -> R.drawable.lattejava
                            8 -> R.drawable.muffinpython
                            else -> R.drawable.cafe_kotlin
                        }
                        else -> R.drawable.cafe_kotlin // Placeholder para productos de BD
                    }
                ),
                contentDescription = producto.nombre,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Información del producto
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
            
            // Botones de acción
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Botón agregar al carrito
                Button(
                    onClick = onAddToCart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mostrarAgregado) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            Color(0xFF4A2C2A) // CoffeeBrown oscuro
                    )
                ) {
                    Text(
                        if (mostrarAgregado) "✓ Agregado" else "Agregar +",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                // Botón eliminar (solo para productos de BD)
                if (esProductoDeBD) {
                    Button(
                        onClick = { productoVm.eliminar(producto.id) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4A2C2A) // CoffeeBrown oscuro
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
}
