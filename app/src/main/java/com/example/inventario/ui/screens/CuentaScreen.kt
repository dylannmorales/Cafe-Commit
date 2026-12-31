package com.example.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.Cobro
import com.example.inventario.ui.EntregaElegida
import com.example.inventario.ui.PedidosViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.irAPestana
import com.example.inventario.utils.Favoritos
import com.example.inventario.utils.SessionManager

@Composable
fun CuentaScreen(navController: NavController) {
    val vm: PedidosViewModel = viewModel()
    val context = LocalContext.current
    val sesion = remember { SessionManager.getInstance(context) }
    var confirmarSalida by remember { mutableStateOf(false) }
    var eliminarCuenta by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.cargarPuntos() }

    fun salir() {
        sesion.cerrarSesion()
        CarritoManager.limpiarCarrito()
        CarritoManager.entrega = EntregaElegida()
        navController.irAPestana(Routes.INICIO)
    }

    if (confirmarSalida) {
        Confirmar(
            titulo = "¿Cerrar sesión?",
            texto = "Se vaciará tu carrito.",
            accion = "Cerrar sesión",
            onConfirmar = ::salir,
            onCerrar = { confirmarSalida = false }
        )
    }

    if (eliminarCuenta) {
        EliminarCuentaDialogo(
            onEliminada = {
                // Antes de salir, porque los favoritos se guardan por usuario
                Favoritos(context).borrar()
                Toast.makeText(context, "Tu cuenta se eliminó", Toast.LENGTH_LONG).show()
                salir()
            },
            onCerrar = { eliminarCuenta = false }
        )
    }

    Scaffold(
        topBar = { BarraSuperior("Mi cuenta") },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!vm.conSesion) {
                InvitacionACuenta("Guarda tus pedidos y junta puntos para tus próximos cafés.", navController)
            } else Column {
                Text(sesion.getUserName().orEmpty(), style = MaterialTheme.typography.titleLarge)
                Text(sesion.getUserEmail().orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (vm.esAdmin) Text("Administrador", fontWeight = FontWeight.SemiBold)
            }
            vm.puntos?.let { AvancePuntos(it) }
            Tarjeta {
                if (vm.esAdmin) Enlace("Usuarios") { navController.navigate(Routes.USUARIOS) { launchSingleTop = true } }
                else Enlace("Mis favoritos") { navController.navigate(Routes.productos(categoria = CATEGORIA_FAVORITOS)) }
                Separador()
                Enlace("Nosotros y nuestro local") { navController.navigate(Routes.QUIENES_SOMOS) }
                if (vm.conSesion) {
                    Separador()
                    Enlace("Cambiar contraseña") {
                        navController.navigate(Routes.recuperar(sesion.getUserEmail().orEmpty()))
                    }
                }
            }
            if (vm.conSesion) {
                BotonSecundario("Cerrar sesión", onClick = {
                    if (CarritoManager.cantidadTotal() > 0) confirmarSalida = true else salir()
                })
                BotonPeligro("Eliminar cuenta", onClick = { eliminarCuenta = true })
            }
        }
    }
}

@Composable
private fun Enlace(texto: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Separador() =
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

/** Invita a iniciar sesión sin impedir que se siga viendo la app. */
@Composable
fun InvitacionACuenta(motivo: String, navController: NavController) {
    Seccion("Tu cuenta") {
        Text(motivo)
        BotonPrincipal("Iniciar sesión", onClick = { navController.navigate(Routes.LOGIN) })
        BotonSecundario("Crear cuenta", onClick = {
            // Al terminar el registro se vuelve al inicio de sesión
            navController.navigate(Routes.LOGIN)
            navController.navigate(Routes.REGISTRO)
        })
    }
}

/** Puntos acumulados y cuánto falta para el próximo descuento. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvancePuntos(puntos: Int, modifier: Modifier = Modifier) {
    val meta = Cobro.PUNTOS_POR_CANJE
    val descuento = formatPrecio(Cobro.DESCUENTO_POR_CANJE)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (puntos == 1) "1 punto" else "$puntos puntos", style = MaterialTheme.typography.titleMedium)
            Text(
                if (puntos >= meta) "Ya puedes descontar $descuento" else "${meta - puntos} más y descuentas $descuento",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
        LinearProgressIndicator(
            progress = { (puntos.toFloat() / meta).coerceIn(0f, 1f) },
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
        if (puntos == 0) {
            Text(
                "Ganas 1 punto por cada \$100.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
