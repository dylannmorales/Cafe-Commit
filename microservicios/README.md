# Microservicios KoffeLin

Este directorio contiene los tres microservicios desarrollados para la aplicación KoffeLin.

## Estructura

```
microservicios/
├── usuarios/      # Microservicio de Usuarios (Registro y Login)
├── producto/      # Microservicio de Productos
└── venta/         # Microservicio de Ventas
```

## Microservicios

### 1. Microservicio Usuarios
**Puerto:** 8081

**Endpoints:**
- `POST /api/usuarios/registro` - Registrar nuevo usuario
- `POST /api/usuarios/login` - Iniciar sesión
- `GET /api/usuarios` - Obtener todos los usuarios
- `GET /api/usuarios/{id}` - Obtener usuario por ID
- `PUT /api/usuarios/{id}` - Actualizar usuario
- `DELETE /api/usuarios/{id}` - Eliminar usuario

**Entity:** Usuario
- id (Long)
- email (String, único)
- nombre (String)
- password (String)
- fechaRegistro (LocalDateTime)
- activo (Boolean)

### 2. Microservicio Producto
**Puerto:** 8082

**Endpoints:**
- `POST /api/productos` - Registrar nuevo producto
- `GET /api/productos` - Obtener todos los productos
- `GET /api/productos/activos` - Obtener productos activos
- `GET /api/productos/{id}` - Obtener producto por ID
- `GET /api/productos/categoria/{idCategoria}` - Obtener productos por categoría
- `GET /api/productos/buscar?nombre={nombre}` - Buscar productos por nombre
- `PUT /api/productos/{id}` - Actualizar producto
- `PUT /api/productos/{id}/stock` - Actualizar stock
- `DELETE /api/productos/{id}` - Eliminar producto

**Entity:** Producto
- id (Long)
- nombre (String)
- descripcion (String)
- precio (Double)
- idCategoria (Integer)
- imagenUri (String)
- stock (Integer)
- fechaRegistro (LocalDateTime)
- activo (Boolean)

### 3. Microservicio Venta
**Puerto:** 8083

**Endpoints:**
- `POST /api/ventas` - Registrar nueva venta
- `GET /api/ventas` - Obtener todas las ventas
- `GET /api/ventas/{id}` - Obtener venta por ID
- `GET /api/ventas/usuario/{idUsuario}` - Obtener ventas por usuario
- `GET /api/ventas/estado/{estado}` - Obtener ventas por estado
- `PUT /api/ventas/{id}/estado` - Actualizar estado de venta
- `DELETE /api/ventas/{id}` - Eliminar venta

**Entities:**
- **Venta:**
  - id (Long)
  - idUsuario (Long)
  - fechaVenta (LocalDateTime)
  - total (Double)
  - estado (String: PENDIENTE, COMPLETADA, CANCELADA)
  - detalles (List<DetalleVenta>)

- **DetalleVenta:**
  - id (Long)
  - idProducto (Long)
  - cantidad (Integer)
  - precioUnitario (Double)
  - subtotal (Double)

## Cómo Ejecutar

### Requisitos
- Java 17 o superior
- Maven 3.6+

### Ejecutar cada microservicio

1. **Microservicio Usuarios:**
```bash
cd microservicios/usuarios
mvn spring-boot:run
```
Servicio disponible en: http://localhost:8081

2. **Microservicio Producto:**
```bash
cd microservicios/producto
mvn spring-boot:run
```
Servicio disponible en: http://localhost:8082

3. **Microservicio Venta:**
```bash
cd microservicios/venta
mvn spring-boot:run
```
Servicio disponible en: http://localhost:8083

## Base de Datos

Cada microservicio utiliza H2 Database en memoria. Puedes acceder a la consola H2 en:
- Usuarios: http://localhost:8081/h2-console
- Producto: http://localhost:8082/h2-console
- Venta: http://localhost:8083/h2-console

**JDBC URL:**
- Usuarios: `jdbc:h2:mem:usuariosdb`
- Producto: `jdbc:h2:mem:productosdb`
- Venta: `jdbc:h2:mem:ventasdb`

**Usuario:** sa
**Contraseña:** (vacía)

## Estructura de cada Microservicio

Cada microservicio sigue la arquitectura estándar de Spring Boot:

```
microservicio/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/koffelin/
│   │   │       └── [microservicio]/
│   │   │           ├── entity/          # Entidades JPA
│   │   │           ├── repository/       # Repositorios JPA
│   │   │           ├── service/          # Lógica de negocio
│   │   │           ├── controller/       # Controladores REST
│   │   │           └── [Microservicio]Application.java
│   │   └── resources/
│   │       └── application.properties   # Configuración
│   └── test/
└── pom.xml                               # Dependencias Maven
```

## Ejemplos de Uso

### Registrar Usuario
```bash
curl -X POST http://localhost:8081/api/usuarios/registro \
  -H "Content-Type: application/json" \
  -d '{
    "email": "usuario@example.com",
    "nombre": "Juan Pérez",
    "password": "password123"
  }'
```

### Login
```bash
curl -X POST http://localhost:8081/api/usuarios/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "usuario@example.com",
    "password": "password123"
  }'
```

### Registrar Producto
```bash
curl -X POST http://localhost:8082/api/productos \
  -H "Content-Type: application/json" \
  -d '{
    "nombre": "Café Kotlin",
    "descripcion": "Delicioso café inspirado en Kotlin",
    "precio": 5.50,
    "idCategoria": 1,
    "stock": 100
  }'
```

### Registrar Venta
```bash
curl -X POST http://localhost:8083/api/ventas \
  -H "Content-Type: application/json" \
  -d '{
    "idUsuario": 1,
    "total": 15.50,
    "detalles": [
      {
        "idProducto": 1,
        "cantidad": 2,
        "precioUnitario": 5.50
      },
      {
        "idProducto": 2,
        "cantidad": 1,
        "precioUnitario": 4.50
      }
    ]
  }'
```

## Notas

- Todos los microservicios tienen CORS habilitado para permitir peticiones desde cualquier origen
- Las bases de datos son en memoria, por lo que los datos se pierden al reiniciar el servicio
- Para producción, se recomienda cambiar a bases de datos persistentes (PostgreSQL, MySQL, etc.)
- Se recomienda implementar autenticación JWT para mayor seguridad

