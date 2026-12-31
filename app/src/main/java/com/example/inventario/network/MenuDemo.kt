package com.example.inventario.network

import com.example.inventario.network.models.ProductoResponse
import com.example.inventario.ui.GrupoOpcion
import com.example.inventario.ui.GrupoOpcion.*

/** Se aumenta al cambiar [MENU_DEMO], para que quien ya instaló la demo reciba el menú nuevo. */
const val MENU_DEMO_VERSION = 2

private val TODAS = GrupoOpcion.entries.toTypedArray()

private const val CAFE = 1
private const val TE = 2
private const val POSTRES = 3
private const val SNACKS = 4

/** El mismo menú con que parte el servicio de productos (ProductosIniciales.java). */
val MENU_DEMO = listOf(
    producto(1, "Espresso", "Corto e intenso, con crema dorada.", 1900.0, CAFE, 40, DULZOR, SHOT),
    producto(2, "Americano", "Espresso alargado con agua caliente: suave y aromático.", 2300.0, CAFE, 40, TAMANO, DULZOR, SHOT, SABOR),
    producto(3, "Cappuccino", "Espresso con leche vaporizada y mucha espuma.", 2900.0, CAFE, 35, *TODAS),
    producto(4, "Latte", "Espresso con abundante leche cremosa.", 3100.0, CAFE, 35, *TODAS),
    producto(5, "Latte helado", "Espresso y leche fría sobre hielo.", 3500.0, CAFE, 30, *TODAS),
    producto(6, "Chocolate caliente", "Cacao, leche vaporizada y crema batida.", 3400.0, CAFE, 25, TAMANO, LECHE, SABOR),
    producto(7, "Té verde", "Hojas de té verde, ligero y fresco.", 2000.0, TE, 30, TAMANO, DULZOR),
    producto(8, "Té negro", "Clásico y con cuerpo, ideal para la mañana.", 2000.0, TE, 30, TAMANO, DULZOR),
    producto(9, "Chai latte", "Té negro con canela, cardamomo y jengibre, en leche cremosa.", 3400.0, TE, 25, TAMANO, LECHE, DULZOR, SHOT),
    producto(10, "Matcha latte", "Té verde japonés molido, batido con leche.", 3800.0, TE, 25, TAMANO, LECHE, DULZOR),
    producto(11, "Cheesecake", "Queso crema sobre base de galleta, con frambuesa.", 3900.0, POSTRES, 12),
    producto(12, "Torta de chocolate", "Húmeda e intensa, con frambuesas.", 3700.0, POSTRES, 10),
    producto(13, "Brownie", "Chocolate denso, con salsa de chocolate.", 2700.0, POSTRES, 15),
    producto(14, "Rollo de canela", "Masa suave con canela y glaseado de queso crema.", 2900.0, POSTRES, 14),
    producto(15, "Muffin de arándanos", "Esponjoso y recién horneado.", 2200.0, POSTRES, 16),
    producto(16, "Galletas con chips", "Tres galletas con chips de chocolate.", 2100.0, POSTRES, 20),
    producto(17, "Croissant", "Hojaldre de mantequilla, crujiente por fuera.", 2300.0, SNACKS, 18),
    producto(18, "Croissant de almendras", "Relleno de crema de almendras y azúcar flor.", 3100.0, SNACKS, 12),
    producto(19, "Sándwich en baguette", "Pan crujiente con ingredientes frescos del día.", 5200.0, SNACKS, 12),
    producto(20, "Tostada con palta", "Pan tostado con palta en láminas y semillas.", 4500.0, SNACKS, 12)
)

private fun producto(
    id: Long, nombre: String, descripcion: String, precio: Double, idCategoria: Int, stock: Int, vararg opciones: GrupoOpcion
) = ProductoResponse(id, nombre, descripcion, precio, idCategoria, stock, opciones = opciones.map { it.name })
