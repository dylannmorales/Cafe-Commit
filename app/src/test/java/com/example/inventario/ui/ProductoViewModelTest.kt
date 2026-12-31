package com.example.inventario.ui

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inventario.data.AppDatabase
import com.example.inventario.data.entities.Producto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ProductoViewModelTest {
    @Test
    fun `una pantalla nueva parte con el menu ya leido`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val latte = Producto(id = 1, nombre = "Latte", descripcion = "", precio = 3000.0, stock = 5, idCategoria = 1)
        val dao = AppDatabase.getInstance(app).productoDao()
        val primera = ProductoViewModel(app)
        val pantalla = CoroutineScope(Dispatchers.Default).launch { primera.productos.collect {} }
        try {
            runBlocking { dao.upsert(latte) }
            esperar { latte in primera.productos.value }

            assertTrue(latte in ProductoViewModel(app).productos.value)
        } finally {
            // La base y el último menú se comparten con las demás pruebas
            runBlocking { dao.deleteById(latte.id) }
            esperar { latte !in primera.productos.value }
            pantalla.cancel()
        }
    }

    /** El ViewModel trabaja en el hilo principal, que en las pruebas avanza solo cuando se le pide. */
    private fun esperar(condicion: () -> Boolean) {
        val limite = System.nanoTime() + 5_000_000_000
        while (!condicion() && System.nanoTime() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }
}
