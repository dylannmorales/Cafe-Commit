package com.example.inventario.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.R
import com.example.inventario.data.entities.Producto
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.ui.EstadoPedido
import com.example.inventario.ui.Horario
import com.example.inventario.ui.PedidosViewModel
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.irAPestana
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.utils.SessionManager
import kotlinx.coroutines.delay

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
        // Con un pedido en curso, su avance se actualiza solo
        do {
            pedidosVm.cargarPedidos()
            delay(ACTUALIZAR_CADA_MS)
        } while (pedidosVm.pedidos.orEmpty().any { !EstadoPedido.de(it.estado).esFinal })
    }

    val pedidos = pedidosVm.pedidos.orEmpty()
    val enCurso = pedidos.firstOrNull { !EstadoPedido.de(it.estado).esFinal }

    Scaffold(bottomBar = { BottomNavigationBar(navController) }) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            val margen = Modifier.padding(horizontal = 16.dp)
            Saludo(sesion.getUserName()?.substringBefore(' '), margen)
            Buscador(
                busqueda,
                onCambiar = { busqueda = it },
                onBuscar = { navController.navigate(Routes.productos(buscar = busqueda.trim())) },
                modifier = margen
            )

            if (enCurso != null) {
                PedidoEnCurso(enCurso, margen) { navController.irAPestana(Routes.PEDIDOS) }
            } else pedidos.firstOrNull()?.let { ultimo ->
                Seccion("Tu último pedido", margen) {
                    Text(ultimo.detalles.orEmpty().joinToString(", ") { "${it.cantidad ?: 1} ${it.nombreProducto}" })
                    BotonPedirDeNuevo(ultimo, pedidosVm, navController)
                }
            }
            pedidosVm.puntos?.let { AvancePuntos(it, margen) }

            Categorias(margen) { navController.navigate(Routes.productos(categoria = it)) }

            val destacados = productos.filter { it.nombre in DESTACADOS && it.disponible > 0 }
            if (destacados.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Favoritos de la casa",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = margen.semantics { heading() }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(destacados, key = { it.id }) { producto ->
                            Destacado(producto) { navController.navigate(Routes.producto(producto.id)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Saludo(nombre: String?, modifier: Modifier) {
    val ahora = Horario.ahora()
    val horario = Horario.del(ahora).texto
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                if (nombre != null) "Hola, $nombre" else stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                if (Horario.estaAbierto(ahora)) "Abierto hoy de $horario" else "Cerrado ahora. Hoy: $horario",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LogoAnimado(size = 44)
    }
}

@Composable
private fun PedidoEnCurso(pedido: VentaResponse, modifier: Modifier, onAbrir: () -> Unit) {
    Surface(
        onClick = onAbrir,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Column {
            Row(Modifier.padding(start = 16.dp, top = 16.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pedido.titular(), style = MaterialTheme.typography.titleLarge)
                    val unidades = pedido.detalles.orEmpty().sumOf { it.cantidad ?: 1 }
                    Text(
                        "Pedido #${pedido.id}, $unidades " + if (unidades == 1) "producto" else "productos",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
            AvanceCorto(
                EstadoPedido.de(pedido.estado),
                pedido.esEnvio(),
                Modifier.padding(start = 4.dp, top = 12.dp, end = 4.dp, bottom = 16.dp)
            )
        }
    }
}

private val CATEGORIAS_CON_FOTO = listOf(
    "Café" to R.drawable.cafe_kotlin,
    "Té" to R.drawable.tecompiler,
    "Postres" to R.drawable.tortabinary,
    "Snacks" to R.drawable.croissantdebug
)

@Composable
private fun Categorias(modifier: Modifier, onElegir: (String) -> Unit) {
    // Con la letra muy grande los nombres no caben de a cuatro
    val porFila = if (LocalDensity.current.fontScale > 1.3f) 2 else 4
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CATEGORIAS_CON_FOTO.chunked(porFila).forEach { fila ->
            Row {
                fila.forEach { (nombre, foto) -> Categoria(nombre, foto, Modifier.weight(1f)) { onElegir(nombre) } }
            }
        }
    }
}

@Composable
private fun Categoria(nombre: String, @DrawableRes foto: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painterResource(foto),
            contentDescription = null,
            modifier = Modifier.size(68.dp).clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Text(nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Destacado(producto: Producto, onClick: () -> Unit) {
    Column(Modifier.width(148.dp).clip(MaterialTheme.shapes.small).clickable(onClick = onClick)) {
        ProductoImagen(
            nombre = producto.nombre,
            categoria = nombreDeCategoria(producto.idCategoria),
            imagenUri = producto.imagenUri,
            modifier = Modifier.fillMaxWidth().height(116.dp).clip(MaterialTheme.shapes.small)
        )
        Text(
            producto.nombre,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            formatPrecio(producto.precio),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
