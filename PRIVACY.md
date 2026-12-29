# Informativa sulla privacy di BoxSentry per Android

*[English version below](#privacy-policy-boxsentry-for-android)*

Ultimo aggiornamento: 29 dicembre 2026

BoxSentry per Android («l'app») è un'app gratuita e open source sviluppata da Marco Giannini (Marco's Box, [marcosbox.com](https://www.marcosbox.com)). Questa informativa spiega quali dati usa l'app e dove vanno.

## In breve

- L'app **non ha account**, **non mostra pubblicità** e **non raccoglie statistiche d'uso**. Non usa strumenti di analisi né di tracciamento.
- Lo sviluppatore **non riceve nessun dato**: non esiste un server di BoxSentry.
- La maggior parte dei controlli avviene **solo sul telefono**. Alcuni controlli, avviati dall'utente o attivati da lui, inviano il minimo indispensabile a servizi esterni, elencati qui sotto.

## Dati che restano sul telefono

Restano sul telefono, senza essere inviati a nessuno:

- le impostazioni del telefono, l'elenco delle app installate e i loro permessi;
- il testo dei messaggi, dei QR code, dei numeri di telefono, degli IBAN e dei file che l'utente fa controllare (per messaggi e QR code vengono controllati online solo i link che contengono);
- l'elenco delle app viste nell'ultimo controllo, con i loro permessi delicati, e gli avvisi che l'utente ha scelto di ignorare, salvati nella memoria privata dell'app;
- lo storico del punteggio, le preferenze, le email scelte per il controllo automatico e l'eventuale chiave LeakCheck, salvati nella memoria privata dell'app;
- il numero di chi chiama, quando il filtro chiamate è attivo: viene analizzato solo sul telefono e Android non lo passa all'app per i contatti in rubrica. BoxSentry non tiene un registro delle chiamate;
- i numeri e i prefissi che l'utente sceglie di bloccare, salvati nella memoria privata dell'app: solo il numero o il prefisso, senza nomi, date o note. Non compaiono nel report, non vengono condivisi con altri utenti e si cancellano uno per uno, tutti insieme con «Cancella tutta la lista» o disinstallando l'app.

## Dati inviati a servizi esterni

Questi invii avvengono solo quando l'utente usa la funzione corrispondente:

- **Email nei furti di dati**: l'indirizzo email viene inviato a XposedOrNot (xposedornot.com) e, se l'utente ha inserito una chiave, a LeakCheck (leakcheck.io).
- **Password già rubate**: viene inviato a Have I Been Pwned (pwnedpasswords.com) solo l'inizio (5 caratteri) dell'impronta SHA-1 della password, mai la password (metodo k-anonimato).
- **Numero di telefono nei furti di dati**: solo se l'utente ha inserito una propria chiave LeakCheck, il numero viene inviato a LeakCheck (leakcheck.io).
- **Controllo dei link** (anche quando BoxSentry è l'app per aprire i link): l'indirizzo viene verificato con le liste di phishing di OpenPhish e Phishing Army (scaricate sul telefono) e con RDAP (rdap.org) per la data di registrazione del dominio; i link accorciati vengono seguiti per scoprire la destinazione. Il sito non viene aperto da BoxSentry.
- **Prova del DNS** (durante il controllo completo o con «Verifica il DNS di questa rete»): BoxSentry prende alcuni siti di phishing dalle liste di OpenPhish e Phishing Army, chiede al DNS su HTTPS di Cloudflare o di Google se esistono e poi vede se il DNS del telefono li blocca. Si inviano solo nomi di siti di phishing pubblici, niente di tuo, e i siti non vengono aperti.
- **Mittente email e dominio email**: il dominio viene verificato con il DNS cifrato di Cloudflare, con RDAP e con StopForumSpam; l'elenco degli indirizzi usa e getta viene scaricato da GitHub.
- **Rete**: l'indirizzo IP pubblico viene letto con ipify; in Wi-Fi senza VPN, le porte aperte sull'IP pubblico vengono controllate con Shodan InternetDB; l'operatore viene chiesto a Team Cymru tramite DNS.
- **Browser da aggiornare**: le ultime versioni vengono chieste a Google, Mozilla e GitHub (nessun dato dell'utente).
- **Verifica in due passaggi**: l'elenco dei servizi viene scaricato da 2fa.directory.
- **Test di velocità**: usa i server di Cloudflare.

Ognuno di questi servizi ha la propria informativa sulla privacy. BoxSentry non invia a questi servizi altri dati oltre a quelli indicati.

## Permessi

- **Internet e stato della rete**: per i controlli online e della rete.
- **Elenco delle app installate**: per trovare le app con permessi pericolosi, le app installate fuori dagli store e i browser da aggiornare. L'elenco non esce dal telefono.
- **Foto**: solo per la ricerca delle foto con la posizione GPS, quando l'utente la avvia.
- **Notifiche**: per gli avvisi del controllo automatico e del filtro chiamate.
- **Ruoli di sistema** (app per i link, filtro chiamate): solo se l'utente li attiva; si tolgono da Impostazioni → App → App predefinite.

## Minori

L'app non è rivolta ai bambini e non raccoglie consapevolmente dati di minori.

## Modifiche e contatti

Le modifiche a questa informativa vengono pubblicate in questa pagina. Per domande: [segnalazioni su GitHub](https://github.com/marcogiannini/boxsentry-android/issues) o il modulo di contatto su [marcosbox.com](https://www.marcosbox.com).

---

# Privacy policy: BoxSentry for Android

Last updated: 29 December 2026

BoxSentry for Android ("the app") is a free, open-source app developed by Marco Giannini (Marco's Box, [marcosbox.com](https://www.marcosbox.com)). This policy explains what data the app uses and where it goes.

## Summary

- The app has **no accounts**, **no ads** and **no usage statistics**. It uses no analytics or tracking tools.
- The developer **receives no data**: there is no BoxSentry server.
- Most checks run **only on the phone**. Some checks, started or enabled by the user, send the minimum needed to the external services listed below.

## Data that stays on the phone

The following stays on the phone and is not sent anywhere: the phone's settings, the list of installed apps and their permissions; the text of messages, QR codes, phone numbers, IBANs and files the user checks (for messages and QR codes only the links they contain are checked online); the list of apps seen in the last check with their sensitive permissions, ignored warnings, score history, preferences, emails chosen for the automatic check and any LeakCheck key, stored in the app's private storage; the caller's number when the call filter is on, analysed only on the phone (Android does not pass calls from contacts to the app; BoxSentry keeps no call log); the numbers and prefixes the user chooses to block, stored in the app's private storage as just the number or prefix, with no names, dates or notes. They are not in the report, are not shared with other users, and can be deleted one by one, all at once with «Delete the whole list», or by uninstalling the app.

## Data sent to external services

Only when the user uses the related feature:

- **Email in data breaches**: the email address is sent to XposedOrNot and, if the user entered a key, to LeakCheck.
- **Stolen passwords**: only the first 5 characters of the password's SHA-1 hash are sent to Have I Been Pwned, never the password (k-anonymity).
- **Phone number in data breaches**: only if the user entered their own LeakCheck key, the number is sent to LeakCheck.
- **Link check** (also when BoxSentry is the app that opens links): the address is checked against the OpenPhish and Phishing Army lists (downloaded to the phone) and with RDAP (rdap.org) for the domain's registration date; short links are followed to find their destination. BoxSentry does not open the site.
- **DNS test** (during the full check or with «Test this network's DNS»): BoxSentry takes a few phishing sites from the OpenPhish and Phishing Army lists, asks Cloudflare's or Google's DNS over HTTPS whether they exist, then checks whether the phone's DNS blocks them. Only names of public phishing sites are sent, nothing about you, and the sites are never opened.
- **Email sender and email domain**: the domain is checked with Cloudflare encrypted DNS, RDAP and StopForumSpam; the disposable address list is downloaded from GitHub.
- **Network**: the public IP is read with ipify; on Wi-Fi without VPN, open ports on the public IP are checked with Shodan InternetDB; the provider is looked up with Team Cymru via DNS.
- **Browser updates**: the latest versions are requested from Google, Mozilla and GitHub (no user data).
- **Two-step verification**: the list of services is downloaded from 2fa.directory.
- **Speed test**: uses Cloudflare's servers.

Each service has its own privacy policy. BoxSentry sends them nothing beyond what is listed.

## Permissions

Internet and network state (online and network checks); list of installed apps (to find apps with dangerous permissions, apps installed outside stores and outdated browsers; the list never leaves the phone); photos (only for the GPS photo search, when the user starts it); notifications (automatic check and call filter alerts); system roles (link app, call screening) only if the user turns them on.

## Children

The app is not directed at children and does not knowingly collect data from minors.

## Changes and contact

Changes to this policy are published on this page. Questions: [GitHub issues](https://github.com/marcogiannini/boxsentry-android/issues) or the contact form on [marcosbox.com](https://www.marcosbox.com).
