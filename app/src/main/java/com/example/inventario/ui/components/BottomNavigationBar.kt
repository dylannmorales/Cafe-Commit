package com.example.inventario.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.inventario.R
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.irAPestana
import com.example.inventario.utils.SessionManager

private class Destino(val nombre: String, val ruta: String, @DrawableRes val icono: Int)

private val DE_CLIENTE = listOf(
    Destino("Inicio", Routes.INICIO, R.drawable.ic_inicio),
    Destino("Menú", Routes.PRODUCTOS, R.drawable.ic_taza),
    Destino("Carrito", Routes.CARRITO, R.drawable.ic_carrito),
    Destino("Pedidos", Routes.PEDIDOS, R.drawable.ic_pedidos),
    Destino("Cuenta", Routes.CUENTA, R.drawable.ic_cuenta)
)

private val DE_ADMINISTRADOR = listOf(
    Destino("Pedidos", Routes.INICIO, R.drawable.ic_pedidos),
    Destino("Menú", Routes.PRODUCTOS, R.drawable.ic_taza),
    Destino("Cuenta", Routes.CUENTA, R.drawable.ic_cuenta)
)

/** Hasta dónde crecen los nombres con la letra del teléfono: más que esto, cinco no caben en el ancho. */
private const val ESCALA_MAXIMA = 1.2f

@Composable
fun BottomNavigationBar(navController: NavController) {
    val rutaActual = navController.currentDestination?.route?.substringBefore('?')
    val destinos = if (SessionManager.getInstance(LocalContext.current).esAdmin()) DE_ADMINISTRADOR else DE_CLIENTE
    val colores = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val enCarrito = CarritoManager.cantidadTotal()
    val escala = LocalDensity.current.fontScale
    val tamano = 12.sp * (escala.coerceAtMost(ESCALA_MAXIMA) / escala)

    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            destinos.forEach { destino ->
                val elegido = rutaActual == destino.ruta
                NavigationBarItem(
                    icon = {
                        BadgedBox(
                            badge = {
                                if (destino.ruta == Routes.CARRITO && enCarrito > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) { Text("$enCarrito") }
                                }
                            }
                        ) {
                            Icon(painterResource(destino.icono), contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    },
                    label = {
                        Text(
                            destino.nombre,
                            fontSize = tamano,
                            fontWeight = if (elegido) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    selected = elegido,
                    onClick = { navController.irAPestana(destino.ruta) },
                    colors = colores
                )
            }
        }
    }
}
