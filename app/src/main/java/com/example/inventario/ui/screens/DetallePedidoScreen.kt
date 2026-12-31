package com.example.inventario.ui.screens

import android.content.ActivityNotFoundException
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.ui.*
import com.example.inventario.ui.components.*
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DetallePedidoScreen(navController: NavController, id: Long) {
    val vm: PedidosViewModel = viewModel()
    val context = LocalContext.current
    val pedido = vm.pedidos?.find { it.id == id }
    var cancelando by remember { mutableStateOf(false) }

    if (cancelando && pedido != null) ConfirmarCancelacion(pedido, vm, onCerrar = { cancelando = false })
    MantenerAlDia(vm)

    Scaffold(
        topBar = { BarraSuperior("Pedido #$id", onVolver = { navController.cerrar(Routes.PEDIDO) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            vm.error?.let { MensajeError(it) }
            when {
                !vm.conSesion -> InvitacionACuenta("Inicia sesión para ver tus pedidos y seguir su estado.", navController)
                pedido != null -> {
                    val estado = EstadoPedido.de(pedido.estado)
                    EstadoDelPedido(pedido)
                    CobroDelPedido(pedido)
                    if (pedido.tieneComprobante()) BotonesDeComprobante(pedido)
                    if (!vm.esAdmin) {
                        BotonPedirDeNuevo(pedido, vm, navController)
                        val sePuedeCancelar = estado == EstadoPedido.PENDIENTE
                        if (sePuedeCancelar) {
                            BotonPeligro("Cancelar pedido", onClick = { cancelando = true }, enabled = vm.cambiando == null)
                        }
                        if (sePuedeCancelar || estado == EstadoPedido.EN_PREPARACION) {
                            Text(
                                if (sePuedeCancelar) "Puedes cancelarlo hasta que empecemos a prepararlo."
                                else "Ya lo estamos preparando, así que no se puede cancelar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                vm.pedidos != null -> Text("No encontramos este pedido.")
                vm.error == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

/** En curso muestra su avance; terminado, solo cómo quedó. */
@Composable
fun EstadoDelPedido(pedido: VentaResponse) {
    val estado = EstadoPedido.de(pedido.estado)
    val fecha = formatFecha(pedido.fechaVenta ?: pedido.fecha ?: "")
    Tarjeta {
        if (estado.esFinal) {
            Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
                Text(
                    estado.nombrePara(pedido.esEnvio()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (estado == EstadoPedido.CANCELADO) MaterialTheme.colorScheme.error else Color.Unspecified
                )
                Text("Pedido el $fecha", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(pedido.titular(), Modifier.padding(16.dp), style = MaterialTheme.typography.headlineMedium)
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
                modifier = Modifier.padding(start = 12.dp, top = 20.dp, end = 16.dp)
            )
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOfNotNull(
                pedido.nombreCliente?.let { "A nombre de $it" },
                if (pedido.esEnvio()) pedido.destino()?.let { "Envío a $it" } else "Retiro en el local",
                pedido.nota?.let { "Nota: $it" }
            ).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
fun CobroDelPedido(pedido: VentaResponse) {
    Tarjeta {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pedido.detalles.orEmpty().forEach { detalle ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("${detalle.cantidad ?: 1} ${detalle.nombre()}")
                        val opciones = Opcion.desdeCodigos(detalle.opciones)
                        if (opciones.isNotEmpty()) {
                            Text(
                                opciones.descripcion(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(formatPrecio(detalle.precioTotal()))
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            pedido.filasDeCobro().forEach { (nombre, valor) -> FilaPrecio(nombre, valor) }
            FilaPrecio("Total", formatPrecio(pedido.total), destacada = true)
            Text(
                pedido.pago(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BotonesDeComprobante(pedido: VentaResponse) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var trabajando by remember { mutableStateOf(false) }
    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    /** Crear y escribir el archivo puede tardar, así que no se hace en el hilo de la pantalla. */
    fun <T> preparar(fallo: String, accion: () -> T, alTerminar: (T) -> Unit) {
        if (trabajando) return
        trabajando = true
        alcance.launch {
            try {
                alTerminar(withContext(Dispatchers.IO) { accion() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Comprobante", fallo, e)
                avisar(fallo)
            } finally {
                trabajando = false
            }
        }
    }

    val comprobante = remember(pedido) { Comprobante(context.applicationContext, pedido) }
    val elegirDonde = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Comprobante.TIPO)) { uri ->
        if (uri != null) preparar("No se pudo guardar el comprobante", { comprobante.guardarEn(uri) }) { avisar("Comprobante guardado") }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BotonPrincipal("Compartir comprobante", enabled = !trabajando, onClick = {
            preparar("No se pudo compartir el comprobante", comprobante::paraCompartir) { context.startActivity(it) }
        })
        BotonSecundario("Guardar comprobante", enabled = !trabajando, onClick = {
            try {
                elegirDonde.launch(comprobante.nombreArchivo)
            } catch (e: ActivityNotFoundException) {
                avisar("Este teléfono no permite elegir dónde guardarlo. Usa Compartir")
            }
        })
        Text(
            AVISO_NO_ES_BOLETA,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
