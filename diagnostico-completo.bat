@echo off
chcp 65001 >nul
echo ========================================
echo DIAGNÓSTICO COMPLETO - Cafe Commit
echo ========================================
echo.

echo [PASO 1] Verificando tu IP local...
echo.
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /i "IPv4"') do (
    set IP=%%a
    set IP=!IP:~1!
    echo Tu IP es: !IP!
    echo.
)
echo.

echo [PASO 2] Verificando si los puertos están en uso...
echo.
netstat -an | findstr ":8081" >nul
if %errorlevel% == 0 (
    echo [✓] Puerto 8081 está en uso (Microservicio Usuarios)
) else (
    echo [✗] Puerto 8081 NO está en uso - El servidor NO está corriendo
)
echo.

netstat -an | findstr ":8082" >nul
if %errorlevel% == 0 (
    echo [✓] Puerto 8082 está en uso (Microservicio Productos)
) else (
    echo [✗] Puerto 8082 NO está en uso - El servidor NO está corriendo
)
echo.

netstat -an | findstr ":8083" >nul
if %errorlevel% == 0 (
    echo [✓] Puerto 8083 está en uso (Microservicio Ventas)
) else (
    echo [✗] Puerto 8083 NO está en uso - El servidor NO está corriendo
)
echo.

echo [PASO 3] Verificando conexión local a los microservicios...
echo.
curl -s -o nul -w "Puerto 8081: %%{http_code}\n" http://localhost:8081/api/usuarios/estado 2>nul
curl -s -o nul -w "Puerto 8082: %%{http_code}\n" http://localhost:8082/api/productos 2>nul
curl -s -o nul -w "Puerto 8083: %%{http_code}\n" http://localhost:8083/api/ventas 2>nul
echo.

echo [PASO 4] Verificando configuración del firewall...
echo.
netsh advfirewall firewall show rule name=all | findstr "8081\|8082\|8083" >nul
if %errorlevel% == 0 (
    echo [✓] Hay reglas de firewall para estos puertos
) else (
    echo [⚠] No se encontraron reglas específicas de firewall
    echo     Puede que el firewall esté bloqueando las conexiones
)
echo.

echo ========================================
echo RESUMEN Y SOLUCIONES
echo ========================================
echo.
echo Si los puertos NO están en uso:
echo   1. Asegúrate de que MariaDB esté corriendo
echo   2. Ejecuta: iniciar-microservicios.bat
echo   3. Espera a que veas "Started" en cada ventana
echo.
echo Si los puertos SÍ están en uso pero no conecta:
echo   1. Verifica que tu teléfono esté en la misma red WiFi
echo   2. Verifica la IP en RetrofitClient.kt (debe ser tu IP actual)
echo   3. Prueba desde el navegador del teléfono: http://TU_IP:8081/api/usuarios/estado
echo   4. Configura el firewall de Windows para permitir los puertos
echo.
echo Para configurar el firewall, ejecuta como Administrador:
echo   netsh advfirewall firewall add rule name="Cafe Commit 8081" dir=in action=allow protocol=TCP localport=8081
echo   netsh advfirewall firewall add rule name="Cafe Commit 8082" dir=in action=allow protocol=TCP localport=8082
echo   netsh advfirewall firewall add rule name="Cafe Commit 8083" dir=in action=allow protocol=TCP localport=8083
echo.
echo ========================================
pause



