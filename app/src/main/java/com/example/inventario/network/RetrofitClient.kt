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

    /** También descarga las fotos: así la demo responde por ellas igual que por los datos. */
    val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val original = chain.request()
            val peticion = original.newBuilder().apply {
                if (original.header("Authorization") == null) token?.let { header("Authorization", "Bearer $it") }
            }.build()
            chain.proceed(peticion)
        }
        .apply {
            // BASIC no escribe el cuerpo: con BODY las contraseñas quedaban en el log del teléfono
            if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            if (BuildConfig.DEMO) addInterceptor(DemoInterceptor())
        }
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private inline fun <reified T> servicio(url: String): T = Retrofit.Builder()
        .baseUrl(url)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(T::class.java)

    val usuarioApiService: UsuarioApiService = servicio(BuildConfig.URL_USUARIOS)
    val productoApiService: ProductoApiService = servicio(BuildConfig.URL_PRODUCTOS)
    val ventaApiService: VentaApiService = servicio(BuildConfig.URL_VENTAS)
}
