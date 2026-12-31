package com.example.inventario.network

import com.example.inventario.network.models.*
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface UsuarioApiService {
    @POST("api/usuarios/registro")
    suspend fun registrarUsuario(@Body request: RegistroRequest): Response<UsuarioResponse>

    @POST("api/usuarios/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    /** [autorizacion] va aparte porque el teléfono ya olvidó la sesión cuando se envía. */
    @POST("api/usuarios/salir")
    suspend fun salir(@Header("Authorization") autorizacion: String): Response<Unit>

    @POST("api/usuarios/recuperar")
    suspend fun pedirCodigo(@Body request: RecuperarRequest): Response<MensajeResponse>

    @POST("api/usuarios/restablecer")
    suspend fun restablecer(@Body request: RestablecerRequest): Response<MensajeResponse>

    @POST("api/usuarios/eliminar")
    suspend fun eliminarCuenta(@Body request: EliminarCuentaRequest): Response<Unit>

    /** Solo administradores, igual que los dos cambios que siguen. */
    @GET("api/usuarios")
    suspend fun getUsuarios(): Response<List<UsuarioResponse>>

    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRol(@Path("id") id: Long, @Body request: CambioRolRequest): Response<UsuarioResponse>

    @PUT("api/usuarios/{id}/activo")
    suspend fun cambiarActivo(@Path("id") id: Long, @Body request: CambioActivoRequest): Response<UsuarioResponse>
}

interface ProductoApiService {
    /** Sube una foto en JPEG. La ruta que devuelve va en [ProductoRequest.imagenUri]. */
    @POST("api/productos/fotos")
    suspend fun subirFoto(@Body foto: RequestBody): Response<FotoResponse>

    @POST("api/productos")
    suspend fun crearProducto(@Body request: ProductoRequest): Response<ProductoResponse>

    @GET("api/productos")
    suspend fun getProductos(): Response<List<ProductoResponse>>

    @GET("api/productos/{id}")
    suspend fun getProductoById(@Path("id") id: Long): Response<ProductoResponse>

    @PUT("api/productos/{id}")
    suspend fun actualizarProducto(@Path("id") id: Long, @Body request: ProductoRequest): Response<ProductoResponse>

    @PUT("api/productos/{id}/agotado")
    suspend fun marcarAgotado(@Path("id") id: Long, @Body request: AgotadoRequest): Response<ProductoResponse>

    @DELETE("api/productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: Long): Response<Unit>
}

interface VentaApiService {
    @POST("api/ventas")
    suspend fun registrarVenta(@Body request: VentaRequest): Response<VentaResponse>

    /** No necesita sesión: el carrito se arma sin cuenta. */
    @GET("api/ventas/horas")
    suspend fun getHoras(): Response<HorasResponse>

    @GET("api/ventas")
    suspend fun getVentas(): Response<List<VentaResponse>>

    /** Solo administradores. */
    @GET("api/ventas/todas")
    suspend fun getTodas(): Response<List<VentaResponse>>

    /** Solo administradores. */
    @PUT("api/ventas/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body request: CambioEstadoRequest): Response<VentaResponse>

    @POST("api/ventas/{id}/cancelar")
    suspend fun cancelar(@Path("id") id: Long): Response<VentaResponse>

    @GET("api/ventas/{id}")
    suspend fun getVenta(@Path("id") id: Long): Response<VentaResponse>

    @POST("api/ventas/{id}/pago/abandonar")
    suspend fun abandonarPago(@Path("id") id: Long): Response<VentaResponse>

    /** Existe solo en la demo: con el servidor, quien aprueba o rechaza es Transbank. */
    @POST("api/ventas/{id}/pago/simular")
    suspend fun simularPago(@Path("id") id: Long, @Query("aprobado") aprobado: Boolean): Response<VentaResponse>

    @GET("api/ventas/puntos")
    suspend fun getPuntos(): Response<PuntosResponse>
}





