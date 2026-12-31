package com.example.inventario.utils

import com.example.inventario.network.models.EntregaRequest
import com.example.inventario.network.models.ProductoRequest

/*
 * Reglas de los datos que escribe una persona. Las usan los formularios y la demo; el servidor las repite,
 * porque no puede confiar en lo que recibe. Cada función devuelve el mensaje de error, o null si está bien.
 */

private const val LARGO_NOMBRE = 100
private const val LARGO_CORREO = 100
private const val LARGO_DIRECCION = 200
private const val LARGO_DESCRIPCION = 500
private const val PRECIO_MAXIMO = 999_999
private const val STOCK_MAXIMO = 99_999
private const val CATEGORIAS_DEL_MENU = 4

private val NOMBRE = Regex("[\\p{L}\\p{M}' ’-]+")
private val CORREO = Regex("[A-Za-z0-9_%+-]+(\\.[A-Za-z0-9_%+-]+)*@([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}")

fun errorDeNombre(nombre: String): String? {
    val limpio = nombre.trim()
    return when {
        limpio.isEmpty() -> "El nombre es requerido"
        limpio.length > LARGO_NOMBRE -> "El nombre no puede tener más de $LARGO_NOMBRE caracteres"
        !limpio.matches(NOMBRE) -> "El nombre solo puede tener letras, espacios, guiones y apóstrofos"
        limpio.count(Char::isLetter) < 2 -> "El nombre debe tener al menos 2 letras"
        else -> null
    }
}

fun errorDeCorreo(correo: String): String? {
    val limpio = correo.trim()
    return when {
        limpio.isEmpty() -> "El correo es requerido"
        limpio.length > LARGO_CORREO -> "El correo no puede tener más de $LARGO_CORREO caracteres"
        !limpio.matches(CORREO) -> "El formato del correo no es válido"
        else -> null
    }
}

fun errorDeClave(clave: String): String? = when {
    clave.isBlank() -> "La contraseña es requerida"
    clave.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
    clave.length > 50 -> "La contraseña no puede tener más de 50 caracteres"
    else -> null
}

fun errorDeCodigo(codigo: String): String? =
    if (codigo.length == 6 && codigo.all(Char::isDigit)) null else "El código tiene 6 dígitos"

fun errorDeDireccion(direccion: String?): String? {
    val limpia = direccion.orEmpty().trim()
    return when {
        limpia.isEmpty() -> "Escribe la dirección de envío"
        limpia.length < 5 || limpia.none(Char::isLetter) -> "Escribe la dirección completa: calle y número"
        limpia.length > LARGO_DIRECCION -> "La dirección no puede tener más de $LARGO_DIRECCION caracteres"
        else -> null
    }
}

/** Comunas a las que llega el envío. El servidor acepta las mismas. */
val COMUNAS_CON_ENVIO = listOf("Santiago", "Providencia", "Ñuñoa", "Recoleta", "Independencia", "Estación Central")

fun errorDeComuna(comuna: String?): String? =
    if (comuna in COMUNAS_CON_ENVIO) null else "Elige una comuna con envío"

/** Deja los 9 dígitos de un celular chileno, aunque se escriba con +56, espacios o guiones. */
fun soloCelular(telefono: String): String =
    telefono.filter(Char::isDigit).let { if (it.length == 11 && it.startsWith("56")) it.drop(2) else it }

fun errorDeTelefono(telefono: String?): String? =
    if (soloCelular(telefono.orEmpty()).matches(Regex("9\\d{8}"))) null
    else "Escribe un celular de 9 dígitos que empiece con 9"

fun EntregaRequest.errorDeEnvio(): String? = errorDeDireccion(direccion) ?: errorDeComuna(comuna) ?: errorDeTelefono(telefono)

const val LARGO_NOTA = 140

fun errorDeNombreDeProducto(nombre: String): String? {
    val limpio = nombre.trim()
    return when {
        limpio.isEmpty() -> "Escribe el nombre del producto"
        limpio.length > LARGO_NOMBRE -> "El nombre no puede tener más de $LARGO_NOMBRE caracteres"
        limpio.none(Char::isLetter) -> "El nombre debe tener letras"
        else -> null
    }
}

fun errorDePrecio(precio: Double?): String? = when {
    precio == null -> "Escribe el precio"
    precio <= 0 -> "El precio debe ser mayor que cero"
    precio > PRECIO_MAXIMO -> "El precio no puede superar \$999.999"
    else -> null
}

fun errorDeStock(stock: Int?): String? = when {
    stock == null -> "Escribe cuántas unidades hay. Puede ser 0"
    stock < 0 -> "El stock no puede ser negativo"
    stock > STOCK_MAXIMO -> "El stock no puede superar las 99.999 unidades"
    else -> null
}

fun errorDeCategoria(idCategoria: Int): String? =
    if (idCategoria in 1..CATEGORIAS_DEL_MENU) null else "Elige una categoría"

fun ProductoRequest.error(): String? =
    errorDeNombreDeProducto(nombre)
        ?: "La descripción no puede tener más de $LARGO_DESCRIPCION caracteres".takeIf { descripcion.length > LARGO_DESCRIPCION }
        ?: errorDePrecio(precio)
        ?: errorDeStock(stock)
        ?: errorDeCategoria(idCategoria)
