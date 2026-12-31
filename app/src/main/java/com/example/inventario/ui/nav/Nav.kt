package com.example.inventario.ui.nav

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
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
    const val RECUPERAR = "recuperar"
    const val PRODUCTOS = "productos"
    const val PRODUCTO = "producto"
    const val AGREGAR_PRODUCTO = "agregar_producto"
    const val EDITAR_PRODUCTO = "editar_producto"
    const val CARRITO = "carrito"
    const val QUIENES_SOMOS = "quienes_somos"
    const val PEDIDOS = "pedidos"
    const val PEDIDO = "pedido"
    const val PAGO = "pago"
    const val CUENTA = "cuenta"
    const val USUARIOS = "usuarios"

    /** Abre los productos con una categoría o una búsqueda ya puesta. */
    fun productos(categoria: String = "", buscar: String = "") =
        "$PRODUCTOS?categoria=${Uri.encode(categoria)}&buscar=${Uri.encode(buscar)}"

    fun recuperar(email: String) = "$RECUPERAR?email=${Uri.encode(email)}"

    fun pedido(id: Long) = "$PEDIDO/$id"

    /** Con [abrir], va directo a la página de Webpay. */
    fun pago(idVenta: Long, abrir: Boolean = false) = "$PAGO/$idVenta?abrir=$abrir"

    fun editarProducto(id: Int) = "$EDITAR_PRODUCTO/$id"

    /** Con la clave de una [linea] del carrito, se abre para cambiarla. */
    fun producto(id: Int, linea: String = "") = "$PRODUCTO/$id?linea=${Uri.encode(linea)}"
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
        composable(Routes.INICIO) {
            // Quien administra no viene a comprar: su inicio son los pedidos por entregar
            if (SessionManager.getInstance(LocalContext.current).esAdmin()) PedidosScreen(navController)
            else InicioScreen(navController)
        }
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
            "${Routes.PRODUCTO}/{id}?linea={linea}",
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("linea") { defaultValue = "" }
            )
        ) { entrada ->
            DetalleProductoScreen(
                navController,
                entrada.arguments?.getInt("id") ?: 0,
                linea = entrada.arguments?.getString("linea").orEmpty()
            )
        }
        composable(Routes.AGREGAR_PRODUCTO) { ProductoFormScreen(navController) }
        composable(
            "${Routes.EDITAR_PRODUCTO}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entrada -> ProductoFormScreen(navController, entrada.arguments?.getInt("id")) }
        composable(Routes.CARRITO) { CarritoScreen(navController) }
        composable(Routes.QUIENES_SOMOS) { QuienesSomosScreen(navController) }
        composable(Routes.PEDIDOS) { PedidosScreen(navController) }
        composable(
            "${Routes.PEDIDO}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entrada -> DetallePedidoScreen(navController, entrada.arguments?.getLong("id") ?: 0) }
        composable(
            "${Routes.PAGO}/{id}?abrir={abrir}",
            arguments = listOf(
                navArgument("id") { type = NavType.LongType },
                navArgument("abrir") { type = NavType.BoolType; defaultValue = false }
            )
        ) { entrada ->
            PagoScreen(navController, entrada.arguments?.getLong("id") ?: 0, entrada.arguments?.getBoolean("abrir") ?: false)
        }
        composable(Routes.CUENTA) { CuentaScreen(navController) }
        composable(Routes.USUARIOS) { UsuariosScreen(navController) }
    }
}
