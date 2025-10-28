package com.example.inventario.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavController
import com.example.inventario.ui.nav.Routes

@Composable
fun BottomNavigationBar(navController: NavController) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = Color.White
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
            label = { Text("Inicio", color = Color.White) },
            selected = navController.currentDestination?.route == Routes.INICIO,
            onClick = { navController.navigate(Routes.INICIO) }
        )
        
        NavigationBarItem(
            icon = { Icon(Icons.Default.Person, contentDescription = "Login") },
            label = { Text("Login", color = Color.White) },
            selected = navController.currentDestination?.route == Routes.LOGIN,
            onClick = { navController.navigate(Routes.LOGIN) }
        )
        
        NavigationBarItem(
            icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Carrito") },
            label = { Text("Carrito", color = Color.White) },
            selected = navController.currentDestination?.route == Routes.CARRITO,
            onClick = { navController.navigate(Routes.CARRITO) }
        )
        
        NavigationBarItem(
            icon = { Icon(Icons.Default.Info, contentDescription = "Info") },
            label = { Text("Info", color = Color.White) },
            selected = navController.currentDestination?.route == Routes.QUIENES_SOMOS,
            onClick = { navController.navigate(Routes.QUIENES_SOMOS) }
        )
    }
}
