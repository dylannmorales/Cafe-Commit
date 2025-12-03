package com.example.inventario.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.inventario.ui.screens.*

object Routes {
    const val INICIO = "inicio"
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val PRODUCTOS = "productos"
    const val AGREGAR_PRODUCTO = "agregar_producto"
    const val CARRITO = "carrito"
    const val QUIENES_SOMOS = "quienes_somos"
    const val VENTAS = "ventas"
}

@Composable
fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = Routes.LOGIN, modifier = modifier) {
        composable(Routes.INICIO) { InicioScreen(navController) }
        composable(Routes.LOGIN) { LoginScreen(navController) }
        composable(Routes.REGISTRO) { RegistroScreen(navController) }
        composable(Routes.PRODUCTOS) { ProductosScreen(navController) }
        composable(Routes.AGREGAR_PRODUCTO) { AgregarProductoScreen(navController) }
        composable(Routes.CARRITO) { CarritoScreen(navController) }
        composable(Routes.QUIENES_SOMOS) { QuienesSomosScreen(navController) }
        composable(Routes.VENTAS) { VentasScreen(navController) }
    }
}
