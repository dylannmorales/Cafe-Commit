package com.example.inventario.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.mensajeDeConexion
import com.example.inventario.network.mensajeDeError
import com.example.inventario.network.models.EliminarCuentaRequest
import com.example.inventario.ui.components.CampoClave
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Explica qué se borra y pide la contraseña. Mientras se elimina no se puede cerrar. */
@Composable
fun EliminarCuentaDialogo(onEliminada: () -> Unit, onCerrar: () -> Unit) {
    val scope = rememberCoroutineScope()
    var clave by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var eliminando by remember { mutableStateOf(false) }

    fun eliminar() {
        eliminando = true
        error = null
        scope.launch(Dispatchers.Main) {
            error = try {
                val respuesta = RetrofitClient.usuarioApiService.eliminarCuenta(EliminarCuentaRequest(clave))
                if (respuesta.isSuccessful) null
                else respuesta.mensajeDeError("No se pudo eliminar la cuenta. Intenta de nuevo.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.mensajeDeConexion()
            }
            eliminando = false
            if (error == null) onEliminada()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!eliminando) onCerrar() },
        title = { Text("¿Eliminar tu cuenta?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Se borran tu nombre, tu correo, tus puntos y tus favoritos. " +
                        "El local conserva los pedidos, pero sin tus datos. No se puede deshacer.",
                    fontSize = 16.sp
                )
                CampoClave(
                    clave,
                    { clave = it; error = null },
                    etiqueta = "Tu contraseña",
                    error = error,
                    enabled = !eliminando
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = ::eliminar,
                enabled = clave.isNotEmpty() && !eliminando,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(if (eliminando) "Eliminando..." else "Eliminar cuenta", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar, enabled = !eliminando) { Text("Volver", fontWeight = FontWeight.Bold) }
        }
    )
}
