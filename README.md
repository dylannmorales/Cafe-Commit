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

## 🧱 Arquitectura
```mermaid
flowchart LR
  App["App Android"] --> Usuarios["usuarios :8081<br/>cuentas y sesiones"]
  App --> Productos["producto :8082<br/>menú y stock"]
  App --> Ventas["venta :8083<br/>pedidos y puntos"]
  Productos -- "¿quién es?" --> Usuarios
  Ventas -- "¿quién es?" --> Usuarios
  Ventas -- "descontar y devolver stock" --> Productos
  Usuarios & Productos & Ventas --> Base[("MariaDB<br/>una base por servicio")]
```

El servidor calcula los precios, los puntos y el stock; la app nunca decide cuánto se cobra. No hay pagos reales.

## 🛠️ Tecnologías Utilizadas
- **Kotlin** - Lenguaje de programación
- **Jetpack Compose** - Framework de UI
- **Navigation Compose** - Navegación entre pantallas
- **Material Design 3** - Sistema de diseño
- **Room** y **Retrofit** - Copia local del menú y conexión con los servicios
- **Spring Boot** y **MariaDB** - Servicios y base de datos
- **Docker Compose** y **GitHub Actions** - Levantar el servidor y ejecutar las pruebas en cada cambio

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

### Levantar el servidor con Docker
Es la forma más simple: solo necesitas [Docker](https://docs.docker.com/get-docker/).
```bash
cp .env.example .env          # y cambia las claves
docker compose up --build
```
Levanta la base de datos y los tres servicios. Para hacer administradora a una cuenta, regístrala en la app, escribe su correo en `ADMIN_EMAIL` del `.env` y ejecuta `docker compose up -d` otra vez.

Para comprobar que todo funciona, `bash microservicios/prueba-integracion.sh` recorre una compra completa.

### Levantar el servidor sin Docker
Requisitos:
1. **MariaDB** debe estar instalado y corriendo en tu computadora
2. **Maven** debe estar instalado para ejecutar los microservicios
3. Tu computadora y tu teléfono deben estar en la **misma red WiFi**

#### 1. Iniciar la Base de Datos
- Asegúrate de que MariaDB esté corriendo en tu computadora
- Los servicios usan `localhost:3306` con usuario y clave `root`. Para cambiarlos, define `DB_HOST`, `DB_PORT`, `DB_USER` y `DB_PASSWORD`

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

**Si publicas los servicios** o los ejecutas en computadores distintos, define la misma `CLAVE_INTERNA` en Productos y Ventas: una clave larga y aleatoria que no se guarda en el repositorio. Usa HTTPS: la versión final de la app no acepta conexiones sin cifrar.

### Conectar la app con el servidor
Busca la IP de tu computador (`ipconfig` en Windows, `ip addr` en Linux) y escríbela en `local.properties`, sin tocar el código:
```properties
servidor=http://192.168.1.14
```
Si cada servicio está publicado en su propia dirección, usa `urlUsuarios`, `urlProductos` y `urlVentas`. El teléfono debe estar en la misma red WiFi que el computador.

#### Verificar la Conexión
```bash
# Ejecuta el script de verificación
verificar-conexion.bat

# O prueba manualmente desde el navegador de tu teléfono:
# http://TU_IP:8081/api/usuarios/estado
```

#### Ejecutar la App Android
1. Abrir el proyecto en Android Studio
2. Sincronizar las dependencias de Gradle
3. Ejecutar en un emulador o dispositivo físico conectado a la misma red WiFi
4. La app pide iniciar sesión solo al confirmar un pedido

### 🔧 Solución de Problemas

**Error: "Failed to connect"**
- Verifica que los 3 microservicios estén corriendo
- Verifica que tu teléfono esté en la misma red WiFi
- Verifica la dirección en `local.properties` y vuelve a compilar
- Verifica el firewall de Windows (permite los puertos 8081, 8082, 8083)

**Error: "CLEARTEXT communication not permitted"**
- Solo la versión de desarrollo (debug) acepta `http://`. La versión final (release) exige `https://`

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

