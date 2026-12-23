# Verifica dello sviluppatore Android (Google)

Dal 2027 Google applica in tutto il mondo la verifica degli sviluppatori: sui telefoni con i servizi Google si potranno installare normalmente solo le app registrate da uno sviluppatore verificato, anche se scaricate da GitHub, F-Droid o IzzyOnDroid. Senza registrazione BoxSentry resterebbe installabile solo con la procedura «avanzata» di Android o con ADB.

## Che account serve

- **Distribuzione completa**: necessaria per BoxSentry, che è pubblico. Costa 25 dollari una volta sola e richiede la verifica dell'identità con un documento.
- La **distribuzione limitata** (gratuita) non va bene: vale solo per pochi dispositivi autorizzati e solo per nomi di pacchetto mai usati prima, mentre BoxSentry è già distribuito.

Il tipo di account non si può cambiare dopo la creazione.

## Passi

1. Vai su [Android Developer Console](https://developer.android.com/developer-verification/guides/android-developer-console) con il tuo account Google, scegli **distribuzione completa** e completa la verifica dell'identità.
2. In **Package names** → **Register package name**:
   - nome del pacchetto: `com.marcosbox.boxsentry`
   - nome descrittivo: `BoxSentry`
   - impronta SHA-256 del certificato di firma: `FA:B7:9F:EA:8D:1C:0E:50:18:BE:FA:32:23:6C:E7:A1:50:B5:81:E5:0F:FD:C9:7C:07:B7:3D:16:4D:51:90:3C`
3. Poiché BoxSentry è già in circolazione, la console chiede la **prova di possesso** della chiave e mostra uno snippet da mettere in `assets/adi-registration.properties`.
4. Su GitHub apri **Actions** → **Verifica Google (prova di possesso)** → **Run workflow**, incolla lo snippet e avvia. Dopo qualche minuto, nella pagina della run, scarica l'artifact **BoxSentry-verifica-google** (è uno zip con l'APK firmato).
5. Carica `app-release.apk` nella console. Quando la registrazione è completata arriva un'email e lo stato diventa **Registered**.

Se in futuro firmi altre app con la stessa chiave e le registri nello stesso account, la prova di possesso non va ripetuta.
