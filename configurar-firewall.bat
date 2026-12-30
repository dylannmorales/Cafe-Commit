@echo off
echo ========================================
echo Configuración del Firewall de Windows
echo ========================================
echo.
echo Este script agregará reglas al firewall para permitir
echo las conexiones a los puertos 8081, 8082 y 8083
echo.
echo IMPORTANTE: Debes ejecutar esto como Administrador
echo.
pause

echo Agregando reglas al firewall...
echo.

netsh advfirewall firewall add rule name="Cafe Commit Usuarios 8081" dir=in action=allow protocol=TCP localport=8081
if %errorlevel% == 0 (
    echo [✓] Regla agregada para puerto 8081
) else (
    echo [✗] Error al agregar regla para puerto 8081
    echo     Asegúrate de ejecutar como Administrador
)
echo.

netsh advfirewall firewall add rule name="Cafe Commit Productos 8082" dir=in action=allow protocol=TCP localport=8082
if %errorlevel% == 0 (
    echo [✓] Regla agregada para puerto 8082
) else (
    echo [✗] Error al agregar regla para puerto 8082
    echo     Asegúrate de ejecutar como Administrador
)
echo.

netsh advfirewall firewall add rule name="Cafe Commit Ventas 8083" dir=in action=allow protocol=TCP localport=8083
if %errorlevel% == 0 (
    echo [✓] Regla agregada para puerto 8083
) else (
    echo [✗] Error al agregar regla para puerto 8083
    echo     Asegúrate de ejecutar como Administrador
)
echo.

echo ========================================
echo Configuración completada
echo ========================================
echo.
echo Ahora intenta conectarte nuevamente desde tu teléfono
echo.
pause



