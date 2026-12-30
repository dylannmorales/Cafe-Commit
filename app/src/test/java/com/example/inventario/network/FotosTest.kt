package com.example.inventario.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inventario.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FotosTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun foto(ancho: Int, alto: Int, color: Int): Uri {
        val archivo = File(context.cacheDir, "foto.png")
        val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        archivo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(archivo)
    }

    /** La carga vuelve al hilo principal, que en las pruebas solo avanza cuando se le pide. */
    private fun preparar(uri: Uri): ByteArray? {
        val resultado = CoroutineScope(Dispatchers.Default).async { prepararFoto(context, uri) }
        val limite = System.currentTimeMillis() + 20_000
        while (!resultado.isCompleted && System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        check(resultado.isCompleted) { "La foto no terminó de prepararse" }
        return runBlocking { resultado.await() }
    }

    @Test
    fun `una foto grande se achica sin deformarse y queda en JPEG`() {
        val jpeg = preparar(foto(3000, 1500, Color.RED))!!

        assertEquals(listOf(0xFF, 0xD8, 0xFF), jpeg.take(3).map { it.toInt() and 0xFF })
        val lista = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
        assertEquals(1024 to 512, lista.width to lista.height)
    }

    @Test
    fun `una foto chica no se agranda y lo transparente queda blanco`() {
        val jpeg = preparar(foto(200, 100, Color.TRANSPARENT))!!

        val lista = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
        assertEquals(200 to 100, lista.width to lista.height)
        assertTrue(Color.red(lista.getPixel(100, 50)) > 250)
    }

    @Test
    fun `un archivo que no es una imagen no se sube`() {
        val archivo = File(context.cacheDir, "nota.txt").apply { writeText("hola") }
        assertNull(preparar(Uri.fromFile(archivo)))
    }

    @Test
    fun `la ruta del servidor se completa con la direccion configurada`() {
        assertEquals(BuildConfig.URL_PRODUCTOS.trimEnd('/') + "/api/productos/fotos/abc", direccionDeFoto("/api/productos/fotos/abc"))
        assertNotNull(direccionDeFoto("content://media/1"))
        // La sesión viaja en cada petición, así que no se piden fotos a otros servidores
        assertNull(direccionDeFoto("https://otro.example.com/foto.jpg"))
        assertNull(direccionDeFoto(""))
        assertNull(direccionDeFoto(null))
    }
}
