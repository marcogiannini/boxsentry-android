# Changelog

Novità di ogni versione di BoxSentry per Android. Gli APK firmati sono nelle [Release](https://github.com/marcogiannini/boxsentry-android/releases).

<!-- File generato da tools/gen_changelog.py: modifica le note in .github/release-notes/ -->

## [0.9.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.9.0) — 2026-12-29

Blocca i numeri e i prefissi che vuoi, senza mandare niente a nessuno.

### Numeri e prefissi bloccati
- **Blocca un numero**: aprilo in Strumenti → Controllo numero, oppure tocca la notifica di una chiamata sospetta, e scegli «Blocca questo numero»
- **Blocca un prefisso**: utile con i call center che chiamano da numeri quasi uguali. Per esempio «02 9988» blocca tutti i numeri che iniziano così
- Prima di bloccare vedi quali numeri saranno coinvolti; se il prefisso è molto ampio BoxSentry ti avvisa, e non permette di bloccare un prefisso troppo corto come «+39»
- Le chiamate bloccate non fanno squillare il telefono: le trovi nel registro delle chiamate e in una notifica silenziosa. I numeri in rubrica non vengono mai bloccati
- Serve il filtro chiamate attivo (Android 10 o successivo): Panoramica → Protezione attiva

### Privacy
- La lista resta solo sul telefono: BoxSentry salva il numero o il prefisso e nient'altro, non tiene un registro delle chiamate e non mette la lista nel report
- Puoi togliere una voce alla volta o cancellare tutto con un tocco
- Informativa sulla privacy aggiornata. Nessun permesso nuovo

## [0.8.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.8.0) — 2026-12-28

Meno avvisi inutili e più attenzione a quello che cambia tra le tue app.

### «La conosco»
- Se BoxSentry segnala un'app che conosci e di cui ti fidi, puoi dirgli di non avvisarti più: apri l'avviso nella scheda App, tocca «Conosco una di queste app» e poi «La conosco». L'avviso non compare più e non conta nel punteggio
- Vale solo per quell'app e per quel motivo: se la stessa app ottiene un altro permesso, o se la disinstalli e la reinstalli, l'avviso torna
- Nella scheda Telefono si possono ignorare il debug USB, le opzioni sviluppatore e il root. Blocco schermo, cifratura, aggiornamenti e certificati restano sempre segnalati
- Gli avvisi ignorati sono elencati in fondo alla scheda, con il pulsante «Riattiva», e compaiono nel report

### Novità dall'ultimo controllo
- Nella scheda App, dal secondo controllo, vedi le app nuove e quelle che hanno ottenuto permessi delicati (accessibilità, SMS, notifiche, microfono, fotocamera, posizione…)
- Il controllo automatico ti avvisa se compare una nuova app installata fuori dagli store

### Nuovi controlli sulle app
- **Tastiere** aggiunte al telefono: vedono tutto ciò che scrivi
- **App che possono comparire sopra le altre**: è il trucco dei virus bancari per mostrare finte schermate di accesso
- **App che possono installarne altre** fuori dagli store
- Per le app arrivate da uno store sono solo informazioni; diventano «Da sistemare» se c'è anche un'app installata fuori dagli store

### Correzioni
- **App installate fuori dagli store**: le app installate aprendo un APK scaricato dal browser o ricevuto in chat potevano essere considerate come arrivate da uno store. Ora risultano «installate fuori dagli store» e, se hanno permessi pericolosi come l'accessibilità o la lettura degli SMS, l'avviso diventa più grave
- **Notifiche del controllo automatico**: arrivano solo quando c'è davvero qualcosa di nuovo o un problema diventa grave, non più se hai tolto un'app o se è solo passato un mese in più dall'ultima patch

Nessun permesso nuovo: tutto resta sul telefono. Dopo l'aggiornamento fai un controllo completo: il punteggio può scendere se hai app installate a mano con permessi pericolosi.

## [0.7.7](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.7) — 2026-12-26

Prova pratica del DNS.

### Cosa cambia
- **BoxSentry verifica davvero se il tuo DNS blocca i siti truffa**, qualunque sia: DNS privato di Android, router, o un tuo server di casa come Pi-hole o AdGuard Home (che dal solo nome non si poteva riconoscere). Prende alcuni siti di phishing ancora attivi dalle liste che già usa, controlla con un DNS non filtrato che esistano e poi vede se il DNS del telefono li blocca. Nessun sito viene aperto e non viene inviato niente di tuo
- La prova parte da sola durante il controllo completo (il risultato resta valido 6 ore per la stessa rete) e si può ripetere dalla scheda «Protezione attiva» con «Verifica il DNS di questa rete»
- Se il DNS blocca i siti truffa, la protezione DNS risulta attiva anche senza DNS privato, con il numero di siti bloccati
- Include le novità della 0.7.5 e 0.7.6: riconosce HaGeZi DNS, non insiste con Quad9 se usi già un tuo DNS e niente falsi allarmi con i DNS che filtrano

## [0.7.6](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.6) — 2026-12-26

Niente falsi allarmi con i DNS che filtrano.

### Cosa cambia
- Alcuni DNS che bloccano pubblicità e truffe (per esempio HaGeZi con le liste più severe, AdGuard o NextDNS) bloccano anche i nomi degli altri servizi DNS rispondendo `0.0.0.0`. BoxSentry poteva scambiarlo per un DNS falsificato; ora lo riconosce come blocco voluto e non dà più l'avviso grave
- Include le novità della 0.7.5: riconosce HaGeZi DNS e non insiste più con Quad9 se usi già un tuo DNS privato

## [0.7.5](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.5) — 2026-12-26

BoxSentry ora rispetta il DNS che hai già scelto.

### Cosa cambia
- Riconosce **HaGeZi DNS** (root, wurzn, juuri e ctif.hagezi.org, anche come indirizzi IP) come DNS che blocca phishing e malware: la protezione DNS risulta attiva
- Riconosce anche RethinkDNS, i profili personali di AdGuard DNS e il filtro di Mullvad che blocca la pubblicità
- Se usi un DNS privato che BoxSentry non conosce, non ti dice più che «non blocca i siti truffa» e non insiste con Quad9: spiega che, se il tuo DNS blocca phishing e malware, sei già a posto. Il consiglio su Quad9 resta disponibile, ma solo se lo chiedi tu
- Grazie all'utente che l'ha segnalato!

## [0.7.4](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.4) — 2026-12-25

Correzione per la tastiera.

### Cosa cambia
- Quando si apre la tastiera, la pagina ora si accorcia e si può scorrere: il campo in cui stai scrivendo (per esempio il numero di telefono in Identità) resta visibile sopra la tastiera invece di finirci sotto. Grazie a chi l'ha segnalato!

## [0.7.3](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.3) — 2026-12-25

Contatori della Panoramica tutti uguali.

### Cosa cambia
- «Grave», «Da sistemare» e «OK» ora funzionano allo stesso modo: toccandoli si apre l'elenco dei risultati, divisi per scheda, con dettagli, consigli e il pulsante «Vai a…» per aprire la scheda
- Anche un contatore a zero si può toccare: dice che non ci sono risultati in quella categoria

## [0.7.2](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.2) — 2026-12-25

Panoramica più comoda da usare.

### Cosa cambia
- I contatori «Grave», «Da sistemare» e «OK» sotto il punteggio ora si possono toccare
- Se i risultati stanno tutti in una scheda (per esempio Telefono), BoxSentry la apre subito: i problemi più importanti sono in cima
- Se sono in più schede, si apre un elenco con i risultati divisi per scheda, con i dettagli e i consigli, e il pulsante «Vai a…» per aprire ciascuna scheda

## [0.7.1](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.1) — 2026-12-25

Piccolo aggiornamento della schermata Informazioni.

### Cosa cambia
- Nuova scheda «Autore» in cima a Informazioni: chi ha creato l'app, l'email di contatto ([info@marcosbox.com](mailto:info@marcosbox.com)), il blog [marcosbox.com](https://marcosbox.com) e il codice sorgente su GitHub
- Toccando l'email si apre l'app di posta con il destinatario e l'oggetto già scritti

## [0.7.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.7.0) — 2026-12-24

Versione di preparazione per Google Play.

### Cosa cambia
- BoxSentry ora è costruito per Android 16 (target API 36), come richiesto da Google Play per le app nuove
- Ogni release contiene anche il pacchetto per Google Play (`BoxSentry-…-play.aab`): è la stessa app, ma senza il controllo degli aggiornamenti da GitHub e senza il link per le donazioni, come chiedono le regole di Play
- Nuova [informativa sulla privacy](https://github.com/marcogiannini/boxsentry-android/blob/main/PRIVACY.md) in italiano e inglese, con l'elenco di tutti i servizi esterni usati e dei dati che ricevono
- Grafica per la scheda negli store (immagine in evidenza 1024×500)

Per chi scarica l'APK da GitHub non cambia nulla: aggiornamenti e sezione «Sostieni BoxSentry» restano come prima.

## [0.6.3](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.6.3) — 2026-12-23

Piccola versione con il modo per sostenere BoxSentry.

### Novità
- Nuova sezione **Sostieni BoxSentry** nella schermata Informazioni: BoxSentry resta gratuito, open source e senza pubblicità né tracciamento; chi vuole può offrire un caffè su [Ko-fi](https://ko-fi.com/marcosbox)
- Pulsante «Sponsor» anche nella pagina GitHub del progetto

### Correzioni
- I titoli lunghi nella barra in alto, come «Mi hanno truffato: cosa faccio?», finiscono con i puntini invece di essere tagliati a metà

---

☕ Se BoxSentry ti è utile, puoi sostenerlo su [Ko-fi](https://ko-fi.com/marcosbox).

## [0.6.2](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.6.2) — 2026-12-23

Nuova icona: il logo di BoxSentry ora riempie l'icona invece di restare piccolo dentro un cerchio bianco.

### Icona
- Icona adattiva di Android: il logo è più grande, su sfondo scuro come l'app, e segue la forma scelta dal telefono (cerchio, quadrato arrotondato…)
- Versione monocromatica per le icone a tema di Android 13 e successivi
- Il logo dentro l'app e nel widget resta quello di sempre

## [0.6.1](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.6.1) — 2026-12-22

Versione correttiva: Google Play Protect bloccava l'installazione della 0.6.0 («App bloccata per proteggere il tuo dispositivo»).

### Cosa cambia
- Tolto l'avviso automatico sui messaggi truffa. Per funzionare chiedeva l'accesso alle notifiche, uno dei permessi che Play Protect blocca nelle app installate fuori dal Play Store perché lo usano i virus bancari
- BoxSentry non chiede più nessun permesso tra quelli considerati a rischio frode: niente accesso alle notifiche, agli SMS o all'accessibilità
- Il controllo dei messaggi resta disponibile come prima: dalla scheda Strumenti oppure condividendo un messaggio con BoxSentry da WhatsApp, Telegram o dall'app dei messaggi

Tutte le altre novità della 0.6.0 restano: guida «Mi hanno truffato», permessi sensibili, numero di telefono nei furti di dati, andamento del punteggio, widget e tema scuro.

## [0.6.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.6.0) — 2026-12-22

Una versione pensata per il momento in cui serve aiuto: una guida per chi è appena stato truffato, il controllo di chi può usare microfono, fotocamera e posizione, il numero di telefono nei furti di dati, l'avviso automatico sui messaggi truffa, il widget e il tema scuro.

### «Mi hanno truffato: cosa faccio?»
- Nuovo strumento, in cima alla scheda Strumenti: una guida che funziona anche senza internet, con i passi da fare subito e nell'ordine giusto
- Sei casi: dati della carta o codici dati al truffatore, bonifico o pagamento, account o password rubati, app installata o controllo remoto del telefono, SIM che smette di funzionare (SIM swap), denuncia e prove
- Per l'Italia indica la denuncia alla Polizia Postale (commissariatodips.it); nelle altre lingue i servizi del rispettivo Paese

### Microfono, fotocamera e posizione
- Nella scheda App, dopo il controllo, un elenco delle app che possono usare microfono, fotocamera e posizione, con in evidenza quelle che vedono la posizione «sempre»
- Per ogni app, il pulsante «Gestisci» apre la pagina dove togliere i permessi

### Numero di telefono nei furti di dati
- Nella scheda Identità, come nella versione desktop: consigli contro SIM swap e smishing e, per i numeri italiani, il Registro pubblico delle opposizioni
- Con una chiave LeakCheck (facoltativa, salvata solo sul telefono) il controllo del numero nei furti di dati è automatico

### Avviso sui messaggi truffa (facoltativo)
- Nuova voce della Protezione attiva, spenta di default: con l'accesso alle notifiche, BoxSentry analizza sul telefono e senza internet SMS, WhatsApp, Telegram, Gmail e le altre app di messaggi ed email
- Se un messaggio sembra una truffa arriva un avviso con il motivo (link pericoloso, richiesta di codici, finto familiare…); toccandolo si apre l'analisi completa
- Il testo dei messaggi non viene salvato né inviato. Sui telefoni con Android 13 e successivi, per le app installate fuori dagli store, Android chiede di consentire le «impostazioni con limitazioni»: l'app spiega come fare

### Panoramica, widget e tema
- Grafico con l'andamento del punteggio di sicurezza nei controlli
- Widget per la schermata Home con l'ultimo punteggio e i pulsanti per controllare un link, leggere un QR code o controllare un messaggio
- Tema scuro come predefinito, come nella versione desktop; in Informazioni si può scegliere chiaro o come il sistema

### F-Droid e IzzyOnDroid
- Build riproducibile (niente informazioni sul commit nell'APK) e cartella `fdroid/` con i metadati per F-Droid e il testo della richiesta per IzzyOnDroid

## [0.5.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.5.0) — 2026-12-20

BoxSentry ora protegge anche in modo attivo: controlla i link prima che si aprano, segnala le chiamate truffa e ti aiuta ad attivare un DNS che blocca i siti di phishing. Tutto si attiva dalla nuova sezione **Protezione attiva** nella Panoramica.

### Controllo dei link in ingresso
- BoxSentry si può impostare come app per aprire i link: quando tocchi un link in un SMS, su WhatsApp, Telegram o in un'email, viene controllato con le stesse regole dello strumento «Controllo link» e poi aperto nel tuo browser
- Se il link è sospetto o compare nelle liste di phishing, BoxSentry ti ferma e spiega perché: puoi non aprirlo oppure aprirlo comunque
- I siti ufficiali noti (banche, Poste, Amazon, Google…) si aprono subito; gli altri link senza problemi si aprono dopo il controllo, senza passaggi in più. Si può scegliere di vedere sempre il risultato
- Il browser che apre i link si sceglie al primo utilizzo e si cambia nella Panoramica
- Le liste di phishing vengono salvate sul telefono: il controllo è veloce e funziona anche con la rete lenta

### Filtro chiamate truffa (Android 10 e successivi)
- BoxSentry può diventare l'app «filtro chiamate» di Android: quando ti chiama un numero che non hai in rubrica, lo controlla sul telefono
- Se il numero è a pagamento, satellitare o di un Paese da cui partono le chiamate «a squillo», ricevi subito una notifica con il consiglio di non richiamare; toccandola si apre il controllo del numero
- A scelta, le chiamate sospette possono essere rifiutate: il telefono non squilla e la chiamata resta nel registro
- Le chiamate dai numeri in rubrica non vengono mai viste da BoxSentry

### DNS che blocca i siti truffa
- La Panoramica e la scheda Telefono mostrano se il DNS privato blocca phishing e malware (Quad9, Cloudflare for Families, AdGuard DNS, DNS4EU, CleanBrowsing, Mullvad) oppure cifra soltanto
- Una guida passo passo, con il pulsante per copiare dns.quad9.net e aprire le impostazioni, aiuta ad attivarlo anche sui telefoni Samsung e Xiaomi

### Privacy
- Nessun permesso nuovo: si usano i ruoli di sistema di Android (app per i link e filtro chiamate), che attivi tu e puoi togliere in qualsiasi momento da Impostazioni → App → App predefinite
- Il filtro chiamate funziona solo sul telefono, senza rete

## [0.4.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.4.0) — 2026-12-17

### Controllo automatico
- In Informazioni → Controllo automatico puoi far controllare il telefono ogni giorno in background: BoxSentry rifà i controlli del telefono e delle app e ti avvisa con una notifica solo se compare un problema nuovo (per esempio un'app appena installata con permessi pericolosi)
- Nella scheda Identità, dopo aver controllato un'email, puoi aggiungerla al controllo automatico: ricevi una notifica se compare in un nuovo furto di dati. Le email restano salvate solo sul telefono
- Il controllo parte solo con la connessione attiva e la batteria non scarica; su Android 13 e successivi viene chiesto il permesso per le notifiche

### Scorciatoie
- Tenendo premuta l'icona di BoxSentry compaiono «Controlla un link», «Leggi un QR code» e «Controlla un messaggio»
- Nuovo riquadro «Controlla con BoxSentry» per le impostazioni rapide: apre subito il controllo dei messaggi, dove «Incolla» inserisce l'SMS o il link appena copiato

### Password
- La robustezza delle password ora è stimata con zxcvbn, come in molti password manager: riconosce parole comuni, nomi, date, sequenze e righe della tastiera, indica il tempo stimato per indovinarla e dà suggerimenti in italiano

### Dalla versione desktop
- **Browser da aggiornare** (scheda App): confronta Chrome, Edge, Firefox, Brave e Android System WebView con l'ultima versione stabile
- **Controllo dominio email** (nuovo strumento): per chi ha un indirizzo con un dominio suo, controlla SPF, DKIM, DMARC, MX e DNSSEC, cioè se qualcuno può spedire email false a suo nome
- **Router e telecamere** (scheda Telefono, in Wi-Fi): porte aperte in automatico sul router con UPnP, telecamere che si annunciano nella rete (ONVIF) e avviso grave se una telecamera è raggiungibile da internet

### Report e distribuzione
- Il report di sicurezza si può condividere anche in PDF, con i colori e i consigli per ogni problema
- Aggiunti il file CHANGELOG.md e i metadati per F-Droid (descrizioni nelle 5 lingue, icona e note di versione)

### Privacy
- Nuovo permesso per le notifiche, chiesto solo se attivi il controllo automatico. Router e telecamere si cercano solo nella rete Wi-Fi di casa; i nuovi servizi contattati sono elencati in Informazioni e nel README

## [0.3.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.3.0) — 2026-12-14

### Aggiornamenti senza permessi speciali
- L'app non chiede più il permesso «Installare app» e non scarica APK da sola: quando c'è una versione nuova, la scheda nella Panoramica mostra le novità e il pulsante **Scarica** apre il download nel browser, dalla pagina ufficiale su GitHub
- Il controllo all'avvio resta e si può disattivare in Informazioni → Aggiornamenti
- Questa modifica toglie il comportamento che Google Play Protect associa ai virus che scaricano altre app e che aveva fatto bloccare la 0.2.0

### Dalla versione desktop
- **Controllo mittente email** (nuovo strumento): incolla il mittente di un'email sospetta, nome compreso. Sul telefono cerca le imitazioni di banche, Poste, corrieri ed enti (lettere scambiate, caratteri di altri alfabeti, errori di battitura, marchio dentro un dominio non ufficiale o all'inizio dell'indirizzo), nomi visualizzati che ingannano e caselle gratuite che fingono di essere aziende. Online controlla se il dominio esiste e riceve email, SPF e DMARC (DNS cifrato di Cloudflare), la data di registrazione (RDAP), gli indirizzi usa e getta e le segnalazioni su StopForumSpam
- **Test di velocità** (nuovo strumento): latenza, jitter, download e upload con i server di Cloudflare
- **La tua connessione** (scheda Telefono): IP locale, IP pubblico IPv4 e IPv6, operatore e server DNS in uso, con il nome dei servizi DNS più noti
- **Proxy**: avviso se il traffico web passa da un proxy
- **Certificati radice aggiunti dall'utente**: avviso, grave se sono di strumenti noti per intercettare il traffico cifrato
- **File hosts**: avviso se devia o blocca siti importanti (banche, Google, aggiornamenti)
- **Verifica in due passaggi**: se la tua email compare in un furto di dati, per i servizi coinvolti trovi il link alla guida per attivarla (da 2fa.directory)
- **Report di sicurezza**: dopo il controllo, il pulsante «Condividi il report» nella Panoramica crea un riepilogo in testo semplice da inviare o salvare

### Privacy
- Nessun nuovo permesso. I nuovi servizi contattati sono elencati in Informazioni e nel README: Cloudflare (DNS cifrato e test di velocità), Team Cymru (operatore), StopForumSpam, l'elenco degli indirizzi usa e getta e 2fa.directory

## [0.2.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.2.0) — 2026-12-14

### Nuovi strumenti
La scheda Strumenti ora è un menu: ogni strumento si apre nella sua schermata e si torna indietro con la freccia o con il tasto Indietro.

- **Controllo messaggio**: incolla un SMS, un'email o un messaggio di chat (oppure condividilo con BoxSentry) e scopri se ha i segnali tipici delle truffe, in italiano, inglese, francese, tedesco e spagnolo: fretta e minacce di blocco, problemi al conto o alla carta, richieste di codici e password, finti pacchi, soldi e premi, «Ciao mamma, ho cambiato numero», app di controllo remoto, finti enti. Vengono controllati anche i link, i numeri di telefono e gli IBAN contenuti nel messaggio
- **Controllo QR code**: fotografa un QR code o scegli uno screenshot (anche condividendolo con BoxSentry). Viene letto senza aprirlo e si vede cosa contiene: link (con il controllo completo), reti Wi-Fi, richieste di pagamento SEPA, numeri, SMS e criptovalute
- **Controllo numero**: Paese del numero, numeri a pagamento (899, 892, 166, 144…), SMS a sovrapprezzo, reti satellitari e Paesi da cui partono le chiamate «a squillo», compresi i numeri dei Caraibi con +1 che sembrano americani
- **Controllo IBAN**: prima di un bonifico verifica le cifre di controllo e la lunghezza, mostra il Paese e, per gli IBAN italiani, la banca (codice ABI) e se è una carta prepagata
- **Controllo file e APK**: calcola SHA-256, SHA-1 e MD5 di un file e li confronta con l'impronta pubblicata. Per gli APK mostra pacchetto, versione e firma, i poteri usati dai virus bancari (accessibilità, amministratore del dispositivo, notifiche, SMS) e se la firma è la stessa dell'app già installata

### Aggiornamento automatico
- All'avvio BoxSentry controlla su GitHub se c'è una versione nuova e la mostra nella Panoramica, con le novità
- Con un tocco scarica l'APK, ne verifica l'impronta con il file SHA256SUMS della release e controlla che sia firmato con la stessa chiave dell'app installata; poi lo passa all'installatore di Android, che chiede conferma
- La prima volta Android chiede di consentire a BoxSentry di installare app: si apre direttamente l'impostazione giusta
- In Informazioni → Aggiornamenti si può disattivare il controllo all'avvio o controllare a mano
- Se BoxSentry è stato installato da F-Droid, Google Play o un altro store, gli aggiornamenti restano allo store e il controllo su GitHub non viene fatto

### Condividi
- Se condividi con BoxSentry un messaggio intero, viene analizzato tutto il messaggio; se condividi solo un link, si apre il controllo del link come prima
- Si possono condividere con BoxSentry anche le immagini, per leggere i QR code dagli screenshot

### Generatore di password
- La password copiata viene segnata come dato sensibile (Android 13 e successivi non la mostrano nell'anteprima) e viene cancellata dagli appunti dopo un minuto

### Privacy
- Messaggi, QR code, numeri, IBAN e file vengono analizzati sul telefono; dei messaggi e dei QR code escono solo i link, per il controllo dei link
- La fotocamera si usa tramite l'app Fotocamera del telefono, senza chiedere il permesso
- Nuovo permesso «Installare app», usato solo per installare gli aggiornamenti di BoxSentry, sempre con la tua conferma
- Il controllo degli aggiornamenti chiede a GitHub solo qual è l'ultima versione, senza inviare dati personali

## [0.1.1](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.1.1) — 2026-12-14

### Controllo link
- I link accorciati vengono espansi seguendo tutti i passaggi, non solo il primo, e il controllo viene fatto sulla destinazione finale; i passaggi intermedi sono elencati nel risultato
- Riconosciuti come accorciatori anche share.google, g.co, goo.gl, youtu.be, amzn.to, amzn.eu, a.co, fb.me, lnkd.in, spoti.fi, bit.do e qrco.de
- I link di condivisione di Google (share.google) non vengono più segnalati come imitazione di Google
- Riconosciute le pagine di uscita di Google, Facebook, Instagram, Messenger, YouTube e Reddit (es. google.com/url?q=…): la vera destinazione viene letta dal link, senza aprirlo
- Letti anche i reindirizzamenti scritti nella pagina (meta refresh e JavaScript)
- Durante l'espansione vengono contattati solo gli accorciatori e i siti ufficiali delle aziende: il primo sito sconosciuto è la destinazione e non viene aperto

## [0.1.0](https://github.com/marcogiannini/boxsentry-android/releases/tag/v0.1.0) — 2026-12-13

Prima versione di **BoxSentry per Android**, il controllo di sicurezza e privacy di Marco's Box.

### Telefono
- Data delle patch di sicurezza e versione di Android ancora supportata
- Blocco schermo, cifratura della memoria, debug USB e opzioni sviluppatore
- Segnalazione dei telefoni con i permessi di root

### Rete
- Wi-Fi aperta o con protezione WEP
- DNS privato, VPN attiva e DNS che falsifica le risposte
- Porte aperte e vulnerabilità note sul tuo IP pubblico (Shodan InternetDB, solo in Wi-Fi senza VPN)

### App
- App con l'accessibilità attiva, amministratori del dispositivo, app che leggono le notifiche o gli SMS
- App installate fuori dagli store e app molto vecchie
- Gravità più alta se l'app con permessi pericolosi è stata installata fuori dagli store

### Identità
- Email nei furti di dati (XposedOrNot e LeakCheck)
- Password già rubate con Have I Been Pwned: la password non lascia il telefono (k-anonimato)

### Strumenti
- Controllo dei link sospetti, anche con «Condividi» da WhatsApp, SMS o email: marchi imitati, nomi quasi uguali, lettere di altri alfabeti, link accorciati, età del dominio e liste di phishing
- Generatore di password e passphrase
- Ricerca delle foto con la posizione GPS e rimozione delle coordinate

### Altro
- Interfaccia in italiano, inglese, francese, tedesco e spagnolo (lingua scelta da Android, anche per singola app da Android 13)
- Tema chiaro e scuro con i colori di Marco's Box
- Nessun account, nessuna pubblicità, nessuna statistica d'uso
