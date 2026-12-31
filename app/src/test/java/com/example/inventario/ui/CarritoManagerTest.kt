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

        CarritoManager.actualizarCantidad("1:", 4)

        assertEquals(listOf(4, 1), items.map { it.cantidad })
    }

    @Test
    fun `cambiar las opciones conserva el lugar y junta las lineas que quedan iguales`() {
        CarritoManager.agregarProducto(1, "Latte", 3100.0)
        CarritoManager.agregarProducto(2, "Té", 2000.0)
        CarritoManager.agregarProducto(1, "Latte", 3100.0, opciones = listOf(Opcion.GRANDE), cantidad = 2)

        CarritoManager.cambiar("1:", 3100.0, listOf(Opcion.AVENA), 1)
        assertEquals(listOf(3600.0, 2000.0, 4100.0), items.map { it.precio })

        CarritoManager.cambiar("1:AVENA", 3100.0, listOf(Opcion.GRANDE), 1)
        assertEquals(listOf(1 to 3, 2 to 1), items.map { it.id to it.cantidad })
    }

    @Test
    fun `una cantidad de cero o menos quita el producto`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)

        CarritoManager.actualizarCantidad("1:", 0)
        assertEquals(listOf(2), items.map { it.id })

        CarritoManager.actualizarCantidad("2:", -1)
        assertTrue(items.isEmpty())
    }

    @Test
    fun `eliminar quita solo ese producto y limpiar vacia todo`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)
        CarritoManager.agregarProducto(3, "Croissant Debug", 1500.0)

        CarritoManager.eliminarProducto("2:")
        assertEquals(listOf(1, 3), items.map { it.id })

        CarritoManager.limpiarCarrito()
        assertTrue(items.isEmpty())
    }

    @Test
    fun `el subtotal multiplica precio por cantidad`() {
        CarritoManager.agregarProducto(1, "Café Kotlin", 2500.0)
        CarritoManager.actualizarCantidad("1:", 2)
        CarritoManager.agregarProducto(2, "Té Compiler", 1800.0)

        assertEquals(6800.0, CarritoManager.calcularSubtotal(), 0.0)
    }

    @Test
    fun `cada combinacion de opciones es una linea con su precio`() {
        CarritoManager.agregarProducto(1, "Latte", 3100.0)
        CarritoManager.agregarProducto(1, "Latte", 3100.0, opciones = listOf(Opcion.GRANDE, Opcion.AVENA))
        CarritoManager.agregarProducto(1, "Latte", 3100.0, opciones = listOf(Opcion.AVENA, Opcion.GRANDE), cantidad = 2)

        assertEquals(listOf(3100.0 to 1, 4600.0 to 3), items.map { it.precio to it.cantidad })
    }

    @Test
    fun `hasta 10000 se cobra envio, sobre 10000 es gratis y el retiro nunca se cobra`() {
        assertEquals(12000.0, Cobro.calcular(10000.0, retiro = false).total, 0.0)
        assertEquals(10001.0, Cobro.calcular(10001.0, retiro = false).total, 0.0)
        assertEquals(5000.0, Cobro.calcular(5000.0, retiro = true).total, 0.0)
    }

    @Test
    fun `los puntos descuentan mil sin dejar el total bajo cero`() {
        val cobro = Cobro.calcular(3000.0, retiro = true, usarPuntos = true)
        assertEquals(2000.0, cobro.total, 0.0)
        assertEquals(20, cobro.puntosGanados)
        assertEquals(0.0, Cobro.calcular(500.0, retiro = true, usarPuntos = true).total, 0.0)
    }

    @Test
    fun `el carrito toma el precio de hoy y conserva el de las opciones`() {
        CarritoManager.agregarProducto(1, "Latte", 3100.0, opciones = listOf(Opcion.GRANDE))
        CarritoManager.actualizarPrecios(mapOf(1 to 3300.0))

        assertEquals(4300.0, items.single().precio, 0.0)
    }

    @Test
    fun `quitar lo comprado deja lo que se agrego despues`() {
        CarritoManager.agregarProducto(1, "Latte", 3100.0, cantidad = 2)
        val comprados = items
        CarritoManager.agregarProducto(1, "Latte", 3100.0)
        CarritoManager.agregarProducto(2, "Brownie", 2700.0)
        CarritoManager.quitar(comprados)

        assertEquals(listOf(1 to 1, 2 to 1), items.map { it.id to it.cantidad })
    }

    @Test
    fun `la busqueda no distingue tildes ni mayusculas`() {
        assertEquals("sandwich de jamon", "Sándwich de JAMÓN".sinTildes())
    }
}
