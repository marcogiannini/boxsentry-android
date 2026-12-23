<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry for Android</h1>

<p align="center"><a href="README.md">Italiano</a> · <b>English</b> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a></p>

<p align="center"><a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a></p>

**Security and privacy checker for Android**, a native app in Kotlin and Jetpack Compose. A [Marco's Box](https://www.marcosbox.com) project. It's the phone version of [BoxSentry for computers](https://github.com/marcogiannini/boxsentry).

BoxSentry checks the phone in five tabs: **Overview**, **Phone** (including the network), **Apps**, **Identity** and **Tools**. For every problem it explains **how to fix it** and never changes anything on its own.

**Languages:** Italian, English, French, German and Spanish. The app follows the Android language; from Android 13 you can pick one just for BoxSentry in Settings → Apps → BoxSentry → Language.

## What it checks

### Active protection
- **incoming link check**: if you set BoxSentry as the app that opens links, every link you tap in texts, chats and emails is checked before it opens in your browser; if it's suspicious, BoxSentry stops you and explains why (well-known official sites open straight away, phishing lists are kept on the phone)
- **scam call filter** (Android 10+): as the «call screening» app, BoxSentry checks numbers that aren't in your contacts on the phone and warns you with a notification if they're premium-rate, satellite or from countries «one-ring» scams come from; optionally it can reject them
- **DNS that blocks scam sites**: checks whether Private DNS blocks phishing and malware and explains how to set Quad9 (dns.quad9.net) in two steps

### Phone
- security patch date and whether the Android version is still supported
- screen lock and storage encryption
- USB debugging and developer options
- rooted phones
- root certificates added by the user (with a warning for tools that intercept encrypted traffic) and a hosts file that redirects or blocks important sites

### Network
- open or WEP Wi-Fi
- Private DNS and VPN
- DNS that forges answers (names with fixed addresses resolved differently)
- open ports and known vulnerabilities on your public IP via Shodan InternetDB (Wi-Fi without VPN only)
- proxy settings and **your connection**: local IP, public IPv4 and IPv6, provider (Team Cymru) and DNS servers in use (recognises Cloudflare, Google, Quad9, AdGuard, NextDNS…)
- on Wi-Fi, ports opened automatically on the router (UPnP) and cameras announcing themselves on the network (ONVIF), with a serious warning if a camera can be reached from the internet

### Apps
- apps with accessibility turned on (the favourite permission of banking trojans)
- device admins
- apps that read notifications or SMS
- apps installed outside the stores and very old apps (targetSdk below 28)
- severity goes up when an app with dangerous permissions was installed outside the stores
- browsers and Android System WebView that need updating, compared with the latest stable Chrome, Edge, Firefox and Brave
- **microphone, camera and location**: which apps can use them, highlighting «all the time» location, with a button to manage each app's permissions

### Identity
- email in data breaches (XposedOrNot and LeakCheck)
- stolen passwords via Have I Been Pwned: only the first 5 characters of the SHA-1 hash leave the phone (k-anonymity)
- for the services involved in a breach, the link to the guide for turning on **two-step verification** ([2fa.directory](https://2fa.directory))
- password strength estimated with zxcvbn (common words, names, dates, sequences, keyboard rows) with the time needed to guess it
- **phone number** in data breaches, as in the desktop version: with a LeakCheck key (optional, saved only on the phone) the check is automatic; always tips against SIM swap and smishing and, for Italian numbers, the do-not-call register

### Tools
- **«I've been scammed: what now?»**: offline guide with the steps to take right away for card, transfer, stolen account, installed app or remote control, blocked SIM, and how to report it
- suspicious link check, also via **Share** from WhatsApp, SMS, email or the browser: imitated brands, look-alike names, letters from other alphabets, IP addresses, «@» in the link, shortened links, domain age (RDAP) and phishing lists (OpenPhish, Phishing Army). The site is never opened
- **message** check for suspicious texts, emails and chats, also via **Share**: typical scam phrases in five languages (urgency, blocked account, codes, parcels, prizes, «Hi Mum», remote control, fake authorities) plus a check of the links, numbers and IBANs they contain
- **QR code** reading from a photo or screenshot (also via **Share**): links, Wi-Fi networks, SEPA payments, numbers, SMS and cryptocurrencies
- **phone number** check: country, premium-rate numbers, satellite networks and the codes used by «one-ring» (wangiri) calls
- **IBAN** check before a transfer: check digits, length, country and bank (ABI) for Italian IBANs
- **SHA-256** fingerprint (plus SHA-1, MD5) of a file to compare with the published one; for **APKs** package name, signature, powers used by banking trojans and comparison with the installed app
- password and passphrase generator (EFF list)
- finds photos with GPS location in the Gallery and removes only the coordinates
- **suspicious email sender** check, as in the desktop version: imitations of banks, postal services, couriers and public bodies (swapped letters, other alphabets, typos, brand inside an unofficial domain), misleading display names, free mailboxes pretending to be companies; online, existing domain, MX, SPF and DMARC (Cloudflare encrypted DNS), registration date (RDAP), disposable addresses and StopForumSpam reports
- **speed test** with Cloudflare's servers: latency, jitter, download and upload
- **security report** to share from the Overview, as plain text or PDF
- **email domain** check (SPF, DKIM, DMARC, MX and DNSSEC): people with an address on their own domain see whether someone can send fake emails in their name
- **shortcuts** by long-pressing the icon (check a link, read a QR code, check a message) and a **Check with BoxSentry** quick settings tile
- **score history** on the Overview, a **Home screen widget** (score and quick check of links, QR codes and messages) and a dark, light or system **theme**

## Installation

Download `BoxSentry-…-android.apk` from [Releases](https://github.com/marcogiannini/boxsentry-android/releases) and open it on the phone (Android 8.0 or later). Android will ask you to allow installs from that app (browser or file manager). The `SHA256SUMS` file lets you verify the download.

The app will also be published on **F-Droid**.

## Automatic check

In About → Automatic check, BoxSentry can check the phone every day in the background (only with an active connection and the battery not low). It repeats the phone and app checks and looks up the emails you chose in the Identity tab in new data breaches; it notifies you only when something is new. The emails are stored only on the phone.

## Updates

At startup BoxSentry checks GitHub for a new version and shows it in the Overview with what's new. The **Download** button opens the APK download in the browser: the app never downloads or installs APKs by itself and doesn't ask for permission to install apps. The check can be turned off in About → Updates. If the app was installed from a store (F-Droid, Google Play…), updates stay with the store.

What's new in each version is in the [CHANGELOG](CHANGELOG.md).

## Permissions

- **System roles** (link app, call screening): only if you turn them on from the Overview; remove them in Settings → Apps → Default apps
- **Internet and network state**: for the network checks and online services
- **List of installed apps** (`QUERY_ALL_PACKAGES`): to find apps with dangerous permissions
- **Photos and photo location**: requested only when you use the GPS photo search
- **Notifications**: only if you turn on the automatic check

## Privacy

No accounts, no ads, no usage statistics. The checks of the phone, apps, messages, QR codes, numbers, IBANs and files stay on the phone; for messages and QR codes only the links are checked online. Only these contact outside services: the email search, the password check (only the start of the hash), the link check and, on Wi-Fi without VPN, the check of ports on your public IP (ipify and Shodan InternetDB). The email sender check uses Cloudflare encrypted DNS, RDAP, the disposable address list and StopForumSpam; the network check asks Team Cymru for the provider; the speed test uses Cloudflare's servers. If enabled, at startup BoxSentry asks GitHub for the latest version. The email domain check uses Cloudflare encrypted DNS; the browser check asks Google, Mozilla and GitHub for the latest versions; the router and cameras are searched only on your home Wi-Fi. With the automatic check, the chosen emails stay on the phone and are looked up in data breaches once a day.

## Building from source

You need JDK 17 and the Android SDK (platform 35).

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## APK signing

Releases are signed by the GitHub Action with a key kept in the repository secrets: `ANDROID_KEYSTORE_BASE64` (the `.jks` file in base64), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`. Without these secrets the APK is signed with a debug key and no release is published. Keep a backup of the key: without the same key Android won't let you update the installed app.

## New versions

Change `versionName` and `versionCode` in `app/build.gradle.kts` and add the notes in `.github/release-notes/vX.Y.Z.md`: the GitHub Action creates the tag and the release. Then `python3 tools/gen_changelog.py` updates the CHANGELOG and `python3 tools/gen_fastlane.py` the F-Droid metadata (in `fastlane/`).

## Credits

Services used: XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. The passphrase word list is the [EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). Sender check: StopForumSpam, [disposable-email-domains](https://github.com/disposable-email-domains/disposable-email-domains), Cloudflare DNS-over-HTTPS. Network: Team Cymru. Two-step verification: [2fa.directory](https://2fa.directory). Speed test: Cloudflare. QR codes are read with [ZXing](https://github.com/zxing/zxing) (Apache 2.0). Password strength: [zxcvbn4j](https://github.com/nulab/zxcvbn4j) (MIT). Browser versions: Google, Mozilla, GitHub.

## Support BoxSentry

BoxSentry is free, open source and has no ads or tracking. If you find it useful, you can buy me a coffee on Ko-fi: it helps keep the app going and add new checks.

<a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a>

## Disclaimer

BoxSentry runs basic checks and gives advice: it is not an antivirus and does not guarantee that the phone is safe.

## Licence

[MIT](LICENSE) © Marco Giannini
