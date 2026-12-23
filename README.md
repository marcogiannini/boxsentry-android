<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry per Android</h1>

<p align="center"><b>Italiano</b> · <a href="README.en.md">English</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a></p>

<p align="center"><a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a></p>

**Controllo di sicurezza e privacy per Android**, app nativa in Kotlin e Jetpack Compose. Un progetto di [Marco's Box](https://www.marcosbox.com). È la versione per telefono di [BoxSentry per computer](https://github.com/marcogiannini/boxsentry).

BoxSentry controlla il telefono in cinque schede: **Panoramica**, **Telefono** (con la rete), **App**, **Identità** e **Strumenti**. Per ogni problema spiega **come risolverlo** e non modifica mai nulla da solo.

**Lingue:** italiano, inglese, francese, tedesco e spagnolo. L'app usa la lingua di Android; da Android 13 si può scegliere anche solo per BoxSentry in Impostazioni → App → BoxSentry → Lingua.

## Cosa controlla

### Protezione attiva
- **controllo dei link in ingresso**: se imposti BoxSentry come app per aprire i link, ogni link toccato in SMS, chat ed email viene controllato prima di aprirsi nel tuo browser; se è sospetto, BoxSentry ti ferma e spiega perché (i siti ufficiali noti si aprono subito, le liste di phishing restano salvate sul telefono)
- **filtro chiamate truffa** (Android 10+): come app «filtro chiamate», BoxSentry controlla sul telefono i numeri che non sono in rubrica e avvisa con una notifica se sono a pagamento, satellitari o di Paesi da cui partono le chiamate «a squillo»; a scelta può rifiutarle
- **DNS che blocca i siti truffa**: controlla se il DNS privato blocca phishing e malware e spiega come impostare Quad9 (dns.quad9.net) in due passaggi

### Telefono
- data delle patch di sicurezza e versione di Android ancora supportata
- blocco schermo e cifratura della memoria
- debug USB e opzioni sviluppatore
- telefoni con i permessi di root
- certificati radice aggiunti dall'utente (con avviso per gli strumenti che intercettano il traffico cifrato) e file hosts che devia o blocca siti importanti

### Rete
- Wi-Fi aperta o con protezione WEP
- DNS privato e VPN
- DNS che falsifica le risposte (nomi con indirizzi fissi risolti in modo diverso)
- porte aperte e vulnerabilità note sul tuo IP pubblico con Shodan InternetDB (solo in Wi-Fi senza VPN)
- proxy impostato e **la tua connessione**: IP locale, IP pubblico IPv4 e IPv6, operatore (Team Cymru) e server DNS in uso (riconosce Cloudflare, Google, Quad9, AdGuard, NextDNS…)
- in Wi-Fi, porte aperte in automatico sul router (UPnP) e telecamere che si annunciano nella rete (ONVIF), con avviso grave se una telecamera è raggiungibile da internet

### App
- app con l'accessibilità attiva (il permesso preferito dai virus bancari)
- amministratori del dispositivo
- app che leggono le notifiche o gli SMS
- app installate fuori dagli store e app molto vecchie (targetSdk sotto 28)
- la gravità sale se un'app con permessi pericolosi è stata installata fuori dagli store
- browser e Android System WebView da aggiornare, confrontati con l'ultima versione stabile di Chrome, Edge, Firefox e Brave
- **microfono, fotocamera e posizione**: quali app possono usarli, con evidenza per la posizione «sempre», e pulsante per gestire i permessi di ogni app

### Identità
- email nei furti di dati (XposedOrNot e LeakCheck)
- password già rubate con Have I Been Pwned: dal telefono escono solo i primi 5 caratteri dell'impronta SHA-1 (k-anonimato)
- per i servizi coinvolti in un furto di dati, il link alla guida per attivare la **verifica in due passaggi** ([2fa.directory](https://2fa.directory))
- robustezza della password stimata con zxcvbn (parole comuni, nomi, date, sequenze, righe della tastiera) con il tempo per indovinarla
- **numero di telefono** nei furti di dati, come nella versione desktop: con una chiave LeakCheck (facoltativa, salvata solo sul telefono) il controllo è automatico; sempre consigli contro SIM swap e smishing e, per i numeri italiani, il Registro pubblico delle opposizioni

### Strumenti
- **«Mi hanno truffato: cosa faccio?»**: guida offline con i passi da fare subito per carta, bonifico, account rubato, app installata o controllo remoto, SIM bloccata, e come fare denuncia
- controllo dei link sospetti, anche con **Condividi** da WhatsApp, SMS, email o browser: marchi imitati (Poste, banche, corrieri…), nomi quasi uguali, lettere di altri alfabeti, indirizzi IP, «@» nel link, link accorciati, età del dominio (RDAP) e liste di phishing (OpenPhish, Phishing Army). Il sito non viene mai aperto
- analisi dei **messaggi** sospetti (SMS, email, chat), anche con **Condividi**: frasi tipiche delle truffe in cinque lingue (fretta, conto bloccato, codici, pacchi, premi, «Ciao mamma», controllo remoto, finti enti) e controllo di link, numeri e IBAN contenuti
- lettura dei **QR code** da foto o screenshot (anche con **Condividi**): link, reti Wi-Fi, pagamenti SEPA, numeri, SMS e criptovalute
- controllo dei **numeri di telefono**: Paese, numeri a pagamento, reti satellitari e prefissi delle chiamate «a squillo» (wangiri)
- controllo degli **IBAN** prima di un bonifico: cifre di controllo, lunghezza, Paese e banca (ABI) per gli IBAN italiani
- impronta **SHA-256** (e SHA-1, MD5) di un file da confrontare con quella pubblicata; per gli **APK** nome del pacchetto, firma, poteri usati dai virus bancari e confronto con l'app già installata
- generatore di password e passphrase (lista EFF)
- ricerca delle foto con la posizione GPS nella Galleria e rimozione delle sole coordinate
- controllo del **mittente di un'email sospetta**, come nella versione desktop: imitazioni di banche, Poste, corrieri ed enti (lettere scambiate, altri alfabeti, errori di battitura, marchio dentro un dominio non ufficiale), nome visualizzato che inganna, caselle gratuite che fingono di essere aziende; online dominio esistente, MX, SPF e DMARC (DNS cifrato di Cloudflare), data di registrazione (RDAP), indirizzi usa e getta e segnalazioni su StopForumSpam
- **test di velocità** con i server di Cloudflare: latenza, jitter, download e upload
- **report di sicurezza** da condividere dalla Panoramica, in testo semplice o in PDF
- controllo del **dominio email** (SPF, DKIM, DMARC, MX e DNSSEC): chi ha un indirizzo con un dominio suo vede se qualcuno può spedire email false a suo nome
- **scorciatoie** tenendo premuta l'icona (controlla un link, leggi un QR code, controlla un messaggio) e riquadro **Controlla con BoxSentry** nelle impostazioni rapide
- **andamento del punteggio** nella Panoramica, **widget** per la schermata Home (punteggio e controllo rapido di link, QR code e messaggi) e **tema** scuro, chiaro o come il sistema

## Installazione

Scarica `BoxSentry-…-android.apk` dalle [Release](https://github.com/marcogiannini/boxsentry-android/releases) e aprilo sul telefono (Android 8.0 o successivo). Android chiederà di consentire l'installazione da quell'app (browser o file manager). Il file `SHA256SUMS` permette di verificare il download.

L'app sarà pubblicata anche su **F-Droid**.

## Controllo automatico

In Informazioni → Controllo automatico BoxSentry può controllare il telefono ogni giorno in background (solo con la connessione attiva e la batteria non scarica). Rifà i controlli del telefono e delle app e cerca nei nuovi furti di dati le email che hai scelto dalla scheda Identità; ti avvisa con una notifica solo se c'è qualcosa di nuovo. Le email restano salvate solo sul telefono.

## Aggiornamenti

All'avvio BoxSentry controlla su GitHub se c'è una versione nuova e la mostra nella Panoramica con le novità. Il pulsante **Scarica** apre il download dell'APK nel browser: l'app non scarica né installa APK da sola e non chiede il permesso di installare app. Il controllo si disattiva in Informazioni → Aggiornamenti. Se l'app è stata installata da uno store (F-Droid, Google Play…), gli aggiornamenti restano allo store.

Le novità di ogni versione sono nel [CHANGELOG](CHANGELOG.md).

## Permessi

- **Ruoli di sistema** (app per i link, filtro chiamate): solo se li attivi tu dalla Panoramica; si tolgono da Impostazioni → App → App predefinite
- **Internet e stato della rete**: per i controlli della rete e dei servizi online
- **Elenco delle app installate** (`QUERY_ALL_PACKAGES`): per trovare le app con permessi pericolosi
- **Foto e posizione nelle foto**: chiesto solo quando usi la ricerca delle foto con GPS
- **Notifiche**: solo se attivi il controllo automatico

## Privacy

Nessun account, nessuna pubblicità, nessuna statistica d'uso. I controlli del telefono, delle app, dei messaggi, dei QR code, dei numeri, degli IBAN e dei file restano sul telefono; dei messaggi e dei QR code vengono controllati solo i link. Contattano servizi esterni solo la ricerca dell'email, il controllo della password (solo l'inizio dell'impronta), il controllo dei link e, in Wi-Fi senza VPN, il controllo delle porte sul tuo IP pubblico (ipify e Shodan InternetDB). Il controllo del mittente email usa il DNS cifrato di Cloudflare, RDAP, l'elenco degli indirizzi usa e getta e StopForumSpam; il controllo della rete chiede l'operatore a Team Cymru; il test di velocità usa i server di Cloudflare. Se è attivo, all'avvio BoxSentry chiede a GitHub qual è l'ultima versione. Il controllo del dominio email usa il DNS cifrato di Cloudflare; il controllo dei browser chiede le ultime versioni a Google, Mozilla e GitHub; router e telecamere si cercano solo nella rete Wi-Fi di casa. Con il controllo automatico, le email scelte restano sul telefono e vengono cercate una volta al giorno nei furti di dati.

## Compilare dal codice

Servono JDK 17 e l'Android SDK (piattaforma 35).

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## Firma dell'APK

Le release sono firmate dalla GitHub Action con una chiave conservata nei segreti del repository: `ANDROID_KEYSTORE_BASE64` (il file `.jks` in base64), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD`. Senza questi segreti l'APK viene firmato con una chiave di debug e la release non viene pubblicata. La chiave va conservata con un backup: senza la stessa chiave Android non permette di aggiornare l'app già installata.

## Nuove versioni

Basta cambiare `versionName` e `versionCode` in `app/build.gradle.kts` e aggiungere le note in `.github/release-notes/vX.Y.Z.md`: la GitHub Action crea il tag e la release. Poi `python3 tools/gen_changelog.py` aggiorna il CHANGELOG e `python3 tools/gen_fastlane.py` i metadati per F-Droid (in `fastlane/`).

## Riconoscimenti

Servizi usati: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La lista di parole per le passphrase è la [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). Controllo del mittente: StopForumSpam, [disposable-email-domains](https://github.com/disposable-email-domains/disposable-email-domains), DNS-over-HTTPS di Cloudflare. Rete: Team Cymru. Verifica in due passaggi: [2fa.directory](https://2fa.directory). Test di velocità: Cloudflare. I QR code sono letti con [ZXing](https://github.com/zxing/zxing) (Apache 2.0). Robustezza delle password: [zxcvbn4j](https://github.com/nulab/zxcvbn4j) (MIT). Versioni dei browser: Google, Mozilla, GitHub.

## Sostieni BoxSentry

BoxSentry è gratuito, open source e senza pubblicità né tracciamento. Se ti è utile, puoi offrirmi un caffè su Ko-fi: aiuta a mantenere l'app e ad aggiungere nuovi controlli.

<a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a>

## Avvertenze

BoxSentry fa controlli di base e dà consigli: non è un antivirus e non garantisce che il telefono sia sicuro.

## Licenza

[MIT](LICENSE) © Marco Giannini
