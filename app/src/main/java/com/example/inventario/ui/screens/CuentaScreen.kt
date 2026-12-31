package com.example.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                Text(sesion.getUserName().orEmpty(), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(sesion.getUserEmail().orEmpty(), fontSize = 14.sp)
                if (vm.esAdmin) Text("Administrador", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
            }
            vm.puntos?.let { TarjetaPuntos(it) }
            BotonSecundario("Mis favoritos", onClick = {
                navController.navigate(Routes.productos(categoria = CATEGORIA_FAVORITOS))
            })
            BotonSecundario("Nosotros y nuestro local", onClick = { navController.navigate(Routes.QUIENES_SOMOS) })
            if (vm.conSesion) BotonSecundario("Cambiar contraseña", onClick = {
                navController.navigate(Routes.recuperar(sesion.getUserEmail().orEmpty()))
            })
            if (vm.conSesion) BotonSecundario("Cerrar sesión", onClick = {
                if (CarritoManager.cantidadTotal() > 0) confirmarSalida = true else salir()
            })
            if (vm.conSesion) TextButton(
                onClick = { eliminarCuenta = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Eliminar cuenta", fontWeight = FontWeight.Bold) }
        }
    }
}

/** Invita a iniciar sesión sin impedir que se siga viendo la app. */
@Composable
fun InvitacionACuenta(motivo: String, navController: NavController) {
    Seccion("Tu cuenta") {
        Text(motivo, fontSize = 16.sp)
        BotonPrincipal("Iniciar sesión", onClick = { navController.navigate(Routes.LOGIN) })
        BotonSecundario("Crear cuenta", onClick = {
            // Al terminar el registro se vuelve al inicio de sesión
            navController.navigate(Routes.LOGIN)
            navController.navigate(Routes.REGISTRO)
        })
    }
}

/** Puntos acumulados y cuánto falta para el próximo descuento. */
@Composable
fun TarjetaPuntos(puntos: Int) {
    val meta = Cobro.PUNTOS_POR_CANJE
    Seccion("$puntos puntos") {
        LinearProgressIndicator(
            progress = { (puntos.toFloat() / meta).coerceIn(0f, 1f) },
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            if (puntos >= meta) "Ya puedes descontar ${formatPrecio(Cobro.DESCUENTO_POR_CANJE)} en el carrito."
            else "Te faltan ${meta - puntos} para un descuento de ${formatPrecio(Cobro.DESCUENTO_POR_CANJE)}. Ganas 1 punto por cada \$100.",
            fontSize = 14.sp
        )
    }
}
