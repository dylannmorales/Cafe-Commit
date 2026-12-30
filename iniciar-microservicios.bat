@echo off
echo ========================================
echo Iniciando Microservicios Cafe Commit
echo ========================================
echo.

echo IMPORTANTE: Asegurate de que MariaDB este corriendo antes de continuar!
echo.
pause

echo Iniciando microservicio de Usuarios (puerto 8081)...
start "Microservicio Usuarios" cmd /k "cd microservicios\usuarios && mvn spring-boot:run"

timeout /t 3 /nobreak >nul

echo Iniciando microservicio de Productos (puerto 8082)...
start "Microservicio Productos" cmd /k "cd microservicios\producto && mvn spring-boot:run"

timeout /t 3 /nobreak >nul

echo Iniciando microservicio de Ventas (puerto 8083)...
start "Microservicio Ventas" cmd /k "cd microservicios\venta && mvn spring-boot:run"

echo.
echo ========================================
echo Los 3 microservicios se estan iniciando...
echo Espera unos segundos hasta que veas "Started" en cada ventana
echo ========================================
echo.
echo Presiona cualquier tecla para abrir el verificador de conexion...
pause >nul

call verificar-conexion.bat



