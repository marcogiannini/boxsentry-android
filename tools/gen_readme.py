import os
LANGS = [("it","README.md","Italiano"),("en","README.en.md","English"),("es","README.es.md","Español"),("fr","README.fr.md","Français"),("de","README.de.md","Deutsch")]
T = {
"it": dict(
 tagline="**Controllo di sicurezza e privacy per Android**, app nativa in Kotlin e Jetpack Compose. Un progetto di [Marco's Box](https://www.marcosbox.com). È la versione per telefono di [BoxSentry per computer](https://github.com/marcogiannini/boxsentry).",
 intro="BoxSentry controlla il telefono in cinque schede: **Panoramica**, **Telefono** (con la rete), **App**, **Identità** e **Strumenti**. Per ogni problema spiega **come risolverlo** e non modifica mai nulla da solo.",
 langs="**Lingue:** italiano, inglese, francese, tedesco e spagnolo. L'app usa la lingua di Android; da Android 13 si può scegliere anche solo per BoxSentry in Impostazioni → App → BoxSentry → Lingua.",
 what="Cosa controlla",
 phone="Telefono", phone_items=["data delle patch di sicurezza e versione di Android ancora supportata","blocco schermo e cifratura della memoria","debug USB e opzioni sviluppatore","telefoni con i permessi di root"],
 net="Rete", net_items=["Wi-Fi aperta o con protezione WEP","DNS privato e VPN","DNS che falsifica le risposte (nomi con indirizzi fissi risolti in modo diverso)","porte aperte e vulnerabilità note sul tuo IP pubblico con Shodan InternetDB (solo in Wi-Fi senza VPN)"],
 apps="App", apps_items=["app con l'accessibilità attiva (il permesso preferito dai virus bancari)","amministratori del dispositivo","app che leggono le notifiche o gli SMS","app installate fuori dagli store e app molto vecchie (targetSdk sotto 28)","la gravità sale se un'app con permessi pericolosi è stata installata fuori dagli store"],
 ident="Identità", ident_items=["email nei furti di dati (XposedOrNot e LeakCheck)","password già rubate con Have I Been Pwned: dal telefono escono solo i primi 5 caratteri dell'impronta SHA-1 (k-anonimato)"],
 tools="Strumenti", tools_items=["controllo dei link sospetti, anche con **Condividi** da WhatsApp, SMS, email o browser: marchi imitati (Poste, banche, corrieri…), nomi quasi uguali, lettere di altri alfabeti, indirizzi IP, «@» nel link, link accorciati, età del dominio (RDAP) e liste di phishing (OpenPhish, Phishing Army). Il sito non viene mai aperto","analisi dei **messaggi** sospetti (SMS, email, chat), anche con **Condividi**: frasi tipiche delle truffe in cinque lingue (fretta, conto bloccato, codici, pacchi, premi, «Ciao mamma», controllo remoto, finti enti) e controllo di link, numeri e IBAN contenuti","lettura dei **QR code** da foto o screenshot (anche con **Condividi**): link, reti Wi-Fi, pagamenti SEPA, numeri, SMS e criptovalute","controllo dei **numeri di telefono**: Paese, numeri a pagamento, reti satellitari e prefissi delle chiamate «a squillo» (wangiri)","controllo degli **IBAN** prima di un bonifico: cifre di controllo, lunghezza, Paese e banca (ABI) per gli IBAN italiani","impronta **SHA-256** (e SHA-1, MD5) di un file da confrontare con quella pubblicata; per gli **APK** nome del pacchetto, firma, poteri usati dai virus bancari e confronto con l'app già installata","generatore di password e passphrase (lista EFF)","ricerca delle foto con la posizione GPS nella Galleria e rimozione delle sole coordinate"],
 install="Installazione", install_text="Scarica `BoxSentry-…-android.apk` dalle [Release](https://github.com/marcogiannini/boxsentry-android/releases) e aprilo sul telefono (Android 8.0 o successivo). Android chiederà di consentire l'installazione da quell'app (browser o file manager). Il file `SHA256SUMS` permette di verificare il download.\n\nL'app sarà pubblicata anche su **F-Droid**.",
 update="Aggiornamenti", update_text="All'avvio BoxSentry controlla su GitHub se c'è una versione nuova e la mostra nella Panoramica. Con un tocco scarica l'APK, ne verifica l'impronta con `SHA256SUMS` e controlla che sia firmato con la stessa chiave dell'app installata, poi lo passa all'installatore di Android, che chiede conferma. Il controllo si disattiva in Informazioni → Aggiornamenti. Se l'app è stata installata da uno store (F-Droid, Google Play…), gli aggiornamenti restano allo store.",
 perms="Permessi", perms_items=["**Internet e stato della rete**: per i controlli della rete e dei servizi online","**Elenco delle app installate** (`QUERY_ALL_PACKAGES`): per trovare le app con permessi pericolosi","**Foto e posizione nelle foto**: chiesto solo quando usi la ricerca delle foto con GPS","**Installare app** (`REQUEST_INSTALL_PACKAGES`): solo per installare gli aggiornamenti di BoxSentry scaricati da GitHub, sempre con la tua conferma"],
 privacy="Privacy", privacy_text="Nessun account, nessuna pubblicità, nessuna statistica d'uso. I controlli del telefono, delle app, dei messaggi, dei QR code, dei numeri, degli IBAN e dei file restano sul telefono; dei messaggi e dei QR code vengono controllati solo i link. Contattano servizi esterni solo la ricerca dell'email, il controllo della password (solo l'inizio dell'impronta), il controllo dei link e, in Wi-Fi senza VPN, il controllo delle porte sul tuo IP pubblico (ipify e Shodan InternetDB). Se è attivo, all'avvio BoxSentry chiede a GitHub qual è l'ultima versione.",
 build="Compilare dal codice", build_text="Servono JDK 17 e l'Android SDK (piattaforma 35).",
 sign="Firma dell'APK", sign_text="Le release sono firmate dalla GitHub Action con una chiave conservata nei segreti del repository: `ANDROID_KEYSTORE_BASE64` (il file `.jks` in base64), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD`. Senza questi segreti l'APK viene firmato con una chiave di debug e la release non viene pubblicata. La chiave va conservata con un backup: senza la stessa chiave Android non permette di aggiornare l'app già installata.",
 release="Nuove versioni", release_text="Basta cambiare `versionName` e `versionCode` in `app/build.gradle.kts` e aggiungere le note in `.github/release-notes/vX.Y.Z.md`: la GitHub Action crea il tag e la release.",
 credits="Riconoscimenti", credits_text="Servizi usati: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La lista di parole per le passphrase è la [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). I QR code sono letti con [ZXing](https://github.com/zxing/zxing) (Apache 2.0).",
 disc="Avvertenze", disc_text="BoxSentry fa controlli di base e dà consigli: non è un antivirus e non garantisce che il telefono sia sicuro.",
 lic="Licenza", lic_text="[MIT](LICENSE) © Marco Giannini",
),
"en": dict(
 tagline="**Security and privacy checker for Android**, a native app in Kotlin and Jetpack Compose. A [Marco's Box](https://www.marcosbox.com) project. It's the phone version of [BoxSentry for computers](https://github.com/marcogiannini/boxsentry).",
 intro="BoxSentry checks the phone in five tabs: **Overview**, **Phone** (including the network), **Apps**, **Identity** and **Tools**. For every problem it explains **how to fix it** and never changes anything on its own.",
 langs="**Languages:** Italian, English, French, German and Spanish. The app follows the Android language; from Android 13 you can pick one just for BoxSentry in Settings → Apps → BoxSentry → Language.",
 what="What it checks",
 phone="Phone", phone_items=["security patch date and whether the Android version is still supported","screen lock and storage encryption","USB debugging and developer options","rooted phones"],
 net="Network", net_items=["open or WEP Wi-Fi","Private DNS and VPN","DNS that forges answers (names with fixed addresses resolved differently)","open ports and known vulnerabilities on your public IP via Shodan InternetDB (Wi-Fi without VPN only)"],
 apps="Apps", apps_items=["apps with accessibility turned on (the favourite permission of banking trojans)","device admins","apps that read notifications or SMS","apps installed outside the stores and very old apps (targetSdk below 28)","severity goes up when an app with dangerous permissions was installed outside the stores"],
 ident="Identity", ident_items=["email in data breaches (XposedOrNot and LeakCheck)","stolen passwords via Have I Been Pwned: only the first 5 characters of the SHA-1 hash leave the phone (k-anonymity)"],
 tools="Tools", tools_items=["suspicious link check, also via **Share** from WhatsApp, SMS, email or the browser: imitated brands, look-alike names, letters from other alphabets, IP addresses, «@» in the link, shortened links, domain age (RDAP) and phishing lists (OpenPhish, Phishing Army). The site is never opened","**message** check for suspicious texts, emails and chats, also via **Share**: typical scam phrases in five languages (urgency, blocked account, codes, parcels, prizes, «Hi Mum», remote control, fake authorities) plus a check of the links, numbers and IBANs they contain","**QR code** reading from a photo or screenshot (also via **Share**): links, Wi-Fi networks, SEPA payments, numbers, SMS and cryptocurrencies","**phone number** check: country, premium-rate numbers, satellite networks and the codes used by «one-ring» (wangiri) calls","**IBAN** check before a transfer: check digits, length, country and bank (ABI) for Italian IBANs","**SHA-256** fingerprint (plus SHA-1, MD5) of a file to compare with the published one; for **APKs** package name, signature, powers used by banking trojans and comparison with the installed app","password and passphrase generator (EFF list)","finds photos with GPS location in the Gallery and removes only the coordinates"],
 install="Installation", install_text="Download `BoxSentry-…-android.apk` from [Releases](https://github.com/marcogiannini/boxsentry-android/releases) and open it on the phone (Android 8.0 or later). Android will ask you to allow installs from that app (browser or file manager). The `SHA256SUMS` file lets you verify the download.\n\nThe app will also be published on **F-Droid**.",
 update="Updates", update_text="At startup BoxSentry checks GitHub for a new version and shows it in the Overview. One tap downloads the APK, verifies its fingerprint against `SHA256SUMS` and checks that it's signed with the same key as the installed app, then hands it to the Android installer, which asks for confirmation. The check can be turned off in About → Updates. If the app was installed from a store (F-Droid, Google Play…), updates stay with the store.",
 perms="Permissions", perms_items=["**Internet and network state**: for the network checks and online services","**List of installed apps** (`QUERY_ALL_PACKAGES`): to find apps with dangerous permissions","**Photos and photo location**: requested only when you use the GPS photo search","**Install apps** (`REQUEST_INSTALL_PACKAGES`): only to install BoxSentry updates downloaded from GitHub, always with your confirmation"],
 privacy="Privacy", privacy_text="No accounts, no ads, no usage statistics. The checks of the phone, apps, messages, QR codes, numbers, IBANs and files stay on the phone; for messages and QR codes only the links are checked online. Only these contact outside services: the email search, the password check (only the start of the hash), the link check and, on Wi-Fi without VPN, the check of ports on your public IP (ipify and Shodan InternetDB). If enabled, at startup BoxSentry asks GitHub for the latest version.",
 build="Building from source", build_text="You need JDK 17 and the Android SDK (platform 35).",
 sign="APK signing", sign_text="Releases are signed by the GitHub Action with a key kept in the repository secrets: `ANDROID_KEYSTORE_BASE64` (the `.jks` file in base64), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`. Without these secrets the APK is signed with a debug key and no release is published. Keep a backup of the key: without the same key Android won't let you update the installed app.",
 release="New versions", release_text="Change `versionName` and `versionCode` in `app/build.gradle.kts` and add the notes in `.github/release-notes/vX.Y.Z.md`: the GitHub Action creates the tag and the release.",
 credits="Credits", credits_text="Services used: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. The passphrase word list is the [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). QR codes are read with [ZXing](https://github.com/zxing/zxing) (Apache 2.0).",
 disc="Disclaimer", disc_text="BoxSentry runs basic checks and gives advice: it is not an antivirus and does not guarantee that the phone is safe.",
 lic="Licence", lic_text="[MIT](LICENSE) © Marco Giannini",
),
"es": dict(
 tagline="**Comprobador de seguridad y privacidad para Android**, app nativa en Kotlin y Jetpack Compose. Un proyecto de [Marco's Box](https://www.marcosbox.com). Es la versión para móvil de [BoxSentry para ordenador](https://github.com/marcogiannini/boxsentry).",
 intro="BoxSentry comprueba el teléfono en cinco pestañas: **Resumen**, **Teléfono** (con la red), **Apps**, **Identidad** y **Herramientas**. Para cada problema explica **cómo resolverlo** y nunca cambia nada por su cuenta.",
 langs="**Idiomas:** italiano, inglés, francés, alemán y español. La app usa el idioma de Android; desde Android 13 se puede elegir solo para BoxSentry en Ajustes → Apps → BoxSentry → Idioma.",
 what="Qué comprueba",
 phone="Teléfono", phone_items=["fecha de los parches de seguridad y versión de Android aún soportada","bloqueo de pantalla y cifrado del almacenamiento","depuración USB y opciones de desarrollador","teléfonos con root"],
 net="Red", net_items=["Wi-Fi abierta o con WEP","DNS privado y VPN","DNS que falsifica las respuestas","puertos abiertos y vulnerabilidades conocidas en tu IP pública con Shodan InternetDB (solo en Wi-Fi sin VPN)"],
 apps="Apps", apps_items=["apps con accesibilidad activa","administradores del dispositivo","apps que leen las notificaciones o los SMS","apps instaladas fuera de las tiendas y apps muy antiguas","la gravedad sube si una app con permisos peligrosos se instaló fuera de las tiendas"],
 ident="Identidad", ident_items=["correo en filtraciones de datos (XposedOrNot y LeakCheck)","contraseñas robadas con Have I Been Pwned: solo salen del teléfono los 5 primeros caracteres de la huella SHA-1 (k-anonimato)"],
 tools="Herramientas", tools_items=["comprobación de enlaces sospechosos, también con **Compartir** desde WhatsApp, SMS, correo o navegador: marcas imitadas, nombres parecidos, letras de otros alfabetos, direcciones IP, «@» en el enlace, enlaces acortados, edad del dominio (RDAP) y listas de phishing. El sitio nunca se abre","análisis de **mensajes** sospechosos (SMS, correo, chat), también con **Compartir**: frases típicas de estafa en cinco idiomas (prisa, cuenta bloqueada, códigos, paquetes, premios, «Hola mamá», control remoto, falsos organismos) y comprobación de los enlaces, números e IBAN que contienen","lectura de **códigos QR** desde una foto o captura (también con **Compartir**): enlaces, redes Wi-Fi, pagos SEPA, números, SMS y criptomonedas","comprobación de **números de teléfono**: país, números de tarificación especial, redes satelitales y prefijos de las llamadas «de un tono» (wangiri)","comprobación del **IBAN** antes de una transferencia: dígitos de control, longitud, país y banco (ABI) en los IBAN italianos","huella **SHA-256** (y SHA-1, MD5) de un archivo para compararla con la publicada; en los **APK** nombre del paquete, firma, permisos usados por los troyanos bancarios y comparación con la app instalada","generador de contraseñas y frases de paso (lista EFF)","busca fotos con ubicación GPS en la Galería y quita solo las coordenadas"],
 install="Instalación", install_text="Descarga `BoxSentry-…-android.apk` de las [Releases](https://github.com/marcogiannini/boxsentry-android/releases) y ábrelo en el teléfono (Android 8.0 o posterior). El archivo `SHA256SUMS` permite verificar la descarga.\n\nLa app también se publicará en **F-Droid**.",
 update="Actualizaciones", update_text="Al iniciar, BoxSentry comprueba en GitHub si hay una versión nueva y la muestra en el Resumen. Con un toque descarga el APK, verifica su huella con `SHA256SUMS` y comprueba que esté firmado con la misma clave que la app instalada; luego lo pasa al instalador de Android, que pide confirmación. La comprobación se desactiva en Acerca de → Actualizaciones. Si la app se instaló desde una tienda (F-Droid, Google Play…), las actualizaciones siguen llegando de la tienda.",
 perms="Permisos", perms_items=["**Internet y estado de la red**: para las comprobaciones de red y los servicios en línea","**Lista de apps instaladas** (`QUERY_ALL_PACKAGES`): para encontrar apps con permisos peligrosos","**Fotos y ubicación de las fotos**: solo se pide al usar la búsqueda de fotos con GPS","**Instalar apps** (`REQUEST_INSTALL_PACKAGES`): solo para instalar las actualizaciones de BoxSentry descargadas de GitHub, siempre con tu confirmación"],
 privacy="Privacidad", privacy_text="Sin cuentas, sin publicidad, sin estadísticas de uso. Las comprobaciones del teléfono, las apps, los mensajes, los códigos QR, los números, los IBAN y los archivos se quedan en el teléfono; de los mensajes y los códigos QR solo se comprueban los enlaces. Solo contactan servicios externos la búsqueda del correo, la comprobación de la contraseña (solo el inicio de la huella), la de enlaces y, en Wi-Fi sin VPN, la de puertos en tu IP pública. Si está activado, al iniciar BoxSentry pregunta a GitHub cuál es la última versión.",
 build="Compilar desde el código", build_text="Se necesitan JDK 17 y el Android SDK (plataforma 35).",
 sign="Firma del APK", sign_text="Las releases las firma la GitHub Action con una clave guardada en los secretos del repositorio: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`. Sin ellos el APK se firma con una clave de depuración y no se publica la release. Guarda una copia de la clave: sin la misma clave Android no permite actualizar la app instalada.",
 release="Nuevas versiones", release_text="Cambia `versionName` y `versionCode` en `app/build.gradle.kts` y añade las notas en `.github/release-notes/vX.Y.Z.md`: la GitHub Action crea la etiqueta y la release.",
 credits="Créditos", credits_text="Servicios usados: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La lista de palabras es la [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). Los códigos QR se leen con [ZXing](https://github.com/zxing/zxing) (Apache 2.0).",
 disc="Advertencias", disc_text="BoxSentry hace comprobaciones básicas y da consejos: no es un antivirus y no garantiza que el teléfono sea seguro.",
 lic="Licencia", lic_text="[MIT](LICENSE) © Marco Giannini",
),
"fr": dict(
 tagline="**Vérification de sécurité et de confidentialité pour Android**, appli native en Kotlin et Jetpack Compose. Un projet de [Marco's Box](https://www.marcosbox.com). C'est la version téléphone de [BoxSentry pour ordinateur](https://github.com/marcogiannini/boxsentry).",
 intro="BoxSentry vérifie le téléphone en cinq onglets : **Aperçu**, **Téléphone** (avec le réseau), **Applis**, **Identité** et **Outils**. Pour chaque problème il explique **comment le résoudre** et ne modifie jamais rien tout seul.",
 langs="**Langues :** italien, anglais, français, allemand et espagnol. L'appli suit la langue d'Android ; depuis Android 13 on peut la choisir pour BoxSentry seul dans Paramètres → Applis → BoxSentry → Langue.",
 what="Ce qu'il vérifie",
 phone="Téléphone", phone_items=["date des correctifs de sécurité et version d'Android encore suivie","verrouillage de l'écran et chiffrement du stockage","débogage USB et options pour les développeurs","téléphones rootés"],
 net="Réseau", net_items=["Wi-Fi ouvert ou en WEP","DNS privé et VPN","DNS qui falsifie les réponses","ports ouverts et vulnérabilités connues sur votre IP publique via Shodan InternetDB (Wi-Fi sans VPN uniquement)"],
 apps="Applis", apps_items=["applis avec l'accessibilité activée","administrateurs de l'appareil","applis qui lisent les notifications ou les SMS","applis installées hors des stores et applis très anciennes","la gravité augmente si une appli aux autorisations dangereuses vient d'hors des stores"],
 ident="Identité", ident_items=["e-mail dans les fuites de données (XposedOrNot et LeakCheck)","mots de passe volés via Have I Been Pwned : seuls les 5 premiers caractères de l'empreinte SHA-1 quittent le téléphone (k-anonymat)"],
 tools="Outils", tools_items=["vérification des liens suspects, aussi via **Partager** depuis WhatsApp, SMS, e-mail ou navigateur : marques imitées, noms ressemblants, lettres d'autres alphabets, adresses IP, « @ » dans le lien, liens raccourcis, âge du domaine (RDAP) et listes de phishing. Le site n'est jamais ouvert","analyse des **messages** suspects (SMS, e-mail, messagerie), aussi via **Partager** : phrases typiques des arnaques en cinq langues (urgence, compte bloqué, codes, colis, prix, « Coucou maman », contrôle à distance, faux organismes) et vérification des liens, numéros et IBAN qu'ils contiennent","lecture des **QR codes** depuis une photo ou une capture (aussi via **Partager**) : liens, réseaux Wi-Fi, paiements SEPA, numéros, SMS et cryptomonnaies","vérification des **numéros de téléphone** : pays, numéros surtaxés, réseaux satellites et indicatifs des appels « à une sonnerie » (wangiri)","vérification des **IBAN** avant un virement : chiffres de contrôle, longueur, pays et banque (ABI) pour les IBAN italiens","empreinte **SHA-256** (et SHA-1, MD5) d'un fichier à comparer avec celle publiée ; pour les **APK**, nom du paquet, signature, pouvoirs utilisés par les chevaux de Troie bancaires et comparaison avec l'appli installée","générateur de mots de passe et de phrases de passe (liste EFF)","recherche des photos avec position GPS dans la Galerie et suppression des seules coordonnées"],
 install="Installation", install_text="Téléchargez `BoxSentry-…-android.apk` depuis les [Releases](https://github.com/marcogiannini/boxsentry-android/releases) et ouvrez-le sur le téléphone (Android 8.0 ou plus récent). Le fichier `SHA256SUMS` permet de vérifier le téléchargement.\n\nL'appli sera aussi publiée sur **F-Droid**.",
 update="Mises à jour", update_text="Au démarrage, BoxSentry vérifie sur GitHub s'il existe une nouvelle version et l'affiche dans l'Aperçu. D'un toucher, il télécharge l'APK, vérifie son empreinte avec `SHA256SUMS` et contrôle qu'il est signé avec la même clé que l'appli installée, puis le confie à l'installateur d'Android, qui demande confirmation. La vérification se désactive dans À propos → Mises à jour. Si l'appli a été installée depuis un store (F-Droid, Google Play…), les mises à jour restent gérées par le store.",
 perms="Autorisations", perms_items=["**Internet et état du réseau** : pour les vérifications réseau et les services en ligne","**Liste des applis installées** (`QUERY_ALL_PACKAGES`) : pour trouver les applis aux autorisations dangereuses","**Photos et position des photos** : demandé seulement pour la recherche des photos GPS","**Installer des applis** (`REQUEST_INSTALL_PACKAGES`) : uniquement pour installer les mises à jour de BoxSentry téléchargées depuis GitHub, toujours avec votre confirmation"],
 privacy="Confidentialité", privacy_text="Aucun compte, aucune publicité, aucune statistique d'utilisation. Les vérifications du téléphone, des applis, des messages, des QR codes, des numéros, des IBAN et des fichiers restent sur le téléphone ; pour les messages et les QR codes, seuls les liens sont vérifiés en ligne. Seuls contactent des services externes la recherche d'e-mail, la vérification du mot de passe (début de l'empreinte seulement), celle des liens et, en Wi-Fi sans VPN, celle des ports de votre IP publique. Si l'option est active, au démarrage BoxSentry demande à GitHub la dernière version.",
 build="Compiler depuis le code", build_text="Il faut le JDK 17 et l'Android SDK (plateforme 35).",
 sign="Signature de l'APK", sign_text="Les releases sont signées par la GitHub Action avec une clé conservée dans les secrets du dépôt : `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` et `ANDROID_KEY_PASSWORD`. Sans eux l'APK est signé avec une clé de débogage et aucune release n'est publiée. Gardez une sauvegarde de la clé : sans la même clé, Android refuse de mettre à jour l'appli installée.",
 release="Nouvelles versions", release_text="Modifiez `versionName` et `versionCode` dans `app/build.gradle.kts` et ajoutez les notes dans `.github/release-notes/vX.Y.Z.md` : la GitHub Action crée le tag et la release.",
 credits="Remerciements", credits_text="Services utilisés : XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La liste de mots est l'[EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). Les QR codes sont lus avec [ZXing](https://github.com/zxing/zxing) (Apache 2.0).",
 disc="Avertissement", disc_text="BoxSentry effectue des vérifications de base et donne des conseils : ce n'est pas un antivirus et il ne garantit pas que le téléphone soit sûr.",
 lic="Licence", lic_text="[MIT](LICENSE) © Marco Giannini",
),
"de": dict(
 tagline="**Sicherheits- und Datenschutzprüfung für Android**, native App in Kotlin und Jetpack Compose. Ein Projekt von [Marco's Box](https://www.marcosbox.com). Es ist die Telefonversion von [BoxSentry für Computer](https://github.com/marcogiannini/boxsentry).",
 intro="BoxSentry prüft das Telefon in fünf Tabs: **Übersicht**, **Telefon** (mit Netzwerk), **Apps**, **Identität** und **Werkzeuge**. Zu jedem Problem erklärt es, **wie man es behebt**, und ändert nie selbst etwas.",
 langs="**Sprachen:** Italienisch, Englisch, Französisch, Deutsch und Spanisch. Die App folgt der Android-Sprache; ab Android 13 lässt sie sich nur für BoxSentry unter Einstellungen → Apps → BoxSentry → Sprache wählen.",
 what="Was geprüft wird",
 phone="Telefon", phone_items=["Datum der Sicherheitspatches und ob die Android-Version noch unterstützt wird","Displaysperre und Speicherverschlüsselung","USB-Debugging und Entwickleroptionen","gerootete Telefone"],
 net="Netzwerk", net_items=["offenes WLAN oder WEP","privates DNS und VPN","DNS, das Antworten fälscht","offene Ports und bekannte Schwachstellen deiner öffentlichen IP über Shodan InternetDB (nur im WLAN ohne VPN)"],
 apps="Apps", apps_items=["Apps mit aktivierter Bedienungshilfe","Geräteadministratoren","Apps, die Benachrichtigungen oder SMS lesen","außerhalb der Stores installierte und sehr alte Apps","die Schwere steigt, wenn eine App mit gefährlichen Berechtigungen nicht aus einem Store stammt"],
 ident="Identität", ident_items=["E-Mail in Datenlecks (XposedOrNot und LeakCheck)","gestohlene Passwörter über Have I Been Pwned: nur die ersten 5 Zeichen des SHA-1-Hashes verlassen das Telefon (k-Anonymität)"],
 tools="Werkzeuge", tools_items=["Prüfung verdächtiger Links, auch über **Teilen** aus WhatsApp, SMS, E-Mail oder Browser: nachgeahmte Marken, ähnliche Namen, Buchstaben anderer Alphabete, IP-Adressen, „@“ im Link, gekürzte Links, Alter der Domain (RDAP) und Phishing-Listen. Die Seite wird nie geöffnet","Prüfung verdächtiger **Nachrichten** (SMS, E-Mail, Chat), auch über **Teilen**: typische Betrugsformulierungen in fünf Sprachen (Zeitdruck, gesperrtes Konto, Codes, Pakete, Gewinne, „Hallo Mama“, Fernsteuerung, falsche Behörden) und Prüfung der enthaltenen Links, Nummern und IBANs","Lesen von **QR-Codes** aus Foto oder Screenshot (auch über **Teilen**): Links, WLANs, SEPA-Zahlungen, Nummern, SMS und Kryptowährungen","Prüfung von **Telefonnummern**: Land, Premium-Nummern, Satellitennetze und Vorwahlen von „Ping-Anrufen“ (Wangiri)","Prüfung von **IBANs** vor einer Überweisung: Prüfziffern, Länge, Land und Bank (ABI) bei italienischen IBANs","**SHA-256**-Fingerabdruck (und SHA-1, MD5) einer Datei zum Vergleich mit dem veröffentlichten; bei **APKs** Paketname, Signatur, Rechte von Banking-Trojanern und Vergleich mit der installierten App","Passwort- und Passphrase-Generator (EFF-Liste)","sucht Fotos mit GPS-Standort in der Galerie und entfernt nur die Koordinaten"],
 install="Installation", install_text="Lade `BoxSentry-…-android.apk` aus den [Releases](https://github.com/marcogiannini/boxsentry-android/releases) herunter und öffne sie auf dem Telefon (Android 8.0 oder neuer). Mit der Datei `SHA256SUMS` lässt sich der Download prüfen.\n\nDie App wird auch auf **F-Droid** veröffentlicht.",
 update="Updates", update_text="Beim Start prüft BoxSentry auf GitHub, ob es eine neue Version gibt, und zeigt sie in der Übersicht. Ein Tipp lädt die APK herunter, prüft ihren Fingerabdruck mit `SHA256SUMS` und ob sie mit demselben Schlüssel wie die installierte App signiert ist, und übergibt sie dann dem Android-Installer, der um Bestätigung bittet. Die Prüfung lässt sich unter Über → Updates abschalten. Wurde die App aus einem Store (F-Droid, Google Play…) installiert, bleiben die Updates beim Store.",
 perms="Berechtigungen", perms_items=["**Internet und Netzwerkstatus**: für die Netzwerkprüfungen und Online-Dienste","**Liste der installierten Apps** (`QUERY_ALL_PACKAGES`): um Apps mit gefährlichen Berechtigungen zu finden","**Fotos und Standort in Fotos**: nur bei der GPS-Fotosuche angefragt","**Apps installieren** (`REQUEST_INSTALL_PACKAGES`): nur zum Installieren von BoxSentry-Updates von GitHub, immer mit deiner Bestätigung"],
 privacy="Datenschutz", privacy_text="Keine Konten, keine Werbung, keine Nutzungsstatistiken. Die Prüfungen von Telefon, Apps, Nachrichten, QR-Codes, Nummern, IBANs und Dateien bleiben auf dem Telefon; bei Nachrichten und QR-Codes werden nur die Links online geprüft. Nur die E-Mail-Suche, die Passwortprüfung (nur der Anfang des Hashes), die Link-Prüfung und im WLAN ohne VPN die Port-Prüfung deiner öffentlichen IP kontaktieren externe Dienste. Wenn aktiviert, fragt BoxSentry beim Start bei GitHub nach der neuesten Version.",
 build="Aus dem Quellcode bauen", build_text="Benötigt werden JDK 17 und das Android SDK (Plattform 35).",
 sign="Signierung der APK", sign_text="Releases werden von der GitHub Action mit einem Schlüssel aus den Repository-Secrets signiert: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` und `ANDROID_KEY_PASSWORD`. Ohne sie wird die APK mit einem Debug-Schlüssel signiert und keine Release veröffentlicht. Bewahre eine Sicherung des Schlüssels auf: Ohne denselben Schlüssel lässt Android kein Update der installierten App zu.",
 release="Neue Versionen", release_text="Ändere `versionName` und `versionCode` in `app/build.gradle.kts` und lege die Notizen in `.github/release-notes/vX.Y.Z.md` an: Die GitHub Action erstellt Tag und Release.",
 credits="Danksagung", credits_text="Genutzte Dienste: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. Die Wortliste ist die [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). QR-Codes werden mit [ZXing](https://github.com/zxing/zxing) gelesen (Apache 2.0).",
 disc="Hinweis", disc_text="BoxSentry führt grundlegende Prüfungen durch und gibt Ratschläge: Es ist kein Virenscanner und garantiert nicht, dass das Telefon sicher ist.",
 lic="Lizenz", lic_text="[MIT](LICENSE) © Marco Giannini",
),
}
def nav(cur):
    return " · ".join(f"<b>{n}</b>" if c == cur else f'<a href="{f}">{n}</a>' for c, f, n in LANGS)
