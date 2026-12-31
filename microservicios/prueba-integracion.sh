#!/usr/bin/env bash
# Recorre una compra completa contra los servicios reales, levantados con docker compose.
# Uso, desde la raíz del repositorio: bash microservicios/prueba-integracion.sh
# Con PROBAR_ADMIN=1 también prueba la gestión de usuarios. Deja una cuenta administradora en la base,
# así que conviene solo con una base recién creada.
set -euo pipefail

SERVIDOR=${SERVIDOR:-http://localhost}
CORREO="prueba-$(date +%s)@example.com"
TOKEN=""
RESPUESTA=""

# pedir MÉTODO PUERTO/RUTA CÓDIGO_ESPERADO [JSON]
pedir() {
  local salida codigo
  salida=$(curl -sS -m 20 -w '\n%{http_code}' -X "$1" "$SERVIDOR:$2" \
    -H 'Content-Type: application/json' ${TOKEN:+-H "Authorization: Bearer $TOKEN"} ${4:+-d "$4"})
  codigo=${salida##*$'\n'}
  RESPUESTA=${salida%$'\n'*}
  if [ "$codigo" != "$3" ]; then
    echo "FALLA  $1 $2: se esperaba $3 y respondió $codigo $RESPUESTA"
    exit 1
  fi
}

igual() {
  if [ "$2" != "$3" ]; then
    echo "FALLA  $1: se esperaba $2 y hay $3"
    exit 1
  fi
  echo "bien   $1"
}

dato() { jq -r "$1" <<<"$RESPUESTA"; }
stock() { pedir GET "8082/api/productos/$PRODUCTO" 200; dato .stock; }
entrar() { TOKEN=""; pedir POST 8081/api/usuarios/login 200 "{\"email\":\"$CORREO\",\"password\":\"$1\"}"; TOKEN=$(dato .token); }

pedir GET 8082/api/productos 200
igual "El menú tiene productos" true "$(dato 'length >= 20')"
PRODUCTO=$(dato '.[0].id')
ANTES=$(dato '.[0].stock')

pedir GET 8083/api/ventas/horas 200
HORA=$(dato '.horas[-1]')

pedir POST 8083/api/ventas 401 '{"detalles":[]}'
pedir POST 8081/api/usuarios/registro 400 '{"email":"sin-arroba","nombre":"Prueba","password":"cafe123"}'
pedir POST 8081/api/usuarios/registro 201 "{\"email\":\"$CORREO\",\"nombre\":\"Prueba\",\"password\":\"cafe123\"}"
pedir POST 8081/api/usuarios/registro 400 "{\"email\":\"${CORREO^^}\",\"nombre\":\"Otra\",\"password\":\"cafe123\"}"
entrar cafe123
echo "bien   Registro e inicio de sesión"

pedir POST 8082/api/productos 403 '{"nombre":"Pirata","precio":1,"idCategoria":1,"stock":1}'
pedir POST 8082/api/productos/stock/devolver 403 "[{\"idProducto\":$PRODUCTO,\"cantidad\":100}]"
echo "bien   Un cliente no puede cambiar el menú ni el stock"
pedir GET 8081/api/usuarios 403
echo "bien   Un cliente no puede ver a los demás usuarios"

pedir POST 8083/api/ventas 201 "{\"detalles\":[{\"idProducto\":$PRODUCTO,\"cantidad\":2}],\"entrega\":{\"tipo\":\"RETIRO\",\"hora\":\"$HORA\"},\"nota\":\"Sin espuma\"}"
VENTA=$(dato .id)
igual "El pedido lleva el nombre y la hora elegida" "Prueba $HORA" "$(dato '.nombreCliente + " " + .horaEntrega')"
igual "Comprar descuenta el stock" $((ANTES - 2)) "$(stock)"
pedir POST 8083/api/ventas 409 "{\"detalles\":[{\"idProducto\":$PRODUCTO,\"cantidad\":100000}],\"entrega\":{\"tipo\":\"RETIRO\"}}"
igual "Una compra sin stock no descuenta nada" $((ANTES - 2)) "$(stock)"

pedir POST 8083/api/ventas 400 "{\"detalles\":[{\"idProducto\":$PRODUCTO,\"cantidad\":1}],\"entrega\":{\"tipo\":\"RETIRO\",\"hora\":\"2020-01-01T10:00\"}}"
igual "Una hora que ya pasó no descuenta nada" $((ANTES - 2)) "$(stock)"

pedir POST "8083/api/ventas/$VENTA/cancelar" 200
igual "El pedido queda cancelado" CANCELADO "$(dato .estado)"
pedir POST "8083/api/ventas/$VENTA/cancelar" 409
igual "Cancelar devuelve el stock una sola vez" "$ANTES" "$(stock)"

COMPRA="{\"detalles\":[{\"idProducto\":$PRODUCTO,\"cantidad\":1}],\"entrega\":{\"tipo\":\"RETIRO\"},\"clave\":\"reintento\"}"
pedir POST 8083/api/ventas 201 "$COMPRA"
VENTA=$(dato .id)
pedir POST 8083/api/ventas 201 "$COMPRA"
igual "Reintentar una compra no crea otro pedido" "$VENTA" "$(dato .id)"
igual "Ni vuelve a descontar el stock" $((ANTES - 1)) "$(stock)"
pedir POST "8083/api/ventas/$VENTA/cancelar" 200

pedir POST 8081/api/usuarios/salir 204
pedir GET 8083/api/ventas 401
entrar cafe123
echo "bien   Cerrar sesión la anula en el servidor"

TOKEN_ANTERIOR=$TOKEN
TOKEN=""
for _ in 1 2 3 4 5; do
  pedir POST 8081/api/usuarios/login 401 "{\"email\":\"$CORREO\",\"password\":\"incorrecta\"}"
done
pedir POST 8081/api/usuarios/login 429 "{\"email\":\"$CORREO\",\"password\":\"cafe123\"}"
echo "bien   Tras cinco contraseñas malas hay que esperar"

pedir POST 8081/api/usuarios/recuperar 200 "{\"email\":\"$CORREO\"}"
sleep 3
# Sin MAIL_HOST, el código aparece en el registro del servicio
CODIGO=$(docker compose logs --no-log-prefix usuarios | grep -oE 'nueva es [0-9]{6}' | tail -1 | grep -oE '[0-9]{6}')
pedir POST 8081/api/usuarios/restablecer 200 "{\"email\":\"$CORREO\",\"codigo\":\"$CODIGO\",\"password\":\"latte456\"}"
TOKEN=$TOKEN_ANTERIOR
pedir GET 8081/api/usuarios/sesion 401
entrar latte456
echo "bien   Recuperar la contraseña cierra las sesiones anteriores y quita la espera"

pedir POST "8083/api/ventas/usuarios/1/desvincular" 403
pedir POST 8083/api/ventas 201 "{\"detalles\":[{\"idProducto\":$PRODUCTO,\"cantidad\":1}],\"entrega\":{\"tipo\":\"RETIRO\"}}"
VENTA=$(dato .id)
pedir POST 8081/api/usuarios/eliminar 403 '{"password":"incorrecta"}'
pedir POST 8081/api/usuarios/eliminar 409 '{"password":"latte456"}'
pedir POST "8083/api/ventas/$VENTA/cancelar" 200
pedir POST 8081/api/usuarios/eliminar 204 '{"password":"latte456"}'
pedir GET 8083/api/ventas 401
TOKEN=""
pedir POST 8081/api/usuarios/login 401 "{\"email\":\"$CORREO\",\"password\":\"latte456\"}"
echo "bien   La cuenta se elimina con su contraseña y sin pedidos en curso"

if [ "${PROBAR_ADMIN:-}" = 1 ]; then
  CLIENTE=$CORREO
  pedir POST 8081/api/usuarios/registro 201 "{\"email\":\"$CLIENTE\",\"nombre\":\"Prueba\",\"password\":\"cafe123\"}"
  ID=$(dato .id)
  CLAVE=$(openssl rand -hex 12)
  CORREO="admin-$CLIENTE"
  pedir POST 8081/api/usuarios/registro 201 "{\"email\":\"$CORREO\",\"nombre\":\"Admin\",\"password\":\"$CLAVE\"}"
  ID_ADMIN=$(dato .id)
  ADMIN_EMAIL=$CORREO docker compose up --detach --wait --wait-timeout 120 usuarios
  entrar "$CLAVE"
  igual "ADMIN_EMAIL crea el primer administrador" ADMIN "$(dato .usuario.rol)"
  pedir GET 8081/api/usuarios 200
  igual "La lista de usuarios no trae contraseñas" 0 "$(dato '[.[] | select(has("password"))] | length')"
  pedir PUT "8081/api/usuarios/$ID_ADMIN/rol" 409 '{"rol":"CLIENTE"}'
  pedir PUT "8081/api/usuarios/$ID/activo" 200 '{"activo":false}'
  TOKEN_ADMIN=$TOKEN
  TOKEN=""
  pedir POST 8081/api/usuarios/login 403 "{\"email\":\"$CLIENTE\",\"password\":\"cafe123\"}"
  TOKEN=$TOKEN_ADMIN
  pedir PUT "8081/api/usuarios/$ID/activo" 200 '{"activo":true}'
  pedir PUT "8081/api/usuarios/$ID/rol" 200 '{"rol":"ADMIN"}'
  CORREO=$CLIENTE
  entrar cafe123
  pedir GET 8083/api/ventas/todas 200
  echo "bien   Un administrador desactiva cuentas y nombra a otros"
fi

echo "Todo funciona."
