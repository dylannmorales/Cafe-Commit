# Configuración de Firma para APK

## Crear el Keystore

Para generar el keystore necesario para firmar el APK, ejecuta el siguiente comando en la terminal:

```bash
keytool -genkey -v -keystore koffelin-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias koffelin
```

Este comando te pedirá:
- Contraseña del keystore
- Información personal (nombre, organización, etc.)
- Contraseña de la clave

## Configurar las credenciales

Después de crear el keystore, agrega las siguientes propiedades a tu archivo `gradle.properties` (o `local.properties`):

```properties
KEYSTORE_PASSWORD=tu_contraseña_del_keystore
KEY_ALIAS=koffelin
KEY_PASSWORD=tu_contraseña_de_la_clave
```

**IMPORTANTE**: No subas el archivo `gradle.properties` con las contraseñas al repositorio. Usa `local.properties` o variables de entorno.

## Generar APK firmado

Una vez configurado, puedes generar el APK firmado con:

```bash
./gradlew assembleRelease
```

El APK se generará en: `app/build/outputs/apk/release/app-release.apk`

## Alternativa: Usar debug keystore para pruebas

Si solo necesitas generar un APK para pruebas sin firma personalizada, puedes usar el keystore de debug:

```bash
./gradlew assembleDebug
```

El APK se generará en: `app/build/outputs/apk/debug/app-debug.apk`

