# Decisiones y sus motivos

Qué se eligió en cada caso, por qué y qué se perdió a cambio.

## Pedidos y cobro

### El servidor calcula cuánto se cobra
La app envía qué producto, cuántos y con qué opciones. El precio, el envío, el descuento y los puntos los calcula el servicio de ventas.

- **Por qué:** cualquiera puede modificar una app o imitar sus llamadas. Si el total viniera del teléfono, alguien podría pagar $1 por un café.
- **A cambio:** las reglas están repetidas. La app también las calcula para mostrar el total antes de confirmar, así que un cambio de precio de envío, por ejemplo, se hace en los dos lados.

### El stock se descuenta con una sola instrucción
La base resta el stock solo si alcanza (`where stock >= cantidad`), en vez de leerlo, comprobarlo y guardarlo por separado.

- **Por qué:** con pasos separados, dos personas pueden comprar la última unidad a la vez. Se probó con 10 compras simultáneas y 5 unidades: 5 se aceptaron y 5 se rechazaron.

### Si la compra falla, el stock se devuelve
Productos y Ventas tienen bases distintas, así que una transacción no puede cubrir a los dos. Si el pedido no se guarda, Ventas le pide a Productos que devuelva las unidades.

- **A cambio:** si Productos deja de responder justo en ese momento, la devolución no se hace. Queda en el registro para corregirla a mano. La solución completa sería una cola con reintentos, demasiado para el tamaño de este proyecto.

### El cliente puede cancelar solo antes de la preparación
Mientras el pedido está recibido, se cancela y vuelven el stock y los puntos usados. Después, solo puede hacerlo el local.

- **Por qué:** cuando alguien ya está preparando el café, cancelar tiene un costo para el local.

### Los puntos se ganan al empezar la preparación
- **Por qué:** si se ganaran al comprar, alguien podría canjearlos en otro pedido y luego cancelar la compra que se los dio.

### El servidor ofrece las horas de retiro, en la hora de Chile
La app muestra las horas que entrega el servicio de ventas y este vuelve a revisar la elegida al comprar. Con el local cerrado, el pedido queda para cuando abra.

- **Por qué:** antes se elegían minutos y se podía retirar después del cierre. Además, un teléfono con la hora mala o un servidor en otro país calculaban mal.
- **A cambio:** el carrito necesita una consulta más. Si falla, se puede pedir igual para lo antes posible.

### Se paga con Webpay Plus, en el ambiente de pruebas
El cliente elige pagar en el local o en línea. En línea, el servidor crea el cobro en Transbank, el teléfono abre la página de Webpay y, al volver, el servidor confirma el pago. La configuración inicial usa el ambiente de pruebas de Transbank, que no cobra dinero.

- **Por qué Webpay:** es de Transbank, el medio más conocido en Chile, y su ambiente de pruebas no exige contrato.
- **Por qué se abre en el navegador y no dentro de la app:** la tarjeta se escribe en la página de Webpay. Ni la app ni el servidor ven el número, y la persona puede revisar la dirección antes de escribirlo.
- **A cambio:** hay que salir de la app y volver, y ese camino se puede cortar en cualquier punto.

### Lo que llega del teléfono no prueba que se pagó
Volver a la app, o a la página de retorno, solo avisa que hay que preguntar. El pedido se recibe cuando Transbank responde `AUTHORIZED` con código 0, por el mismo monto y la misma orden.

- **Por qué:** cualquiera puede abrir esas direcciones a mano. Por eso `cafecommit://pago` no lleva datos.

### El stock se reserva antes de pagar
La compra se guarda como `POR_PAGAR`, con su stock descontado, y no aparece entre los pedidos. Si el pago se rechaza, se anula o vence, el stock y los puntos vuelven, y el carrito sigue igual.

- **Por qué:** al revés, alguien podría pagar el último cheesecake y enterarse después de que ya no queda.
- **A cambio:** un producto puede quedar reservado unos 15 minutos por alguien que no pagó.

### Cada paso del pago se puede repetir sin cobrar dos veces
- Si se pierde la respuesta al confirmar, el servidor consulta el estado en vez de suponer.
- Cada minuto revisa los pagos que nadie terminó. Primero le pregunta a Transbank, por si alguno sí se pagó.
- Si alguien abandona el pago justo mientras se aprueba, se devuelve el dinero.
- Cancelar un pedido pagado lo deja `POR_DEVOLVER` en la misma transacción. Si la devolución falla, se reintenta, y antes se pregunta si la anterior resultó.

### Comprobante, no boleta
Cada pedido tiene un comprobante para compartir o guardar como imagen, que aclara que no es un documento tributario. Uno cancelado no lo tiene.

- **Por qué no una boleta:** en Chile se emiten a través del Servicio de Impuestos Internos, y la app no está conectada a él. Llamarla así sería engañoso.
- **Por qué una imagen y no un PDF:** se lee en el mismo chat donde se comparte, sin abrir otra app.
- **A cambio:** el texto de una imagen no se puede copiar ni lo leen los lectores de pantalla. En la app, el mismo detalle está como texto.

### El aviso de pedido listo lo busca el teléfono
Mientras hay un pedido en curso, la app consulta su estado cada cierto rato, aunque esté cerrada, y muestra una notificación.

- **Por qué:** los avisos enviados por el servidor necesitan un servicio externo, como Firebase, con su cuenta y sus claves.
- **A cambio:** con la pantalla apagada, Android puede atrasar la consulta varios minutos. Para una cafetería real convendría Firebase.

