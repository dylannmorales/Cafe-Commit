package com.example.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.data.entities.Producto
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.GrupoOpcion
import com.example.inventario.ui.Opcion
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.alternar
import com.example.inventario.ui.components.*
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.ui.precio
import com.example.inventario.utils.Favoritos

@Composable
fun DetalleProductoScreen(navController: NavController, id: Int, linea: String = "") {
    val productoVm: ProductoViewModel = viewModel()
    val productos by productoVm.productos.collectAsState()
    val producto = productos.find { it.id == id }
    val context = LocalContext.current
    val favoritos = remember { Favoritos(context) }
    // Se leen al abrir: al guardar, la pantalla se cierra y no deben cambiar mientras tanto
    val porCambiar = remember { CarritoManager.carritoItems.value.find { it.clave == linea } }
    val enCarrito = remember { CarritoManager.cantidadDe(id) - (porCambiar?.cantidad ?: 0) }
    var opciones by rememberSaveable { mutableStateOf(porCambiar?.opciones.orEmpty()) }
    var cantidad by rememberSaveable { mutableIntStateOf(porCambiar?.cantidad ?: 1) }

    // El administrador pudo quitar una opción después de que se agregó al carrito
    val elegidas = opciones.filter { producto == null || it.grupo in producto.grupos }

    Scaffold(
        bottomBar = {
            if (producto != null) {
                val disponibles = producto.disponible - enCarrito
                Surface(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CantidadSelector(cantidad, puedeSumar = cantidad < disponibles, onCambiar = { cantidad = it })
                        BotonPrincipal(
                            texto = when {
                                producto.disponible <= 0 -> "Agotado"
                                disponibles <= 0 -> "Ya tienes todo el stock"
                                porCambiar != null -> "Guardar cambios"
                                else -> "Agregar"
                            },
                            valor = formatPrecio((producto.precio + elegidas.precio()) * cantidad).takeIf { disponibles > 0 },
                            enabled = producto.id > 0 && disponibles >= cantidad,
                            onClick = {
                                // Un segundo toque mientras la pantalla se cierra no agrega otra vez
                                if (!navController.cerrar(Routes.PRODUCTO)) return@BotonPrincipal
                                if (porCambiar != null) {
                                    CarritoManager.cambiar(linea, producto.precio, elegidas, cantidad)
                                } else {
                                    CarritoManager.agregarProducto(
                                        producto.id, producto.nombre, producto.precio,
                                        nombreDeCategoria(producto.idCategoria), producto.imagenUri, elegidas, cantidad
                                    )
                                    Toast.makeText(context, "Agregado al carrito", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            if (producto != null) Contenido(producto, elegidas, onCambiar = { opciones = it })

            // Sobre la foto y fijos: siempre se puede volver, aunque el producto no cargue
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                BotonSobreFoto(Icons.AutoMirrored.Filled.ArrowBack, "Volver") { navController.cerrar(Routes.PRODUCTO) }
                val esFavorito = id in favoritos.ids
                BotonSobreFoto(
                    if (esFavorito) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    if (esFavorito) "Quitar de favoritos" else "Agregar a favoritos"
                ) { favoritos.alternar(id) }
            }
        }
    }
}

@Composable
private fun BotonSobreFoto(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) { Icon(icono, contentDescription = descripcion) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Contenido(producto: Producto, opciones: List<Opcion>, onCambiar: (List<Opcion>) -> Unit) {
    val categoria = nombreDeCategoria(producto.idCategoria)
    Column(Modifier.verticalScroll(rememberScrollState())) {
        ProductoImagen(
            nombre = producto.nombre,
            categoria = categoria,
            imagenUri = producto.imagenUri,
            modifier = Modifier.fillMaxWidth().height(216.dp)
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(producto.nombre, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                    Text(
                        formatPrecio(producto.precio),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                Text(
                    producto.descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (producto.disponible in 1..5) {
                    Text("Quedan ${producto.disponible}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
            producto.grupos.forEach { GrupoDeOpciones(it, opciones, onCambiar) }
        }
    }
}

/** Un tamaño y una leche como máximo; los sabores se pueden sumar. */
@Composable
private fun GrupoDeOpciones(grupo: GrupoOpcion, opciones: List<Opcion>, onCambiar: (List<Opcion>) -> Unit) {
    // Sin elegir nada queda la versión de la receta, que no cuesta más
    val base = grupo.base
    val delGrupo = Opcion.entries.filter { it.grupo == grupo }
    val alternativas = if (base != null) listOf(null) + delGrupo else delGrupo
    val porFila = if (grupo == GrupoOpcion.TAMANO) 3 else 2

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(grupo.titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        alternativas.chunked(porFila).forEach { fila ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { opcion ->
                    val elegida = if (opcion == null) opciones.none { it.grupo == grupo } else opcion in opciones
                    TarjetaOpcion(
                        elegida = elegida,
                        rol = if (base == null) Role.Checkbox else Role.RadioButton,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = {
                            onCambiar(if (opcion == null) opciones.filter { it.grupo != grupo } else opciones.alternar(opcion))
                        }
                    ) {
                        val nombre = opcion?.nombre ?: base.orEmpty()
                        val precio = opcion?.precio?.takeIf { it > 0 }?.let { "+" + formatPrecio(it) }
                        if (grupo == GrupoOpcion.TAMANO) Tamano(nombre, precio ?: "Incluido", alternativas.indexOf(opcion))
                        else OpcionEnLinea(nombre, precio)
                    }
                }
                repeat(porFila - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun OpcionEnLinea(nombre: String, precio: String?) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        precio?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** El vaso crece con el tamaño: 0 es el más chico. */
@Composable
private fun Tamano(nombre: String, precio: String, nivel: Int) {
    val trazo = MaterialTheme.colorScheme.onSurface
    Column(Modifier.padding(horizontal = 4.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(44.dp)) {
            val alto = (22 + 7 * nivel).dp.toPx()
            val ancho = (18 + 4 * nivel).dp.toPx()
            val base = size.height - 2.dp.toPx()
            val izquierda = (size.width - ancho) / 2
            val grosor = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val vaso = Path().apply {
                moveTo(izquierda, base - alto)
                lineTo(izquierda + 3.dp.toPx(), base)
                lineTo(izquierda + ancho - 3.dp.toPx(), base)
                lineTo(izquierda + ancho, base - alto)
            }
            drawPath(vaso, trazo, style = grosor)
            val borde = 2.dp.toPx()
            drawLine(
                trazo, Offset(izquierda - borde, base - alto), Offset(izquierda + ancho + borde, base - alto),
                grosor.width, StrokeCap.Round
            )
        }
        Text(nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(
            precio,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
