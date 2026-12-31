package com.example.inventario.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.inventario.network.models.UsuarioResponse
import com.example.inventario.ui.FiltroUsuarios
import com.example.inventario.ui.UsuariosViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.fechaCorta
import com.example.inventario.ui.filtrar
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar

/** Una pregunta por confirmar antes de cambiar una cuenta. */
private class Cambio(val titulo: String, val texto: String, val accion: String, val aplicar: () -> Unit)

@Composable
fun UsuariosScreen(navController: NavController) {
    val vm: UsuariosViewModel = viewModel()
    val context = LocalContext.current
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf(FiltroUsuarios.TODOS) }
    var abierto by rememberSaveable { mutableStateOf<Long?>(null) }
    var porConfirmar by remember { mutableStateOf<Cambio?>(null) }

    fun avisar(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()

    porConfirmar?.let {
        Confirmar(it.titulo, it.texto, it.accion, onConfirmar = it.aplicar, onCerrar = { porConfirmar = null })
    }

    fun cambiarRol(usuario: UsuarioResponse) {
        val nombre = usuario.nombre
        porConfirmar = if (usuario.esAdmin) Cambio(
            "¿Quitar el rol de administrador?",
            "$nombre ya no podrá cambiar el menú, los pedidos ni los usuarios. Se cerrará su sesión.",
            "Quitar rol"
        ) { vm.cambiarRol(usuario, admin = false) { avisar(it ?: "$nombre ya no es administrador") } }
        else Cambio(
            "¿Hacer administrador?",
            "$nombre podrá cambiar el menú, los pedidos y los usuarios. Tendrá que iniciar sesión de nuevo.",
            "Hacer administrador"
        ) { vm.cambiarRol(usuario, admin = true) { avisar(it ?: "$nombre ahora es administrador") } }
    }

    fun cambiarActivo(usuario: UsuarioResponse) {
        val nombre = usuario.nombre
        // Reactivar no quita nada, así que no se pregunta
        if (!usuario.estaActiva) vm.cambiarActivo(usuario, true) { avisar(it ?: "La cuenta de $nombre está activa") }
        else porConfirmar = Cambio(
            "¿Desactivar esta cuenta?",
            "$nombre no podrá iniciar sesión ni comprar. Sus pedidos se conservan y puedes reactivarla cuando quieras.",
            "Desactivar"
        ) { vm.cambiarActivo(usuario, false) { avisar(it ?: "La cuenta de $nombre quedó desactivada") } }
    }

    Scaffold(
        topBar = { BarraSuperior("Usuarios", onVolver = { navController.cerrar(Routes.USUARIOS) }) }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            Buscador(
                busqueda,
                onCambiar = { busqueda = it },
                modifier = Modifier.padding(horizontal = 16.dp),
                ayuda = "Nombre o correo"
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(FiltroUsuarios.entries) { ChipOpcion(it.nombre, it == filtro) { filtro = it } }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                val usuarios = vm.usuarios
                vm.error?.let {
                    item {
                        MensajeError(it)
                        TextButton(onClick = vm::cargar, enabled = !vm.cargando) { Text("Intentar de nuevo") }
                    }
                }
                if (usuarios == null) {
                    if (vm.cargando) item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    return@LazyColumn
                }
                val visibles = usuarios.filtrar(filtro, busqueda)
                item {
                    Text(
                        when (visibles.size) {
                            0 -> "No encontramos usuarios con ese filtro."
                            1 -> "1 usuario"
                            else -> "${visibles.size} usuarios"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(visibles, key = { it.id ?: it.email }) { usuario ->
                    UsuarioItem(
                        usuario = usuario,
                        esMio = usuario.id == vm.miId,
                        abierto = usuario.id == abierto,
                        enabled = vm.cambiando == null,
                        onAbrir = { abierto = if (abierto == usuario.id) null else usuario.id },
                        onCambiarRol = { cambiarRol(usuario) },
                        onCambiarActivo = { cambiarActivo(usuario) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsuarioItem(
    usuario: UsuarioResponse,
    esMio: Boolean,
    abierto: Boolean,
    enabled: Boolean = true,
    onAbrir: () -> Unit,
    onCambiarRol: () -> Unit,
    onCambiarActivo: () -> Unit
) {
    Column(Modifier.animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAbrir)
                .semantics { stateDescription = if (abierto) "Abierto" else "Cerrado" }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (esMio) "${usuario.nombre} (tú)" else usuario.nombre, style = MaterialTheme.typography.titleSmall)
                Text(
                    usuario.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (usuario.esAdmin) Etiqueta("Administrador", MaterialTheme.colorScheme.onSurface)
                    if (!usuario.estaActiva) Etiqueta("Cuenta desactivada", MaterialTheme.colorScheme.error)
                }
            }
            Icon(
                if (abierto) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (abierto) {
            Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fechaCorta(usuario.fechaRegistro)?.let {
                    Text("Se registró el $it", style = MaterialTheme.typography.bodyMedium)
                }
                if (esMio) {
                    Text(
                        "Otro administrador puede cambiar tu rol o desactivar tu cuenta. Así el local nunca queda sin uno.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    BotonSecundario(
                        if (usuario.esAdmin) "Quitar rol de administrador" else "Hacer administrador",
                        onClick = onCambiarRol,
                        enabled = enabled
                    )
                    if (usuario.estaActiva) BotonPeligro("Desactivar cuenta", onClick = onCambiarActivo, enabled = enabled)
                    else BotonSecundario("Reactivar cuenta", onClick = onCambiarActivo, enabled = enabled)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun Etiqueta(texto: String, color: Color) =
    Text(texto, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color)
