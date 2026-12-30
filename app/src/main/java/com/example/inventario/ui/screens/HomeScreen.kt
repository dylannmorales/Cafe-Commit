package com.example.inventario.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.R
import com.example.inventario.ui.components.BarraSuperior
import com.example.inventario.ui.components.BotonPrincipal
import com.example.inventario.ui.components.BotonSecundario
import com.example.inventario.ui.components.BottomNavigationBar
import com.example.inventario.ui.components.LogoAnimado
import com.example.inventario.ui.nav.Routes

@Composable
fun InicioScreen(navController: NavController) {
    var busqueda by remember { mutableStateOf("") }

    Scaffold(
        topBar = { BarraSuperior("Café Commit") },
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                placeholder = { Text("Buscar productos...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { navController.navigate(Routes.productos(buscar = busqueda.trim())) }
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorResource(R.color.marca), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LogoAnimado(size = 110)
                Text(
                    "¡Donde el código se compila con café!",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = colorResource(R.color.logo_fondo)
                )
            }

            Titulo("Categorías")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Café" to R.drawable.cafe_kotlin,
                    "Té" to R.drawable.tecompiler,
                    "Postres" to R.drawable.tortabinary,
                    "Snacks" to R.drawable.croissantdebug
                ).forEach { (categoria, imagen) ->
                    TarjetaFoto(categoria, imagen, Modifier.weight(1f).height(96.dp)) {
                        navController.navigate(Routes.productos(categoria = categoria))
                    }
                }
            }

            Titulo("Destacados")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    "Café Kotlin" to R.drawable.cafe_kotlin,
                    "Té Compiler" to R.drawable.tecompiler
                ).forEach { (producto, imagen) ->
                    TarjetaFoto(producto, imagen, Modifier.weight(1f).height(128.dp)) {
                        navController.navigate(Routes.productos(buscar = producto))
                    }
                }
            }

            BotonPrincipal("Ver productos", onClick = { navController.navigate(Routes.PRODUCTOS) })
            BotonSecundario("Mis pedidos", onClick = { navController.navigate(Routes.VENTAS) })
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, fontSize = 18.sp, fontWeight = FontWeight.Bold)
}

/** Foto con el nombre centrado abajo, sobre un degradado que lo mantiene legible. */
@Composable
private fun TarjetaFoto(nombre: String, @DrawableRes imagen: Int, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Image(
                painter = painterResource(imagen),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Text(
                nombre,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                    .padding(top = 24.dp, bottom = 8.dp)
            )
        }
    }
}
