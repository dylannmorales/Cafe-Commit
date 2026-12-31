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
import com.example.inventario.ui.InventarioTheme
import com.example.inventario.ui.nav.AppNavHost
import com.example.inventario.ui.nav.Routes
import com.example.inventario.ui.nav.irAPestana

class MainActivity : ComponentActivity() {
    companion object {
        /** Lo trae el aviso de un pedido, para abrir la app en Pedidos. */
        const val ABRIR_PEDIDOS = "abrir_pedidos"
    }

    private var abrirPedidos by mutableStateOf(false)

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
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        leerAviso(intent)
    }

    private fun leerAviso(intent: Intent) {
        if (intent.getBooleanExtra(ABRIR_PEDIDOS, false)) abrirPedidos = true
    }
}
