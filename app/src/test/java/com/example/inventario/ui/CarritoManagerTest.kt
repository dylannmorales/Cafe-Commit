package com.example.inventario.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CarritoManagerTest {

    private val items get() = CarritoManager.carritoItems.value

    // El carrito es compartido por toda la app, así que cada prueba parte de uno vacío.
    @Before
    fun vaciarCarrito() = CarritoManager.limpiarCarrito()

    @Test
    fun `agregar el mismo producto dos veces suma cantidad en una sola linea`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)

        assertEquals(listOf(1 to 2, 2 to 1), items.map { it.id to it.cantidad })
    }

    @Test
    fun `cambiar la cantidad solo afecta al producto indicado`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)

        CarritoManager.actualizarCantidad(1, 4)

        assertEquals(listOf(4, 1), items.map { it.cantidad })
    }

    @Test
    fun `una cantidad de cero o menos quita el producto`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)

        CarritoManager.actualizarCantidad(1, 0)
        assertEquals(listOf(2), items.map { it.id })

        CarritoManager.actualizarCantidad(2, -1)
        assertTrue(items.isEmpty())
    }

    @Test
    fun `eliminar quita solo ese producto y limpiar vacia todo`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)
        CarritoManager.agregarProducto(3, "Croissant Debug", 1500.0)

        CarritoManager.eliminarProducto(2)
        assertEquals(listOf(1, 3), items.map { it.id })

        CarritoManager.limpiarCarrito()
        assertTrue(items.isEmpty())
    }

    @Test
    fun `el subtotal multiplica precio por cantidad`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.actualizarCantidad(1, 2)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)

        assertEquals(6800.0, CarritoManager.calcularSubtotal(), 0.0)
    }

    @Test
    fun `hasta 10000 se cobra envio y sobre 10000 es gratis`() {
        CarritoManager.agregarProducto(1, "Torta", 10000.0)
        assertEquals(12000.0, CarritoManager.calcularTotal(), 0.0)

        CarritoManager.limpiarCarrito()
        CarritoManager.agregarProducto(1, "Torta", 10001.0)
        assertEquals(10001.0, CarritoManager.calcularTotal(), 0.0)
    }
}
