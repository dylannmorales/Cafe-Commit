package com.example.inventario.network

import com.example.inventario.network.models.*
import retrofit2.Response
import retrofit2.http.*

interface UsuarioApiService {
    @POST("api/usuarios/registro")
    suspend fun registrarUsuario(@Body usuario: UsuarioRequest): Response<UsuarioResponse>
    
    @POST("api/usuarios/login")
    suspend fun login(@Body credenciales: LoginRequest): Response<LoginResponse>
}

interface ProductoApiService {
    @POST("api/productos")
    suspend fun crearProducto(@Body producto: ProductoRequest): Response<ProductoResponse>
    
    @GET("api/productos")
    suspend fun obtenerTodosProductos(): Response<List<ProductoResponse>>
    
    @PUT("api/productos/{id}")
    suspend fun actualizarProducto(@Path("id") id: Long, @Body producto: ProductoRequest): Response<ProductoResponse>
    
    @DELETE("api/productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: Long): Response<Unit>
}

interface VentaApiService {
    @POST("api/ventas")
    suspend fun registrarVenta(@Body venta: VentaRequest): Response<VentaResponse>
    
    @GET("api/ventas")
    suspend fun consultarVentas(): Response<List<VentaResponse>>
}




