# Café Commit - Aplicación Móvil

## 📱 Descripción
Aplicación móvil desarrollada en Android Studio utilizando Jetpack Compose para Café Commit, una cafetería digital que une el mundo del café con el espíritu innovador de la programación. Inspirada en Kotlin, esta app combina la tradición cafetera con la tecnología moderna.

## 🎯 Características Implementadas

### ✅ Pantallas Implementadas
1. **Inicio** - Pantalla principal con navegación y productos destacados
2. **Login** - Formulario de inicio de sesión con branding Café Commit
3. **Productos** - Lista de productos temáticos de programación (Café Kotlin, Té Compiler, etc.)
4. **Agregar Producto** - Formulario para agregar nuevos productos con categorías actualizadas
5. **Carrito** - Gestión del carrito con productos temáticos
6. **Quiénes somos** - Historia de Café Commit y su filosofía código + café

### ✅ Funcionalidades
- **Navegación**: Implementada con Navigation Compose
- **Barra de navegación inferior**: Acceso rápido a las pantallas principales
- **Diseño responsivo**: Interfaz adaptada para dispositivos móviles con tema Café Commit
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

### Probar la app en un teléfono, sin Android Studio
GitHub Actions compila dos APK en cada push (pestaña **Actions**; los de `master` quedan también en **Releases**):
- `cafe-commit-demo.apk`: funciona sin servidor, con datos de ejemplo. Acepta cualquier correo y una contraseña de 6 o más caracteres.
- `cafe-commit-prueba.apk`: se conecta a los microservicios, como se explica abajo.

### Requisitos Previos
1. **MariaDB** debe estar instalado y corriendo en tu computadora
2. **Maven** debe estar instalado para ejecutar los microservicios
3. Tu computadora y tu teléfono deben estar en la **misma red WiFi**

### Pasos para Ejecutar

#### 1. Iniciar la Base de Datos
- Asegúrate de que MariaDB esté corriendo en tu computadora
- Los microservicios se conectarán automáticamente a la base de datos

#### 2. Iniciar los Microservicios Spring Boot
Tienes dos opciones:

**Opción A: Usar el script automatizado (Windows)**
```bash
iniciar-microservicios.bat
```

**Opción B: Iniciar manualmente cada microservicio**
```bash
# Terminal 1 - Microservicio de Usuarios
cd microservicios/usuarios
mvn spring-boot:run

# Terminal 2 - Microservicio de Productos
cd microservicios/producto
mvn spring-boot:run

# Terminal 3 - Microservicio de Ventas
cd microservicios/venta
mvn spring-boot:run
```

**Crear un administrador.** Solo un administrador puede agregar o eliminar productos. Registra la cuenta en la app, cierra el microservicio de Usuarios y vuelve a iniciarlo con su correo:
```bash
# Windows
set ADMIN_EMAIL=tu@correo.cl
# Linux y macOS
export ADMIN_EMAIL=tu@correo.cl

mvn spring-boot:run
```
Luego vuelve a iniciar sesión en la app.

**Si publicas los servicios** o los ejecutas en computadores distintos, define la misma `CLAVE_INTERNA` en Productos y Ventas: una clave larga y aleatoria que no se guarda en el repositorio.

#### 3. Verificar tu IP Local
```bash
# En Windows
ipconfig

# Busca "IPv4" y anota la dirección (ej: 192.168.1.14)
```

#### 4. Actualizar la IP en la App (si es necesario)
Si tu IP cambió, edita `app/src/main/java/com/example/inventario/network/RetrofitClient.kt`:
```kotlin
private const val BASE_URL_USUARIOS = "http://TU_IP_AQUI:8081/"
private const val BASE_URL_PRODUCTOS = "http://TU_IP_AQUI:8082/"
private const val BASE_URL_VENTAS = "http://TU_IP_AQUI:8083/"
```

#### 5. Verificar la Conexión
```bash
# Ejecuta el script de verificación
verificar-conexion.bat

# O prueba manualmente desde el navegador de tu teléfono:
# http://TU_IP:8081/api/usuarios/estado
```

#### 6. Ejecutar la App Android
1. Abrir el proyecto en Android Studio
2. Sincronizar las dependencias de Gradle
3. Ejecutar en un emulador o dispositivo físico conectado a la misma red WiFi
4. La aplicación iniciará en la pantalla de Inicio

### 🔧 Solución de Problemas

**Error: "Failed to connect"**
- Verifica que los 3 microservicios estén corriendo
- Verifica que tu teléfono esté en la misma red WiFi
- Verifica que la IP en `RetrofitClient.kt` sea correcta
- Verifica el firewall de Windows (permite los puertos 8081, 8082, 8083)

**Error: "CLEARTEXT communication not permitted"**
- Ya está solucionado con `network_security_config.xml`
- Si persiste, verifica que el archivo esté en `app/src/main/res/xml/`

## 📱 Navegación
- **Inicio**: Pantalla principal con productos destacados y categorías temáticas
- **Login**: Acceso con branding Café Commit
- **Productos**: Lista de productos con nombres de programación (Café Kotlin, Té Compiler, etc.)
- **Agregar Producto**: Formulario para nuevos productos con categorías actualizadas
- **Carrito**: Gestión del carrito con productos temáticos
- **Quiénes somos**: Historia de Café Commit y filosofía código + café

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

## ☕️ Filosofía Café Commit
"Café Commit nació de la mezcla perfecta entre código y cafeína. Inspirada en Kotlin, esta app une el mundo del café y el té con el espíritu innovador de la programación. Más que una cafetería digital, Café Commit es un lugar donde las ideas se compilan con aroma y sabor. Porque cada línea de código merece una buena taza."

## 👨‍💻 Origen y autores
Café Commit nació como KoffeLin, un proyecto en equipo de **Nicolás Bustamante** y **Dylann Morales** para el ramo Desarrollo de Aplicaciones Móviles. Gran parte del código original es de Nicolás ([repositorio original](https://github.com/NicoBust/KoffeLin)). Dylann continúa el desarrollo en este repositorio.

