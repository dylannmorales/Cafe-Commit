package com.example.inventario.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
fun ConfirmarCancelacion(pedido: VentaResponse, vm: PedidosViewModel, onCerrar: () -> Unit) {
    val context = LocalContext.current
    Confirmar(
        titulo = "¿Cancelar el pedido #${pedido.id}?",
        texto = when {
            vm.esAdmin -> "El cliente lo verá cancelado y los productos vuelven al stock." +
                if (pedido.pago != null) " Se le devuelve el pago a su tarjeta." else ""
            else -> "No lo prepararemos" + listOfNotNull(
                "el pago a tu tarjeta".takeIf { pedido.pago != null },
                "los puntos que usaste".takeIf { (pedido.puntosUsados ?: 0) > 0 }
            ).let { if (it.isEmpty()) "." else " y te devolveremos " + it.joinToString(" y ") + "." }
        },
        accion = "Cancelar pedido",
        volver = "Mantener pedido",
        onConfirmar = {
            vm.cancelar(pedido) { Toast.makeText(context, it ?: "Pedido #${pedido.id} cancelado", Toast.LENGTH_LONG).show() }
        },
        onCerrar = onCerrar
    )
}

/** Mientras la pantalla está a la vista, el estado de los pedidos se actualiza solo. */
@Composable
fun MantenerAlDia(vm: PedidosViewModel) {
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                vm.cargarPedidos()
                delay(ACTUALIZAR_CADA_MS)
            }
        }
    }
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

    porCancelar?.let { ConfirmarCancelacion(it, vm, onCerrar = { porCancelar = null }) }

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

    MantenerAlDia(vm)

    Scaffold(
        topBar = { BarraSuperior(if (vm.esAdmin) "Pedidos del local" else "Mis pedidos") },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp)
        ) {
            // Las tarjetas se separan entre sí; las filas de pedidos anteriores van seguidas
            val separado = Modifier.padding(bottom = 12.dp)
            vm.error?.let { item { MensajeError(it, separado) } }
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
            if (vm.esAdmin && pedidos != null) {
                item {
                    Selector(listOf("Por entregar (${pendientes.size})", "Historial"), if (verHistorial) 1 else 0, separado) {
                        verHistorial = it == 1
                    }
                }
                if ((if (verHistorial) terminados else pendientes).isEmpty()) {
                    item {
                        SinContenido(
                            if (verHistorial) "Aún no hay pedidos terminados" else "No hay pedidos por entregar",
                            Modifier.fillParentMaxHeight(0.7f)
                        ) {}
                    }
                }
            }
            fun abrir(pedido: VentaResponse) = navController.navigate(Routes.pedido(pedido.id)) { launchSingleTop = true }

            if (!vm.esAdmin) {
                items(pendientes, key = { it.id }) { pedido -> PedidoEnCurso(pedido, separado) { abrir(pedido) } }
            } else if (!verHistorial) {
                items(pendientes, key = { it.id }) { pedido ->
                    val siguiente = EstadoPedido.de(pedido.estado).siguiente()
                    PedidoPorPreparar(
                        pedido,
                        separado,
                        cambiando = vm.cambiando == pedido.id,
                        onAvanzar = { if (siguiente?.esFinal == true) porEntregar = pedido else siguiente?.let { mover(pedido, it) } },
                        onDevolver = { mover(pedido, it) },
                        onCancelar = { porCancelar = pedido }
                    )
                }
            }
            if (terminados.isNotEmpty() && (!vm.esAdmin || verHistorial)) {
                if (!vm.esAdmin) item {
                    Text(
                        "Anteriores",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() }
                    )
                }
                items(terminados, key = { it.id }) { pedido ->
                    PedidoTerminado(pedido, conCliente = vm.esAdmin) { abrir(pedido) }
                }
            }
        }
    }
}

fun VentaResponse.esEnvio() = tipoEntrega != EntregaRequest.RETIRO

/** Dónde llevarlo, en una línea. */
fun VentaResponse.destino() = listOfNotNull(direccion, comuna).joinToString(", ").ifEmpty { null }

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

/** El pedido en curso siempre a la vista, en grande: es lo que se viene a mirar. */
@Composable
fun PedidoEnCurso(pedido: VentaResponse, modifier: Modifier = Modifier, onAbrir: () -> Unit) {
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

/** Un pedido terminado en dos líneas. Lo demás está en su detalle. */
@Composable
fun PedidoTerminado(pedido: VentaResponse, conCliente: Boolean = false, onAbrir: () -> Unit) {
    val cancelado = EstadoPedido.de(pedido.estado) == EstadoPedido.CANCELADO
    Column(Modifier.clickable(onClick = onAbrir)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    pedido.detalles.orEmpty().joinToString(", ") { "${it.cantidad ?: 1} ${it.nombre()}" }.ifEmpty { "Pedido #${pedido.id}" },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOfNotNull(
                        "Cancelado".takeIf { cancelado },
                        pedido.nombreCliente.takeIf { conCliente },
                        formatFecha(pedido.fechaVenta ?: pedido.fecha ?: "")
                    ).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cancelado) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(formatPrecio(pedido.total), fontWeight = FontWeight.SemiBold)
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

fun DetalleVentaResponse.nombre() = nombreProducto ?: "Producto #${idProducto ?: 0}"

/** Sin el subtotal del servidor, se calcula. */
fun DetalleVentaResponse.precioTotal(): Double = subtotal ?: ((precio ?: precioUnitario ?: 0.0) * (cantidad ?: 1))

/** Para quien atiende: primero la hora y el nombre, después qué preparar y un solo botón para seguir. */
@Composable
private fun PedidoPorPreparar(
    pedido: VentaResponse,
    modifier: Modifier,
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
    Tarjeta(modifier) {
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
                            (if (pedido.pago != null) "ya pagado, " else "cobrar ") + formatPrecio(pedido.total)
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
