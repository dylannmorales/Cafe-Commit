# KoffeLin - Aplicación Móvil

## 📱 Descripción
Aplicación móvil desarrollada en Android Studio utilizando Jetpack Compose para KoffeLin, una cafetería digital que une el mundo del café con el espíritu innovador de la programación. Inspirada en Kotlin, esta app combina la tradición cafetera con la tecnología moderna.

## 🎯 Características Implementadas

### ✅ Pantallas Implementadas
1. **Inicio** - Pantalla principal con navegación y productos destacados
2. **Login** - Formulario de inicio de sesión con branding KoffeLin
3. **Productos** - Lista de productos temáticos de programación (Café Kotlin, Té Compiler, etc.)
4. **Agregar Producto** - Formulario para agregar nuevos productos con categorías actualizadas
5. **Carrito** - Gestión del carrito con productos temáticos
6. **Quiénes somos** - Historia de KoffeLin y su filosofía código + café

### ✅ Funcionalidades
- **Navegación**: Implementada con Navigation Compose
- **Barra de navegación inferior**: Acceso rápido a las pantallas principales
- **Diseño responsivo**: Interfaz adaptada para dispositivos móviles con tema KoffeLin
- **Formularios funcionales**: Validación básica en campos requeridos
- **Carrito interactivo**: Gestión completa de productos temáticos de programación
- **Branding único**: Identidad visual que combina café y programación

## 🛠️ Tecnologías Utilizadas
- **Kotlin** - Lenguaje de programación
- **Jetpack Compose** - Framework de UI
- **Navigation Compose** - Navegación entre pantallas
- **Material Design 3** - Sistema de diseño
- **Android Studio** - IDE de desarrollo

## 📋 Estructura del Proyecto
```
app/src/main/java/com/example/inventario/
├── MainActivity.kt
├── ui/
│   ├── components/
│   │   └── BottomNavigationBar.kt
│   ├── nav/
│   │   └── Nav.kt
│   ├── screens/
│   │   ├── InicioScreen.kt (HomeScreen.kt)
│   │   ├── LoginScreen.kt
│   │   ├── ProductosScreen.kt
│   │   ├── AgregarProductoScreen.kt (ProductoForm.kt)
│   │   ├── CarritoScreen.kt
│   │   └── QuienesSomosScreen.kt
│   └── Theme.kt
└── data/
    ├── entities/
    ├── dao/
    └── AppDatabase.kt
```

## 🚀 Cómo Ejecutar
1. Abrir el proyecto en Android Studio
2. Sincronizar las dependencias de Gradle (File → Sync Project with Gradle Files)
3. Esperar a que se complete la indexación del proyecto
4. Ejecutar en un emulador o dispositivo físico
5. La aplicación iniciará en la pantalla de Inicio

## 📱 Navegación
- **Inicio**: Pantalla principal con productos destacados y categorías temáticas
- **Login**: Acceso con branding KoffeLin
- **Productos**: Lista de productos con nombres de programación (Café Kotlin, Té Compiler, etc.)
- **Agregar Producto**: Formulario para nuevos productos con categorías actualizadas
- **Carrito**: Gestión del carrito con productos temáticos
- **Quiénes somos**: Historia de KoffeLin y filosofía código + café

## 🎨 Diseño
La aplicación sigue los principios de Material Design 3 con:
- Colores consistentes del tema
- Tipografía clara y legible
- Componentes reutilizables
- Navegación intuitiva
- Feedback visual apropiado

## 📝 Notas de Desarrollo
- Los datos son simulados (no hay persistencia real)
- La funcionalidad de login es simulada
- El carrito mantiene estado durante la sesión
- Todas las pantallas son completamente funcionales
- Productos con nombres temáticos de programación
- Branding único que combina café y tecnología

## ☕️ Filosofía KoffeLin
"KoffeLin nació de la mezcla perfecta entre código y cafeína. Inspirada en Kotlin, esta app une el mundo del café y el té con el espíritu innovador de la programación. Más que una cafetería digital, KoffeLin es un lugar donde las ideas se compilan con aroma y sabor. Porque cada línea de código merece una buena taza."

## ⚠️ Problemas Comunes

### No aparecen sugerencias de código (autocompletado)

Si al escribir código no aparecen las sugerencias, sigue estos pasos:

1. **Sincronizar Gradle:**
   - File → Sync Project with Gradle Files
   - O haz clic en el icono de sincronización en la barra de herramientas

2. **Invalidar caché e reiniciar:**
   - File → Invalidate Caches... → Invalidate and Restart

3. **Reconstruir el proyecto:**
   - Build → Rebuild Project

4. **Verificar que las dependencias se descargaron:**
   - Revisa la pestaña "Build" en la parte inferior de Android Studio
   - Debe mostrar "BUILD SUCCESSFUL"

5. **Esperar a que termine la indexación:**
   - En la esquina inferior derecha verás "Indexing..." mientras Android Studio analiza el código
   - No escribas código hasta que termine

## 👨‍💻 Desarrollado por
Nicolás Bustamante y Dylann Morales - Desarrollo de Aplicaciones Móviles

