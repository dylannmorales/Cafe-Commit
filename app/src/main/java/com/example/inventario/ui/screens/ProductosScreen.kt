package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.R
import com.example.inventario.ui.components.formatPrecio
import com.example.inventario.ui.components.coloresTarjeta
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.ProductoImagen
import com.example.inventario.ui.nav.Routes
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.inventario.data.CATEGORIAS
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.sinTildes
import com.example.inventario.ui.components.ChipOpcion
import com.example.inventario.ui.EstadoMenu
import com.example.inventario.ui.esBebida
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.utils.Favoritos
import com.example.inventario.utils.SessionManager

// Modelo de datos para la UI (diferente al de BD)
data class Producto(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val categoria: String,
    val stock: Int = 0,
    val imagenUri: String? = null
)

const val CATEGORIA_FAVORITOS = "Favoritos"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductosScreen(
    navController: NavController,
    categoriaInicial: String = "",
    busquedaInicial: String = ""
) {
    var searchQuery by rememberSaveable { mutableStateOf(busquedaInicial) }
    var categoria by rememberSaveable { mutableStateOf(categoriaInicial) }
    val productoVm: ProductoViewModel = viewModel()
    val context = LocalContext.current
    val esAdmin = remember { SessionManager.getInstance(context).esAdmin() }
    val productosDb by productoVm.productos.collectAsState(initial = emptyList())
    
    val estadoMenu by productoVm.estadoMenu.collectAsState()
    val favoritos = remember { Favoritos(context) }
    
    val productos = remember(productosDb) {
        productosDb.sortedWith(compareBy({ it.idCategoria }, { it.id })).map { p ->
            Producto(
                id = p.id,
                nombre = p.nombre,
                descripcion = p.descripcion,
                precio = p.precio,
                categoria = nombreDeCategoria(p.idCategoria),
                stock = p.stock,
                imagenUri = p.imagenUri
            )
        }
    }
    
    Scaffold(
        topBar = {
            BarraSuperior("Menú") {
                if (esAdmin) {
                    TextButton(onClick = { navController.navigate(Routes.AGREGAR_PRODUCTO) }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = colorResource(R.color.logo_fondo))
                        Text("Agregar", color = colorResource(R.color.logo_fondo), fontWeight = FontWeight.Bold)
                    }
                }
            }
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
            ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar productos...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Borrar la búsqueda")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                singleLine = true,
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
            
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("") + CATEGORIAS + CATEGORIA_FAVORITOS) { opcion ->
                    ChipOpcion(opcion.ifEmpty { "Todos" }, categoria == opcion, onClick = { categoria = opcion })
                }
            }
            
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val buscado = searchQuery.trim().sinTildes()
                val visibles = productos.filter {
                    (categoria.isEmpty() || it.categoria == categoria ||
                        (categoria == CATEGORIA_FAVORITOS && it.id in favoritos.ids)) &&
                        "${it.nombre} ${it.categoria} ${it.descripcion}".sinTildes().contains(buscado)
                }
                if (estadoMenu == EstadoMenu.FALLO) {
                    item {
                        Column {
                            Text(
                                if (productos.isEmpty()) "No pudimos cargar el menú. Revisa tu conexión."
                                else "No pudimos actualizar el menú. Los precios y el stock podrían haber cambiado.",
                                fontSize = 14.sp
                            )
                            TextButton(onClick = productoVm::cargarProductosDelServidor) { Text("Intentar de nuevo") }
                        }
                    }
                }
                if (productos.isEmpty() && estadoMenu == EstadoMenu.CARGANDO) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                if (visibles.isEmpty() && (productos.isNotEmpty() || estadoMenu == EstadoMenu.LISTO)) {
                    item {
                        Text(
                            if (productos.isEmpty()) "Todavía no hay productos en el menú."
                            else if (categoria == CATEGORIA_FAVORITOS) "Aún no tienes favoritos. Toca el corazón de un producto para guardarlo."
                            else "No encontramos productos con ese filtro.",
                            fontSize = 14.sp
                        )
                    }
                }
                items(visibles, key = { it.id }) { producto ->
                    var mostrarMensaje by remember { mutableStateOf(false) }
                    
                    // Ocultar mensaje después de 2 segundos
                    if (mostrarMensaje) {
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(2000)
                            mostrarMensaje = false
                        }
                    }
                    
                    ProductoItem(
                        producto = producto,
                        mostrarAgregado = mostrarMensaje,
                        esAdmin = esAdmin,
                        enCarrito = CarritoManager.cantidadDe(producto.id),
                        onEditar = { navController.navigate(Routes.editarProducto(producto.id)) },
                        onAbrir = { navController.navigate(Routes.producto(producto.id)) },
                        onAddToCart = {
                            CarritoManager.agregarProducto(
                                producto.id,
                                producto.nombre,
                                producto.precio,
                                producto.categoria,
                                producto.imagenUri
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
    esAdmin: Boolean = false,
    enCarrito: Int = 0,
    onEditar: () -> Unit = {},
    onAbrir: () -> Unit,
    onAddToCart: () -> Unit
) {
    // Un producto creado sin conexión no existe en el servidor, así que no se puede vender
    val sincronizado = producto.id > 0
    val personalizable = esBebida(producto.categoria)
    val sinMas = !personalizable && producto.stock > 0 && enCarrito >= producto.stock
    val puedeAgregar = sincronizado && producto.stock > 0 && !sinMas
    Card(onClick = onAbrir, modifier = Modifier.fillMaxWidth(), colors = coloresTarjeta()) {
        Row(modifier = Modifier.padding(12.dp)) {
            ProductoImagen(
                nombre = producto.nombre,
                categoria = producto.categoria,
                imagenUri = producto.imagenUri,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = producto.nombre,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (esAdmin) {
                        IconButton(onClick = onEditar) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Editar ${producto.nombre}"
                            )
                        }
                    }
                }
                Text(text = producto.descripcion, fontSize = 14.sp)
                if (producto.stock <= 5) {
                    Text(
                        text = if (producto.stock > 0) "Quedan ${producto.stock}" else "Agotado",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatPrecio(producto.precio),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(onClick = if (personalizable) onAbrir else onAddToCart, enabled = puedeAgregar, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            when {
                                !sincronizado -> "Sin conexión"
                                mostrarAgregado -> "✓ Agregado"
                                personalizable -> "Elegir"
                                sinMas -> "Sin más stock"
                                else -> "Agregar"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
