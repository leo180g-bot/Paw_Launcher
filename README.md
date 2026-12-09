# Paw Launcher

**Paw Launcher** es un launcher ligero para Android TV / TV Box, basado en **[Plume Launcher](https://github.com/aradhyas8/Plume_Launcher)**.

Este proyecto mantiene la idea ligera de Plume, con personalizaciones propias:
- Estilo visual oscuro tipo Google TV
- Wallpapers propios (Paw) con rotación (orden aleatorio y selección)
- Soporte para protector de pantalla (MP4) desde la carpeta de la app
- Sección “Seguir viendo” destacada

## Basado en

Este proyecto está basado en **Plume Launcher** por aradhyas8:  
https://github.com/aradhyas8/Plume_Launcher

## Instalación (APK)

1. Descarga el APK desde **Releases** de este repositorio (o compílalo).
2. Copia el APK a una memoria USB.
3. Instálalo en la TV Box (habilita “Instalar apps desconocidas” si hace falta).
4. Configura Paw Launcher como launcher/Home.

## Actualizaciones

Paw Launcher puede comprobar actualizaciones desde los **Releases** de este repositorio (`leo180g-bot/Paw_Launcher`).
Para publicar una actualización:
- crea un tag/release `vX.Y.Z`
- adjunta el APK con nombre **`Paw_Launcher.apk`**

## Compilación

```bash
export ANDROID_HOME="$HOME/android-sdk"
export ANDROID_SDK_ROOT="$HOME/android-sdk"
./gradlew :app:assembleDebug
```

APK generado en `app/build/outputs/apk/debug/`.

## Protector de pantalla (MP4)

Los MP4 del protector de pantalla se leen desde:

`/sdcard/Android/data/dev.paw.launcher/files/screensaver/`

Puedes copiar ahí tus videos MP4.

## Compatibilidad

- **Paw_Launcher.apk**: Android 8.0+ (minSdk 26).
- **Paw_Launcher-android7.apk**: Android 7.0+ (minSdk 24, desugaring).

Probado en X88Pro13 (rk3528, Android 13). En otros dispositivos pueden variar:
- Canales/Recomendados Android TV (`TvContract`)
- Acceso a USB/almacenamiento según fabricante/versión Android
- Comportamiento de botón Home/servicios del sistema

## Nota

Proyecto personal para una TV Box específica. Puede servir como referencia para quienes tengan necesidades similares.
