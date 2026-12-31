package com.example.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.data.CATEGORIAS
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.EstadoMenu
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.Buscador
import com.example.inventario.ui.components.ChipOpcion
import com.example.inventario.ui.components.ProductoImagen
import com.example.inventario.ui.components.formatPrecio
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.ui.sinTildes
import com.example.inventario.utils.Favoritos
import com.example.inventario.utils.SessionManager
import kotlinx.coroutines.delay

// Modelo de datos para la UI (diferente al de BD)
data class Producto(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val categoria: String,
    val stock: Int = 0,
    val imagenUri: String? = null,
    val agotado: Boolean = false,
    val personalizable: Boolean = false
) {
    val disponible: Int get() = if (agotado) 0 else stock
}

const val CATEGORIA_FAVORITOS = "Favoritos"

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
    val productosDb by productoVm.productos.collectAsState()
    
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
                imagenUri = p.imagenUri,
                agotado = p.agotado,
                personalizable = p.grupos.isNotEmpty()
            )
        }
    }
    
    Scaffold(
        topBar = {
            BarraSuperior("Menú") {
                if (esAdmin) {
                    TextButton(onClick = { navController.navigate(Routes.AGREGAR_PRODUCTO) }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("Agregar")
                    }
                }
            }
        },
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            Buscador(searchQuery, onCambiar = { searchQuery = it }, modifier = Modifier.padding(horizontal = 16.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("") + CATEGORIAS + listOfNotNull(CATEGORIA_FAVORITOS.takeIf { !esAdmin })) { opcion ->
                    ChipOpcion(opcion.ifEmpty { "Todos" }, categoria == opcion, onClick = { categoria = opcion })
                }
            }
            
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                val buscado = searchQuery.trim().sinTildes()
                val visibles = productos.filter {
                    (categoria.isEmpty() || it.categoria == categoria ||
                        (categoria == CATEGORIA_FAVORITOS && it.id in favoritos.ids)) &&
                        "${it.nombre} ${it.categoria} ${it.descripcion}".sinTildes().contains(buscado)
                }
                if (esAdmin) {
                    item {
                        Text(
                            "Apaga lo que se acabe: queda agotado por hoy y mañana vuelve solo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (estadoMenu == EstadoMenu.FALLO) {
                    item {
                        Column {
                            Text(
                                if (productos.isEmpty()) "No pudimos cargar el menú. Revisa tu conexión."
                                else "No pudimos actualizar el menú. Los precios y el stock podrían haber cambiado.",
                                style = MaterialTheme.typography.bodyMedium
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
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                // Sin filtro se separan por categoría, para ubicarse al bajar
                visibles.groupBy { if (categoria.isEmpty()) it.categoria else "" }.forEach { (nombre, productos) ->
                    if (nombre.isNotEmpty()) {
                        item(key = nombre) {
                            Text(
                                nombre,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp).semantics { heading() }
                            )
                        }
                    }
                    items(productos, key = { it.id }) { producto ->
                        var agregado by remember { mutableStateOf(false) }
                        if (agregado) {
                            LaunchedEffect(Unit) {
                                delay(2000)
                                agregado = false
                            }
                        }

                        ProductoItem(
                            producto = producto,
                            mostrarAgregado = agregado,
                            esAdmin = esAdmin,
                            enCarrito = CarritoManager.cantidadDe(producto.id),
                            onAbrir = {
                                navController.navigate(
                                    if (esAdmin) Routes.editarProducto(producto.id) else Routes.producto(producto.id)
                                )
                            },
                            onDisponible = { disponible ->
                                productoVm.marcarAgotado(producto.id, !disponible) { error ->
                                    error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                                }
                            },
                            onAddToCart = {
                                CarritoManager.agregarProducto(
                                    producto.id,
                                    producto.nombre,
                                    producto.precio,
                                    producto.categoria,
                                    producto.imagenUri
                                )
                                agregado = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductoItem(
    producto: Producto,
    mostrarAgregado: Boolean = false,
    esAdmin: Boolean = false,
    enCarrito: Int = 0,
    onDisponible: (Boolean) -> Unit = {},
    onAbrir: () -> Unit,
    onAddToCart: () -> Unit
) {
    // Un producto creado sin conexión no existe en el servidor, así que no se puede vender
    val sincronizado = producto.id > 0
    val personalizable = producto.personalizable
    val sinMas = !personalizable && producto.disponible > 0 && enCarrito >= producto.disponible
    val puedeAgregar = sincronizado && producto.disponible > 0 && !sinMas
    val estado = when {
        !sincronizado -> "Sin conexión"
        producto.agotado -> "Agotado hoy"
        producto.stock <= 0 -> "Agotado"
        esAdmin -> "Stock: ${producto.stock}"
        sinMas -> "Ya tienes todo el stock"
        producto.stock <= 5 -> "Quedan ${producto.stock}"
        else -> null
    }
    Column(modifier = Modifier.clickable(onClick = onAbrir)) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductoImagen(
                nombre = producto.nombre,
                categoria = producto.categoria,
                imagenUri = producto.imagenUri,
                modifier = Modifier.size(80.dp).clip(MaterialTheme.shapes.small)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(producto.nombre, style = MaterialTheme.typography.titleSmall)
                Text(
                    producto.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(formatPrecio(producto.precio), style = MaterialTheme.typography.labelLarge)
                    estado?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (puedeAgregar) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
            if (esAdmin) {
                Switch(
                    checked = !producto.agotado,
                    onCheckedChange = onDisponible,
                    enabled = sincronizado,
                    modifier = Modifier.semantics { contentDescription = "${producto.nombre} disponible hoy" }
                )
            } else FilledTonalIconButton(
                onClick = if (personalizable) onAbrir else onAddToCart,
                enabled = puedeAgregar,
                modifier = Modifier.size(44.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    if (mostrarAgregado) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = when {
                        mostrarAgregado -> "${producto.nombre} agregado"
                        personalizable -> "Elegir ${producto.nombre}"
                        else -> "Agregar ${producto.nombre}"
                    }
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
