<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry Android</h1>

<p align="center"><a href="README.md">Italiano</a> · <a href="README.en.md">English</a> · <b>Español</b> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a></p>

<p align="center"><a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a></p>

**Comprobador de seguridad y privacidad para Android**, app nativa en Kotlin y Jetpack Compose. Un proyecto de [Marco's Box](https://www.marcosbox.com). Es la versión para móvil de [BoxSentry para ordenador](https://github.com/marcogiannini/boxsentry).

BoxSentry comprueba el teléfono en cinco pestañas: **Resumen**, **Teléfono** (con la red), **Apps**, **Identidad** y **Herramientas**. Para cada problema explica **cómo resolverlo** y nunca cambia nada por su cuenta.

**Idiomas:** italiano, inglés, francés, alemán y español. La app usa el idioma de Android; desde Android 13 se puede elegir solo para BoxSentry en Ajustes → Apps → BoxSentry → Idioma.

## Qué comprueba

### Protección activa
- **comprobación de los enlaces entrantes**: si pones BoxSentry como app para abrir enlaces, cada enlace que tocas en SMS, chats y correos se comprueba antes de abrirse en tu navegador; si es sospechoso, BoxSentry te frena y explica por qué (los sitios oficiales conocidos se abren enseguida, las listas de phishing se guardan en el teléfono)
- **filtro de llamadas fraudulentas** (Android 10+): como app de «filtro de llamadas», BoxSentry comprueba en el teléfono los números que no están en tu agenda y avisa con una notificación si son de pago, satélite o de países de donde salen las llamadas «de un toque»; si quieres, puede rechazarlas
- **DNS que bloquea los sitios fraudulentos**: comprueba si el DNS privado bloquea phishing y malware y explica cómo poner Quad9 (dns.quad9.net) en dos pasos

### Teléfono
- fecha de los parches de seguridad y versión de Android aún soportada
- bloqueo de pantalla y cifrado del almacenamiento
- depuración USB y opciones de desarrollador
- teléfonos con root
- certificados raíz añadidos por el usuario (con aviso para las herramientas que interceptan el tráfico cifrado) y archivo hosts que desvía o bloquea sitios importantes

### Red
- Wi-Fi abierta o con WEP
- DNS privado y VPN
- DNS que falsifica las respuestas
- puertos abiertos y vulnerabilidades conocidas en tu IP pública con Shodan InternetDB (solo en Wi-Fi sin VPN)
- proxy configurado y **tu conexión**: IP local, IP pública IPv4 e IPv6, operador (Team Cymru) y servidores DNS en uso (reconoce Cloudflare, Google, Quad9, AdGuard, NextDNS…)
- en Wi-Fi, puertos abiertos automáticamente en el router (UPnP) y cámaras que se anuncian en la red (ONVIF), con aviso grave si una cámara es accesible desde internet

### Apps
- apps con accesibilidad activa
- administradores del dispositivo
- apps que leen las notificaciones o los SMS
- apps instaladas fuera de las tiendas y apps muy antiguas
- la gravedad sube si una app con permisos peligrosos se instaló fuera de las tiendas
- navegadores y Android System WebView por actualizar, comparados con la última versión estable de Chrome, Edge, Firefox y Brave
- **micrófono, cámara y ubicación**: qué apps pueden usarlos, destacando la ubicación «siempre», con un botón para gestionar los permisos de cada app

### Identidad
- correo en filtraciones de datos (XposedOrNot y LeakCheck)
- contraseñas robadas con Have I Been Pwned: solo salen del teléfono los 5 primeros caracteres de la huella SHA-1 (k-anonimato)
- para los servicios afectados por una filtración, el enlace a la guía para activar la **verificación en dos pasos** ([2fa.directory](https://2fa.directory))
- robustez de la contraseña estimada con zxcvbn (palabras comunes, nombres, fechas, secuencias, filas del teclado) con el tiempo para adivinarla
- **número de teléfono** en filtraciones de datos, como en la versión de escritorio: con una clave de LeakCheck (opcional, guardada solo en el teléfono) la comprobación es automática; siempre consejos contra el SIM swapping y el smishing

### Herramientas
- **«Me han estafado: ¿qué hago?»**: guía sin conexión con los pasos inmediatos para tarjeta, transferencia, cuenta robada, app instalada o control remoto, SIM bloqueada, y cómo denunciar
- comprobación de enlaces sospechosos, también con **Compartir** desde WhatsApp, SMS, correo o navegador: marcas imitadas, nombres parecidos, letras de otros alfabetos, direcciones IP, «@» en el enlace, enlaces acortados, edad del dominio (RDAP) y listas de phishing. El sitio nunca se abre
- análisis de **mensajes** sospechosos (SMS, correo, chat), también con **Compartir**: frases típicas de estafa en cinco idiomas (prisa, cuenta bloqueada, códigos, paquetes, premios, «Hola mamá», control remoto, falsos organismos) y comprobación de los enlaces, números e IBAN que contienen
- lectura de **códigos QR** desde una foto o captura (también con **Compartir**): enlaces, redes Wi-Fi, pagos SEPA, números, SMS y criptomonedas
- comprobación de **números de teléfono**: país, números de tarificación especial, redes satelitales y prefijos de las llamadas «de un tono» (wangiri)
- comprobación del **IBAN** antes de una transferencia: dígitos de control, longitud, país y banco (ABI) en los IBAN italianos
- huella **SHA-256** (y SHA-1, MD5) de un archivo para compararla con la publicada; en los **APK** nombre del paquete, firma, permisos usados por los troyanos bancarios y comparación con la app instalada
- generador de contraseñas y frases de paso (lista EFF)
- busca fotos con ubicación GPS en la Galería y quita solo las coordenadas
- comprobación del **remitente de un correo sospechoso**, como en la versión de escritorio: imitaciones de bancos, correos, mensajerías y organismos (letras cambiadas, otros alfabetos, errores tipográficos, marca dentro de un dominio no oficial), nombres visibles engañosos, buzones gratuitos que se hacen pasar por empresas; en línea, dominio existente, MX, SPF y DMARC (DNS cifrado de Cloudflare), fecha de registro (RDAP), direcciones desechables y denuncias en StopForumSpam
- **prueba de velocidad** con los servidores de Cloudflare: latencia, jitter, descarga y subida
- **informe de seguridad** para compartir desde el Resumen, en texto plano o PDF
- comprobación del **dominio de correo** (SPF, DKIM, DMARC, MX y DNSSEC): quien tiene un correo con su propio dominio ve si alguien puede enviar correos falsos en su nombre
- **accesos directos** manteniendo pulsado el icono (comprobar un enlace, leer un código QR, comprobar un mensaje) y el panel **Comprobar con BoxSentry** en los ajustes rápidos
- **evolución de la puntuación** en el Resumen, **widget** para la pantalla de inicio (puntuación y comprobación rápida de enlaces, QR y mensajes) y **tema** oscuro, claro o como el sistema

## Instalación

Descarga `BoxSentry-…-android.apk` de las [Releases](https://github.com/marcogiannini/boxsentry-android/releases) y ábrelo en el teléfono (Android 8.0 o posterior). El archivo `SHA256SUMS` permite verificar la descarga.

La app también se publicará en **F-Droid**.

## Comprobación automática

En Acerca de → Comprobación automática, BoxSentry puede comprobar el teléfono cada día en segundo plano (solo con conexión y batería no baja). Repite las comprobaciones del teléfono y las apps y busca en nuevas filtraciones los correos que elegiste en la pestaña Identidad; solo te avisa cuando hay algo nuevo. Los correos se guardan solo en el teléfono.

## Actualizaciones

Al iniciar, BoxSentry comprueba en GitHub si hay una versión nueva y la muestra en el Resumen con las novedades. El botón **Descargar** abre la descarga del APK en el navegador: la app no descarga ni instala APK por sí sola y no pide permiso para instalar apps. La comprobación se desactiva en Acerca de → Actualizaciones. Si la app se instaló desde una tienda (F-Droid, Google Play…), las actualizaciones siguen llegando de la tienda.

Las novedades de cada versión están en el [CHANGELOG](CHANGELOG.md).

## Permisos

- **Roles del sistema** (app para enlaces, filtro de llamadas): solo si los activas desde el Resumen; se quitan en Ajustes → Apps → Apps predeterminadas
- **Internet y estado de la red**: para las comprobaciones de red y los servicios en línea
- **Lista de apps instaladas** (`QUERY_ALL_PACKAGES`): para encontrar apps con permisos peligrosos
- **Fotos y ubicación de las fotos**: solo se pide al usar la búsqueda de fotos con GPS
- **Notificaciones**: solo si activas la comprobación automática

## Privacidad

Sin cuentas, sin publicidad, sin estadísticas de uso. Las comprobaciones del teléfono, las apps, los mensajes, los códigos QR, los números, los IBAN y los archivos se quedan en el teléfono; de los mensajes y los códigos QR solo se comprueban los enlaces. Solo contactan servicios externos la búsqueda del correo, la comprobación de la contraseña (solo el inicio de la huella), la de enlaces y, en Wi-Fi sin VPN, la de puertos en tu IP pública. La comprobación del remitente usa el DNS cifrado de Cloudflare, RDAP, la lista de direcciones desechables y StopForumSpam; la comprobación de la red pregunta el operador a Team Cymru; la prueba de velocidad usa los servidores de Cloudflare. Si está activado, al iniciar BoxSentry pregunta a GitHub cuál es la última versión. La comprobación del dominio de correo usa el DNS cifrado de Cloudflare; la de navegadores pregunta las últimas versiones a Google, Mozilla y GitHub; el router y las cámaras se buscan solo en la Wi-Fi de casa. Con la comprobación automática, los correos elegidos se quedan en el teléfono y se buscan una vez al día en las filtraciones.

## Compilar desde el código

Se necesitan JDK 17 y el Android SDK (plataforma 35).

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## Firma del APK

Las releases las firma la GitHub Action con una clave guardada en los secretos del repositorio: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`. Sin ellos el APK se firma con una clave de depuración y no se publica la release. Guarda una copia de la clave: sin la misma clave Android no permite actualizar la app instalada.

## Nuevas versiones

Cambia `versionName` y `versionCode` en `app/build.gradle.kts` y añade las notas en `.github/release-notes/vX.Y.Z.md`: la GitHub Action crea la etiqueta y la release. Después `python3 tools/gen_changelog.py` actualiza el CHANGELOG y `python3 tools/gen_fastlane.py` los metadatos para F-Droid (en `fastlane/`).

## Créditos

Servicios usados: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La lista de palabras es la [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). Remitente: StopForumSpam, [disposable-email-domains](https://github.com/disposable-email-domains/disposable-email-domains), DNS-over-HTTPS de Cloudflare. Red: Team Cymru. Verificación en dos pasos: [2fa.directory](https://2fa.directory). Prueba de velocidad: Cloudflare. Los códigos QR se leen con [ZXing](https://github.com/zxing/zxing) (Apache 2.0). Robustez de contraseñas: [zxcvbn4j](https://github.com/nulab/zxcvbn4j) (MIT). Versiones de navegadores: Google, Mozilla, GitHub.

## Apoya BoxSentry

BoxSentry es gratuito, de código abierto y sin publicidad ni rastreo. Si te resulta útil, puedes invitarme a un café en Ko-fi: ayuda a mantener la app y a añadir nuevas comprobaciones.

<a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a>

## Advertencias

BoxSentry hace comprobaciones básicas y da consejos: no es un antivirus y no garantiza que el teléfono sea seguro.

## Licencia

[MIT](LICENSE) © Marco Giannini
