package com.example.inventario.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class CarritoItem(
    val id: Int,
    val nombre: String,
    val precio: Double,
    var cantidad: Int
)

// Objeto singleton para compartir el carrito entre pantallas
object CarritoManager {
    var carritoItems by mutableStateOf<List<CarritoItem>>(emptyList())
        private set
    
    fun agregarProducto(id: Int, nombre: String, precio: Double) {
        val itemExistente = carritoItems.find { it.id == id }
        
        if (itemExistente != null) {
            // Si ya existe, aumentar cantidad
            carritoItems = carritoItems.map {
                if (it.id == id) it.copy(cantidad = it.cantidad + 1)
                else it
            }
        } else {
            // Si no existe, agregar nuevo
            carritoItems = carritoItems + CarritoItem(id, nombre, precio, 1)
        }
    }
    
    fun actualizarCantidad(id: Int, nuevaCantidad: Int) {
        if (nuevaCantidad <= 0) {
            eliminarProducto(id)
        } else {
            carritoItems = carritoItems.map {
                if (it.id == id) it.copy(cantidad = nuevaCantidad)
                else it
            }
        }
    }
    
    fun eliminarProducto(id: Int) {
        carritoItems = carritoItems.filter { it.id != id }
    }
    
    fun calcularSubtotal(): Double {
        return carritoItems.sumOf { it.precio * it.cantidad }
    }
    
    fun calcularTotal(): Double {
        val subtotal = calcularSubtotal()
        val envio = if (subtotal > 10000) 0.0 else 2000.0
        return subtotal + envio
    }
}

