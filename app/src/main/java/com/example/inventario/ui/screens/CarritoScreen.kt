package com.example.inventario.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.CoffeeBackground
import com.example.inventario.ui.CarritoItem
import com.example.inventario.R
import com.example.inventario.network.RetrofitClient
import com.example.inventario.network.models.DetalleVentaRequest
import com.example.inventario.network.models.VentaRequest
import com.example.inventario.utils.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.Context
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarritoScreen(navController: NavController) {
    val carritoItems: List<CarritoItem> by com.example.inventario.ui.CarritoManager.carritoItems
    val subtotal = com.example.inventario.ui.CarritoManager.calcularSubtotal()
    val envio = if (subtotal > 10000) 0.0 else 2000.0
    val total = com.example.inventario.ui.CarritoManager.calcularTotal()
    
    var isLoading by remember { mutableStateOf(false) }
    var showSuccessMessage by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current
    val sessionManager = remember { SessionManager.getInstance(context) }
    val scope = rememberCoroutineScope()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Carrito",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            BottomNavigationBar(navController)
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Fondo minimalista
            CoffeeBackground()
            
            // Contenido
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
            // Mensaje de error
            errorMessage?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            
            // Mensaje de éxito
            if (showSuccessMessage) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = "¡Compra realizada exitosamente!",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(16.dp),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
            
            // Lista de productos en el carrito
            if (carritoItems.isEmpty()) {
                // Mensaje cuando el carrito está vacío
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "Tu carrito está vacío",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Agrega productos desde la pantalla de Productos",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = carritoItems,
                        key = { item: CarritoItem -> item.id }
                    ) { item ->
                        CarritoItemCard(
                            item = item,
                            onQuantityChange = { newQuantity ->
                                com.example.inventario.ui.CarritoManager.actualizarCantidad(item.id, newQuantity)
                            },
                            onRemove = {
                                com.example.inventario.ui.CarritoManager.eliminarProducto(item.id)
                            }
                        )
                    }
                }
            }
            
            // Resumen de compra (solo se muestra si hay productos)
            if (carritoItems.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Subtotal / Envío / Total",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal:", color = MaterialTheme.colorScheme.onSurface)
                            Text("$${subtotal.toInt()}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                        }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Envío:", color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                if (envio > 0) "$${envio.toInt()}" else "Gratis",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        HorizontalDivider()
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Total:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "$${total.toInt()}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                
                // Botón de pago
                Button(
                    onClick = { 
                        errorMessage = null
                        showSuccessMessage = false
                        
                        val userId = sessionManager.getUserId()
                        if (userId == null) {
                            errorMessage = "Debes iniciar sesión para realizar una compra"
                            return@Button
                        }
                        
                        if (carritoItems.isEmpty()) {
                            errorMessage = "El carrito está vacío"
                            return@Button
                        }
                        
                        isLoading = true
                        
                        scope.launch(Dispatchers.IO) {
                            try {
                                // Construir detalles de venta
                                val detalles = carritoItems.map { item ->
                                    DetalleVentaRequest(
                                        idProducto = item.id.toLong(),
                                        cantidad = item.cantidad,
                                        precio = item.precio
                                    )
                                }
                                
                                val ventaRequest = VentaRequest(
                                    idUsuario = userId,
                                    detalles = detalles
                                )
                                
                                val response = RetrofitClient.ventaApiService.registrarVenta(ventaRequest)
                                
                                // Cambiar al hilo principal para actualizar la UI
                                withContext(Dispatchers.Main) {
                                    if (response.isSuccessful) {
                                        // Venta exitosa (código 201 o 200)
                                        // Limpiar carrito independientemente de si el body se parseó correctamente
                                        com.example.inventario.ui.CarritoManager.limpiarCarrito()
                                        
                                        // Mostrar mensaje de éxito
                                        showSuccessMessage = true
                                        
                                        // Esperar un momento para mostrar el mensaje
                                        delay(2000)
                                        
                                        // Redirigir a inicio
                                        navController.navigate("inicio") {
                                            popUpTo("carrito") { inclusive = true }
                                        }
                                    } else {
                                        // Manejar error del servidor
                                        var errorMsg = "Error al procesar la compra (Código: ${response.code()})"
                                        try {
                                            val errorBody = response.errorBody()
                                            if (errorBody != null) {
                                                val errorString = errorBody.string()
                                                if (errorString.isNotEmpty()) {
                                                    errorMsg = errorString
                                                }
                                            }
                                        } catch (e: Exception) {
                                            // Si hay error al leer el errorBody, usar el mensaje por defecto
                                            errorMsg = "Error al procesar la compra (Código: ${response.code()})"
                                        }
                                        errorMessage = errorMsg
                                    }
                                    isLoading = false
                                }
                            } catch (e: Exception) {
                                // Cambiar al hilo principal para actualizar la UI
                                withContext(Dispatchers.Main) {
                                    val errorMsg = when {
                                        e is java.io.EOFException -> {
                                            "Error al leer la respuesta del servidor. La venta puede haberse registrado correctamente."
                                        }
                                        e.message?.contains("Failed to connect") == true || 
                                        e.message?.contains("Unable to resolve host") == true ||
                                        e.message?.contains("Connection refused") == true -> {
                                            "No se puede conectar al servidor. Verifica que:\n" +
                                            "• El servidor de ventas esté corriendo (puerto 8083)\n" +
                                            "• Tu teléfono esté en la misma red WiFi\n" +
                                            "• La IP del servidor sea correcta (192.168.1.6)"
                                        }
                                        e.message?.contains("timeout") == true -> {
                                            "Tiempo de espera agotado. El servidor no responde."
                                        }
                                        e.message?.contains("null") == true -> {
                                            "Error en el servidor. Verifica los logs del microservicio de ventas."
                                        }
                                        else -> {
                                            "Error de conexión: ${e.message ?: e.javaClass.simpleName}"
                                        }
                                    }
                                    errorMessage = errorMsg
                                    isLoading = false
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2D1B1A),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isLoading && !showSuccessMessage
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Text(
                            "Pagar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
fun CarritoItemCard(
    item: CarritoItem,
    onQuantityChange: (Int) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Imagen del producto
            Image(
                painter = painterResource(
                    id = when(item.id) {
                        1 -> R.drawable.logo_koffelin  // cafe_kotlin temporalmente reemplazado
                        2 -> R.drawable.logo_koffelin  // tecompiler temporalmente reemplazado
                        3 -> R.drawable.logo_koffelin  // croissantdebug temporalmente reemplazado
                        4 -> R.drawable.logo_koffelin  // sandwichfunction temporalmente reemplazado
                        5 -> R.drawable.logo_koffelin  // tortabinary temporalmente reemplazado
                        6 -> R.drawable.capuccinocode
                        7 -> R.drawable.logo_koffelin  // lattejava temporalmente reemplazado
                        8 -> R.drawable.logo_koffelin  // muffinpython temporalmente reemplazado
                        else -> R.drawable.logo_koffelin // Placeholder
                    }
                ),
                contentDescription = item.nombre,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Información del producto
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.nombre,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$${item.precio.toInt()}",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            // Controles de cantidad
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { 
                        if (item.cantidad > 1) {
                            onQuantityChange(item.cantidad - 1)
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Disminuir",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                
                Text(
                    text = item.cantidad.toString(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(24.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                IconButton(
                    onClick = { onQuantityChange(item.cantidad + 1) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Aumentar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Botón eliminar
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Eliminar",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
