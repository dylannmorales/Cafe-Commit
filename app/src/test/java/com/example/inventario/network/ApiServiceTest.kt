package com.example.inventario.network

import com.example.inventario.network.models.DetalleVentaRequest
import com.example.inventario.network.models.LoginRequest
import com.example.inventario.network.models.VentaRequest
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Comprueba que la app y los microservicios usan las mismas rutas y los mismos nombres en el JSON. */
class ApiServiceTest {

    private val servidor = MockWebServer()
    private lateinit var retrofit: Retrofit

    @Before
    fun iniciar() {
        servidor.start()
        retrofit = Retrofit.Builder().baseUrl(servidor.url("/"))
            .addConverterFactory(GsonConverterFactory.create()).build()
    }

    @After
    fun detener() = servidor.shutdown()

    private fun leerJson(texto: String) = Gson().fromJson(texto, JsonObject::class.java)

    private fun responder(codigo: Int, json: String) =
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(json))

    @Test
    fun `el login envia correo y clave y lee el usuario`() = runBlocking {
        responder(200, """{"mensaje":"Login exitoso","usuario":{"id":7,"email":"ana@koffelin.cl","nombre":"Ana"}}""")

        val respuesta = retrofit.create(UsuarioApiService::class.java).login(LoginRequest("ana@koffelin.cl", "secreta"))

        val peticion = servidor.takeRequest()
        assertEquals("POST /api/usuarios/login", "${peticion.method} ${peticion.path}")
        assertEquals(
            leerJson("""{"email":"ana@koffelin.cl","password":"secreta"}"""),
            leerJson(peticion.body.readUtf8())
        )
        assertEquals(7L, respuesta.body()?.usuario?.id)
    }

    @Test
    fun `un login rechazado no trae usuario`() = runBlocking {
        responder(401, """{"mensaje":"Credenciales inválidas"}""")

        val respuesta = retrofit.create(UsuarioApiService::class.java).login(LoginRequest("ana@koffelin.cl", "mala"))

        assertFalse(respuesta.isSuccessful)
        assertNull(respuesta.body())
    }

    @Test
    fun `la compra envia los detalles y lee el total del servidor`() = runBlocking {
        responder(
            201,
            """{"id":20,"idUsuario":7,"fechaVenta":"2026-01-15T10:30:00","total":5000.0,"estado":"PENDIENTE",
                "detalles":[{"id":1,"idProducto":10,"cantidad":2,"precioUnitario":2500.0,"subtotal":5000.0}]}"""
        )

        val venta = retrofit.create(VentaApiService::class.java)
            .registrarVenta(VentaRequest(7, listOf(DetalleVentaRequest(10, 2, 2500.0)))).body()!!

        val peticion = servidor.takeRequest()
        assertEquals("POST /api/ventas", "${peticion.method} ${peticion.path}")
        assertEquals(
            leerJson("""{"idUsuario":7,"detalles":[{"idProducto":10,"cantidad":2,"precio":2500.0}]}"""),
            leerJson(peticion.body.readUtf8())
        )
        assertEquals(5000.0, venta.total, 0.0)
        assertEquals(2500.0, venta.detalles!!.single().precioUnitario!!, 0.0)
    }

    @Test
    fun `la lista de productos acepta campos vacios`() = runBlocking {
        responder(200, """[{"id":1,"nombre":"Café Kotlin","precio":2500.0,"descripcion":null}]""")

        val producto = retrofit.create(ProductoApiService::class.java).getProductos().body()!!.single()

        assertEquals("/api/productos", servidor.takeRequest().path)
        assertEquals("Café Kotlin", producto.nombre)
        assertNull(producto.stock)
    }
}
