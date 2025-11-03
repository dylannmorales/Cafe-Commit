package com.example.inventario.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavController
import com.example.inventario.ui.nav.Routes

@Composable
fun BottomNavigationBar(navController: NavController) {
    NavigationBar(
        containerColor = Color(0xFF2D1B1A), // DarkBrown más oscuro para mejor contraste con texto blanco
        contentColor = Color.White
    ) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "Inicio", tint = Color.White) },
            label = { Text("Inicio", color = Color.White, fontWeight = FontWeight.Medium) },
            selected = navController.currentDestination?.route == Routes.INICIO,
            onClick = { navController.navigate(Routes.INICIO) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color.White.copy(alpha = 0.3f),
                unselectedIconColor = Color.White.copy(alpha = 0.85f), // Aumentado de 0.7f a 0.85f para mejor visibilidad
                unselectedTextColor = Color.White.copy(alpha = 0.85f) // Aumentado de 0.7f a 0.85f para mejor visibilidad
            )
        )
        
        NavigationBarItem(
            icon = { Icon(Icons.Default.Person, contentDescription = "Login", tint = Color.White) },
            label = { Text("Login", color = Color.White, fontWeight = FontWeight.Medium) },
            selected = navController.currentDestination?.route == Routes.LOGIN,
            onClick = { navController.navigate(Routes.LOGIN) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color.White.copy(alpha = 0.3f),
                unselectedIconColor = Color.White.copy(alpha = 0.85f), // Aumentado de 0.7f a 0.85f para mejor visibilidad
                unselectedTextColor = Color.White.copy(alpha = 0.85f) // Aumentado de 0.7f a 0.85f para mejor visibilidad
            )
        )
        
        NavigationBarItem(
            icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Carrito", tint = Color.White) },
            label = { Text("Carrito", color = Color.White, fontWeight = FontWeight.Medium) },
            selected = navController.currentDestination?.route == Routes.CARRITO,
            onClick = { navController.navigate(Routes.CARRITO) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color.White.copy(alpha = 0.3f),
                unselectedIconColor = Color.White.copy(alpha = 0.85f), // Aumentado de 0.7f a 0.85f para mejor visibilidad
                unselectedTextColor = Color.White.copy(alpha = 0.85f) // Aumentado de 0.7f a 0.85f para mejor visibilidad
            )
        )
        
        NavigationBarItem(
            icon = { Icon(Icons.Default.Info, contentDescription = "Info", tint = Color.White) },
            label = { Text("Info", color = Color.White, fontWeight = FontWeight.Medium) },
            selected = navController.currentDestination?.route == Routes.QUIENES_SOMOS,
            onClick = { navController.navigate(Routes.QUIENES_SOMOS) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                indicatorColor = Color.White.copy(alpha = 0.3f),
                unselectedIconColor = Color.White.copy(alpha = 0.85f), // Aumentado de 0.7f a 0.85f para mejor visibilidad
                unselectedTextColor = Color.White.copy(alpha = 0.85f) // Aumentado de 0.7f a 0.85f para mejor visibilidad
            )
        )
    }
}
