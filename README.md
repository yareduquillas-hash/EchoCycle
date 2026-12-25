# EchoCycle

App Android 100% offline (Kotlin + Jetpack Compose) que rota automáticamente el tono predeterminado de **notificaciones** (`TYPE_NOTIFICATION`) y opcionalmente de **llamadas** (`TYPE_RINGTONE`) directamente a nivel de sistema.

Al usar el tono nativo del sistema (`RingtoneManager`), cuando silencias el teléfono o activas *Vibración* / *No Molestar*, Android lo respeta exactamente igual que siempre.

## Descargar APK (v1.0.0)
- [Descargar `EchoCycle-v1.0.0-debug.apk`](https://github.com/yareduquillas-hash/EchoCycle/raw/main/releases/EchoCycle-v1.0.0-debug.apk)

## Características
- **Paquetes de sonidos (Sound Packs):** precargado con plantillas listas para *Hornet · Silksong*, *Gusanos · Hollow Knight*, *Pulgas · Silksong* y *Hornet · Llamadas* — puedes crear todos los packs que quieras con tus propios `.mp3`, `.ogg`, `.wav`, `.m4a`, `.flac` u `.opus`.
- **Rotación inteligente:** modo **En orden** o **Aleatorio sin repetir (*shuffle-bag*)** + reordenamiento arrastrando.
- **Compartir packs en `.zip`:** exporta un pack `.ecpack.zip` para pasarlo por WhatsApp/Telegram e importarlo en otro teléfono en un toque.
- **Compatible con Samsung (One UI) y Xiaomi / Redmi (HyperOS / MIUI):** asistente de permisos integrado y guía por fabricante.
- **Skin Engine intercambiable:** incluye *Gemini Silk* (predeterminado), *M3 Expressive Arcade* y *Liquid Glass HUD*.
- **Privacidad total:** sin permiso `INTERNET`, sin anuncios y sin leer contenido de mensajes.

## Librerías de diseño y animación utilizadas
- [Haze](https://github.com/chrisbanes/haze) (`1.7.1`) — blur/cristal GPU en Compose
- [MaterialKolor](https://github.com/jordond/MaterialKolor) (`4.0.5`) — paletas dinámicas animadas por pack
- [Capsule](https://github.com/Kyant0/Capsule) (`2.1.2`) — esquinas continuas G2 (`ContinuousRoundedRectangle`)
- [Reorderable](https://github.com/Calvin-LL/Reorderable) (`3.0.0`) — cola arrastrable con háptica
- [Compose Icons Lucide](https://github.com/composablehorizons/composeicons) (`2.2.1`) — iconos vectoriales Lucide
- AndroidX `graphics-shapes` (`1.1.0`) — orbe orgánico animado con `Morph`

## Compilar desde fuente
```bash
./gradlew testDebugUnitTest assembleDebug
```
El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.
