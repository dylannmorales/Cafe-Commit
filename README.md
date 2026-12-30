# Café Commit - Aplicación Móvil

## 📱 Descripción
Aplicación móvil desarrollada en Android Studio utilizando Jetpack Compose para Café Commit, una cafetería digital que une el mundo del café con el espíritu innovador de la programación. Inspirada en Kotlin, esta app combina la tradición cafetera con la tecnología moderna.

## 🎯 Qué se puede hacer
**Como cliente**
- Ver el menú y armar el carrito sin tener cuenta.
- Recuperar la contraseña con un código que llega por correo.
- Buscar y filtrar un menú de 20 productos, y guardar favoritos.
- Personalizar las bebidas: tamaño, tipo de leche y extras, con el precio actualizado al momento.
- Elegir retiro en el local, con la hora, o envío a domicilio.
- Seguir el estado del pedido: recibido, en preparación, listo y entregado.
- Cancelar un pedido antes de que empiece a prepararse.
- Repetir un pedido anterior con un toque.
- Juntar puntos (1 por cada $100) y canjear 100 por un descuento de $1.000.
- Ver el horario del local, si está abierto y cómo llegar.

**Como administrador**
- Agregar, editar y eliminar productos.
- Ver los pedidos de todos los clientes y avanzar su estado o cancelarlos.

El servidor calcula los precios, los puntos y el stock; la app nunca decide cuánto se cobra. No hay pagos reales.

## 🛠️ Tecnologías Utilizadas
- **Kotlin** - Lenguaje de programación
- **Jetpack Compose** - Framework de UI
- **Navigation Compose** - Navegación entre pantallas
- **Material Design 3** - Sistema de diseño
- **Android Studio** - IDE de desarrollo

## 📋 Estructura del proyecto
```
app/src/main/java/com/example/inventario/
├── data/        Base de datos local (Room)
├── network/     Conexión con los servicios y servidor simulado de la demo
├── ui/          Reglas de la app, navegación, componentes y pantallas
└── utils/       Sesión y favoritos
microservicios/
├── usuarios/    Cuentas, sesiones y roles
├── producto/    Menú y stock
└── venta/       Pedidos, estados y puntos
docs/            Pruebas y origen de las fotos
```

## 🚀 Cómo Ejecutar

### Probar la app en un teléfono, sin Android Studio
GitHub Actions compila dos APK en cada push (pestaña **Actions**; los de `master` quedan también en **Releases**):
- `cafe-commit-demo.apk`: funciona sin servidor. En la pantalla de inicio de sesión, **Probar como cliente** y **Probar como administrador** entran sin escribir nada. Los pedidos se guardan en el teléfono y avanzan solos hasta quedar listos, en unos dos minutos.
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

**Enviar los códigos para recuperar la contraseña.** Define estas variables antes de iniciar Usuarios. Con Gmail, `MAIL_PASSWORD` es una [contraseña de aplicación](https://support.google.com/accounts/answer/185833?hl=es), no la de tu cuenta:
```bash
MAIL_HOST=smtp.gmail.com
MAIL_USERNAME=tu@gmail.com
MAIL_PASSWORD=la-contraseña-de-aplicación
```
Sin `MAIL_HOST` no se envía ningún correo y el código aparece en la consola del servicio. Eso sirve solo para probar en tu computador.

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
4. La aplicación pide iniciar sesión la primera vez

### 🔧 Solución de Problemas

**Error: "Failed to connect"**
- Verifica que los 3 microservicios estén corriendo
- Verifica que tu teléfono esté en la misma red WiFi
- Verifica que la IP en `RetrofitClient.kt` sea correcta
- Verifica el firewall de Windows (permite los puertos 8081, 8082, 8083)

**Error: "CLEARTEXT communication not permitted"**
- Ya está solucionado con `network_security_config.xml`
- Si persiste, verifica que el archivo esté en `app/src/main/res/xml/`

## 🎨 Diseño
La aplicación sigue los principios de Material Design 3 con:
- Colores consistentes del tema
- Tipografía clara y legible
- Componentes reutilizables
- Navegación intuitiva
- Feedback visual apropiado

## 📝 Alcance
Es un proyecto de portafolio. El local, los datos de contacto y los productos son de ejemplo.

## ☕️ Filosofía Café Commit
"Café Commit nació de la mezcla perfecta entre código y cafeína. Inspirada en Kotlin, esta app une el mundo del café y el té con el espíritu innovador de la programación. Más que una cafetería digital, Café Commit es un lugar donde las ideas se compilan con aroma y sabor. Porque cada línea de código merece una buena taza."

## 👨‍💻 Origen y autores
Café Commit nació como KoffeLin, un proyecto en equipo de **Nicolás Bustamante** y **Dylann Morales** para el ramo Desarrollo de Aplicaciones Móviles. Gran parte del código original es de Nicolás ([repositorio original](https://github.com/NicoBust/KoffeLin)). Dylann continúa el desarrollo en este repositorio.