### "Agotado hoy" es distinto del stock
El administrador apaga un producto sin tocar sus unidades, y al día siguiente vuelve solo.

- **Por qué:** si se acaba la leche de avena o se quema una bandeja, poner el stock en cero obliga a recordar el número anterior.

## Cuentas y seguridad

### El menú se ve sin cuenta
La sesión se pide recién al confirmar el pedido, y el carrito se conserva.

- **Por qué:** pedir una cuenta antes de mostrar los productos hace que la gente se vaya. Es una [recomendación de Nielsen Norman Group](https://www.nngroup.com/articles/checklist-registration-login/).

### Sesiones guardadas en la base, no JWT
Al entrar se entrega un código al azar que dura 30 días. En la base queda solo su hash, y las contraseñas se guardan con BCrypt.

- **Por qué:** una sesión guardada se puede cerrar en cualquier momento. Al cambiar la contraseña se cierran todas, algo que un JWT no permite sin agregar una lista de bloqueados.
- **A cambio:** Productos y Ventas consultan al servicio de usuarios en cada llamada que exige sesión. Si ese servicio no responde, se puede ver el menú, pero no comprar.

### Recuperar la contraseña no revela quién tiene cuenta
La respuesta es la misma exista o no el correo. El código sirve una vez, vence en 15 minutos y admite 5 intentos.

- **Por qué:** así nadie puede usar el formulario para averiguar qué correos están registrados ni probar códigos sin límite. Sigue la [guía de OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html).

### Al eliminar una cuenta, los pedidos quedan sin nombre
Se borran los datos personales y las sesiones. El local conserva sus ventas, sin saber de quién eran, a qué dirección fueron ni qué nota tenían.

- **Por qué se empieza por los pedidos:** si algo falla a mitad de camino, la cuenta sigue existiendo y se puede intentar otra vez. Al revés, quedarían datos de alguien que ya no puede pedir que se borren.

### Un administrador gestiona a los demás, pero no su propia cuenta
Puede dar o quitar el rol y desactivar cuentas. Ambos cambios cierran las sesiones de esa persona.

- **Por qué no la propia:** así siempre queda al menos un administrador. El servidor lo vuelve a comprobar con las cuentas bloqueadas en la base, por si dos se quitan el rol a la vez.
- **Por qué desactivar y no borrar:** se puede deshacer y conserva los pedidos. Borrar una cuenta con sus datos es decisión de su dueño.
- **`ADMIN_EMAIL` solo crea el primero.** Si se aplicara siempre, reiniciar el servidor devolvería el rol a quien se le quitó.

## Arquitectura

### Tres servicios
La división en usuarios, productos y ventas viene del proyecto original en equipo, y se mantuvo.

- **A favor:** cada parte tiene su base, sus pruebas y una responsabilidad clara.
- **A cambio:** hay que resolver problemas que en una sola aplicación no existen, como devolver el stock o borrar una cuenta en dos lugares. Para una cafetería real de este tamaño, un solo servicio sería más simple.

### La API se documenta en un archivo, no con anotaciones
Los tres servicios están en un solo `openapi.yaml`, escrito a mano. Una prueba de cada servicio compara sus rutas y campos con el código.

- **Por qué:** se puede leer sin levantar el servidor, y los controladores no se llenan de anotaciones.
- **A cambio:** cada ruta nueva se escribe también en el archivo. Las pruebas avisan si falta, pero no revisan las descripciones ni los códigos de error.

### Las fotos se guardan en la base de datos
- **Por qué:** no hace falta contratar otro servicio y todo se respalda junto. La app las achica a 1024 px antes de subirlas y el servidor acepta hasta 2 MB.
- **A cambio:** la base crece con cada foto. Con un catálogo grande convendría un almacenamiento de archivos.

### Una demo que funciona sin servidor
La versión de demostración responde las llamadas dentro del teléfono, con las mismas reglas de precio, stock y puntos.

- **Por qué:** cualquiera puede probar la app en un minuto, sin instalar nada más ni depender de que un servidor esté encendido.
- **A cambio:** cada regla nueva hay que agregarla también en la demo.

## Diseño

### Un solo color para lo que se puede hacer
El cobre del logo queda para los botones, lo elegido y el avance del pedido. El marrón de la marca aparece solo en el pedido en curso, y el resto es fondo neutro y fotos.

- **Por qué:** antes casi todo era marrón: barras, tarjetas, botones y lo seleccionado. Si todo destaca, no se distingue qué tocar primero.
- Los textos cumplen el contraste mínimo de 4,5 a 1 en modo claro y oscuro.

### El avance del pedido se dibuja como un historial de commits
- **Por qué:** el logo ya usa esa idea en el vapor de la taza, y un punto por estado muestra de un vistazo qué pasó y qué falta.

### Letras incluidas en la app
Bricolage Grotesque para los títulos y Figtree para el resto, ambas con licencia libre (en `app/src/main/assets/licencias`).

- **Por qué:** se ven igual en cualquier teléfono y sin conexión.
- **A cambio:** la app pesa unos 200 KB más.

## Lo que falta para usarla de verdad

- Publicar el servidor con HTTPS. La versión final de la app ya rechaza conexiones sin cifrar.
- Usar migraciones para la base. Hoy las tablas se actualizan solas al iniciar, cómodo para desarrollar pero arriesgado con datos reales.
- Llevar el límite de intentos de inicio de sesión y el control del canje de puntos a la base. Hoy viven en la memoria del servicio, así que solo sirven con una copia de cada uno.
- Contratar Webpay con Transbank, pasar su validación y cambiar las credenciales en el `.env`. Hoy los pagos son de prueba.
