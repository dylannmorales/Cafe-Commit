package com.example.inventario

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import com.example.inventario.ui.CarritoManager
import com.example.inventario.ui.InventarioTheme
import com.example.inventario.ui.nav.AppNavHost
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.estaEn
import com.example.inventario.ui.nav.irAPestana

class MainActivity : ComponentActivity() {
    companion object {
        /** Lo trae el aviso de un pedido, para abrir la app en Pedidos. */
        const val ABRIR_PEDIDOS = "abrir_pedidos"

        /** Lo trae la vuelta desde Webpay. */
        const val ABRIR_PAGO = "abrir_pago"
    }

    private var abrirPedidos by mutableStateOf(false)
    private var abrirPago by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Al girar el teléfono el aviso ya se atendió
        if (savedInstanceState == null) leerAviso(intent)
        setContent {
            InventarioTheme {
                val navController = rememberNavController()
                AppNavHost(navController = navController)
                LaunchedEffect(abrirPedidos) {
                    if (abrirPedidos) {
                        abrirPedidos = false
                        navController.irAPestana(Routes.PEDIDOS)
                    }
                }
                LaunchedEffect(abrirPago) {
                    if (abrirPago) {
                        abrirPago = false
                        // Si la app siguió abierta, la pantalla del pago ya está a la vista
                        val pendiente = CarritoManager.porPagar
                        if (pendiente != null && !navController.estaEn(Routes.PAGO)) {
                            navController.navigate(Routes.pago(pendiente.idVenta))
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        leerAviso(intent)
    }

    private fun leerAviso(intent: Intent) {
        if (intent.getBooleanExtra(ABRIR_PEDIDOS, false)) abrirPedidos = true
        if (intent.getBooleanExtra(ABRIR_PAGO, false)) abrirPago = true
    }
}
