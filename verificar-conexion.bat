@echo off
echo ========================================
echo Verificacion de Conexion para Cafe Commit
echo ========================================
echo.

echo 1. Verificando tu IP local...
ipconfig | findstr /i "IPv4"
echo.

echo 2. Verificando si los microservicios estan corriendo...
echo.

echo Verificando microservicio de Usuarios (puerto 8081)...
curl -s http://localhost:8081/api/usuarios/estado >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] Microservicio de Usuarios esta corriendo
) else (
    echo [ERROR] Microservicio de Usuarios NO esta corriendo
)
echo.

echo Verificando microservicio de Productos (puerto 8082)...
curl -s http://localhost:8082/api/productos >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] Microservicio de Productos esta corriendo
) else (
    echo [ERROR] Microservicio de Productos NO esta corriendo
)
echo.

echo Verificando microservicio de Ventas (puerto 8083)...
curl -s http://localhost:8083/api/ventas >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] Microservicio de Ventas esta corriendo
) else (
    echo [ERROR] Microservicio de Ventas NO esta corriendo
)
echo.

echo ========================================
echo INSTRUCCIONES:
echo ========================================
echo 1. Asegurate de que MariaDB este corriendo
echo 2. Inicia los 3 microservicios Spring Boot
echo 3. Verifica que tu telefono este en la misma red WiFi
echo 4. Escribe la IP en local.properties: servidor=http://TU_IP
echo ========================================
pause



