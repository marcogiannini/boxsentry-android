<p align="center"><img src="assets/boxsentry-512.png" width="128" alt="BoxSentry"></p>

<h1 align="center">BoxSentry Android</h1>

<p align="center"><a href="README.md">Italiano</a> · <a href="README.en.md">English</a> · <a href="README.es.md">Español</a> · <b>Français</b> · <a href="README.de.md">Deutsch</a></p>

<p align="center"><a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a></p>

**Vérification de sécurité et de confidentialité pour Android**, appli native en Kotlin et Jetpack Compose. Un projet de [Marco's Box](https://www.marcosbox.com). C'est la version téléphone de [BoxSentry pour ordinateur](https://github.com/marcogiannini/boxsentry).

BoxSentry vérifie le téléphone en cinq onglets : **Aperçu**, **Téléphone** (avec le réseau), **Applis**, **Identité** et **Outils**. Pour chaque problème il explique **comment le résoudre** et ne modifie jamais rien tout seul.

**Langues :** italien, anglais, français, allemand et espagnol. L'appli suit la langue d'Android ; depuis Android 13 on peut la choisir pour BoxSentry seul dans Paramètres → Applis → BoxSentry → Langue.

## Ce qu'il vérifie

### Protection active
- **vérification des liens entrants** : si vous définissez BoxSentry comme appli pour ouvrir les liens, chaque lien touché dans les SMS, discussions et e-mails est vérifié avant de s'ouvrir dans votre navigateur ; s'il est suspect, BoxSentry vous arrête et explique pourquoi (les sites officiels connus s'ouvrent tout de suite, les listes de phishing sont gardées sur le téléphone)
- **filtre d'appels frauduleux** (Android 10+) : en tant qu'appli de « filtrage des appels », BoxSentry vérifie sur le téléphone les numéros absents de vos contacts et prévient par une notification s'ils sont surtaxés, satellites ou de pays d'où viennent les appels « à une sonnerie » ; il peut aussi les refuser
- **DNS qui bloque les sites frauduleux** : vérifie si le DNS privé bloque phishing et malwares et explique comment configurer Quad9 (dns.quad9.net) en deux étapes

### Téléphone
- date des correctifs de sécurité et version d'Android encore suivie
- verrouillage de l'écran et chiffrement du stockage
- débogage USB et options pour les développeurs
- téléphones rootés
- certificats racine ajoutés par l'utilisateur (avec un avertissement pour les outils qui interceptent le trafic chiffré) et fichier hosts qui détourne ou bloque des sites importants

### Réseau
- Wi-Fi ouvert ou en WEP
- DNS privé et VPN
- DNS qui falsifie les réponses
- ports ouverts et vulnérabilités connues sur votre IP publique via Shodan InternetDB (Wi-Fi sans VPN uniquement)
- proxy configuré et **votre connexion** : IP locale, IP publique IPv4 et IPv6, opérateur (Team Cymru) et serveurs DNS utilisés (reconnaît Cloudflare, Google, Quad9, AdGuard, NextDNS…)
- en Wi-Fi, ports ouverts automatiquement sur le routeur (UPnP) et caméras qui s'annoncent sur le réseau (ONVIF), avec un avertissement grave si une caméra est accessible depuis internet

### Applis
- applis avec l'accessibilité activée
- administrateurs de l'appareil
- applis qui lisent les notifications ou les SMS
- applis installées hors des stores et applis très anciennes
- la gravité augmente si une appli aux autorisations dangereuses vient d'hors des stores
- navigateurs et Android System WebView à mettre à jour, comparés à la dernière version stable de Chrome, Edge, Firefox et Brave
- **micro, appareil photo et position** : quelles applis peuvent les utiliser, en signalant la position « tout le temps », avec un bouton pour gérer les autorisations de chaque appli

### Identité
- e-mail dans les fuites de données (XposedOrNot et LeakCheck)
- mots de passe volés via Have I Been Pwned : seuls les 5 premiers caractères de l'empreinte SHA-1 quittent le téléphone (k-anonymat)
- pour les services touchés par une fuite, le lien vers le guide pour activer la **validation en deux étapes** ([2fa.directory](https://2fa.directory))
- robustesse du mot de passe estimée avec zxcvbn (mots courants, noms, dates, suites, rangées du clavier) avec le temps pour le deviner
- **numéro de téléphone** dans les fuites de données, comme dans la version de bureau : avec une clé LeakCheck (facultative, enregistrée uniquement sur le téléphone) la vérification est automatique ; toujours des conseils contre le SIM swap et le smishing

### Outils
- **« Je me suis fait arnaquer : que faire ? »** : guide hors ligne avec les gestes immédiats pour carte, virement, compte volé, appli installée ou contrôle à distance, SIM bloquée, et comment porter plainte
- vérification des liens suspects, aussi via **Partager** depuis WhatsApp, SMS, e-mail ou navigateur : marques imitées, noms ressemblants, lettres d'autres alphabets, adresses IP, « @ » dans le lien, liens raccourcis, âge du domaine (RDAP) et listes de phishing. Le site n'est jamais ouvert
- analyse des **messages** suspects (SMS, e-mail, messagerie), aussi via **Partager** : phrases typiques des arnaques en cinq langues (urgence, compte bloqué, codes, colis, prix, « Coucou maman », contrôle à distance, faux organismes) et vérification des liens, numéros et IBAN qu'ils contiennent
- lecture des **QR codes** depuis une photo ou une capture (aussi via **Partager**) : liens, réseaux Wi-Fi, paiements SEPA, numéros, SMS et cryptomonnaies
- vérification des **numéros de téléphone** : pays, numéros surtaxés, réseaux satellites et indicatifs des appels « à une sonnerie » (wangiri)
- vérification des **IBAN** avant un virement : chiffres de contrôle, longueur, pays et banque (ABI) pour les IBAN italiens
- empreinte **SHA-256** (et SHA-1, MD5) d'un fichier à comparer avec celle publiée ; pour les **APK**, nom du paquet, signature, pouvoirs utilisés par les chevaux de Troie bancaires et comparaison avec l'appli installée
- générateur de mots de passe et de phrases de passe (liste EFF)
- recherche des photos avec position GPS dans la Galerie et suppression des seules coordonnées
- vérification de l'**expéditeur d'un e-mail suspect**, comme dans la version de bureau : imitations de banques, postes, transporteurs et organismes (lettres échangées, autres alphabets, fautes de frappe, marque dans un domaine non officiel), noms affichés trompeurs, boîtes gratuites qui se font passer pour des entreprises ; en ligne, domaine existant, MX, SPF et DMARC (DNS chiffré de Cloudflare), date d'enregistrement (RDAP), adresses jetables et signalements StopForumSpam
- **test de débit** avec les serveurs de Cloudflare : latence, gigue, téléchargement et envoi
- **rapport de sécurité** à partager depuis l'Aperçu, en texte brut ou en PDF
- vérification du **domaine e-mail** (SPF, DKIM, DMARC, MX et DNSSEC) : qui a une adresse sur son propre domaine voit si quelqu'un peut envoyer de faux e-mails en son nom
- **raccourcis** par appui long sur l'icône (vérifier un lien, lire un QR code, vérifier un message) et la tuile **Vérifier avec BoxSentry** dans les réglages rapides
- **évolution du score** dans l'Aperçu, **widget** pour l'écran d'accueil (score et vérification rapide des liens, QR codes et messages) et **thème** sombre, clair ou comme le système

## Installation

Téléchargez `BoxSentry-…-android.apk` depuis les [Releases](https://github.com/marcogiannini/boxsentry-android/releases) et ouvrez-le sur le téléphone (Android 8.0 ou plus récent). Le fichier `SHA256SUMS` permet de vérifier le téléchargement.

L'appli sera aussi publiée sur **F-Droid**.

## Vérification automatique

Dans À propos → Vérification automatique, BoxSentry peut vérifier le téléphone chaque jour en arrière-plan (uniquement avec une connexion et une batterie suffisante). Il refait les vérifications du téléphone et des applis et recherche dans les nouvelles fuites les e-mails choisis dans l'onglet Identité ; vous n'êtes averti qu'en cas de nouveauté. Les e-mails restent enregistrés uniquement sur le téléphone.

## Mises à jour

Au démarrage, BoxSentry vérifie sur GitHub s'il existe une nouvelle version et l'affiche dans l'Aperçu avec les nouveautés. Le bouton **Télécharger** ouvre le téléchargement de l'APK dans le navigateur : l'appli ne télécharge ni n'installe jamais d'APK seule et ne demande pas l'autorisation d'installer des applis. La vérification se désactive dans À propos → Mises à jour. Si l'appli a été installée depuis un store (F-Droid, Google Play…), les mises à jour restent gérées par le store.

Les nouveautés de chaque version sont dans le [CHANGELOG](CHANGELOG.md).

## Autorisations

- **Rôles système** (appli pour les liens, filtrage des appels) : seulement si vous les activez depuis l'Aperçu ; ils se retirent dans Paramètres → Applis → Applis par défaut
- **Internet et état du réseau** : pour les vérifications réseau et les services en ligne
- **Liste des applis installées** (`QUERY_ALL_PACKAGES`) : pour trouver les applis aux autorisations dangereuses
- **Photos et position des photos** : demandé seulement pour la recherche des photos GPS
- **Notifications** : seulement si vous activez la vérification automatique

## Confidentialité

Aucun compte, aucune publicité, aucune statistique d'utilisation. Les vérifications du téléphone, des applis, des messages, des QR codes, des numéros, des IBAN et des fichiers restent sur le téléphone ; pour les messages et les QR codes, seuls les liens sont vérifiés en ligne. Seuls contactent des services externes la recherche d'e-mail, la vérification du mot de passe (début de l'empreinte seulement), celle des liens et, en Wi-Fi sans VPN, celle des ports de votre IP publique. La vérification de l'expéditeur utilise le DNS chiffré de Cloudflare, RDAP, la liste des adresses jetables et StopForumSpam ; la vérification du réseau demande l'opérateur à Team Cymru ; le test de débit utilise les serveurs de Cloudflare. Si l'option est active, au démarrage BoxSentry demande à GitHub la dernière version. La vérification du domaine e-mail utilise le DNS chiffré de Cloudflare ; celle des navigateurs demande les dernières versions à Google, Mozilla et GitHub ; le routeur et les caméras sont recherchés uniquement sur le Wi-Fi de la maison. Avec la vérification automatique, les e-mails choisis restent sur le téléphone et sont recherchés une fois par jour dans les fuites.

## Compiler depuis le code

Il faut le JDK 17 et l'Android SDK (plateforme 35).

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

## Signature de l'APK

Les releases sont signées par la GitHub Action avec une clé conservée dans les secrets du dépôt : `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` et `ANDROID_KEY_PASSWORD`. Sans eux l'APK est signé avec une clé de débogage et aucune release n'est publiée. Gardez une sauvegarde de la clé : sans la même clé, Android refuse de mettre à jour l'appli installée.

## Nouvelles versions

Modifiez `versionName` et `versionCode` dans `app/build.gradle.kts` et ajoutez les notes dans `.github/release-notes/vX.Y.Z.md` : la GitHub Action crée le tag et la release. Ensuite `python3 tools/gen_changelog.py` met à jour le CHANGELOG et `python3 tools/gen_fastlane.py` les métadonnées F-Droid (dans `fastlane/`).

## Remerciements

Services utilisés : XposedOrNot, LeakCheck, Have I Been Pwned, Shodan InternetDB, ipify, OpenPhish, Phishing Army, rdap.org. La liste de mots est l'[EFF Large Wordlist](https://www.eff.org/dice) (CC BY 3.0 US, Electronic Frontier Foundation). Expéditeur : StopForumSpam, [disposable-email-domains](https://github.com/disposable-email-domains/disposable-email-domains), DNS-over-HTTPS de Cloudflare. Réseau : Team Cymru. Validation en deux étapes : [2fa.directory](https://2fa.directory). Test de débit : Cloudflare. Les QR codes sont lus avec [ZXing](https://github.com/zxing/zxing) (Apache 2.0). Robustesse des mots de passe : [zxcvbn4j](https://github.com/nulab/zxcvbn4j) (MIT). Versions des navigateurs : Google, Mozilla, GitHub.

## Soutenir BoxSentry

BoxSentry est gratuit, open source, sans publicité ni pistage. S'il vous est utile, vous pouvez m'offrir un café sur Ko-fi : cela aide à maintenir l'appli et à ajouter de nouvelles vérifications.

<a href="https://ko-fi.com/marcosbox"><img src="https://ko-fi.com/img/githubbutton_sm.svg" alt="Ko-fi"></a>

## Avertissement

BoxSentry effectue des vérifications de base et donne des conseils : ce n'est pas un antivirus et il ne garantit pas que le téléphone soit sûr.

## Licence

[MIT](LICENSE) © Marco Giannini
