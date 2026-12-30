# Pruebas y cobertura

| Parte | Pruebas | Líneas cubiertas | Ramas cubiertas |
|---|---|---|---|
| Servicio de usuarios | 17 | 79,7 % | 70,6 % |
| Servicio de productos | 21 | 66,0 % | 52,2 % |
| Servicio de ventas | 20 | 71,5 % | 72,2 % |
| App Android | 32 | 36,7 % | 19,8 % |

Antes no había pruebas. Las líneas dicen qué código se ejecutó durante las pruebas; las ramas, qué caminos de cada decisión se recorrieron.

## Qué se comprueba

- **Usuarios:** registro, inicio de sesión, contraseñas cifradas, sesiones vencidas y roles.
- **Productos:** sumar y descontar stock, permisos de administrador, búsquedas y filtros, y las respuestas de la API, incluidos los errores.
- **Ventas:** el total calculado, el envío, los detalles guardados, que cada persona vea solo sus ventas, y el rechazo de compras incompletas o sin stock.
- **App:** el carrito y el costo de envío, la sesión, la base de datos local, los formularios de login y registro, y el JSON que se intercambia con los servicios.

En la app todavía no tienen pruebas Inicio, Productos, Agregar producto, Quiénes somos ni la carga de productos desde el servidor.

## Cómo ejecutarlas

No hace falta MariaDB, un teléfono ni Android Studio.

```bash
# Servicios: desde microservicios/usuarios, microservicios/producto o microservicios/venta
mvn test
# Reporte: target/site/jacoco/index.html

# App: desde la raíz, con el SDK de Android instalado
bash gradlew testDebugUnitTest createDebugUnitTestCoverageReport
# Reporte: app/build/reports/coverage/test/debug/index.html
```

Productos y ventas usan una base H2 en memoria. Las pruebas de usuarios simulan la base. La app usa Robolectric, que ejecuta código de Android en el computador.
