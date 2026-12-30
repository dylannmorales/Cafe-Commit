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
    val rol: String? = null
)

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
    val imagenUri: String? = null
)

data class ProductoResponse(
    val id: Long,
    val nombre: String,
    val descripcion: String? = null,
    val precio: Double,
    val idCategoria: Int? = null,
    val stock: Int? = null,
    val imagenUri: String? = null,
    val fechaRegistro: String? = null,
    val activo: Boolean? = null
)

data class DetalleVentaRequest(
    val idProducto: Long,
    val cantidad: Int
)

data class VentaRequest(
    val detalles: List<DetalleVentaRequest>
)

data class DetalleVentaResponse(
    val id: Long? = null,
    val idProducto: Long? = null,
    val nombreProducto: String? = null,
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
    val detalles: List<DetalleVentaResponse>? = null
)

data class ErrorResponse(
    val mensaje: String
)
