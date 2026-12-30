package com.example.inventario.utils

import com.example.inventario.network.RetrofitClient
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SessionManagerTest {

    private val sesion = SessionManager.getInstance(ApplicationProvider.getApplicationContext())

    @Before
    fun cerrarSesion() = sesion.logout()

    @Test
    fun `sin iniciar sesion no hay datos de usuario`() {
        assertFalse(sesion.isLoggedIn())
        assertNull(sesion.getUserId())
        assertNull(sesion.getUserEmail())
        assertNull(sesion.getUserName())
    }

    @Test
    fun `al iniciar sesion se recuerdan los datos del usuario`() {
        sesion.saveUserSession(7L, "ana@cafecommit.cl", "Ana", "abc", "CLIENTE")

        assertTrue(sesion.isLoggedIn())
        assertEquals(7L, sesion.getUserId())
        assertEquals("ana@cafecommit.cl", sesion.getUserEmail())
        assertEquals("Ana", sesion.getUserName())
        assertEquals("abc", RetrofitClient.token)
    }

    @Test
    fun `al cerrar sesion se borran los datos`() {
        sesion.saveUserSession(7L, "ana@cafecommit.cl", "Ana", "abc", "CLIENTE")
        sesion.logout()

        assertFalse(sesion.isLoggedIn())
        assertNull(sesion.getUserId())
        assertNull(RetrofitClient.token)
    }

    @Test
    fun `solo una cuenta ADMIN es administradora`() {
        sesion.saveUserSession(7L, "ana@cafecommit.cl", "Ana", "abc", "CLIENTE")
        assertFalse(sesion.esAdmin())

        sesion.saveUserSession(1L, "jefa@cafecommit.cl", "Jefa", "abc", "ADMIN")
        assertTrue(sesion.esAdmin())

        sesion.logout()
        assertFalse(sesion.esAdmin())
    }
}
