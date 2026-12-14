<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry per Android</h1>

<p align="center"><b>Italiano</b> · <a href="README.en.md">English</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a></p>

**Controllo di sicurezza e privacy per Android**, app nativa in Kotlin e Jetpack Compose. Un progetto di [Marco's Box](https://www.marcosbox.com). È la versione per telefono di [BoxSentry per computer](https://github.com/marcogiannini/boxsentry).

BoxSentry controlla il telefono in cinque schede: **Panoramica**, **Telefono** (con la rete), **App**, **Identità** e **Strumenti**. Per ogni problema spiega **come risolverlo** e non modifica mai nulla da solo.

**Lingue:** italiano, inglese, francese, tedesco e spagnolo. L'app usa la lingua di Android; da Android 13 si può scegliere anche solo per BoxSentry in Impostazioni → App → BoxSentry → Lingua.

## Cosa controlla

### Telefono
- data delle patch di sicurezza e versione di Android ancora supportata
- blocco schermo e cifratura della memoria
- debug USB e opzioni sviluppatore
- telefoni con i permessi di root

### Rete
- Wi-Fi aperta o con protezione WEP
- DNS privato e VPN
- DNS che falsifica le risposte (nomi con indirizzi fissi risolti in modo diverso)
- porte aperte e vulnerabilità note sul tuo IP pubblico con Shodan InternetDB (solo in Wi-Fi senza VPN)

### App
- app con l'accessibilità attiva (il permesso preferito dai virus bancari)
- amministratori del dispositivo
- app che leggono le notifiche o gli SMS
- app installate fuori dagli store e app molto vecchie (targetSdk sotto 28)
- la gravità sale se un'app con permessi pericolosi è stata installata fuori dagli store

### Identità
- email nei furti di dati (XposedOrNot e LeakCheck)
- password già rubate con Have I Been Pwned: dal telefono escono solo i primi 5 caratteri dell'impronta SHA-1 (k-anonimato)

### Strumenti
- controllo dei link sospetti, anche con **Condividi** da WhatsApp, SMS, email o browser: marchi imitati (Poste, banche, corrieri…), nomi quasi uguali, lettere di altri alfabeti, indirizzi IP, «@» nel link, link accorciati, età del dominio (RDAP) e liste di phishing (OpenPhish, Phishing Army). Il sito non viene mai aperto
- analisi dei **messaggi** sospetti (SMS, email, chat), anche con **Condividi**: frasi tipiche delle truffe in cinque lingue (fretta, conto bloccato, codici, pacchi, premi, «Ciao mamma», controllo remoto, finti enti) e controllo di link, numeri e IBAN contenuti
- lettura dei **QR code** da foto o screenshot (anche con **Condividi**): link, reti Wi-Fi, pagamenti SEPA, numeri, SMS e criptovalute
- controllo dei **numeri di telefono**: Paese, numeri a pagamento, reti satellitari e prefissi delle chiamate «a squillo» (wangiri)
- controllo degli **IBAN** prima di un bonifico: cifre di controllo, lunghezza, Paese e banca (ABI) per gli IBAN italiani
- impronta **SHA-256** (e SHA-1, MD5) di un file da confrontare con quella pubblicata; per gli **APK** nome del pacchetto, firma, poteri usati dai virus bancari e confronto con l'app già installata
- generatore di password e passphrase (lista EFF)
- ricerca delle foto con la posizione GPS nella Galleria e rimozione delle sole coordinate

## Installazione

Scarica `BoxSentry-…-android.apk` dalle [Release](https://github.com/marcogiannini/boxsentry-android/releases) e aprilo sul telefono (Android 8.0 o successivo). Android chiederà di consentire l'installazione da quell'app (browser o file manager). Il file `SHA256SUMS` permette di verificare il download.

L'app sarà pubblicata anche su **F-Droid**.

## Aggiornamenti

All'avvio BoxSentry controlla su GitHub se c'è una versione nuova e la mostra nella Panoramica. Con un tocco scarica l'APK, ne verifica l'impronta con `SHA256SUMS` e controlla che sia firmato con la stessa chiave dell'app installata, poi lo passa all'installatore di Android, che chiede conferma. Il controllo si disattiva in Informazioni → Aggiornamenti. Se l'app è stata installata da uno store (F-Droid, Google Play…), gli aggiornamenti restano allo store.

## Permessi

- **Internet e stato della rete**: per i controlli della rete e dei servizi online
- **Elenco delle app installate** (`QUERY_ALL_PACKAGES`): per trovare le app con permessi pericolosi
- **Foto e posizione nelle foto**: chiesto solo quando usi la ricerca delle foto con GPS
- **Installare app** (`REQUEST_INSTALL_PACKAGES`): solo per installare gli aggiornamenti di BoxSentry scaricati da GitHub, sempre con la tua conferma

## Privacy

Nessun account, nessuna pubblicità, nessuna statistica d'uso. I controlli del telefono, delle app, dei messaggi, dei QR code, dei numeri, degli IBAN e dei file restano sul telefono; dei messaggi e dei QR code vengono controllati solo i link. Contattano servizi esterni solo la ricerca dell'email, il controllo della password (solo l'inizio dell'impronta), il controllo dei link e, in Wi-Fi senza VPN, il controllo delle porte sul tuo IP pubblico (ipify e Shodan InternetDB). Se è attivo, all'avvio BoxSentry chiede a GitHub qual è l'ultima versione.

## Compilare dal codice

Servono JDK 17 e l'Android SDK (piattaforma 35).

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## Firma dell'APK

Le release sono firmate dalla GitHub Action con una chiave conservata nei segreti del repository: `ANDROID_KEYSTORE_BASE64` (il file `.jks` in base64), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD`. Senza questi segreti l'APK viene firmato con una chiave di debug e la release non viene pubblicata. La chiave va conservata con un backup: senza la stessa chiave Android non permette di aggiornare l'app già installata.

## Nuove versioni

Basta cambiare `versionName` e `versionCode` in `app/build.gradle.kts` e aggiungere le note in `.github/release-notes/vX.Y.Z.md`: la GitHub Action crea il tag e la release.

## Riconoscimenti

Servizi usati: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La lista di parole per le passphrase è la [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). I QR code sono letti con [ZXing](https://github.com/zxing/zxing) (Apache 2.0).

## Avvertenze

BoxSentry fa controlli di base e dà consigli: non è un antivirus e non garantisce che il telefono sia sicuro.

## Licenza

[MIT](LICENSE) © Marco Giannini
