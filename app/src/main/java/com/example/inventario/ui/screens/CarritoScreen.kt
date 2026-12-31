package com.example.inventario.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.BuildConfig
import com.example.inventario.R
import com.example.inventario.avisos.AvisosDePedido
import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.network.models.HorasResponse
import com.example.inventario.ui.CarritoItem
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.Cobro
import com.example.inventario.ui.EntregaElegida
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.PedidosViewModel
import com.example.inventario.ui.formaDePago
import com.example.inventario.ui.components.*
import com.example.inventario.ui.cuando
import com.example.inventario.ui.descripcion
import com.example.inventario.ui.esBebida
import com.example.inventario.ui.horaYMinutos
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.estaEn
import com.example.inventario.ui.nav.irAPestana
import com.example.inventario.utils.COMUNAS_CON_ENVIO
import com.example.inventario.utils.LARGO_NOTA
import com.example.inventario.utils.errorDeComuna
import com.example.inventario.utils.errorDeDireccion
import com.example.inventario.utils.errorDeEnvio
import com.example.inventario.utils.errorDeTelefono
import com.example.inventario.utils.soloCelular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CarritoScreen(navController: NavController) {
    val vm: PedidosViewModel = viewModel()
    val items by CarritoManager.carritoItems
    val elegida = CarritoManager.entrega
    val retiro = elegida.retiro
    val horas = vm.horas
    // Si la hora elegida ya pasó, vuelve a ser lo antes posible
    val hora = elegida.hora?.takeIf { horas == null || it in horas.horas }
    var canjear by rememberSaveable { mutableStateOf(false) }

    var revisar by rememberSaveable { mutableStateOf(false) }

    val productoVm: ProductoViewModel = viewModel()
    val menu by productoVm.productos.collectAsState()
    val avisos = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { vm.cargarPuntos() }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) delay(if (vm.cargarHoras()) 60_000L else 5_000L)
        }
    }
    // El pedido no espera la respuesta: quien no acepta notificaciones lo sigue en Pedidos
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val context = LocalContext.current
    val comprasAlAbrir = remember { vm.comprasHechas }
    LaunchedEffect(vm.comprasHechas) {
        if (vm.comprasHechas != comprasAlAbrir && navController.estaEn(Routes.CARRITO)) navController.irAPestana(Routes.PEDIDOS)
    }
    val porPagar = CarritoManager.porPagar
    val pagoAlAbrir = remember { porPagar?.idVenta }
    LaunchedEffect(porPagar?.idVenta) {
        val id = porPagar?.idVenta
        if (id != null && id != pagoAlAbrir && navController.estaEn(Routes.CARRITO)) navController.navigate(Routes.pago(id, abrir = true))
    }
    LaunchedEffect(menu) { CarritoManager.actualizarPrecios(menu.associate { it.id to it.precio }) }

    fun eliminar(item: CarritoItem) {
        val posicion = items.indexOf(item)
        CarritoManager.eliminarProducto(item.clave)
        scope.launch {
            avisos.currentSnackbarData?.dismiss()
            val respuesta = avisos.showSnackbar("Quitaste ${item.nombre}", "Deshacer", duration = SnackbarDuration.Long)
            if (respuesta == SnackbarResult.ActionPerformed) CarritoManager.restaurar(item, posicion)
        }
    }

    // Sin menú cargado no se sabe; el servidor lo comprueba igual. Con un pago en curso, ya están reservados
    fun stockDe(id: Int) = if (menu.isEmpty() || porPagar != null) null else menu.find { it.id == id }?.disponible ?: 0

    val entrega = if (retiro) EntregaRequest(EntregaRequest.RETIRO, hora)
    else EntregaRequest(
        EntregaRequest.ENVIO,
        direccion = elegida.direccion.trim(),
        comuna = elegida.comuna,
        telefono = soloCelular(elegida.telefono)
    )
    val envioError = if (retiro) null else entrega.errorDeEnvio()
    val faltaStock = items.any { item -> stockDe(item.id)?.let { CarritoManager.cantidadDe(item.id) > it } ?: false }
    val puntos = vm.puntos ?: 0
    val usarPuntos = canjear && puntos >= Cobro.PUNTOS_POR_CANJE
    val cobro = Cobro.calcular(CarritoManager.calcularSubtotal(), retiro, usarPuntos)
    val pendiente = when {
        faltaStock -> "No hay stock suficiente de algunos productos. Ajusta tu carrito para continuar."
        envioError != null -> envioError
        elegida.enLinea && cobro.total < Cobro.PAGO_MINIMO -> Cobro.ERROR_PAGO_MINIMO
        else -> null
    }

    Scaffold(
        topBar = { BarraSuperior("Carrito") },
        bottomBar = { BottomNavigationBar(navController) },
        // Sobre el botón de confirmar, para no taparlo
        snackbarHost = { SnackbarHost(avisos, Modifier.padding(bottom = if (items.isEmpty()) 0.dp else 76.dp)) }
    ) { innerPadding ->
        if (items.isEmpty()) {
            SinContenido("Tu carrito está vacío", Modifier.padding(innerPadding)) {
                BotonPrincipal("Ver el menú", onClick = { navController.irAPestana(Routes.PRODUCTOS) })
            }
            return@Scaffold
        }
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column {
                    items.forEach { item ->
                        CarritoFila(
                            item,
                            enCarrito = CarritoManager.cantidadDe(item.id),
                            stock = stockDe(item.id),
                            onCambiar = { navController.navigate(Routes.producto(item.id, item.clave)) },
                            onEliminar = { eliminar(item) }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Entrega", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Selector(listOf("Retiro en el local", "Envío"), if (retiro) 0 else 1) {
                        CarritoManager.entrega = elegida.copy(retiro = it == 0)
                    }
                    horas?.avisoDeCierre()?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    if (retiro) ElegirHora(horas, hora) { CarritoManager.entrega = elegida.copy(hora = it) }
                    else DatosDeEnvio(elegida, horas, enabled = !vm.comprando, revisar = revisar)
                    OutlinedTextField(
                        value = elegida.nota,
                        onValueChange = { CarritoManager.entrega = elegida.copy(nota = it.take(LARGO_NOTA)) },
                        label = { Text("Nota para el local (opcional)") },
                        placeholder = { Text("Sin espuma, por favor") },
                        enabled = !vm.comprando,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    )
                }

                if (puntos >= Cobro.PUNTOS_POR_CANJE) {
                    Tarjeta {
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

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pago", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Selector(
                        listOf(if (retiro) "En el local" else "Al recibir", "Webpay"),
                        if (elegida.enLinea) 1 else 0,
                        logos = mapOf(1 to R.drawable.logo_webpay)
                    ) {
                        CarritoManager.entrega = elegida.copy(enLinea = it == 1)
                    }
                    Text(
                        when {
                            !elegida.enLinea -> formaDePago(esEnvio = !retiro)
                            BuildConfig.DEMO -> "En esta demo el pago es una simulación: no se cobra nada."
                            else -> "Pagas ahora en la página de Webpay, de Transbank. La app no ve los datos de tu tarjeta."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilaPrecio("Subtotal", formatPrecio(cobro.subtotal))
                    if (cobro.descuento > 0) FilaPrecio("Descuento por puntos", "-" + formatPrecio(cobro.descuento))
                    if (!retiro) FilaPrecio("Costo de envío", if (cobro.envio > 0) formatPrecio(cobro.envio) else "Gratis")
                    FilaPrecio("Puntos que ganarás", "${cobro.puntosGanados}")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (porPagar != null) {
                    Text("Tienes un pago sin terminar.", style = MaterialTheme.typography.bodyMedium)
                    BotonPrincipal("Continuar con el pago", onClick = {
                        navController.navigate(Routes.pago(porPagar.idVenta)) { launchSingleTop = true }
                    })
                    return@Column
                }
                (if (revisar && pendiente != null) pendiente else vm.errorDeCompra)?.let { MensajeError(it) }
                if (!vm.conSesion) Text("Para confirmar te pediremos iniciar sesión. Tu carrito se conserva.", style = MaterialTheme.typography.bodyMedium)
                BotonPrincipal(
                    texto = if (elegida.enLinea) "Ir a pagar" else "Confirmar pedido",
                    valor = formatPrecio(cobro.total),
                    cargando = vm.comprando,
                    onClick = {
                        revisar = true
                        if (pendiente != null) return@BotonPrincipal
                        if (!vm.conSesion) {
                            navController.navigate(Routes.LOGIN)
                            return@BotonPrincipal
                        }
                        vm.comprar(entrega, usarPuntos, elegida.nota, elegida.enLinea)
                        // Al pagar en línea se pide después, para no interrumpir el pago
                        if (!elegida.enLinea && AvisosDePedido.faltaPermiso(context)) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                )
            }
        }
    }
}

/** Por qué la primera hora no es enseguida, si está cerrado o ya no se alcanza hoy. */
private fun HorasResponse.avisoDeCierre(): String? {
    val primera = horas.firstOrNull() ?: return null
    val esHoy = primera.take(10) == ahora.take(10)
    return when {
        !abierto -> "El local está cerrado, pero puedes dejar tu pedido hecho."
        !esHoy -> "Por hoy ya no alcanzamos a prepararlo."
        else -> null
    }
}

@Composable
private fun ElegirHora(horas: HorasResponse?, elegida: String?, onElegir: (String?) -> Unit) {
    val primera = horas?.horas?.firstOrNull()
    Text(
        "Retiras " + ((elegida ?: primera)?.let { cuando(it, horas?.ahora ?: it) } ?: "lo antes posible"),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    LazyRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { ChipOpcion("Lo antes posible", elegida == null, onClick = { onElegir(null) }) }
        // La primera ya es "lo antes posible"
        items(horas?.horas.orEmpty().drop(1)) { hora ->
            ChipOpcion(hora.horaYMinutos(), hora == elegida, onClick = { onElegir(hora) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatosDeEnvio(entrega: EntregaElegida, horas: HorasResponse?, enabled: Boolean, revisar: Boolean) {
    horas?.horas?.firstOrNull()?.let {
        Text(
            "Sale del local ${cuando(it, horas.ahora)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    OutlinedTextField(
        value = entrega.direccion,
        onValueChange = { CarritoManager.entrega = entrega.copy(direccion = it.take(200)) },
        label = { Text("Dirección") },
        enabled = enabled,
        isError = revisar && errorDeDireccion(entrega.direccion) != null,
        supportingText = { Text("Calle, número y departamento") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small
    )
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it && enabled }) {
        OutlinedTextField(
            value = entrega.comuna.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Comuna") },
            enabled = enabled,
            isError = revisar && errorDeComuna(entrega.comuna) != null,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(abierto) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            shape = MaterialTheme.shapes.small
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            COMUNAS_CON_ENVIO.forEach { comuna ->
                DropdownMenuItem(
                    text = { Text(comuna) },
                    onClick = {
                        CarritoManager.entrega = entrega.copy(comuna = comuna)
                        abierto = false
                    }
                )
            }
        }
    }
    OutlinedTextField(
        value = entrega.telefono,
        onValueChange = { CarritoManager.entrega = entrega.copy(telefono = it.take(16)) },
        label = { Text("Celular") },
        enabled = enabled,
        isError = revisar && errorDeTelefono(entrega.telefono) != null,
        supportingText = { Text("Para avisarte al llegar. 9 dígitos") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small
    )
}

@Composable
private fun CarritoFila(item: CarritoItem, enCarrito: Int, stock: Int?, onCambiar: () -> Unit, onEliminar: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = "Cambiar", onClick = onCambiar),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProductoImagen(
                    nombre = item.nombre,
                    categoria = item.categoria,
                    imagenUri = item.imagenUri,
                    modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small)
                )
                Column {
                    Text(item.nombre, style = MaterialTheme.typography.titleSmall)
                    if (item.opciones.isNotEmpty()) {
                        Text(
                            item.opciones.descripcion(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(formatPrecio(item.precio * item.cantidad), fontWeight = FontWeight.SemiBold)
                    if (esBebida(item.categoria)) {
                        Text("Cambiar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            CantidadSelector(
                item.cantidad,
                puedeSumar = stock == null || enCarrito < stock,
                onEliminar = onEliminar,
                onCambiar = { CarritoManager.actualizarCantidad(item.clave, it) }
            )
        }
        if (stock != null && enCarrito > stock) {
            Text(
                if (stock > 0) "Solo quedan $stock. Baja la cantidad para continuar." else "Se agotó. Elimínalo para continuar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
