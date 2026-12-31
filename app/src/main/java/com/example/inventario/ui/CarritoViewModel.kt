package com.example.inventario.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.google.gson.Gson

data class CarritoItem(
    val id: Int,
    val nombre: String,
    /** Precio de una unidad, con sus opciones incluidas. */
    val precio: Double,
    val cantidad: Int,
    val categoria: String? = null,
    val imagenUri: String? = null,
    val opciones: List<Opcion> = emptyList()
) {
    /** Un latte grande y uno chico son líneas distintas del carrito. */
    val clave: String get() = "$id:" + opciones.sorted().joinToString(",")
}

/** Carrito compartido entre pantallas. Se conserva al cerrar la app. */
object CarritoManager {
    private const val CLAVE_ITEMS = "items"
    private var prefs: SharedPreferences? = null

    private val _carritoItems = mutableStateOf<List<CarritoItem>>(emptyList())
    val carritoItems: MutableState<List<CarritoItem>> = _carritoItems

    private var items: List<CarritoItem>
        get() = _carritoItems.value
        set(value) {
            _carritoItems.value = value
            prefs?.edit()?.putString(CLAVE_ITEMS, Gson().toJson(value))?.apply()
        }

    fun iniciar(context: Context) {
        val guardado = context.getSharedPreferences("carrito", Context.MODE_PRIVATE).also { prefs = it }
            .getString(CLAVE_ITEMS, null)
        _carritoItems.value = try {
            Gson().fromJson(guardado, Array<CarritoItem>::class.java)?.toList().orEmpty()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** [precio] es el del menú, sin las opciones. */
    fun agregarProducto(
        id: Int,
        nombre: String,
        precio: Double,
        categoria: String? = null,
        imagenUri: String? = null,
        opciones: List<Opcion> = emptyList(),
        cantidad: Int = 1
    ) {
        val nuevo = CarritoItem(id, nombre, precio + opciones.precio(), cantidad, categoria, imagenUri, opciones)
        val existente = items.find { it.clave == nuevo.clave }
        items = if (existente == null) {
            items + nuevo
        } else {
            // Se queda el precio más reciente del menú
            items.map { if (it.clave == nuevo.clave) nuevo.copy(cantidad = it.cantidad + cantidad) else it }
        }
    }

    fun actualizarCantidad(clave: String, nuevaCantidad: Int) {
        if (nuevaCantidad <= 0) {
            eliminarProducto(clave)
        } else {
            items = items.map { if (it.clave == clave) it.copy(cantidad = nuevaCantidad) else it }
        }
    }

    /** Cambia las opciones o la cantidad de una línea. Si queda igual a otra, se juntan. */
    fun cambiar(clave: String, precio: Double, opciones: List<Opcion>, cantidad: Int) {
        val anterior = items.find { it.clave == clave } ?: return
        val nuevo = anterior.copy(precio = precio + opciones.precio(), opciones = opciones, cantidad = cantidad)
        val igual = items.find { it.clave == nuevo.clave && it.clave != clave }
        items = items.filter { it !== igual }.map {
            if (it.clave == clave) nuevo.copy(cantidad = cantidad + (igual?.cantidad ?: 0)) else it
        }
    }

    fun eliminarProducto(clave: String) {
        items = items.filter { it.clave != clave }
    }

    /** Deshace una eliminación, en el mismo lugar. */
    fun restaurar(item: CarritoItem, posicion: Int) {
        if (items.none { it.clave == item.clave }) {
            items = items.toMutableList().apply { add(posicion.coerceIn(0, size), item) }
        }
    }

    /** Lo que se cobra es el precio de hoy: así el carrito no muestra uno antiguo. */
    fun actualizarPrecios(menu: Map<Int, Double>) {
        val alDia = items.map { item -> menu[item.id]?.let { item.copy(precio = it + item.opciones.precio()) } ?: item }
        if (alDia != items) items = alDia
    }

    fun limpiarCarrito() {
        items = emptyList()
    }

    fun calcularSubtotal(): Double = items.sumOf { it.precio * it.cantidad }

    /** Unidades de un producto entre todas sus líneas: el stock se comparte aunque cambien las opciones. */
    fun cantidadDe(id: Int): Int = items.filter { it.id == id }.sumOf { it.cantidad }

    fun cantidadTotal(): Int = items.sumOf { it.cantidad }
}
