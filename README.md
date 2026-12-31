# Café Commit

App Android para pedir en una cafetería, con su propio servidor. El cliente arma y sigue su pedido; quien administra el local maneja el menú y los pedidos.

Es un proyecto de portafolio: el local, los contactos y los productos son de ejemplo. Los pagos usan el ambiente de pruebas de Webpay, así que no se cobra dinero.

**Para probarla en un teléfono Android**, descarga `cafe-commit-demo.apk` desde [Releases](https://github.com/dylannmorales/Cafe-Commit/releases/tag/pruebas). Funciona sin servidor: en el inicio de sesión, **Probar como cliente** y **Probar como administrador** entran sin escribir nada.

<p align="center">
  <img src="docs/imagenes/pedido.gif" width="300" alt="Un pedido completo: elegir un cappuccino, personalizarlo, pagar con Webpay y seguir su estado">
</p>
<p align="center">Un pedido completo en la demo, con el pago simulado. La espera entre un estado y otro está recortada.</p>

## Pantallas

| Inicio | Personalizar | Carrito |
|:---:|:---:|:---:|
| <img src="docs/imagenes/inicio.png" width="240" alt="Inicio con el pedido en curso, puntos, categorías y favoritos de la casa"> | <img src="docs/imagenes/personalizar.png" width="240" alt="Cappuccino con tamaño, leche y dulzor a elección"> | <img src="docs/imagenes/carrito.png" width="240" alt="Carrito con dos productos, la hora de retiro y Webpay como forma de pago"> |
| **Pago** | **Seguimiento** | **Modo oscuro** |
| <img src="docs/imagenes/pago.png" width="240" alt="Simulación del pago en la demo, para aprobarlo o rechazarlo"> | <img src="docs/imagenes/pedidos.png" width="240" alt="Detalle de un pedido pagado con Webpay, con su avance y el botón para compartir el comprobante"> | <img src="docs/imagenes/menu-oscuro.png" width="240" alt="Menú en modo oscuro"> |
| **Administrador: pedidos** | **Administrador: productos** | **Administrador: usuarios** |
| <img src="docs/imagenes/admin-pedidos.png" width="240" alt="Pedidos por entregar, ordenados por hora, vistos por el administrador"> | <img src="docs/imagenes/editar-producto.png" width="240" alt="Formulario para editar un producto y lo que el cliente puede elegir"> | <img src="docs/imagenes/usuarios.png" width="240" alt="Lista de usuarios con buscador y filtros por rol"> |

Las fotos de los productos son de uso libre; sus autores están en [docs/fotos.md](docs/fotos.md). El logo de Webpay es de Transbank y viene de sus [recursos gráficos](https://www.transbankdevelopers.cl/brand-assets) para integradores.

## Funciones

**Cliente**
- Ver el menú y armar el carrito sin tener cuenta.
- Buscar, filtrar y guardar favoritos.
- Personalizar cada bebida con las opciones que admite, con el precio al momento, y cambiarla desde el carrito.
- Elegir la hora de retiro o el envío a domicilio, y dejar una nota para el local.
- Pagar en el local o en línea con Webpay. Si se cancela un pedido pagado, se devuelve el dinero.
- Seguir el pedido, cancelarlo antes de que se prepare o repetirlo.
- Ver el detalle de cada pedido y compartir o guardar su comprobante.
- Recibir un aviso en el teléfono cuando está listo.
- Juntar puntos (1 por cada $100) y canjear 100 por $1.000 de descuento.
- Recuperar la contraseña con un código por correo y eliminar la cuenta.

**Administrador**
- Agregar, editar y eliminar productos.
- Marcar un producto como agotado por hoy.
- Ver los pedidos por entregar, ordenados por hora y con el nombre del cliente, avanzar su estado y cancelarlos.
- Ver y buscar a los usuarios, dar o quitar el rol de administrador, y desactivar o reactivar cuentas.

## Arquitectura

```mermaid
flowchart LR
  App["App Android"] --> Usuarios["usuarios :8081<br/>cuentas y sesiones"]
  App --> Productos["producto :8082<br/>menú y stock"]
  App --> Ventas["venta :8083<br/>pedidos y puntos"]
  Productos -- "¿quién es?" --> Usuarios
  Ventas -- "¿quién es?" --> Usuarios
  Usuarios -- "desvincular pedidos" --> Ventas
  Ventas -- "descontar y devolver stock" --> Productos
  Ventas -- "crear, confirmar y devolver pagos" --> Webpay["Webpay Plus<br/>Transbank"]
  Usuarios & Productos & Ventas --> Base[("MariaDB<br/>una base por servicio")]
```

El servidor calcula los precios, los puntos y el stock; la app nunca decide cuánto se cobra. Cada servicio tiene su propia base de datos.

Las rutas, con sus datos y errores, están en la [documentación de la API](docs/api/README.md).

| Parte | Tecnologías |
|---|---|
| App | Kotlin, Jetpack Compose, Material 3, Room, Retrofit |
| Servidor | Java 17, Spring Boot, MariaDB |
| Pruebas y entrega | JUnit, Robolectric, Docker Compose, GitHub Actions |

```
app/src/main/java/com/example/inventario/
├── data/        Base de datos local (Room)
├── avisos/      Notificación de pedido listo
├── network/     Conexión con los servicios y servidor simulado de la demo
├── ui/          Reglas de la app, navegación, componentes y pantallas
└── utils/       Sesión y favoritos
microservicios/
├── usuarios/    Cuentas, sesiones y roles
├── producto/    Menú y stock
└── venta/       Pedidos, estados, puntos y pagos
docs/            API, decisiones, pruebas, imágenes y origen de las fotos
```

## Decisiones

- **El servidor calcula el cobro.** Una app se puede modificar, así que el teléfono solo dice qué se pide, no cuánto cuesta.
- **Un pago vale solo si Transbank lo confirma.** Volver a la app no prueba nada: el servidor pregunta, y lo hace de nuevo si la red falla.
- **El stock se descuenta en una sola instrucción.** Así dos personas no pueden comprar la última unidad a la vez.
- **El menú se ve sin cuenta.** La sesión se pide al confirmar, para no perder a quien solo quiere mirar.
- **Las sesiones se guardan en la base, no en un JWT.** Permite cerrarlas todas al cambiar la contraseña, a cambio de una consulta más.
- **Los puntos se ganan al empezar la preparación.** Si no, se podrían gastar y después cancelar la compra que los dio.
- **La demo funciona sin servidor.** Cualquiera puede probarla en un minuto.

Los motivos completos, lo que se perdió con cada elección y lo que falta están en [docs/decisiones.md](docs/decisiones.md).

## Pago con Webpay

```mermaid
sequenceDiagram
  actor C as Cliente
  participant A as App
  participant V as Servicio de ventas
  participant W as Webpay
  C->>A: Ir a pagar
  A->>V: Qué pide (sin precios)
  V->>V: Calcula el total y reserva el stock
  V->>W: Crear el cobro
  V-->>A: Página para pagar
  A->>W: Se abre en el navegador
  C->>W: Escribe su tarjeta
  W->>V: Vuelta con un token
  V->>W: Confirmar
  W-->>V: Aprobado o rechazado
  V->>V: Recibe el pedido, o devuelve el stock
  V-->>A: La app pregunta cómo quedó
```

Con el servidor levantado funciona sin configurar nada: usa el comercio de pruebas de Transbank. Los datos de las tarjetas de prueba aparecen en la app al pagar. La demo no tiene servidor, así que ahí el pago es una simulación y lo dice en la pantalla.

El código está en [`microservicios/venta/.../pago`](microservicios/venta/src/main/java/com/koffelin/venta/pago), y lo que pasa cuando algo falla, en [docs/decisiones.md](docs/decisiones.md#se-paga-con-webpay-plus-en-el-ambiente-de-pruebas).

## Pruebas

GitHub Actions ejecuta en cada push las pruebas de la app y de los tres servicios, y una compra completa contra el servidor real. El detalle y la cobertura están en [docs/pruebas.md](docs/pruebas.md).

## Levantar el servidor

Con [Docker](https://docs.docker.com/get-docker/):
```bash
cp .env.example .env          # y cambia las claves
docker compose up --build
```
Para comprobar que todo funciona: `bash microservicios/prueba-integracion.sh`.

**Crear el primer administrador.** Registra la cuenta en la app, escribe su correo en `ADMIN_EMAIL` del `.env` y ejecuta `docker compose up -d` otra vez. Luego vuelve a iniciar sesión. Los demás se nombran desde la app, en **Cuenta > Usuarios**; si ya hay un administrador, `ADMIN_EMAIL` no hace nada.

**Enviar correos.** Completa `MAIL_HOST`, `MAIL_USERNAME` y `MAIL_PASSWORD` en el `.env`. Con Gmail, el servidor es `smtp.gmail.com` y la contraseña es una [contraseña de aplicación](https://support.google.com/accounts/answer/185833?hl=es), no la de tu cuenta. Sin `MAIL_HOST`, el código aparece con `docker compose logs usuarios`.

<details>
<summary>Sin Docker</summary>

Necesitas Java 17, Maven y MariaDB en `localhost:3306`. El usuario y la clave son `root`, salvo que definas `DB_HOST`, `DB_PORT`, `DB_USER` y `DB_PASSWORD`.

En Windows, `iniciar-microservicios.bat` inicia los tres servicios. En otros sistemas, ejecuta `mvn spring-boot:run` en `microservicios/usuarios`, `microservicios/producto` y `microservicios/venta`, cada uno en su terminal. Las variables del `.env.example` se definen en la terminal antes de iniciar.

Si los servicios corren en computadores distintos, define la misma `CLAVE_INTERNA` en los tres.
</details>

## Conectar la app con el servidor

Escribe la IP de tu computador en `local.properties` y compila la app con Android Studio. El teléfono debe estar en la misma red WiFi.
```properties
servidor=http://192.168.1.14
```
Si cada servicio tiene su propia dirección, usa `urlUsuarios`, `urlProductos` y `urlVentas`. La versión final (release) solo acepta `https://`.

**Si la app no se conecta:** abre `http://TU_IP:8081/api/usuarios/estado` en el navegador del teléfono. Si no responde, revisa que los servicios estén corriendo y que el firewall permita los puertos 8081, 8082 y 8083; en Windows, `configurar-firewall.bat` los abre.

## Origen y autores

Café Commit nació como KoffeLin, un proyecto en equipo de **Nicolás Bustamante** y **Dylann Morales** para el ramo Desarrollo de Aplicaciones Móviles. Gran parte del código original es de Nicolás ([repositorio original](https://github.com/NicoBust/KoffeLin)). Dylann continúa el desarrollo en este repositorio.
