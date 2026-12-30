# Pruebas y cobertura

| Parte | Pruebas | Líneas cubiertas | Ramas cubiertas |
|---|---|---|---|
| Servicio de productos | 13 | 86,0 % | 100 % |
| Servicio de ventas | 17 | 91,4 % | 77,3 % |
| App Android | 30 | 35,5 % | 19,2 % |

Antes no había pruebas. Las líneas dicen qué código se ejecutó durante las pruebas; las ramas, qué caminos de cada decisión se recorrieron.

## Qué se comprueba

- **Productos:** sumar y descontar stock, búsquedas y filtros, y las respuestas de la API, incluidos los errores.
- **Ventas:** el total calculado, los detalles guardados, el historial por usuario, los cambios de estado y el rechazo de compras incompletas.
- **App:** el carrito y el costo de envío, la sesión, la base de datos local, los formularios de login y registro, y el JSON que se intercambia con los servicios.

En la app todavía no tienen pruebas Inicio, Productos, Agregar producto, Quiénes somos ni la carga de productos desde el servidor.

## Cómo ejecutarlas

No hace falta MariaDB, un teléfono ni Android Studio.

```bash
# Servicios: desde microservicios/producto o microservicios/venta
mvn test
# Reporte: target/site/jacoco/index.html

# App: desde la raíz, con el SDK de Android instalado
bash gradlew testDebugUnitTest createDebugUnitTestCoverageReport
# Reporte: app/build/reports/coverage/test/debug/index.html
```

Los servicios usan una base H2 en memoria. La app usa Robolectric, que ejecuta código de Android en el computador.
