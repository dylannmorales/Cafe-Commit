# Pruebas y cobertura

| Parte | Pruebas | Líneas cubiertas | Ramas cubiertas |
|---|---|---|---|
| Servicio de usuarios | 46 | 91,6 % | 84,7 % |
| Servicio de productos | 41 | 83,6 % | 69,0 % |
| Servicio de ventas | 62 | 88,9 % | 77,5 % |
| App Android | 104 | 57,4 % | 34,0 % |

Antes no había pruebas. Las líneas dicen qué código se ejecutó durante las pruebas; las ramas, qué caminos de cada decisión se recorrieron.

## Qué se comprueba

- **Usuarios:** registro, inicio de sesión, contraseñas cifradas, sesiones vencidas, roles y la recuperación de contraseña: código de un solo uso, vencimiento y límite de intentos. También los datos inválidos y la espera tras cinco contraseñas malas, y que eliminar la cuenta borre todo o nada. En la gestión de usuarios: permisos, sesiones que se cierran, cuentas desactivadas y que dos administradores no puedan quitarse el rol a la vez.
- **Productos:** sumar y descontar stock, permisos de administrador, búsquedas y filtros, y las respuestas de la API, incluidos los errores y los datos inválidos. También el recorrido de una foto: subirla, verla sin sesión, cambiarla y borrarla.
- **Ventas:** el total calculado con opciones, envío y puntos; que cada persona vea solo sus pedidos; que solo un administrador avance el estado; que cancelar devuelva el stock y los puntos una sola vez, y el rechazo de compras incompletas o sin stock.
- **App:** el carrito con sus opciones, el costo de envío y los puntos, las horas de retiro, el orden de los pedidos por entregar, los avisos, la lista y el detalle de los pedidos, el comprobante, la sesión, la base de datos local, los formularios de login, registro y productos, las reglas de cada dato, el JSON que se intercambia con los servicios, y la demo completa, incluido que los datos se conserven al cerrarla.

En la app todavía no tienen pruebas las pantallas de Inicio, Menú, detalle de producto, Cuenta y Nosotros.

## Documentación de la API
`DocumentacionTest`, en cada servicio, compara las rutas, los campos y los códigos con `docs/api/openapi.yaml`. Falla si algo cambia en el código y no en la documentación, o al revés.

## Pago en línea
`PagoTest` recorre el pago con la base de datos y las rutas reales, contra un Transbank simulado que puede rechazar, caerse o perder una respuesta. Comprueba que nada se cobre dos veces, que el stock vuelva una sola vez y que el dinero se devuelva si corresponde.

Contra el ambiente de pruebas de Transbank se comprobó a mano que el servidor crea, consulta y anula un cobro. Falta pagar uno con la tarjeta de prueba desde un teléfono.

## Recorrido por la app
`RecorridoTest` abre la versión demo y la usa como una persona: toques dobles, cambio de pestaña con el servidor lento, teléfono girado, app minimizada, y los flujos de cliente y administrador. Cada prueba reproduce una falla que existió.

## Compra completa
`microservicios/prueba-integracion.sh` usa los tres servicios y MariaDB levantados con Docker. Se registra, compra, cancela, recupera la contraseña y elimina la cuenta, y revisa el stock en cada paso. Con `PROBAR_ADMIN=1`, como en GitHub, también prueba la gestión de usuarios.

## Cómo ejecutarlas

GitHub Actions ejecuta todas en cada push (flujo **Pruebas**). Para correrlas en tu computador:

No hace falta MariaDB, un teléfono ni Android Studio.

```bash
# Servicios: desde microservicios/usuarios, microservicios/producto o microservicios/venta
mvn test
# Reporte: target/site/jacoco/index.html

# App: desde la raíz, con el SDK de Android instalado
bash gradlew testDebugUnitTest createDebugUnitTestCoverageReport
# Reporte: app/build/reports/coverage/test/debug/index.html
bash gradlew testDemoUnitTest --tests '*RecorridoTest'
```

Productos y ventas usan una base H2 en memoria. Las pruebas de usuarios simulan la base, salvo la recuperación de contraseña, la eliminación de la cuenta y la gestión de usuarios, que usan H2. La app usa Robolectric, que ejecuta código de Android en el computador.
