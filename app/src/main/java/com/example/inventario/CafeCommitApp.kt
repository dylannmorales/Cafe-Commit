package com.example.inventario

import android.app.Application
import com.example.inventario.network.DemoInterceptor
import com.example.inventario.ui.CarritoManager
import java.io.File

class CafeCommitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CarritoManager.iniciar(this)
        if (BuildConfig.DEMO) DemoInterceptor.archivo = File(filesDir, "demo.json")
    }
}
