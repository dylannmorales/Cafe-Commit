package com.example.inventario.network.models

data class RegistroRequest(
    val email: String,
    val nombre: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class UsuarioResponse(
    val id: Long?,
    val email: String,
    val nombre: String,
    val rol: String? = null,
    val activo: Boolean? = null,
    val fechaRegistro: String? = null
) {
    val esAdmin get() = rol == ROL_ADMIN

    /** Las cuentas guardadas por versiones anteriores de la demo no traen este dato. */
    val estaActiva get() = activo != false
}

const val ROL_ADMIN = "ADMIN"
const val ROL_CLIENTE = "CLIENTE"

data class CambioRolRequest(val rol: String)

data class CambioActivoRequest(val activo: Boolean)

data class LoginResponse(
    val mensaje: String?,
    val usuario: UsuarioResponse?,
    val token: String?
)

data class ProductoRequest(
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val idCategoria: Int,
    val stock: Int,
    val imagenUri: String? = null,
    val opciones: List<String>? = null,
    /** Al editar, el stock que se veía al abrir. Se cambia la diferencia, por si hubo ventas entretanto. */
    val stockAnterior: Int? = null
)

data class FotoResponse(val imagenUri: String)

data class ProductoResponse(
    val id: Long,
    val nombre: String,
    val descripcion: String? = null,
    val precio: Double,
    val idCategoria: Int? = null,
    val stock: Int? = null,
    val imagenUri: String? = null,
    val fechaRegistro: String? = null,
    val activo: Boolean? = null,
    /** Marcado por el administrador: hoy no se vende, aunque quede stock. */
    val agotado: Boolean? = null,
    /** Códigos de GrupoOpcion que admite. */
    val opciones: List<String>? = null
)

data class DetalleVentaRequest(
    val idProducto: Long,
    val cantidad: Int,
    val opciones: List<String>? = null
)

/** Qué horas ofrece el local. Las calcula el servidor, en la hora de Chile. */
data class HorasResponse(val ahora: String, val abierto: Boolean, val horas: List<String>)

data class AgotadoRequest(val agotado: Boolean)

/** [hora] es una de [HorasResponse]; sin ella, lo antes posible. Lo demás es solo para el envío. */
data class EntregaRequest(
    val tipo: String,
    val hora: String? = null,
    val direccion: String? = null,
    val comuna: String? = null,
    val telefono: String? = null
) {
    companion object {
        const val RETIRO = "RETIRO"
        const val ENVIO = "ENVIO"
    }
}

/** [desde] es el estado que se veía: si el pedido ya cambió, el servidor lo rechaza. */
data class CambioEstadoRequest(val estado: String, val desde: String? = null)

data class PuntosResponse(val disponibles: Int)

data class VentaRequest(
    val detalles: List<DetalleVentaRequest>,
    val entrega: EntregaRequest? = null,
    val usarPuntos: Boolean? = null,
    val nota: String? = null,
    /** Identifica la compra: si se reintenta con la misma clave, el servidor no crea otro pedido. */
    val clave: String? = null,
    /** [WEBPAY] para pagar en línea. Sin él, se paga en el local. */
    val medioPago: String? = null
) {
    companion object {
        const val WEBPAY = "WEBPAY"
    }
}

/** Pago en línea. De la tarjeta solo llegan los cuatro últimos dígitos. */
data class PagoResponse(
    val estado: String? = null,
    /** Ruta que lleva a Webpay. Solo mientras se puede pagar. */
    val pagina: String? = null,
    val tarjeta: String? = null,
    val autorizacion: String? = null,
    /** Verdadero si no se cobra dinero. */
    val prueba: Boolean? = null
) {
    companion object {
        const val INICIADO = "INICIADO"
        const val PAGADO = "PAGADO"
        const val RECHAZADO = "RECHAZADO"
        const val ANULADO = "ANULADO"
        const val VENCIDO = "VENCIDO"
        const val POR_DEVOLVER = "POR_DEVOLVER"
        const val DEVUELTO = "DEVUELTO"
    }
}

data class DetalleVentaResponse(
    val id: Long? = null,
    val idProducto: Long? = null,
    val nombreProducto: String? = null,
    val opciones: List<String>? = null,
    val cantidad: Int? = null,
    val precio: Double? = null,
    val precioUnitario: Double? = null, // Campo del backend
    val subtotal: Double? = null
)

data class VentaResponse(
    val id: Long,
    val idUsuario: Long,
    val fechaVenta: String? = null, // Campo del backend
    val fecha: String? = null, // Alias para compatibilidad
    val envio: Double? = null, // Nulo en ventas antiguas
    val total: Double,
    val estado: String? = null,
    val tipoEntrega: String? = null,
    val horaEntrega: String? = null,
    val direccion: String? = null,
    val comuna: String? = null,
    val telefono: String? = null,
    val nombreCliente: String? = null, // Nulo en ventas antiguas
    val nota: String? = null,
    val descuento: Double? = null,
    val puntosGanados: Int? = null,
    val puntosUsados: Int? = null,
    val detalles: List<DetalleVentaResponse>? = null,
    /** Nulo si se paga en el local. */
    val pago: PagoResponse? = null
) {
    /** Reservada, pero todavía no es un pedido: falta pagarla. */
    val esperaPago get() = estado == POR_PAGAR

    /** No se pagó, así que nunca fue un pedido. */
    val noPagada get() = estado == NO_PAGADO

    companion object {
        const val POR_PAGAR = "POR_PAGAR"
        const val NO_PAGADO = "NO_PAGADO"
    }
}

data class ErrorResponse(
    val mensaje: String
)

data class RecuperarRequest(val email: String)

data class RestablecerRequest(val email: String, val codigo: String, val password: String)

data class MensajeResponse(val mensaje: String)

/** Se pide la contraseña otra vez, porque eliminar la cuenta no se puede deshacer. */
data class EliminarCuentaRequest(val password: String)
