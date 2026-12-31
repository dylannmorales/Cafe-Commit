package com.example.inventario.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inventario.R
import java.util.Locale

/** Nombre de la pantalla, sobre el mismo fondo que el contenido. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(titulo: String, onVolver: (() -> Unit)? = null, acciones: @Composable () -> Unit = {}) {
    TopAppBar(
        title = {
            Text(
                titulo,
                style = if (onVolver == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            onVolver?.let {
                IconButton(onClick = it) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        actions = { acciones() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

/** La acción más importante: una por pantalla. Con [valor], el texto va a la izquierda y el precio a la derecha. */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cargando: Boolean = false,
    valor: String? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled && !cargando,
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        } else if (valor == null) {
            Text(texto, textAlign = TextAlign.Center)
        } else {
            Text(texto, modifier = Modifier.weight(1f).padding(end = 8.dp))
            Text(valor)
        }
    }
}

@Composable
fun BotonSecundario(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.small
    ) {
        Text(texto, textAlign = TextAlign.Center)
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
        Text(texto)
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
        text = { Text(texto) },
        confirmButton = {
            TextButton(
                onClick = { onCerrar(); onConfirmar() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(accion, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text(volver, fontWeight = FontWeight.Bold) } }
    )
}

/** Superficie con borde fino. Agrupa lo que va junto; las listas van directo sobre el fondo. */
@Composable
fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(content = contenido)
    }
}

/** Precio en pesos chilenos: $2.500 */
fun formatPrecio(precio: Double): String = "$" + String.format(Locale("es", "CL"), "%,d", precio.toLong())

@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Text(texto, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
    }
}

/** Fila con un texto a cada lado, para precios y totales. */
@Composable
fun FilaPrecio(texto: String, valor: String, destacada: Boolean = false) {
    val estilo = if (destacada) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    val color = if (destacada) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(texto, style = estilo, color = color, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Text(valor, style = estilo, color = color)
    }
}

/** Con [onEliminar], al llegar a una unidad el botón de restar se convierte en el de eliminar. */
@Composable
fun CantidadSelector(
    cantidad: Int,
    puedeSumar: Boolean = true,
    onEliminar: (() -> Unit)? = null,
    onCambiar: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
    ) {
        if (onEliminar != null && cantidad <= 1) {
            IconButton(onClick = onEliminar) {
                Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Eliminar", Modifier.size(20.dp))
            }
        } else {
            IconButton(onClick = { onCambiar(cantidad - 1) }, enabled = cantidad > 1) {
                Icon(painterResource(R.drawable.ic_menos), contentDescription = "Disminuir", Modifier.size(20.dp))
            }
        }
        Text(
            "$cantidad",
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 20.dp)
        )
        IconButton(onClick = { onCambiar(cantidad + 1) }, enabled = puedeSumar) {
            Icon(Icons.Default.Add, contentDescription = "Aumentar", Modifier.size(20.dp))
        }
    }
}

@Composable
private fun bordeOpcion(elegida: Boolean) =
    if (elegida) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

/** Filtro redondo, para elegir una categoría. */
@Composable
fun ChipOpcion(texto: String, elegido: Boolean, onClick: () -> Unit) {
    Surface(
        selected = elegido,
        onClick = onClick,
        shape = CircleShape,
        color = if (elegido) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = bordeOpcion(elegido)
    ) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(texto, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Opción de un producto. [rol] dice si se elige una sola o si se pueden sumar varias. */
@Composable
fun TarjetaOpcion(
    elegida: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rol: Role = Role.RadioButton,
    contenido: @Composable BoxScope.() -> Unit
) {
    Surface(
        selected = elegida,
        onClick = onClick,
        modifier = modifier.semantics { role = rol },
        shape = MaterialTheme.shapes.small,
        color = if (elegida) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = bordeOpcion(elegida)
    ) {
        Box(contentAlignment = Alignment.Center, content = contenido)
    }
}

/** Dos o más alternativas cortas en una sola barra. Las que tienen un logo en [logos], por posición, lo muestran en vez del texto. */
@Composable
fun Selector(
    opciones: List<String>,
    elegida: Int,
    modifier: Modifier = Modifier,
    logos: Map<Int, Int> = emptyMap(),
    onElegir: (Int) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
            .padding(4.dp)
            .height(IntrinsicSize.Min)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        opciones.forEachIndexed { i, opcion ->
            val esta = i == elegida
            Surface(
                selected = esta,
                onClick = { onElegir(i) },
                modifier = Modifier.weight(1f).fillMaxHeight().semantics { role = Role.RadioButton },
                shape = RoundedCornerShape(11.dp),
                color = if (esta) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = if (esta) bordeOpcion(true) else null
            ) {
                Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 4.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    val logo = logos[i]
                    if (logo != null) {
                        // En sp, para que crezca con el tamaño de letra del teléfono
                        val alto = with(LocalDensity.current) { 28.sp.toDp() }
                        Image(painterResource(logo), contentDescription = opcion, modifier = Modifier.height(alto))
                    } else {
                        Text(
                            opcion,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (esta) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/** [onBuscar] se llama con el botón del teclado. */
@Composable
fun Buscador(
    valor: String,
    onCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    ayuda: String = "Buscar en el menú",
    onBuscar: () -> Unit = {}
) {
    val foco = LocalFocusManager.current
    TextField(
        value = valor,
        onValueChange = onCambiar,
        placeholder = { Text(ayuda) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (valor.isNotEmpty()) {
                IconButton(onClick = { onCambiar("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Borrar la búsqueda")
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { foco.clearFocus(); onBuscar() }),
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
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
        shape = MaterialTheme.shapes.small,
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
    Tarjeta(modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            contenido()
        }
    }
}

/** Mensaje centrado para una pantalla sin contenido. */
@Composable
fun SinContenido(titulo: String, modifier: Modifier = Modifier, accion: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        accion()
    }
}
