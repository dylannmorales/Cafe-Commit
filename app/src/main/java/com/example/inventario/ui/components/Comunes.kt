package com.example.inventario.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inventario.R
import java.util.Locale

/** Barra con el color de la marca, igual en modo claro y oscuro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(titulo: String, onVolver: (() -> Unit)? = null, acciones: @Composable () -> Unit = {}) {
    val claro = colorResource(R.color.logo_fondo)
    TopAppBar(
        title = { Text(titulo, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
        navigationIcon = {
            onVolver?.let {
                IconButton(onClick = it) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        actions = { acciones() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colorResource(R.color.marca),
            titleContentColor = claro,
            navigationIconContentColor = claro,
            actionIconContentColor = claro
        )
    )
}

@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cargando: Boolean = false
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled && !cargando,
        shape = RoundedCornerShape(12.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        } else {
            Text(texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BotonSecundario(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** Para acciones que borran o cancelan algo. */
@Composable
fun BotonPeligro(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
    ) {
        Text(texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** Pregunta antes de una acción que no se puede deshacer. */
@Composable
fun Confirmar(
    titulo: String,
    texto: String,
    accion: String,
    onConfirmar: () -> Unit,
    onCerrar: () -> Unit,
    volver: String = "Volver"
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = { Text(texto, fontSize = 16.sp) },
        confirmButton = {
            TextButton(
                onClick = { onCerrar(); onConfirmar() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(accion, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text(volver, fontWeight = FontWeight.Bold) } }
    )
}

/** Todas las tarjetas usan el mismo fondo, que contrasta con el de la pantalla en ambos modos. */
@Composable
fun coloresTarjeta() = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

/** Precio en pesos chilenos: $2.500 */
fun formatPrecio(precio: Double): String = "$" + String.format(Locale("es", "CL"), "%,d", precio.toLong())

@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Text(texto, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
    }
}

/** Fila con un texto a cada lado, para precios y totales. */
@Composable
fun FilaPrecio(texto: String, valor: String, destacada: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val peso = if (destacada) FontWeight.Bold else FontWeight.Normal
        val tamano = if (destacada) 18.sp else 14.sp
        Text(texto, fontSize = tamano, fontWeight = peso, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Text(valor, fontSize = tamano, fontWeight = if (destacada) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
fun CantidadSelector(cantidad: Int, puedeSumar: Boolean = true, onCambiar: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onCambiar(cantidad - 1) }, enabled = cantidad > 1) {
            Icon(painterResource(R.drawable.ic_menos), contentDescription = "Disminuir")
        }
        Text(
            "$cantidad",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp)
        )
        IconButton(onClick = { onCambiar(cantidad + 1) }, enabled = puedeSumar) {
            Icon(Icons.Default.Add, contentDescription = "Aumentar")
        }
    }
}

@Composable
fun ChipOpcion(texto: String, elegido: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = elegido,
        onClick = onClick,
        label = { Text(texto) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

/** Contraseña que se puede mostrar: así no hace falta escribirla dos veces. */
@Composable
fun CampoClave(
    valor: String,
    onCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    etiqueta: String = "Contraseña",
    ayuda: String? = null,
    error: String? = null,
    enabled: Boolean = true
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambiar,
        label = { Text(etiqueta) },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        enabled = enabled,
        isError = error != null,
        supportingText = (error ?: ayuda)?.let { { Text(it) } },
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) {
                Text(if (visible) "Ocultar" else "Mostrar", fontWeight = FontWeight.Bold)
            }
        }
    )
}

/** Tarjeta con título que agrupa el contenido de una sección. */
@Composable
fun Seccion(titulo: String, modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier.fillMaxWidth(), colors = coloresTarjeta()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            contenido()
        }
    }
}
