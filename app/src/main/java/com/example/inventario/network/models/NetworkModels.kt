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
    val nombre: String
)

data class LoginResponse(
    val mensaje: String?,
    val usuario: UsuarioResponse?
)

data class ProductoRequest(
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val idCategoria: Int,
    val stock: Int
)

data class ProductoResponse(
    val id: Long,
    val nombre: String,
    val descripcion: String,
    val precio: Double,
    val idCategoria: Int,
    val stock: Int
)

data class DetalleVentaRequest(
    val idProducto: Long,
    val cantidad: Int,
    val precio: Double
)

data class VentaRequest(
    val idUsuario: Long,
    val detalles: List<DetalleVentaRequest>
)

data class DetalleVentaResponse(
    val id: Long,
    val idProducto: Long,
    val cantidad: Int,
    val precio: Double
)

data class VentaResponse(
    val id: Long,
    val idUsuario: Long,
    val fecha: String,
    val total: Double,
    val detalles: List<DetalleVentaResponse>
)

data class ErrorResponse(
    val mensaje: String
)





