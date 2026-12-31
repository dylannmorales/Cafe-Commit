package com.example.inventario.ui

/** Lo que se cobra por el carrito. El servidor aplica las mismas reglas al recibir el pedido. */
data class Cobro(val subtotal: Double, val descuento: Double, val envio: Double) {
    val total = subtotal - descuento + envio
    val puntosGanados = ((subtotal - descuento) / PESOS_POR_PUNTO).toInt()

    companion object {
        const val PUNTOS_POR_CANJE = 100
        const val DESCUENTO_POR_CANJE = 1000.0
        /** Lo mínimo que se cobra en línea. */
        const val PAGO_MINIMO = 50.0
        const val ERROR_PAGO_MINIMO = "El total es muy bajo para pagar en línea. Elige pagar en el local"
        private const val PESOS_POR_PUNTO = 100.0
        private const val COSTO_ENVIO = 2000.0
        private const val ENVIO_GRATIS_DESDE = 10000.0

        fun calcular(subtotal: Double, retiro: Boolean, usarPuntos: Boolean = false) = Cobro(
            subtotal = subtotal,
            descuento = if (usarPuntos) minOf(DESCUENTO_POR_CANJE, subtotal) else 0.0,
            envio = if (retiro || subtotal > ENVIO_GRATIS_DESDE) 0.0 else COSTO_ENVIO
        )
    }
}
