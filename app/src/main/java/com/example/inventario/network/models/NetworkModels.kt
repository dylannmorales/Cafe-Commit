package com.example.inventario.network.models

// Usuario Models
data class UsuarioRequest(
    val email: String,
    val nombre: String,
    val password: String
)

data class UsuarioResponse(
    val id: Long?,
    val email: String,
    val nombre: String,
    val fechaRegistro: String?,
    val activo: Boolean?
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val mensaje: String?,
    val usuario: UsuarioResponse?
)

// Producto Models
data class ProductoRequest(
    val nombre: String,
    val descripcion: String?,
    val precio: Double,
    val idCategoria: Int?,
    val imagenUri: String?,
    val stock: Int?
)

data class ProductoResponse(
    val id: Long?,
    val nombre: String,
    val descripcion: String?,
    val precio: Double,
    val idCategoria: Int?,
    val imagenUri: String?,
    val stock: Int?,
    val fechaRegistro: String?,
    val activo: Boolean?
)

// Venta Models
data class DetalleVentaRequest(
    val idProducto: Long,
    val cantidad: Int,
    val precioUnitario: Double
)

data class VentaRequest(
    val idUsuario: Long,
    val total: Double,
    val detalles: List<DetalleVentaRequest>
)

data class DetalleVentaResponse(
    val id: Long?,
    val idProducto: Long,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double?
)

data class VentaResponse(
    val id: Long?,
    val idUsuario: Long,
    val fechaVenta: String?,
    val total: Double,
    val estado: String?,
    val detalles: List<DetalleVentaResponse>?
)

// Error Response
data class ErrorResponse(
    val mensaje: String?
)




