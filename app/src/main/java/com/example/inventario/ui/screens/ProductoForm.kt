package com.example.inventario.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.cerrar
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.inventario.data.CATEGORIAS
import com.example.inventario.network.direccionDeFoto
import com.example.inventario.network.models.ProductoRequest
import com.example.inventario.ui.GrupoOpcion
import com.example.inventario.ui.ProductoViewModel
import com.example.inventario.ui.components.*
import com.example.inventario.ui.esBebida
import com.example.inventario.ui.nombreDeCategoria
import com.example.inventario.utils.errorDeCategoria
import com.example.inventario.utils.errorDeNombreDeProducto
import com.example.inventario.utils.errorDePrecio
import com.example.inventario.utils.errorDeStock
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductoFormScreen(navController: NavController, id: Int? = null) {
    val productoViewModel: ProductoViewModel = viewModel()
    val ruta = if (id == null) Routes.AGREGAR_PRODUCTO else Routes.EDITAR_PRODUCTO
    var nombre by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var precio by rememberSaveable { mutableStateOf("") }
    var stock by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }
    val productos by productoViewModel.productos.collectAsState(initial = emptyList())
    val original = productos.find { it.id == id }
    var expanded by remember { mutableStateOf(false) }
    var imagenUri by rememberSaveable { mutableStateOf<String?>(null) }
    var grupos by rememberSaveable { mutableStateOf(emptyList<GrupoOpcion>()) }
    // Elegida en este teléfono; se sube al guardar
    var fotoNueva by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Solo al abrir: después no se pisa lo que se esté escribiendo, tampoco al girar el teléfono
    var cargado by rememberSaveable { mutableStateOf(false) }
    // El stock que se mostró. El servidor aplica la diferencia, para no borrar lo vendido mientras se editaba
    var stockAnterior by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(original != null) {
        if (!cargado) original?.let {
            cargado = true
            stockAnterior = it.stock
            nombre = it.nombre
            descripcion = it.descripcion
            precio = it.precio.toLong().toString()
            stock = it.stock.toString()
            categoria = nombreDeCategoria(it.idCategoria)
            imagenUri = it.imagenUri
            grupos = it.grupos
        }
    }

    // Los errores se muestran al intentar guardar y desaparecen a medida que se corrigen
    var revisar by rememberSaveable { mutableStateOf(false) }
    val desplazamiento = rememberScrollState()
    val scope = rememberCoroutineScope()
    val idCategoria = CATEGORIAS.indexOf(categoria) + 1
    val repetido = productos.any { it.id != id && it.nombre.equals(nombre.trim(), ignoreCase = true) } &&
        !nombre.trim().equals(original?.nombre, ignoreCase = true)
    val fallaNombre = errorDeNombreDeProducto(nombre) ?: if (repetido) "Ya existe un producto con ese nombre" else null
    val fallaPrecio = errorDePrecio(precio.toDoubleOrNull())
    val fallaStock = errorDeStock(stock.toIntOrNull())
    val fallaCategoria = errorDeCategoria(idCategoria)
    val hayFallas = listOf(fallaNombre, fallaPrecio, fallaStock, fallaCategoria).any { it != null }
    val nombreError = fallaNombre.takeIf { revisar }
    val precioError = fallaPrecio.takeIf { revisar }
    val stockError = fallaStock.takeIf { revisar }
    val categoriaError = fallaCategoria.takeIf { revisar }

    fun terminar(fallo: String?) {
        guardando = false
        error = fallo
        if (fallo == null) navController.cerrar(ruta)
    }

    if (confirmarEliminar && id != null) {
        Confirmar(
            titulo = "¿Eliminar $nombre?",
            texto = "Dejará de aparecer en el menú. No se puede deshacer.",
            accion = "Eliminar",
            onConfirmar = { guardando = true; productoViewModel.eliminar(id, ::terminar) },
            onCerrar = { confirmarEliminar = false }
        )
    }

    val elegirFoto = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) fotoNueva = uri
    }

    Scaffold(
        topBar = {
            BarraSuperior(if (id == null) "Agregar producto" else "Editar producto", onVolver = { navController.cerrar(ruta) })
        },
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(desplazamiento)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(100) },
                label = { Text("Nombre *") },
                enabled = !guardando,
                isError = nombreError != null,
                supportingText = nombreError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small
            )
            
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it.take(500) },
                label = { Text("Descripción") },
                enabled = !guardando,
                supportingText = { Text("${descripcion.length} de 500") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                maxLines = 3
            )
            
            OutlinedTextField(
                value = precio,
                onValueChange = { precio = it.filter(Char::isDigit).take(9) },
                label = { Text("Precio *") },
                enabled = !guardando,
                isError = precioError != null,
                supportingText = precioError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small
            )
            
            OutlinedTextField(
                value = stock,
                onValueChange = { stock = it.filter(Char::isDigit).take(9) },
                label = { Text("Stock *") },
                enabled = !guardando,
                isError = stockError != null,
                supportingText = stockError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small
            )
            
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded && !guardando }
            ) {
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    readOnly = true,
                    value = categoria.ifEmpty { "Seleccionar categoría" },
                    onValueChange = {},
                    label = { Text("Categoría *") },
                    enabled = !guardando,
                    isError = categoriaError != null,
                    supportingText = categoriaError?.let { { Text(it) } },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = MaterialTheme.shapes.small
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    CATEGORIAS.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                if (cat != categoria) grupos = GrupoOpcion.porDefecto(cat)
                                categoria = cat
                                expanded = false
                            }
                        )
                    }
                }
            }
            
            if (esBebida(categoria)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Qué puede elegir el cliente", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GrupoOpcion.entries.forEach { grupo ->
                            ChipOpcion(grupo.titulo, grupo in grupos, onClick = {
                                if (!guardando) grupos = if (grupo in grupos) grupos - grupo else grupos + grupo
                            })
                        }
                    }
                }
            }

            Surface(
                onClick = { elegirFoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth().height(180.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val foto = fotoNueva ?: direccionDeFoto(imagenUri)
                    if (foto != null) {
                        AsyncImage(
                            model = foto,
                            contentDescription = "Foto del producto. Toca para cambiarla",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            "Toca para elegir una foto",
                                    fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
                if (revisar && hayFallas) MensajeError("Revisa los campos marcados en rojo")
                else error?.let { MensajeError(it) }
                BotonPrincipal(
                    texto = "Guardar",
                    cargando = guardando,
                    onClick = {
                        revisar = true
                        if (hayFallas) {
                            scope.launch { desplazamiento.animateScrollTo(0) }
                            return@BotonPrincipal
                        }
                        error = null
                        guardando = true
                        productoViewModel.guardar(
                            id,
                            ProductoRequest(
                                nombre = nombre.trim(),
                                descripcion = descripcion.trim(),
                                precio = precio.toDouble(),
                                idCategoria = idCategoria,
                                stock = stock.toInt(),
                                imagenUri = imagenUri,
                                opciones = grupos.map { it.name },
                                stockAnterior = stockAnterior
                            ),
                            fotoNueva,
                            ::terminar
                        )
                    }
                )
                BotonSecundario("Cancelar", onClick = { navController.cerrar(ruta) }, enabled = !guardando)
                if (id != null) BotonPeligro("Eliminar producto", onClick = { confirmarEliminar = true }, enabled = !guardando)
            }
        }
    }
}
