package com.example.inventario.ui

import com.example.inventario.network.models.ROL_ADMIN
import com.example.inventario.network.models.ROL_CLIENTE
import com.example.inventario.network.models.UsuarioResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsuariosTest {
    private val lista = listOf(
        UsuarioResponse(1, "admin@example.com", "Administración", ROL_ADMIN, true),
        UsuarioResponse(2, "ignacia@example.com", "Ignacia Pérez", ROL_CLIENTE, false),
        UsuarioResponse(3, "camila@example.com", "Camila Soto") // Guardada por una versión anterior
    )

    private fun ids(filtro: FiltroUsuarios, busqueda: String = "") = lista.filtrar(filtro, busqueda).map { it.id?.toInt() }

    @Test
    fun `cada filtro deja las cuentas que nombra`() {
        assertEquals(listOf(1, 2, 3), ids(FiltroUsuarios.TODOS))
        assertEquals(listOf(2, 3), ids(FiltroUsuarios.CLIENTES))
        assertEquals(listOf(1), ids(FiltroUsuarios.ADMINISTRADORES))
        assertEquals(listOf(2), ids(FiltroUsuarios.DESACTIVADOS))
    }

    @Test
    fun `busca por nombre o correo sin tildes ni mayusculas`() {
        assertEquals(listOf(2), ids(FiltroUsuarios.TODOS, " PEREZ "))
        assertEquals(listOf(3), ids(FiltroUsuarios.TODOS, "camila@"))
        assertEquals(emptyList<Int>(), ids(FiltroUsuarios.ADMINISTRADORES, "camila"))
    }

    @Test
    fun `la fecha se muestra como se escribe en Chile`() {
        assertEquals("31/12/2026", fechaCorta("2026-12-31T10:20:00"))
        assertNull(fechaCorta(null))
        assertNull(fechaCorta(""))
    }
}
