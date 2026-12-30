package com.example.inventario

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.inventario.network.DemoInterceptor
import com.example.inventario.network.RetrofitClient
import com.example.inventario.ui.CarritoManager
import java.io.File

class CafeCommitApp : Application(), ImageLoaderFactory {
    override fun newImageLoader() = ImageLoader.Builder(this).okHttpClient(RetrofitClient.okHttpClient).build()

    override fun onCreate() {
        super.onCreate()
        CarritoManager.iniciar(this)
        if (BuildConfig.DEMO) DemoInterceptor.archivo = File(filesDir, "demo.json")
    }
}
