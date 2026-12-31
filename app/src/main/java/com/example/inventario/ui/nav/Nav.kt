package com.example.inventario.ui.nav

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.inventario.ui.screens.*

object Routes {
    const val INICIO = "inicio"
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"
    const val PRODUCTOS = "productos"
    const val PRODUCTO = "producto"
    const val AGREGAR_PRODUCTO = "agregar_producto"
    const val EDITAR_PRODUCTO = "editar_producto"
    const val CARRITO = "carrito"
    const val QUIENES_SOMOS = "quienes_somos"
    const val PEDIDOS = "pedidos"
    const val CUENTA = "cuenta"

    /** Abre los productos con una categoría o una búsqueda ya puesta. */
    fun productos(categoria: String = "", buscar: String = "") =
        "$PRODUCTOS?categoria=${Uri.encode(categoria)}&buscar=${Uri.encode(buscar)}"

    fun recuperar(email: String) = "$RECUPERAR?email=${Uri.encode(email)}"

    fun editarProducto(id: Int) = "$EDITAR_PRODUCTO/$id"

    fun producto(id: Int) = "$PRODUCTO/$id"
}

/** Volver atrás desde cualquier pestaña lleva a Inicio. */
fun NavController.irAPestana(ruta: String) = navigate(ruta) {
    popUpTo(Routes.INICIO)
    launchSingleTop = true
}

/**
 * Cierra la pantalla [ruta] solo si es la que está abierta. Durante la animación de salida sus botones siguen
 * respondiendo, y un segundo toque cerraba también la pantalla anterior. Devuelve false si ya estaba cerrada.
 */
fun NavController.cerrar(ruta: String): Boolean = estaEn(ruta) && popBackStack()

fun NavController.estaEn(ruta: String): Boolean =
    currentDestination?.route?.substringBefore('?')?.substringBefore('/') == ruta

private const val DURACION_CAMBIO_MS = 200

@Composable
fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    // El menú se ve sin cuenta: solo se pide iniciar sesión al confirmar un pedido
    // Solo se anima la pantalla que queda encima y la otra sigue opaca debajo. Si las dos fueran transparentes
    // a la vez, como en la animación por defecto, se vería el fondo de la ventana y parecería un parpadeo.
    NavHost(
        navController = navController,
        startDestination = Routes.INICIO,
        modifier = modifier,
        enterTransition = { fadeIn(tween(DURACION_CAMBIO_MS)) },
        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { fadeOut(tween(DURACION_CAMBIO_MS)) }
    ) {
        composable(Routes.INICIO) { InicioScreen(navController) }
        composable(Routes.LOGIN) { LoginScreen(navController) }
        composable(Routes.REGISTRO) { RegistroScreen(navController) }
        composable(
            "${Routes.RECUPERAR}?email={email}",
            arguments = listOf(navArgument("email") { defaultValue = "" })
        ) { entrada -> RecuperarScreen(navController, entrada.arguments?.getString("email").orEmpty()) }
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
        composable(Routes.AGREGAR_PRODUCTO) { ProductoFormScreen(navController) }
        composable(
            "${Routes.EDITAR_PRODUCTO}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entrada -> ProductoFormScreen(navController, entrada.arguments?.getInt("id")) }
        composable(Routes.CARRITO) { CarritoScreen(navController) }
        composable(Routes.QUIENES_SOMOS) { QuienesSomosScreen(navController) }
        composable(Routes.PEDIDOS) { PedidosScreen(navController) }
        composable(Routes.CUENTA) { CuentaScreen(navController) }
    }
}
