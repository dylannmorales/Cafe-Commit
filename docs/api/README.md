# API del servidor

**[Ver la documentación completa](https://redocly.github.io/redoc/?url=https://raw.githubusercontent.com/dylannmorales/Cafe-Commit/master/docs/api/openapi.yaml)**: cada ruta con sus datos, ejemplos y errores. Sale de [openapi.yaml](openapi.yaml), que también se puede importar en Postman.

| Servicio | Dirección local | Rutas |
|---|---|---|
| usuarios | `http://localhost:8081` | `/api/usuarios`: cuentas, sesiones y roles |
| producto | `http://localhost:8082` | `/api/productos`: menú, stock y fotos |
| venta | `http://localhost:8083` | `/api/ventas`: pedidos, horas de retiro y puntos |

## Un pedido desde la terminal

Con el servidor [levantado](../../README.md#levantar-el-servidor) y [jq](https://jqlang.org) instalado:

```bash
# 1. Crear una cuenta e iniciar sesión
curl -X POST localhost:8081/api/usuarios/registro -H 'Content-Type: application/json' \
  -d '{"email":"ana@example.com","nombre":"Ana Rojas","password":"cafe123"}'
TOKEN=$(curl -s -X POST localhost:8081/api/usuarios/login -H 'Content-Type: application/json' \
  -d '{"email":"ana@example.com","password":"cafe123"}' | jq -r .token)

# 2. Buscar un producto. No hace falta la sesión
curl 'localhost:8082/api/productos/buscar?nombre=latte'

# 3. Pedir dos, grandes y con leche de avena, para retirar lo antes posible
curl -X POST localhost:8083/api/ventas -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"detalles":[{"idProducto":4,"cantidad":2,"opciones":["GRANDE","AVENA"]}],"entrega":{"tipo":"RETIRO"}}'
```

La petición no lleva precios: el total que responde lo calcula el servidor.

## Mantenerla al día

Las rutas, los campos y los códigos se comparan con el código en `DocumentacionTest`, una prueba de cada servicio. Si uno cambia y `openapi.yaml` no, la prueba falla. Las descripciones, los ejemplos y los códigos de error se revisan a mano.
