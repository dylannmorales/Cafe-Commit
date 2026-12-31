package com.example.inventario.utils

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionesTest {

    @Test
    fun `los nombres reales se aceptan y los inventados no`() {
        listOf("Íñigo Muñoz", "Bernardo O'Higgins", "Ana-María", " Li ").forEach { assertNull(it, errorDeNombre(it)) }
        listOf("", "A", "--", "Ana123", "a".repeat(101)).forEach { assertNotNull(it, errorDeNombre(it)) }
    }

    @Test
    fun `los correos deben tener usuario, dominio y extension`() {
        listOf("ana@example.com", " ana.perez+cafe@correo.duoc.cl ").forEach { assertNull(it, errorDeCorreo(it)) }
        listOf("", "ana", "ana@", "ana@example", "ana..p@example.com", ".ana@example.com", "ana@example..com", "ana lopez@example.com")
            .forEach { assertNotNull(it, errorDeCorreo(it)) }
    }

    @Test
    fun `los limites del producto son los del servidor`() {
        assertNull(errorDePrecio(999_999.0))
        listOf(null, 0.0, 1_000_000.0).forEach { assertNotNull(errorDePrecio(it)) }
        listOf(0, 99_999).forEach { assertNull(errorDeStock(it)) }
        listOf(null, -1, 100_000).forEach { assertNotNull(errorDeStock(it)) }
    }
}
