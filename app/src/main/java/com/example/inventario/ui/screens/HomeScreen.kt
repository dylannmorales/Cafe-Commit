package com.example.inventario.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.inventario.R
import com.example.inventario.network.direccionDeFoto
import com.example.inventario.ui.PedidosViewModel
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.ui.components.imagenDeProducto
import com.example.inventario.utils.SessionManager
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.LogoAnimado
import com.example.inventario.ui.components.Seccion
import com.example.inventario.ui.nav.Routes

private val DESTACADOS = setOf("Latte helado", "Cheesecake", "Chai latte", "Tostada con palta")

@Composable
fun InicioScreen(navController: NavController) {
    var busqueda by remember { mutableStateOf("") }
    val context = LocalContext.current
    val sesion = remember { SessionManager.getInstance(context) }
    val pedidosVm: PedidosViewModel = viewModel()
    val productoVm: ProductoViewModel = viewModel()
    val productos by productoVm.productos.collectAsState()
    LaunchedEffect(Unit) {
        pedidosVm.cargarPuntos()
        if (!pedidosVm.esAdmin) pedidosVm.cargarPedidos()
    }

    Scaffold(
        topBar = { BarraSuperior("Café Commit") },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                placeholder = { Text("Buscar productos...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { navController.navigate(Routes.productos(buscar = busqueda.trim())) }
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            sesion.getUserName()?.let { Text("Hola, ${it.substringBefore(' ')}", fontSize = 22.sp, fontWeight = FontWeight.Bold) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorResource(R.color.marca), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LogoAnimado(size = 72)
                Text(
                    "¡Donde el código se compila con café!",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(R.color.logo_fondo)
                )
            }

            pedidosVm.pedidos?.firstOrNull()?.takeIf { !pedidosVm.esAdmin }?.let { ultimo ->
                Seccion("Tu último pedido") {
                    Text(ultimo.detalles.orEmpty().joinToString(", ") { "${it.nombreProducto} x${it.cantidad}" }, fontSize = 16.sp)
                    BotonPedirDeNuevo(ultimo, pedidosVm, navController)
                }
            }
            pedidosVm.puntos?.let { TarjetaPuntos(it) }

            Titulo("Categorías")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Café" to R.drawable.cafe_kotlin,
                    "Té" to R.drawable.tecompiler,
                    "Postres" to R.drawable.tortabinary,
                    "Snacks" to R.drawable.croissantdebug
                ).forEach { (categoria, imagen) ->
                    TarjetaFoto(categoria, imagen, Modifier.weight(1f).height(96.dp)) {
                        navController.navigate(Routes.productos(categoria = categoria))
                    }
                }
            }

            val destacados = productos.filter { it.nombre in DESTACADOS && it.stock > 0 }
            if (destacados.isNotEmpty()) {
                Titulo("Favoritos de la casa")
                destacados.chunked(2).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        fila.forEach { producto ->
                            TarjetaFoto(
                                producto.nombre,
                                imagenDeProducto(producto.nombre, nombreDeCategoria(producto.idCategoria)),
                                Modifier.weight(1f).height(128.dp),
                                direccionDeFoto(producto.imagenUri)
                            ) { navController.navigate(Routes.producto(producto.id)) }
                        }
                        if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
}

/** La foto que subió el administrador o, si no hay, [imagen], con el nombre centrado abajo, sobre un degradado que lo mantiene legible. */
@Composable
private fun TarjetaFoto(nombre: String, @DrawableRes imagen: Int, modifier: Modifier, foto: String? = null, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier) {
        Box(contentAlignment = Alignment.BottomCenter) {
            AsyncImage(
                model = foto,
                contentDescription = null,
                placeholder = painterResource(imagen),
                error = painterResource(imagen),
                fallback = painterResource(imagen),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Text(
                nombre,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.8f))))
                    .padding(top = 24.dp, bottom = 8.dp)
            )
        }
    }
}
