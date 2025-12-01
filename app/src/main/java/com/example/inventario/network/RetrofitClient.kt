package com.example.inventario.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // URLs base de los microservicios
    // Para EMULADOR Android, usar: "http://10.0.2.2:8081/"
    // Para DISPOSITIVO FÍSICO, usar la IP de tu computadora en la misma red WiFi
    private const val BASE_URL_USUARIOS = "http://192.168.1.14:8081/" // IP de tu computadora
    private const val BASE_URL_PRODUCTOS = "http://192.168.1.14:8082/"
    private const val BASE_URL_VENTAS = "http://192.168.1.14:8083/"
    
    // Si quieres cambiar entre emulador y dispositivo físico, cambia estas URLs:
    // Emulador: "http://10.0.2.2:808X/"
    // Dispositivo: "http://192.168.1.14:808X/" (o la IP que te muestre ipconfig)
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private val retrofitUsuarios = Retrofit.Builder()
        .baseUrl(BASE_URL_USUARIOS)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val retrofitProductos = Retrofit.Builder()
        .baseUrl(BASE_URL_PRODUCTOS)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val retrofitVentas = Retrofit.Builder()
        .baseUrl(BASE_URL_VENTAS)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    val usuarioApiService: UsuarioApiService = retrofitUsuarios.create(UsuarioApiService::class.java)
    val productoApiService: ProductoApiService = retrofitProductos.create(ProductoApiService::class.java)
    val ventaApiService: VentaApiService = retrofitVentas.create(VentaApiService::class.java)
}

