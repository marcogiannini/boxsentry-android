<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry Android</h1>

<p align="center"><a href="README.md">Italiano</a> · <a href="README.en.md">English</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <b>Deutsch</b></p>

<p align="center"><a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a></p>

**Sicherheits- und Datenschutzprüfung für Android**, native App in Kotlin und Jetpack Compose. Ein Projekt von [Marco's Box](https://www.marcosbox.com). Es ist die Telefonversion von [BoxSentry für Computer](https://github.com/marcogiannini/boxsentry).

BoxSentry prüft das Telefon in fünf Tabs: **Übersicht**, **Telefon** (mit Netzwerk), **Apps**, **Identität** und **Werkzeuge**. Zu jedem Problem erklärt es, **wie man es behebt**, und ändert nie selbst etwas.

**Sprachen:** Italienisch, Englisch, Französisch, Deutsch und Spanisch. Die App folgt der Android-Sprache; ab Android 13 lässt sie sich nur für BoxSentry unter Einstellungen → Apps → BoxSentry → Sprache wählen.

## Was geprüft wird

### Aktiver Schutz
- **Prüfung eingehender Links**: Wenn du BoxSentry als App zum Öffnen von Links festlegst, wird jeder in SMS, Chats und E-Mails angetippte Link geprüft, bevor er sich in deinem Browser öffnet; ist er verdächtig, hält BoxSentry dich auf und erklärt warum (bekannte offizielle Seiten öffnen sich sofort, die Phishing-Listen bleiben auf dem Telefon)
- **Betrugsanruf-Filter** (Android 10+): Als «Anruffilter»-App prüft BoxSentry auf dem Telefon Nummern, die nicht in deinen Kontakten sind, und warnt per Benachrichtigung bei Premium-, Satelliten- oder Ping-Anruf-Nummern; auf Wunsch lehnt es sie ab
- **DNS, das Betrugsseiten blockiert**: prüft, ob das private DNS Phishing und Malware blockiert, und erklärt, wie man Quad9 (dns.quad9.net) in zwei Schritten einrichtet

### Telefon
- Datum der Sicherheitspatches und ob die Android-Version noch unterstützt wird
- Displaysperre und Speicherverschlüsselung
- USB-Debugging und Entwickleroptionen
- gerootete Telefone
- vom Nutzer hinzugefügte Stammzertifikate (mit Warnung bei Werkzeugen, die verschlüsselten Verkehr mitlesen) und eine hosts-Datei, die wichtige Seiten umleitet oder blockiert

### Netzwerk
- offenes WLAN oder WEP
- privates DNS und VPN
- DNS, das Antworten fälscht
- offene Ports und bekannte Schwachstellen deiner öffentlichen IP über Shodan InternetDB (nur im WLAN ohne VPN)
- eingerichteter Proxy und **deine Verbindung**: lokale IP, öffentliche IPv4 und IPv6, Anbieter (Team Cymru) und genutzte DNS-Server (erkennt Cloudflare, Google, Quad9, AdGuard, NextDNS…)
- im WLAN automatisch geöffnete Ports am Router (UPnP) und Kameras, die sich im Netz melden (ONVIF), mit ernster Warnung, wenn eine Kamera aus dem Internet erreichbar ist

### Apps
- Apps mit aktivierter Bedienungshilfe
- Geräteadministratoren
- Apps, die Benachrichtigungen oder SMS lesen
- außerhalb der Stores installierte und sehr alte Apps
- die Schwere steigt, wenn eine App mit gefährlichen Berechtigungen nicht aus einem Store stammt
- Browser und Android System WebView, die aktualisiert werden müssen, verglichen mit der neuesten stabilen Version von Chrome, Edge, Firefox und Brave
- **Mikrofon, Kamera und Standort**: welche Apps sie nutzen dürfen, mit Hervorhebung von «immer» beim Standort und einer Schaltfläche, um die Berechtigungen jeder App zu verwalten

### Identität
- E-Mail in Datenlecks (XposedOrNot und LeakCheck)
- gestohlene Passwörter über Have I Been Pwned: nur die ersten 5 Zeichen des SHA-1-Hashes verlassen das Telefon (k-Anonymität)
- für die von einem Datenleck betroffenen Dienste der Link zur Anleitung für die **Zwei-Faktor-Authentifizierung** ([2fa.directory](https://2fa.directory))
- Passwortstärke geschätzt mit zxcvbn (häufige Wörter, Namen, Daten, Folgen, Tastaturreihen) mit der Zeit zum Erraten
- **Telefonnummer** in Datenlecks wie in der Desktop-Version: Mit einem LeakCheck-Schlüssel (optional, nur auf dem Telefon gespeichert) läuft die Prüfung automatisch; immer Tipps gegen SIM-Swap und Smishing

### Werkzeuge
- **«Ich wurde betrogen: Was tun?»**: Offline-Anleitung mit den Sofortmaßnahmen bei Karte, Überweisung, gestohlenem Konto, installierter App oder Fernzugriff, gesperrter SIM und zur Anzeige
- Prüfung verdächtiger Links, auch über **Teilen** aus WhatsApp, SMS, E-Mail oder Browser: nachgeahmte Marken, ähnliche Namen, Buchstaben anderer Alphabete, IP-Adressen, „@“ im Link, gekürzte Links, Alter der Domain (RDAP) und Phishing-Listen. Die Seite wird nie geöffnet
- Prüfung verdächtiger **Nachrichten** (SMS, E-Mail, Chat), auch über **Teilen**: typische Betrugsformulierungen in fünf Sprachen (Zeitdruck, gesperrtes Konto, Codes, Pakete, Gewinne, „Hallo Mama“, Fernsteuerung, falsche Behörden) und Prüfung der enthaltenen Links, Nummern und IBANs
- Lesen von **QR-Codes** aus Foto oder Screenshot (auch über **Teilen**): Links, WLANs, SEPA-Zahlungen, Nummern, SMS und Kryptowährungen
- Prüfung von **Telefonnummern**: Land, Premium-Nummern, Satellitennetze und Vorwahlen von „Ping-Anrufen“ (Wangiri)
- Prüfung von **IBANs** vor einer Überweisung: Prüfziffern, Länge, Land und Bank (ABI) bei italienischen IBANs
- **SHA-256**-Fingerabdruck (und SHA-1, MD5) einer Datei zum Vergleich mit dem veröffentlichten; bei **APKs** Paketname, Signatur, Rechte von Banking-Trojanern und Vergleich mit der installierten App
- Passwort- und Passphrase-Generator (EFF-Liste)
- sucht Fotos mit GPS-Standort in der Galerie und entfernt nur die Koordinaten
- Prüfung des **Absenders einer verdächtigen E-Mail** wie in der Desktop-Version: Nachahmungen von Banken, Post, Paketdiensten und Behörden (vertauschte Buchstaben, andere Alphabete, Tippfehler, Marke in einer inoffiziellen Domain), irreführende Anzeigenamen, kostenlose Postfächer, die sich als Firmen ausgeben; online existierende Domain, MX, SPF und DMARC (verschlüsseltes DNS von Cloudflare), Registrierungsdatum (RDAP), Wegwerfadressen und Meldungen bei StopForumSpam
- **Geschwindigkeitstest** mit den Servern von Cloudflare: Latenz, Jitter, Download und Upload
- **Sicherheitsbericht** zum Teilen aus der Übersicht, als Klartext oder PDF
- Prüfung der **E-Mail-Domain** (SPF, DKIM, DMARC, MX und DNSSEC): Wer eine Adresse mit eigener Domain hat, sieht, ob jemand gefälschte E-Mails in seinem Namen senden kann
- **Verknüpfungen** durch langes Drücken des Symbols (Link prüfen, QR-Code lesen, Nachricht prüfen) und die Kachel **Mit BoxSentry prüfen** in den Schnelleinstellungen
- **Verlauf der Punktzahl** in der Übersicht, **Widget** für den Startbildschirm (Wert und schnelle Prüfung von Links, QR-Codes und Nachrichten) und **Design** dunkel, hell oder wie das System

## Installation

Lade `BoxSentry-…-android.apk` aus den [Releases](https://github.com/marcogiannini/boxsentry-android/releases) herunter und öffne sie auf dem Telefon (Android 8.0 oder neuer). Mit der Datei `SHA256SUMS` lässt sich der Download prüfen.

Die App wird auch auf **F-Droid** veröffentlicht.

## Automatische Prüfung

Unter Über → Automatische Prüfung kann BoxSentry das Telefon jeden Tag im Hintergrund prüfen (nur mit Verbindung und nicht niedrigem Akku). Es wiederholt die Telefon- und App-Prüfungen und sucht die im Tab Identität gewählten E-Mails in neuen Datenlecks; du wirst nur bei Neuem benachrichtigt. Die E-Mails bleiben nur auf dem Telefon gespeichert.

## Updates

Beim Start prüft BoxSentry auf GitHub, ob es eine neue Version gibt, und zeigt sie mit den Neuerungen in der Übersicht. Die Schaltfläche **Herunterladen** öffnet den APK-Download im Browser: Die App lädt oder installiert nie selbst APKs und fragt nicht nach der Berechtigung, Apps zu installieren. Die Prüfung lässt sich unter Über → Updates abschalten. Wurde die App aus einem Store (F-Droid, Google Play…) installiert, bleiben die Updates beim Store.

Die Neuerungen jeder Version stehen im [CHANGELOG](CHANGELOG.md).

## Berechtigungen

- **Systemrollen** (App für Links, Anruffilter): nur wenn du sie in der Übersicht einschaltest; entfernen unter Einstellungen → Apps → Standard-Apps
- **Internet und Netzwerkstatus**: für die Netzwerkprüfungen und Online-Dienste
- **Liste der installierten Apps** (`QUERY_ALL_PACKAGES`): um Apps mit gefährlichen Berechtigungen zu finden
- **Fotos und Standort in Fotos**: nur bei der GPS-Fotosuche angefragt
- **Benachrichtigungen**: nur wenn du die automatische Prüfung einschaltest

## Datenschutz

Keine Konten, keine Werbung, keine Nutzungsstatistiken. Die Prüfungen von Telefon, Apps, Nachrichten, QR-Codes, Nummern, IBANs und Dateien bleiben auf dem Telefon; bei Nachrichten und QR-Codes werden nur die Links online geprüft. Nur die E-Mail-Suche, die Passwortprüfung (nur der Anfang des Hashes), die Link-Prüfung und im WLAN ohne VPN die Port-Prüfung deiner öffentlichen IP kontaktieren externe Dienste. Die Absenderprüfung nutzt das verschlüsselte DNS von Cloudflare, RDAP, die Liste der Wegwerfadressen und StopForumSpam; die Netzwerkprüfung fragt Team Cymru nach dem Anbieter; der Geschwindigkeitstest nutzt die Server von Cloudflare. Wenn aktiviert, fragt BoxSentry beim Start bei GitHub nach der neuesten Version. Die Prüfung der E-Mail-Domain nutzt das verschlüsselte DNS von Cloudflare; die Browserprüfung fragt Google, Mozilla und GitHub nach den neuesten Versionen; Router und Kameras werden nur im heimischen WLAN gesucht. Mit der automatischen Prüfung bleiben die gewählten E-Mails auf dem Telefon und werden einmal am Tag in Datenlecks gesucht.

## Aus dem Quellcode bauen

Benötigt werden JDK 17 und das Android SDK (Plattform 35).

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## Signierung der APK

Releases werden von der GitHub Action mit einem Schlüssel aus den Repository-Secrets signiert: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` und `ANDROID_KEY_PASSWORD`. Ohne sie wird die APK mit einem Debug-Schlüssel signiert und keine Release veröffentlicht. Bewahre eine Sicherung des Schlüssels auf: Ohne denselben Schlüssel lässt Android kein Update der installierten App zu.

## Neue Versionen

Ändere `versionName` und `versionCode` in `app/build.gradle.kts` und lege die Notizen in `.github/release-notes/vX.Y.Z.md` an: Die GitHub Action erstellt Tag und Release. Danach aktualisiert `python3 tools/gen_changelog.py` das CHANGELOG und `python3 tools/gen_fastlane.py` die F-Droid-Metadaten (in `fastlane/`).

## Danksagung

Genutzte Dienste: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. Die Wortliste ist die [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). Absenderprüfung: StopForumSpam, [disposable-email-domains](https://github.com/disposable-email-domains/disposable-email-domains), DNS-over-HTTPS von Cloudflare. Netzwerk: Team Cymru. Zwei-Faktor-Authentifizierung: [2fa.directory](https://2fa.directory). Geschwindigkeitstest: Cloudflare. QR-Codes werden mit [ZXing](https://github.com/zxing/zxing) gelesen (Apache 2.0). Passwortstärke: [zxcvbn4j](https://github.com/nulab/zxcvbn4j) (MIT). Browserversionen: Google, Mozilla, GitHub.

## BoxSentry unterstützen

BoxSentry ist kostenlos, Open Source und ohne Werbung oder Tracking. Wenn es dir nützt, kannst du mir auf Ko-fi einen Kaffee spendieren: Das hilft, die App zu pflegen und neue Prüfungen hinzuzufügen.

<a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a>

## Hinweis

BoxSentry führt grundlegende Prüfungen durch und gibt Ratschläge: Es ist kein Virenscanner und garantiert nicht, dass das Telefon sicher ist.

## Lizenz

[MIT](LICENSE) © Marco Giannini
