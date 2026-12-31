package com.example.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.GrupoOpcion
import com.example.inventario.ui.Opcion
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.esBebida
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.ui.precio
import com.example.inventario.utils.Favoritos

@Composable
fun DetalleProductoScreen(navController: NavController, id: Int) {
    val productoVm: ProductoViewModel = viewModel()
    val productos by productoVm.productos.collectAsState()
    val producto = productos.find { it.id == id }
    val context = LocalContext.current
    val favoritos = remember { Favoritos(context) }
    var opciones by rememberSaveable { mutableStateOf(emptyList<Opcion>()) }
    // Se cuenta al abrir: al agregar, la pantalla se cierra y no debe cambiar mientras tanto
    val enCarrito = remember { CarritoManager.cantidadDe(id) }
    var cantidad by rememberSaveable { mutableIntStateOf(1) }

    Scaffold(
        topBar = {
            BarraSuperior(producto?.nombre.orEmpty(), onVolver = { navController.cerrar(Routes.PRODUCTO) }) {
                val esFavorito = id in favoritos.ids
                IconButton(onClick = { favoritos.alternar(id) }) {
                    Icon(
                        if (esFavorito) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (esFavorito) "Quitar de favoritos" else "Agregar a favoritos"
                    )
                }
            }
        },
        bottomBar = {
            if (producto != null) {
                val disponibles = producto.stock - enCarrito
                Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CantidadSelector(cantidad, puedeSumar = cantidad < disponibles, onCambiar = { cantidad = it })
                        BotonPrincipal(
                            texto = when {
                                producto.stock <= 0 -> "Agotado"
                                disponibles <= 0 -> "Ya tienes todo el stock"
                                else -> "Agregar · " + formatPrecio((producto.precio + opciones.precio()) * cantidad)
                            },
                            enabled = producto.id > 0 && disponibles >= cantidad,
                            onClick = {
                                // Un segundo toque mientras la pantalla se cierra no agrega otra vez
                                if (!navController.cerrar(Routes.PRODUCTO)) return@BotonPrincipal
                                CarritoManager.agregarProducto(
                                    producto.id, producto.nombre, producto.precio,
                                    nombreDeCategoria(producto.idCategoria), producto.imagenUri, opciones, cantidad
                                )
                                Toast.makeText(context, "Agregado al carrito", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (producto == null) return@Scaffold
        val categoria = nombreDeCategoria(producto.idCategoria)
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            ProductoImagen(
                nombre = producto.nombre,
                categoria = categoria,
                imagenUri = producto.imagenUri,
                modifier = Modifier.fillMaxWidth().height(240.dp)
            )
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(producto.nombre, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(producto.descripcion, fontSize = 16.sp, lineHeight = 24.sp)
                Text(
                    "Desde " + formatPrecio(producto.precio) +
                        if (producto.stock in 1..5) " · Quedan ${producto.stock}" else "",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (esBebida(categoria)) {
                    Personalizar(opciones, onCambiar = { opciones = it })
                }
            }
        }
    }
}

/** Un tamaño y una leche como máximo; los extras se pueden sumar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Personalizar(opciones: List<Opcion>, onCambiar: (List<Opcion>) -> Unit) {
    GrupoOpcion.entries.forEach { grupo ->
        Text(grupo.titulo, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val sinElegir = opciones.none { it.grupo == grupo }
            when (grupo) {
                GrupoOpcion.TAMANO -> "Chico"
                GrupoOpcion.LECHE -> "La de la receta"
                GrupoOpcion.EXTRA -> null
            }?.let { base ->
                ChipOpcion(base, elegido = sinElegir, onClick = { onCambiar(opciones.filter { it.grupo != grupo }) })
            }
            Opcion.entries.filter { it.grupo == grupo }.forEach { opcion ->
                val elegida = opcion in opciones
                ChipOpcion(
                    opcion.nombre + if (opcion.precio > 0) " +" + formatPrecio(opcion.precio) else "",
                    elegido = elegida,
                    onClick = {
                        onCambiar(
                            when {
                                elegida -> opciones - opcion
                                grupo == GrupoOpcion.EXTRA -> opciones + opcion
                                else -> opciones.filter { it.grupo != grupo } + opcion
                            }
                        )
                    }
                )
            }
        }
    }
}
