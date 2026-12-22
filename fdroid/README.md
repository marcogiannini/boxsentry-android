# BoxSentry su F-Droid e IzzyOnDroid

Questa cartella contiene quello che serve per pubblicare BoxSentry negli store di app libere. Non viene usata dalla build.

## F-Droid (repository ufficiale)

1. Crea un account su [GitLab](https://gitlab.com) e fai un fork di [fdroiddata](https://gitlab.com/fdroid/fdroiddata).
2. Nel fork crea un ramo `com.marcosbox.boxsentry` e copia `com.marcosbox.boxsentry.yml` in `metadata/`.
3. Apri una merge request verso `fdroid/fdroiddata` usando il modello «App inclusion». La pipeline di GitLab compila l'app: se segnala errori, si correggono nel file e si fa un nuovo commit nello stesso ramo.
4. Quando l'app è accettata, F-Droid controlla da solo i nuovi tag `vX.Y.Z` e pubblica le versioni successive.

### Build riproducibile

Il file usa `Binaries` e `AllowedAPKSigningKeys`: F-Droid compila l'app dal tag e la confronta con l'APK della Release. Se sono identici, pubblica l'APK firmato con la chiave di BoxSentry, così chi l'ha installato da GitHub può aggiornare da F-Droid e viceversa.

Per avere APK identici, `app/build.gradle.kts` esclude le informazioni sul commit (`vcsInfo.include = false`) e i metadati delle dipendenze (`dependenciesInfo`). Se la pipeline di F-Droid segnala che gli APK non coincidono, si può togliere `Binaries` e `AllowedAPKSigningKeys`: F-Droid firmerà con la sua chiave, ma chi passa da GitHub a F-Droid dovrà disinstallare e reinstallare.

Impronta SHA-256 del certificato di firma: `fab79fea8d1c0e5018befa32236ce7a150b581e50ffdc97c07b73d164d51903c`

### Aggiornamenti dentro l'app

Se BoxSentry è stato installato da F-Droid, il controllo degli aggiornamenti su GitHub si disattiva da solo (l'app riconosce lo store che l'ha installata), quindi non serve una versione diversa per F-Droid.

### Da fare prima dell'invio

- Screenshot: almeno 2-4 schermate in `fastlane/metadata/android/en-US/images/phoneScreenshots/` (1.png, 2.png…), fatti dal telefono. Consigliate: Panoramica con la Protezione attiva, un link sospetto fermato, il controllo di un messaggio, la guida «Mi hanno truffato».

## IzzyOnDroid

IzzyOnDroid usa direttamente l'APK delle Release, firmato con la tua chiave, e in genere accetta le app in pochi giorni.

1. Leggi i [criteri di inclusione](https://gitlab.com/IzzyOnDroid/repo/-/wikis/Inclusion-Policy).
2. Apri una richiesta nel loro sistema di segnalazioni con il testo qui sotto.

### Testo della richiesta

> **App:** BoxSentry — https://github.com/marcogiannini/boxsentry-android
> **Licenza:** MIT
> **Descrizione:** app di sicurezza e privacy per Android: controlla impostazioni del telefono, app con permessi pericolosi e rete, cerca email e password nei furti di dati e aiuta a riconoscere le truffe (link, messaggi, QR code, numeri, IBAN, mittenti email). Protezione attiva facoltativa: controllo dei link in ingresso, filtro chiamate, avviso sui messaggi truffa.
> **APK:** allegato a ogni Release su GitHub (`BoxSentry-X.Y.Z-android.apk`), firmato, con `SHA256SUMS`. Metadati fastlane in 5 lingue nel repository.
> **Permessi delicati:** `QUERY_ALL_PACKAGES` serve a trovare le app con permessi pericolosi; l'accesso alle notifiche (facoltativo, spento di default) serve ad analizzare sul telefono i messaggi in arrivo. Nessun permesso di installazione di app.
> **Servizi online:** elencati nel README e nella schermata Informazioni dell'app (anti-feature NonFreeNet).
> **Sviluppo:** l'app è stata ideata da me e scritta con l'aiuto di un'intelligenza artificiale (Claude); il codice è interamente pubblico e ogni release è compilata da GitHub Actions.
