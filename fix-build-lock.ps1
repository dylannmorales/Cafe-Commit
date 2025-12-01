# Script para resolver archivos bloqueados en el directorio build
# Ejecutar despues de cerrar Android Studio completamente

Write-Host "Deteniendo daemons de Gradle..." -ForegroundColor Yellow
./gradlew --stop

Write-Host ""
Write-Host "Esperando 3 segundos para que los procesos se liberen..." -ForegroundColor Yellow
Start-Sleep -Seconds 3

Write-Host ""
Write-Host "Intentando eliminar directorio build..." -ForegroundColor Yellow

$buildPath = "app\build"

if (Test-Path $buildPath) {
    try {
        Remove-Item -Path $buildPath -Recurse -Force -ErrorAction Stop
        Write-Host "Directorio build eliminado exitosamente" -ForegroundColor Green
    }
    catch {
        Write-Host "Error al eliminar: $_" -ForegroundColor Red
        Write-Host ""
        Write-Host "SOLUCION MANUAL REQUERIDA:" -ForegroundColor Yellow
        Write-Host "1. Cierra Android Studio completamente" -ForegroundColor Cyan
        Write-Host "2. Pausa OneDrive temporalmente (icono en la bandeja del sistema)" -ForegroundColor Cyan
        Write-Host "3. Elimina manualmente la carpeta app\build desde el Explorador de Windows" -ForegroundColor Cyan
        Write-Host "4. O reinicia el equipo y luego elimina la carpeta" -ForegroundColor Cyan
        Write-Host ""
        Write-Host "Para evitar este problema en el futuro:" -ForegroundColor Yellow
        Write-Host "- Excluye la carpeta build de OneDrive" -ForegroundColor Cyan
        Write-Host "- O mueve el proyecto fuera de OneDrive" -ForegroundColor Cyan
    }
}
else {
    Write-Host "El directorio build no existe" -ForegroundColor Green
}

Write-Host ""
Write-Host "Script completado." -ForegroundColor Green
