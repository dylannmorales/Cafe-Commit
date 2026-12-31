package com.example.inventario.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.network.models.DetalleVentaResponse
import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.ui.EstadoPedido
import com.example.inventario.ui.Horario
import com.example.inventario.ui.comoTexto
import com.example.inventario.ui.cuando
import com.example.inventario.ui.horaLegible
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

const val ACTUALIZAR_CADA_MS = 5000L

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
    var verHistorial by rememberSaveable { mutableStateOf(false) }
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
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp),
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
            if (pedidos?.isEmpty() == true && !vm.esAdmin) {
                item {
                    SinContenido("Aún no hay pedidos", Modifier.fillParentMaxSize()) {
                        BotonPrincipal("Ver el menú", onClick = { navController.irAPestana(Routes.PRODUCTOS) })
                    }
                }
            }
            val (terminados, pendientes) = pedidos.orEmpty().partition { EstadoPedido.de(it.estado).esFinal }
            val visibles = when {
                !vm.esAdmin -> pedidos.orEmpty()
                verHistorial -> terminados
                else -> pendientes
            }
            if (vm.esAdmin && pedidos != null) {
                item {
                    Selector(listOf("Por entregar (${pendientes.size})", "Historial"), if (verHistorial) 1 else 0) {
                        verHistorial = it == 1
                    }
                }
                if (visibles.isEmpty()) {
                    item {
                        SinContenido(
                            if (verHistorial) "Aún no hay pedidos terminados" else "No hay pedidos por entregar",
                            Modifier.fillParentMaxHeight(0.7f)
                        ) {}
                    }
                }
            }
            items(visibles, key = { it.id }) { pedido ->
                val estado = EstadoPedido.de(pedido.estado)
                val siguiente = estado.siguiente()
                when {
                    vm.esAdmin && siguiente != null -> PedidoPorPreparar(
                        pedido,
                        cambiando = vm.cambiando == pedido.id,
                        onAvanzar = { if (siguiente.esFinal) porEntregar = pedido else mover(pedido, siguiente) },
                        onDevolver = { mover(pedido, it) },
                        onCancelar = { porCancelar = pedido }
                    )
                    else -> PedidoCard(pedido) {
                        if (!vm.esAdmin) BotonPedirDeNuevo(pedido, vm, navController)
                        if (!vm.esAdmin && estado == EstadoPedido.PENDIENTE) {
                            BotonPeligro("Cancelar pedido", onClick = { porCancelar = pedido })
                        } else if (!vm.esAdmin && estado == EstadoPedido.EN_PREPARACION) {
                            Text(
                                "Ya lo estamos preparando, así que no se puede cancelar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

fun VentaResponse.esEnvio() = tipoEntrega != EntregaRequest.RETIRO

/** Dónde llevarlo, en una línea. */
private fun VentaResponse.destino() = listOfNotNull(direccion, comuna).joinToString(", ").ifEmpty { null }

/** Lo primero que alguien quiere saber de su pedido: a qué hora está o, si ya está, que lo está. */
fun VentaResponse.titular(): String {
    val estado = EstadoPedido.de(estado)
    val hora = horaEntrega?.let { cuando(it) }
    return when {
        hora == null || estado >= EstadoPedido.LISTO -> estado.nombrePara(esEnvio())
        esEnvio() -> "Sale $hora"
        else -> "Retira $hora"
    }
}

/** Para quien compró. El pedido en curso muestra su avance; los terminados, solo el resumen. */
@Composable
fun PedidoCard(pedido: VentaResponse, acciones: @Composable () -> Unit = {}) {
    val estado = EstadoPedido.de(pedido.estado)
    val fecha = formatFecha(pedido.fechaVenta ?: pedido.fecha ?: "")
    val margen = Modifier.padding(horizontal = 16.dp)
    Tarjeta {
        if (estado.esFinal) {
            Column(margen.padding(top = 16.dp)) {
                Text("Pedido #${pedido.id}", style = MaterialTheme.typography.titleMedium)
                Text(fecha, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    estado.nombrePara(pedido.esEnvio()),
                    fontWeight = FontWeight.SemiBold,
                    color = if (estado == EstadoPedido.CANCELADO) MaterialTheme.colorScheme.error else Color.Unspecified
                )
            }
        } else {
            Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Column(Modifier.padding(16.dp)) {
                    Text("Pedido #${pedido.id}", style = MaterialTheme.typography.bodyMedium)
                    Text(pedido.titular(), style = MaterialTheme.typography.headlineMedium)
                }
            }
            AvanceCompleto(
                estado,
                pedido.esEnvio(),
                detalle = { paso ->
                    when (paso) {
                        EstadoPedido.PENDIENTE -> fecha
                        EstadoPedido.LISTO -> pedido.horaEntrega?.let { cuando(it) }?.replaceFirstChar(Char::uppercase)
                        else -> null
                    }
                },
                modifier = Modifier.padding(start = 12.dp, top = 20.dp, end = 16.dp, bottom = 12.dp)
            )
        }
        listOfNotNull(
            pedido.nombreCliente?.let { "A nombre de $it" },
            pedido.destino()?.let { "Envío a $it" },
            pedido.nota?.let { "Nota: $it" }
        ).forEach { Text(it, margen.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium) }

        HorizontalDivider(margen.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Column(margen.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pedido.detalles.orEmpty().forEach { detalle ->
                val cantidad = detalle.cantidad ?: 1
                val precio = detalle.precio ?: detalle.precioUnitario ?: 0.0
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("$cantidad ${detalle.nombre()}")
                        val opciones = Opcion.desdeCodigos(detalle.opciones)
                        if (opciones.isNotEmpty()) {
                            Text(
                                opciones.descripcion(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(formatPrecio(detalle.subtotal ?: (precio * cantidad)))
                }
            }
            pedido.descuento?.takeIf { it > 0 }?.let { FilaPrecio("Descuento por puntos", "-" + formatPrecio(it)) }
            if (pedido.esEnvio()) {
                pedido.envio?.let { FilaPrecio("Envío", if (it > 0) formatPrecio(it) else "Gratis") }
            }
            FilaPrecio("Total", formatPrecio(pedido.total), destacada = true)
            if (!estado.esFinal) {
                Text(
                    formaDePago(pedido.esEnvio()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            acciones()
        }
    }
}

/** La app no cobra: se paga al recibir el pedido. */
fun formaDePago(esEnvio: Boolean) =
    "Pagas al " + (if (esEnvio) "recibirlo" else "retirar") + ", en efectivo o con tarjeta."

private fun DetalleVentaResponse.nombre() = nombreProducto ?: "Producto #${idProducto ?: 0}"

/** Para quien atiende: primero la hora y el nombre, después qué preparar y un solo botón para seguir. */
@Composable
private fun PedidoPorPreparar(
    pedido: VentaResponse,
    cambiando: Boolean,
    onAvanzar: () -> Unit,
    onDevolver: (EstadoPedido) -> Unit,
    onCancelar: () -> Unit
) {
    val estado = EstadoPedido.de(pedido.estado)
    val empezado = estado != EstadoPedido.PENDIENTE
    val esEnvio = pedido.esEnvio()
    val atrasado = estado < EstadoPedido.LISTO && pedido.horaEntrega.orEmpty().let { it.isNotEmpty() && it < Horario.ahora().comoTexto() }
    val context = LocalContext.current
    Tarjeta {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        listOfNotNull(pedido.horaEntrega?.let { horaLegible(it) }, pedido.nombreCliente).joinToString(" · ")
                            .ifEmpty { "Pedido #${pedido.id}" },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (atrasado) {
                        Text("Atrasado", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                    Text(
                        listOfNotNull(
                            if (esEnvio) "Envío" else "Retiro",
                            "pedido #${pedido.id}".takeIf { pedido.horaEntrega != null },
                            "cobrar " + formatPrecio(pedido.total)
                        ).joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (empezado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (empezado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        estado.nombrePara(esEnvio),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                pedido.detalles.orEmpty().forEach { detalle ->
                    val opciones = Opcion.desdeCodigos(detalle.opciones)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${detalle.cantidad ?: 1}", fontWeight = FontWeight.Bold)
                        Text((listOf(detalle.nombre()) + opciones.map { it.nombre }).joinToString(", "))
                    }
                }
                pedido.nota?.let { Text("Nota: $it", fontWeight = FontWeight.Bold) }
                pedido.destino()?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                pedido.telefono?.let { telefono ->
                    TextButton(onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+56$telefono")))
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(context, "Este teléfono no puede llamar", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Llamar al $telefono") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val accion = when (estado) {
                    EstadoPedido.PENDIENTE -> "Empezar a preparar"
                    EstadoPedido.EN_PREPARACION -> if (esEnvio) "Marcar en camino" else "Marcar listo"
                    else -> "Marcar entregado"
                }
                if (empezado) BotonPrincipal(accion, onAvanzar, Modifier.weight(1f), cargando = cambiando)
                else BotonSecundario(accion, onAvanzar, Modifier.weight(1f), enabled = !cambiando)
                TextButton(
                    onClick = onCancelar,
                    enabled = !cambiando,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Cancelar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }
            }
            // Por si se marcó antes de tiempo
            estado.anterior()?.let { anterior ->
                BotonSecundario("Volver a: " + anterior.nombre.lowercase(), { onDevolver(anterior) }, enabled = !cambiando)
            }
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
