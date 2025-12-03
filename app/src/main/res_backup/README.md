# Archivos PNG Movidos Temporalmente

Los siguientes archivos PNG fueron movidos desde `app/src/main/res/drawable/` a esta carpeta porque estaban causando errores de compilación de AAPT:

- `cafe_kotlin.png`
- `tecompiler.png`
- `sandwichfunction.png`
- `tortabinary.png`
- `muffinpython.png`
- `croissantdebug.png`
- `lattejava.png`

## Error Original
```
ERROR: AAPT: error: file failed to compile.
```

## Solución Temporal
Estos archivos fueron reemplazados temporalmente en el código con `logo_koffelin.png` para permitir que la compilación continúe.

## Cómo Restaurar los Archivos

1. **Verificar que los archivos PNG sean válidos**: Asegúrate de que los archivos PNG no estén corruptos y tengan un formato válido.

2. **Reoptimizar los PNGs** (opcional): Puedes usar herramientas como:
   - `pngcrush`
   - `optipng`
   - `ImageMagick` con `convert imagen.png -strip imagen_optimizada.png`

3. **Mover los archivos de vuelta**:
   ```powershell
   Move-Item app\src\main\res_backup\*.png app\src\main\res\drawable\
   ```

4. **Actualizar el código**: Reemplaza las referencias a `R.drawable.logo_koffelin` con las imágenes originales en:
   - `ProductosScreen.kt`
   - `HomeScreen.kt`
   - `CarritoScreen.kt`

## Nota
Si los archivos siguen causando problemas después de restaurarlos, considera:
- Convertirlos a otro formato (WebP, JPEG)
- Reducir su tamaño/resolución
- Verificar que no tengan metadatos problemáticos

