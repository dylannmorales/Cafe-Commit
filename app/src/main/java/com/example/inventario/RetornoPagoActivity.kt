package com.example.inventario

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Recibe la vuelta desde el navegador después de pagar y cierra la pestaña que quedó encima de la app.
 * Cualquiera puede abrir esta dirección, así que no trae datos: la app le pregunta al servidor cómo quedó el pago.
 */
class RetornoPagoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.ABRIR_PAGO, true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }
}
