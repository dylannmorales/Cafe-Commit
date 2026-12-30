package com.example.inventario.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.inventario.R
import com.example.inventario.ui.nav.Routes

@Composable
fun BottomNavigationBar(navController: NavController) {
    val rutaActual = navController.currentDestination?.route?.substringBefore('?')
    val claro = colorResource(R.color.logo_fondo)
    val colores = NavigationBarItemDefaults.colors(
        selectedIconColor = claro,
        selectedTextColor = claro,
        indicatorColor = colorResource(R.color.marca),
        unselectedIconColor = claro.copy(alpha = 0.75f),
        unselectedTextColor = claro.copy(alpha = 0.75f)
    )
    val destinos: List<Triple<String, String, Painter>> = listOf(
        Triple("Inicio", Routes.INICIO, rememberVectorPainter(Icons.Default.Home)),
        Triple("Productos", Routes.PRODUCTOS, painterResource(R.drawable.ic_taza)),
        Triple("Carrito", Routes.CARRITO, rememberVectorPainter(Icons.Default.ShoppingCart)),
        Triple("Nosotros", Routes.QUIENES_SOMOS, rememberVectorPainter(Icons.Default.Info))
    )

    NavigationBar(containerColor = colorResource(R.color.marca_oscura)) {
        destinos.forEach { (nombre, ruta, icono) ->
            NavigationBarItem(
                icon = { Icon(icono, contentDescription = null, modifier = Modifier.size(24.dp)) },
                label = { Text(nombre) },
                selected = rutaActual == ruta,
                onClick = {
                    navController.navigate(ruta) {
                        // Volver atrás desde cualquier pestaña lleva a Inicio
                        popUpTo(Routes.INICIO)
                        launchSingleTop = true
                    }
                },
                colors = colores
            )
        }
    }
}
