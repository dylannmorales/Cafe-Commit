# Cafetería DUOC UC - Aplicación Móvil

## 📱 Descripción
Aplicación móvil desarrollada en Android Studio utilizando Jetpack Compose para una cafetería universitaria. La aplicación permite a los usuarios navegar entre diferentes pantallas, ver productos, agregar elementos al carrito y conocer más sobre la institución.

## 🎯 Características Implementadas

### ✅ Pantallas Implementadas
1. **Inicio** - Pantalla principal con navegación a todas las secciones
2. **Login** - Formulario de inicio de sesión con correo y contraseña
3. **Productos** - Lista de productos con opción de agregar al carrito
4. **Agregar Producto** - Formulario completo para agregar nuevos productos
5. **Carrito** - Gestión del carrito con funcionalidad de sumar/restar/eliminar
6. **Quiénes somos** - Información institucional de DUOC UC

### ✅ Funcionalidades
- **Navegación**: Implementada con Navigation Compose
- **Barra de navegación inferior**: Acceso rápido a las pantallas principales
- **Diseño responsivo**: Interfaz adaptada para dispositivos móviles
- **Formularios funcionales**: Validación básica en campos requeridos
- **Carrito interactivo**: Gestión completa de productos en el carrito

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
2. Sincronizar las dependencias de Gradle
3. Ejecutar en un emulador o dispositivo físico
4. La aplicación iniciará en la pantalla de Inicio

## 📱 Navegación
- **Inicio**: Pantalla principal con acceso a todas las funcionalidades
- **Login**: Simulación de inicio de sesión
- **Productos**: Lista de productos disponibles
- **Agregar Producto**: Formulario para nuevos productos
- **Carrito**: Gestión del carrito de compras
- **Quiénes somos**: Información institucional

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
- La aplicación cumple con todos los requisitos especificados

## 👨‍💻 Desarrollado por
Nicolás Bustamante y Dylann Morales - Desarrollo de Aplicaciones Móviles
