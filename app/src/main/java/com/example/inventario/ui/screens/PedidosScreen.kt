package com.example.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.ui.EstadoPedido
import com.example.inventario.ui.Opcion
import com.example.inventario.ui.PedidosViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.descripcion
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.irAPestana
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

private const val ACTUALIZAR_CADA_MS = 5000L

@Composable
fun BotonPedirDeNuevo(pedido: VentaResponse, vm: PedidosViewModel, navController: NavController) {
    val context = LocalContext.current
    // Al terminar se abre el carrito: un segundo toque durante la animación no debe agregar todo otra vez
    val pantalla = remember { navController.currentDestination?.id }
    BotonSecundario("Pedir de nuevo", onClick = {
        if (navController.currentDestination?.id != pantalla) return@BotonSecundario
        vm.repetir(pedido) { faltantes ->
            if (faltantes.isNotEmpty()) {
                Toast.makeText(context, "No disponible: " + faltantes.joinToString(", "), Toast.LENGTH_LONG).show()
            }
            if (faltantes.size < pedido.detalles.orEmpty().size) navController.irAPestana(Routes.CARRITO)
        }
    })
}

@Composable
fun PedidosScreen(navController: NavController) {
    val vm: PedidosViewModel = viewModel()
    val pedidos = vm.pedidos
    val context = LocalContext.current
    var porCancelar by remember { mutableStateOf<VentaResponse?>(null) }
    var porEntregar by remember { mutableStateOf<VentaResponse?>(null) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    porCancelar?.let { pedido ->
        Confirmar(
            titulo = "¿Cancelar el pedido #${pedido.id}?",
            texto = if (vm.esAdmin) "El cliente lo verá cancelado y los productos vuelven al stock."
            else "No lo prepararemos" + if ((pedido.puntosUsados ?: 0) > 0) " y te devolveremos los puntos que usaste." else ".",
            accion = "Cancelar pedido",
            volver = "Mantener pedido",
            onConfirmar = { vm.cancelar(pedido) { avisar(it ?: "Pedido #${pedido.id} cancelado") } },
            onCerrar = { porCancelar = null }
        )
    }

    fun mover(pedido: VentaResponse, estado: EstadoPedido) = vm.avanzar(pedido, estado) { avisar(it ?: return@avanzar) }

    porEntregar?.let { pedido ->
        Confirmar(
            titulo = "¿Entregaste el pedido #${pedido.id}?",
            texto = "Quedará cerrado y no se podrá cambiar ni cancelar.",
            accion = "Marcar entregado",
            onConfirmar = { mover(pedido, EstadoPedido.ENTREGADO) },
            onCerrar = { porEntregar = null }
        )
    }

    // Mientras la pantalla está a la vista, el estado de los pedidos se actualiza solo
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                vm.cargarPedidos()
                delay(ACTUALIZAR_CADA_MS)
            }
        }
    }

    Scaffold(
        topBar = { BarraSuperior(if (vm.esAdmin) "Pedidos del local" else "Mis pedidos") },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            vm.error?.let { item { MensajeError(it) } }
            if (!vm.conSesion) item { InvitacionACuenta("Inicia sesión para ver tus pedidos y seguir su estado.", navController) }
            if (vm.conSesion && pedidos == null && vm.error == null) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            if (pedidos?.isEmpty() == true) {
                item {
                    Column(
                        modifier = Modifier.fillParentMaxSize().padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        Text("Aún no hay pedidos", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        BotonPrincipal("Ver el menú", onClick = { navController.irAPestana(Routes.PRODUCTOS) })
                    }
                }
            }
            items(pedidos.orEmpty(), key = { it.id }) { pedido ->
                PedidoCard(pedido) {
                    val estado = EstadoPedido.de(pedido.estado)
                    val siguiente = EstadoPedido.de(pedido.estado).siguiente()
                    if (vm.esAdmin && siguiente != null) {
                        BotonPrincipal(
                            "Marcar: " + siguiente.nombrePara(pedido.esEnvio()).lowercase(),
                            cargando = vm.cambiando == pedido.id,
                            onClick = { if (siguiente.esFinal) porEntregar = pedido else mover(pedido, siguiente) }
                        )
                        estado.anterior()?.let { anterior ->
                            BotonSecundario("Volver a: " + anterior.nombre.lowercase(), onClick = { mover(pedido, anterior) })
                        }
                    } else if (!vm.esAdmin) {
                        BotonPedirDeNuevo(pedido, vm, navController)
                    }
                    if (estado == EstadoPedido.PENDIENTE || (vm.esAdmin && !estado.esFinal)) {
                        BotonPeligro("Cancelar pedido", onClick = { porCancelar = pedido })
                    } else if (!vm.esAdmin && estado == EstadoPedido.EN_PREPARACION) {
                        Text("Ya lo estamos preparando, así que no se puede cancelar.", fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

private fun VentaResponse.esEnvio() = tipoEntrega != EntregaRequest.RETIRO

@Composable
fun PedidoCard(pedido: VentaResponse, acciones: @Composable () -> Unit = {}) {
    val estado = EstadoPedido.de(pedido.estado)
    Card(modifier = Modifier.fillMaxWidth(), colors = coloresTarjeta()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pedido #${pedido.id}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(formatFecha(pedido.fechaVenta ?: pedido.fecha ?: ""), fontSize = 12.sp)
                }
                Text(
                    formatPrecio(pedido.total),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                estado.nombrePara(pedido.esEnvio()),
                fontWeight = FontWeight.Bold,
                color = if (estado == EstadoPedido.CANCELADO) MaterialTheme.colorScheme.error else Color.Unspecified
            )
            if (!estado.esFinal) {
                LinearProgressIndicator(
                    progress = { (estado.ordinal + 1f) / (EstadoPedido.ENTREGADO.ordinal + 1) },
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                )
                pedido.horaEntrega?.let { hora ->
                    Text(
                        (if (pedido.esEnvio()) "Sale a las " else "Retiro a las ") + formatFecha(hora, "HH:mm"),
                        fontSize = 14.sp
                    )
                }
            }
            pedido.direccion?.let { Text("Envío a $it", fontSize = 14.sp) }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            pedido.detalles.orEmpty().forEach { detalle ->
                val cantidad = detalle.cantidad ?: 1
                val precio = detalle.precio ?: detalle.precioUnitario ?: 0.0
                FilaPrecio(
                    "${detalle.nombreProducto ?: "Producto #${detalle.idProducto ?: 0}"} x$cantidad",
                    formatPrecio(detalle.subtotal ?: (precio * cantidad))
                )
                val opciones = Opcion.desdeCodigos(detalle.opciones)
                if (opciones.isNotEmpty()) Text(opciones.descripcion(), fontSize = 12.sp)
            }
            pedido.descuento?.takeIf { it > 0 }?.let { FilaPrecio("Descuento por puntos", "-" + formatPrecio(it)) }
            if (pedido.esEnvio()) {
                pedido.envio?.let { FilaPrecio("Envío", if (it > 0) formatPrecio(it) else "Gratis") }
            }
            acciones()
        }
    }
}

/** Convierte la fecha del servidor; si no la puede leer, la muestra tal cual. */
fun formatFecha(fecha: String, formato: String = "dd/MM/yyyy HH:mm"): String = try {
    val leida = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(fecha)
    leida?.let { SimpleDateFormat(formato, Locale.US).format(it) } ?: fecha
} catch (e: Exception) {
    fecha
}
