<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry Android</h1>

<p align="center"><a href="README.md">Italiano</a> · <a href="README.en.md">English</a> · <b>Español</b> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a></p>

**Comprobador de seguridad y privacidad para Android**, app nativa en Kotlin y Jetpack Compose. Un proyecto de [Marco's Box](https://www.marcosbox.com). Es la versión para móvil de [BoxSentry para ordenador](https://github.com/marcogiannini/boxsentry).

BoxSentry comprueba el teléfono en cinco pestañas: **Resumen**, **Teléfono** (con la red), **Apps**, **Identidad** y **Herramientas**. Para cada problema explica **cómo resolverlo** y nunca cambia nada por su cuenta.

**Idiomas:** italiano, inglés, francés, alemán y español. La app usa el idioma de Android; desde Android 13 se puede elegir solo para BoxSentry en Ajustes → Apps → BoxSentry → Idioma.

## Qué comprueba

### Teléfono
- fecha de los parches de seguridad y versión de Android aún soportada
- bloqueo de pantalla y cifrado del almacenamiento
- depuración USB y opciones de desarrollador
- teléfonos con root

### Red
- Wi-Fi abierta o con WEP
- DNS privado y VPN
- DNS que falsifica las respuestas
- puertos abiertos y vulnerabilidades conocidas en tu IP pública con Shodan InternetDB (solo en Wi-Fi sin VPN)

### Apps
- apps con accesibilidad activa
- administradores del dispositivo
- apps que leen las notificaciones o los SMS
- apps instaladas fuera de las tiendas y apps muy antiguas
- la gravedad sube si una app con permisos peligrosos se instaló fuera de las tiendas

### Identidad
- correo en filtraciones de datos (XposedOrNot y LeakCheck)
- contraseñas robadas con Have I Been Pwned: solo salen del teléfono los 5 primeros caracteres de la huella SHA-1 (k-anonimato)

### Herramientas
- comprobación de enlaces sospechosos, también con **Compartir** desde WhatsApp, SMS, correo o navegador: marcas imitadas, nombres parecidos, letras de otros alfabetos, direcciones IP, «@» en el enlace, enlaces acortados, edad del dominio (RDAP) y listas de phishing. El sitio nunca se abre
- generador de contraseñas y frases de paso (lista EFF)
- busca fotos con ubicación GPS en la Galería y quita solo las coordenadas

## Instalación

Descarga `BoxSentry-…-android.apk` de las [Releases](https://github.com/marcogiannini/boxsentry-android/releases) y ábrelo en el teléfono (Android 8.0 o posterior). El archivo `SHA256SUMS` permite verificar la descarga.

La app también se publicará en **F-Droid**.

## Permisos

- **Internet y estado de la red**: para las comprobaciones de red y los servicios en línea
- **Lista de apps instaladas** (`QUERY_ALL_PACKAGES`): para encontrar apps con permisos peligrosos
- **Fotos y ubicación de las fotos**: solo se pide al usar la búsqueda de fotos con GPS

## Privacidad

Sin cuentas, sin publicidad, sin estadísticas de uso. Las comprobaciones del teléfono y de las apps se quedan en el teléfono. Solo contactan servicios externos la búsqueda del correo, la comprobación de la contraseña (solo el inicio de la huella), la de enlaces y, en Wi-Fi sin VPN, la de puertos en tu IP pública.

## Compilar desde el código

Se necesitan JDK 17 y el Android SDK (plataforma 35).

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## Firma del APK

Las releases las firma la GitHub Action con una clave guardada en los secretos del repositorio: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`. Sin ellos el APK se firma con una clave de depuración y no se publica la release. Guarda una copia de la clave: sin la misma clave Android no permite actualizar la app instalada.

## Nuevas versiones

Cambia `versionName` y `versionCode` en `app/build.gradle.kts` y añade las notas en `.github/release-notes/vX.Y.Z.md`: la GitHub Action crea la etiqueta y la release.

## Créditos

Servicios usados: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La lista de palabras es la [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation).

## Advertencias

BoxSentry hace comprobaciones básicas y da consejos: no es un antivirus y no garantiza que el teléfono sea seguro.

## Licencia

[MIT](LICENSE) © Marco Giannini
