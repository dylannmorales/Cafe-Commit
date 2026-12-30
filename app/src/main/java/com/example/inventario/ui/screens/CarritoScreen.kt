package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.ui.CarritoItem
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.Cobro
import com.example.inventario.ui.PedidosViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.descripcion
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.irAPestana

@Composable
fun CarritoScreen(navController: NavController) {
    val vm: PedidosViewModel = viewModel()
    val items by CarritoManager.carritoItems
    var retiro by rememberSaveable { mutableStateOf(true) }
    var minutos by rememberSaveable { mutableIntStateOf(MINUTOS_RETIRO.first()) }
    var direccion by rememberSaveable { mutableStateOf("") }
    var canjear by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.cargarPuntos() }
    val puntos = vm.puntos ?: 0
    val usarPuntos = canjear && puntos >= Cobro.PUNTOS_POR_CANJE
    val cobro = Cobro.calcular(CarritoManager.calcularSubtotal(), retiro, usarPuntos)

    Scaffold(
        topBar = { BarraSuperior("Carrito") },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        if (items.isEmpty()) {
            Column(
                modifier = Modifier.padding(innerPadding).fillMaxSize().padding(horizontal = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
            ) {
                Text("Tu carrito está vacío", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                BotonPrincipal("Ver el menú", onClick = { navController.irAPestana(Routes.PRODUCTOS) })
            }
            return@Scaffold
        }
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items.forEach { item -> CarritoItemCard(item) }

                Seccion("Entrega") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipOpcion("Retiro en el local", retiro, onClick = { retiro = true })
                        ChipOpcion("Envío", !retiro, onClick = { retiro = false })
                    }
                    if (retiro) {
                        ElegirHora(minutos, onElegir = { minutos = it })
                    } else {
                        OutlinedTextField(
                            value = direccion,
                            onValueChange = { direccion = it.take(200) },
                            label = { Text("Dirección") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                if (puntos >= Cobro.PUNTOS_POR_CANJE) {
                    Card(modifier = Modifier.fillMaxWidth(), colors = coloresTarjeta()) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Usar ${Cobro.PUNTOS_POR_CANJE} de tus $puntos puntos y ahorrar " +
                                    formatPrecio(Cobro.DESCUENTO_POR_CANJE),
                                modifier = Modifier.weight(1f).padding(end = 12.dp)
                            )
                            Switch(checked = canjear, onCheckedChange = { canjear = it })
                        }
                    }
                }

                Seccion("Resumen") {
                    FilaPrecio("Subtotal", formatPrecio(cobro.subtotal))
                    if (cobro.descuento > 0) FilaPrecio("Descuento por puntos", "-" + formatPrecio(cobro.descuento))
                    if (!retiro) FilaPrecio("Envío", if (cobro.envio > 0) formatPrecio(cobro.envio) else "Gratis")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    FilaPrecio("Total", formatPrecio(cobro.total), destacada = true)
                    Text("Ganarás ${cobro.puntosGanados} puntos con esta compra", fontSize = 13.sp)
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                vm.error?.let { MensajeError(it) }
                if (!vm.conSesion) Text("Para confirmar te pediremos iniciar sesión. Tu carrito se conserva.", fontSize = 14.sp)
                BotonPrincipal(
                    texto = "Confirmar pedido · ${formatPrecio(cobro.total)}",
                    cargando = vm.comprando,
                    onClick = {
                        if (!vm.conSesion) {
                            navController.navigate(Routes.LOGIN)
                            return@BotonPrincipal
                        }
                        val entrega = if (retiro) EntregaRequest(EntregaRequest.RETIRO, minutos = minutos)
                        else EntregaRequest(EntregaRequest.ENVIO, direccion = direccion.trim())
                        vm.comprar(entrega, usarPuntos) { navController.irAPestana(Routes.PEDIDOS) }
                    }
                )
            }
        }
    }
}

private val MINUTOS_RETIRO = listOf(10, 20, 30, 45, 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ElegirHora(minutos: Int, onElegir: (Int) -> Unit) {
    Text("¿En cuánto rato pasas?", fontSize = 14.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MINUTOS_RETIRO.forEach { opcion ->
            ChipOpcion("$opcion min", minutos == opcion, onClick = { onElegir(opcion) })
        }
    }
}

@Composable
private fun CarritoItemCard(item: CarritoItem) {
    Card(modifier = Modifier.fillMaxWidth(), colors = coloresTarjeta()) {
        Row(modifier = Modifier.padding(start = 12.dp, top = 4.dp, end = 4.dp, bottom = 4.dp)) {
            ProductoImagen(
                nombre = item.nombre,
                categoria = item.categoria,
                imagenUri = item.imagenUri,
                modifier = Modifier.padding(top = 8.dp).size(72.dp).clip(RoundedCornerShape(8.dp))
            )
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.nombre, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        if (item.opciones.isNotEmpty()) Text(item.opciones.descripcion(), fontSize = 14.sp)
                    }
                    IconButton(onClick = { CarritoManager.eliminarProducto(item.clave) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatPrecio(item.precio * item.cantidad),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    CantidadSelector(item.cantidad, onCambiar = { CarritoManager.actualizarCantidad(item.clave, it) })
                }
            }
        }
    }
}
