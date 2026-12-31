package com.example.inventario.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.BuildConfig
import com.example.inventario.avisos.AvisosDePedido
import com.example.inventario.network.models.PagoResponse
import com.example.inventario.network.models.VentaResponse
import com.example.inventario.ui.PagoViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar
import com.example.inventario.ui.nav.irAPestana
import com.example.inventario.ui.pago
import kotlinx.coroutines.delay

private const val CONSULTAR_CADA_MS = 3000L

/** Espera el pago en línea de una venta. Con [abrir], va directo a Webpay. */
@Composable
fun PagoScreen(navController: NavController, id: Long, abrir: Boolean) {
    val vm: PagoViewModel = viewModel()
    val context = LocalContext.current
    val venta = vm.venta
    var porAbrir by rememberSaveable { mutableStateOf(abrir) }

    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            do {
                vm.consultar(id)
                delay(CONSULTAR_CADA_MS)
            } while (vm.venta?.esperaPago != false)
        }
    }
    val pagina = venta?.pago?.pagina
    LaunchedEffect(pagina) {
        if (porAbrir && pagina != null) {
            porAbrir = false
            abrirWebpay(context, pagina)
        }
    }
    val pagada = venta != null && !venta.esperaPago && !venta.noPagada
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(pagada) {
        if (pagada && AvisosDePedido.faltaPermiso(context)) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Scaffold(
        topBar = { BarraSuperior("Pago", onVolver = { navController.cerrar(Routes.PAGO) }) }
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
                venta == null -> if (vm.error == null) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                venta.esperaPago -> {
                    if (BuildConfig.DEMO) Simulacion(venta, vm) else EnEspera(venta) { pagina?.let { abrirWebpay(context, it) } }
                    BotonPeligro("No pagar y volver al carrito", onClick = { vm.abandonar(id) }, enabled = !vm.trabajando)
                }
                venta.noPagada -> {
                    Resultado(venta.pago.motivoSinPago(), "No se creó el pedido y tu carrito sigue igual.")
                    BotonPrincipal("Volver al carrito", onClick = { navController.irAPestana(Routes.CARRITO) })
                }
                else -> {
                    Resultado("Pago aprobado", "Recibimos tu pedido #${venta.id} por ${formatPrecio(venta.total)}. ${venta.pago()}")
                    BotonPrincipal("Ver mi pedido", onClick = { navController.irAPestana(Routes.PEDIDOS) })
                }
            }
        }
    }
}

private fun PagoResponse?.motivoSinPago() = when (this?.estado) {
    PagoResponse.RECHAZADO -> "El banco rechazó el pago"
    PagoResponse.VENCIDO -> "Se acabó el tiempo para pagar"
    PagoResponse.POR_DEVOLVER, PagoResponse.DEVUELTO -> "Devolvemos el pago a tu tarjeta"
    else -> "No se hizo el pago"
}

@Composable
private fun Resultado(titulo: String, detalle: String) {
    Tarjeta {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall)
            Text(detalle)
        }
    }
}

@Composable
private fun EnEspera(venta: VentaResponse, onAbrir: () -> Unit) {
    Tarjeta {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Termina el pago en Webpay", style = MaterialTheme.typography.headlineSmall)
            Text("Al volver, esta pantalla se actualiza sola. Reservamos tus productos por unos 15 minutos.")
            FilaPrecio("Total", formatPrecio(venta.total), destacada = true)
        }
    }
    if (venta.pago?.prueba == true) {
        Seccion("Ambiente de pruebas") {
            Text("No se cobra dinero. No uses una tarjeta real, sino estos datos que publica Transbank:")
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Se aprueba: VISA 4051 8856 0044 6623")
                    Text("Se rechaza: Mastercard 5186 0595 5959 0568")
                    Text("CVV 123 y cualquier fecha futura")
                    Text("RUT 11.111.111-1 y clave 123")
                }
            }
        }
    }
    BotonPrincipal("Abrir Webpay", onClick = onAbrir)
}

/** La demo no tiene servidor, así que no puede hablar con Transbank. No imita su página: dice lo que es. */
@Composable
private fun Simulacion(venta: VentaResponse, vm: PagoViewModel) {
    Tarjeta {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Simulación del pago", style = MaterialTheme.typography.headlineSmall)
            Text("Esta demo funciona sin servidor y no cobra. Con el servidor, aquí se abre la página de Webpay, de Transbank, en su ambiente de pruebas.")
            FilaPrecio("Total", formatPrecio(venta.total), destacada = true)
        }
    }
    Text("Elige qué responde el banco:")
    BotonPrincipal("Aprobar el pago", onClick = { vm.simular(venta.id, true) }, enabled = !vm.trabajando)
    BotonSecundario("Rechazar el pago", onClick = { vm.simular(venta.id, false) }, enabled = !vm.trabajando)
}

/** En el navegador y no dentro de la app: así la persona ve la dirección de Webpay antes de escribir su tarjeta. */
private fun abrirWebpay(context: Context, pagina: String) {
    try {
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(BuildConfig.URL_VENTAS.trimEnd('/') + pagina))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Necesitas un navegador para pagar en línea", Toast.LENGTH_LONG).show()
    }
}
