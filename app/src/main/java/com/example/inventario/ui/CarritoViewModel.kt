package com.example.inventario.ui

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class CarritoItem(
    val id: Int,
    val nombre: String,
    val precio: Double,
    var cantidad: Int,
    val categoria: String? = null,
    val imagenUri: String? = null
)

// Objeto singleton para compartir el carrito entre pantallas
object CarritoManager {
    private val _carritoItems = mutableStateOf<List<CarritoItem>>(emptyList())
    val carritoItems: MutableState<List<CarritoItem>> = _carritoItems
    
    private var carritoItemsValue: List<CarritoItem>
        get() = _carritoItems.value
        set(value) { _carritoItems.value = value }
    
    fun agregarProducto(
        id: Int,
        nombre: String,
        precio: Double,
        categoria: String? = null,
        imagenUri: String? = null
    ) {
        val itemExistente = carritoItemsValue.find { it.id == id }
        
        if (itemExistente != null) {
            // Si ya existe, aumentar cantidad
            carritoItemsValue = carritoItemsValue.map {
                if (it.id == id) it.copy(cantidad = it.cantidad + 1)
                else it
            }
        } else {
            // Si no existe, agregar nuevo
            carritoItemsValue = carritoItemsValue + CarritoItem(id, nombre, precio, 1, categoria, imagenUri)
        }
    }
    
    fun actualizarCantidad(id: Int, nuevaCantidad: Int) {
        if (nuevaCantidad <= 0) {
            eliminarProducto(id)
        } else {
            carritoItemsValue = carritoItemsValue.map {
                if (it.id == id) it.copy(cantidad = nuevaCantidad)
                else it
            }
        }
    }
    
    fun eliminarProducto(id: Int) {
        carritoItemsValue = carritoItemsValue.filter { it.id != id }
    }
    
    fun limpiarCarrito() {
        carritoItemsValue = emptyList()
    }
    
    fun calcularSubtotal(): Double {
        return carritoItemsValue.sumOf { it.precio * it.cantidad }
    }
    
    fun calcularTotal(): Double {
        val subtotal = calcularSubtotal()
        val envio = if (subtotal > 10000) 0.0 else 2000.0
        return subtotal + envio
    }
}

