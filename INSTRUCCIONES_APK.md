# Instrucciones para Firmar y Generar APK

## Paso 1: Crear el Keystore

Antes de generar el APK firmado, necesitas crear un keystore. Ejecuta el siguiente comando en la terminal desde la raíz del proyecto:

### Windows (PowerShell):
```powershell
keytool -genkey -v -keystore keystore\koffelin-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias koffelin
```

### Linux/Mac:
```bash
keytool -genkey -v -keystore keystore/koffelin-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias koffelin
```

**Información que se solicitará:**
- Contraseña del keystore (guárdala bien, la necesitarás)
- Nombre y apellidos
- Unidad organizativa
- Organización
- Ciudad o localidad
- Estado o provincia
- Código de país (ej: ES, MX, CO)
- Contraseña de la clave (puede ser la misma que la del keystore)

## Paso 2: Configurar las Credenciales

Crea o edita el archivo `local.properties` en la raíz del proyecto y agrega:

```properties
KEYSTORE_PASSWORD=tu_contraseña_del_keystore
KEY_ALIAS=koffelin
KEY_PASSWORD=tu_contraseña_de_la_clave
```

**IMPORTANTE:** 
- El archivo `local.properties` está en `.gitignore` por defecto, así que no se subirá al repositorio
- Si no existe `local.properties`, también puedes agregar estas propiedades a `gradle.properties`, pero ten cuidado de no subirlas al repositorio

## Paso 3: Generar el APK Firmado

### Opción 1: Desde Android Studio
1. Ve a **Build** → **Generate Signed Bundle / APK**
2. Selecciona **APK**
3. Selecciona el keystore: `keystore/koffelin-release.jks`
4. Ingresa las credenciales
5. Selecciona el build variant: **release**
6. Click en **Finish**

### Opción 2: Desde la Terminal

#### Windows:
```powershell
.\gradlew.bat assembleRelease
```

#### Linux/Mac:
```bash
./gradlew assembleRelease
```

El APK se generará en: `app/build/outputs/apk/release/app-release.apk`

## Paso 4: Verificar el APK

Puedes verificar que el APK está firmado correctamente con:

```bash
jarsigner -verify -verbose -certs app/build/outputs/apk/release/app-release.apk
```

O usando:

```bash
apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
```

## Generar APK de Debug (Sin Firma Personalizada)

Si solo necesitas un APK para pruebas sin firma personalizada:

### Windows:
```powershell
.\gradlew.bat assembleDebug
```

### Linux/Mac:
```bash
./gradlew assembleDebug
```

El APK se generará en: `app/build/outputs/apk/debug/app-debug.apk`

## Solución de Problemas

### Error: "Keystore file does not exist"
- Verifica que el archivo `keystore/koffelin-release.jks` existe
- Si no existe, ejecuta el Paso 1 para crearlo

### Error: "Keystore was tampered with, or password was incorrect"
- Verifica que las contraseñas en `local.properties` o `gradle.properties` son correctas
- Asegúrate de que `KEYSTORE_PASSWORD` y `KEY_PASSWORD` coinciden con las que usaste al crear el keystore

### Error: "Could not find or load main class"
- Asegúrate de tener Java instalado y en el PATH
- Verifica que estás ejecutando el comando desde la raíz del proyecto

## Notas Importantes

1. **Guarda el keystore de forma segura**: Si pierdes el keystore o las contraseñas, no podrás actualizar tu aplicación en Google Play Store
2. **No subas el keystore al repositorio**: El archivo `keystore/` debería estar en `.gitignore`
3. **Validez del keystore**: El keystore tiene una validez de 10000 días (aproximadamente 27 años)
4. **ProGuard**: El APK release está configurado con ProGuard para ofuscar y optimizar el código

## Estructura de Archivos

```
Prueba2/
├── app/
│   ├── build.gradle.kts          # Configuración de firma
│   └── proguard-rules.pro        # Reglas de ProGuard
├── keystore/
│   ├── koffelin-release.jks      # Keystore (NO subir al repo)
│   └── README.md                 # Instrucciones del keystore
└── local.properties              # Credenciales (NO subir al repo)
```