for code, fname, _ in LANGS:
    t = T[code]
    def sec(title, items): return f"### {title}\n" + "\n".join(f"- {i}" for i in items) + "\n"
    out = f'''<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry per Android</h1>

<p align="center">{nav(code)}</p>

{t["tagline"]}

{t["intro"]}

{t["langs"]}

## {t["what"]}

{sec(t["phone"], t["phone_items"])}
{sec(t["net"], t["net_items"])}
{sec(t["apps"], t["apps_items"])}
{sec(t["ident"], t["ident_items"])}
{sec(t["tools"], t["tools_items"])}
## {t["install"]}

{t["install_text"]}

## {t["update"]}

{t["update_text"]}

## {t["perms"]}

''' + "\n".join(f"- {i}" for i in t["perms_items"]) + f'''

## {t["privacy"]}

{t["privacy_text"]}

## {t["build"]}

{t["build_text"]}

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## {t["sign"]}

{t["sign_text"]}

## {t["release"]}

{t["release_text"]}

## {t["credits"]}

{t["credits_text"]}

## {t["disc"]}

{t["disc_text"]}

## {t["lic"]}

{t["lic_text"]}
'''
    if code != "it": out = out.replace("<h1 align=\"center\">BoxSentry per Android</h1>", "<h1 align=\"center\">BoxSentry for Android</h1>" if code=="en" else f"<h1 align=\"center\">BoxSentry Android</h1>")
    open(fname, "w").write(out)
