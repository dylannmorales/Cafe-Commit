package com.example.inventario.ui.nav

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.inventario.ui.screens.*
import com.example.inventario.utils.SessionManager

object Routes {
    const val INICIO = "inicio"
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val PRODUCTOS = "productos"
    const val PRODUCTO = "producto"
    const val AGREGAR_PRODUCTO = "agregar_producto"
    const val CARRITO = "carrito"
    const val QUIENES_SOMOS = "quienes_somos"
    const val PEDIDOS = "pedidos"
    const val CUENTA = "cuenta"

    /** Abre los productos con una categoría o una búsqueda ya puesta. */
    fun productos(categoria: String = "", buscar: String = "") =
        "$PRODUCTOS?categoria=${Uri.encode(categoria)}&buscar=${Uri.encode(buscar)}"

    fun producto(id: Int) = "$PRODUCTO/$id"
}

/** Volver atrás desde cualquier pestaña lleva a Inicio. */
fun NavController.irAPestana(ruta: String) = navigate(ruta) {
    popUpTo(Routes.INICIO)
    launchSingleTop = true
}

@Composable
fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val inicio = remember {
        if (SessionManager.getInstance(context).isLoggedIn()) Routes.INICIO else Routes.LOGIN
    }
    NavHost(navController = navController, startDestination = inicio, modifier = modifier) {
        composable(Routes.INICIO) { InicioScreen(navController) }
        composable(Routes.LOGIN) { LoginScreen(navController) }
        composable(Routes.REGISTRO) { RegistroScreen(navController) }
        composable(
            "${Routes.PRODUCTOS}?categoria={categoria}&buscar={buscar}",
            arguments = listOf("categoria", "buscar").map { navArgument(it) { defaultValue = "" } }
        ) { entrada ->
            ProductosScreen(
                navController,
                categoriaInicial = entrada.arguments?.getString("categoria").orEmpty(),
                busquedaInicial = entrada.arguments?.getString("buscar").orEmpty()
            )
        }
        composable(
            "${Routes.PRODUCTO}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entrada -> DetalleProductoScreen(navController, entrada.arguments?.getInt("id") ?: 0) }
        composable(Routes.AGREGAR_PRODUCTO) { AgregarProductoScreen(navController) }
        composable(Routes.CARRITO) { CarritoScreen(navController) }
        composable(Routes.QUIENES_SOMOS) { QuienesSomosScreen(navController) }
        composable(Routes.PEDIDOS) { PedidosScreen(navController) }
        composable(Routes.CUENTA) { CuentaScreen(navController) }
    }
}
