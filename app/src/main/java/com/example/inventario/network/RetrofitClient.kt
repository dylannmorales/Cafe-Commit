package com.example.inventario.network

import com.example.inventario.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // Sesión que se envía en cada petición. La define SessionManager.
    @Volatile
    var token: String? = null

    private const val BASE_URL_USUARIOS = "http://192.168.1.6:8081/"
    private const val BASE_URL_PRODUCTOS = "http://192.168.1.6:8082/"
    private const val BASE_URL_VENTAS = "http://192.168.1.6:8083/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // BASIC no escribe el cuerpo: con BODY las contraseñas quedaban en el log del teléfono
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val peticion = chain.request().newBuilder().apply {
                token?.let { header("Authorization", "Bearer $it") }
            }.build()
            chain.proceed(peticion)
        }
        .addInterceptor(loggingInterceptor)
        .apply { if (BuildConfig.DEMO) addInterceptor(DemoInterceptor()) }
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





