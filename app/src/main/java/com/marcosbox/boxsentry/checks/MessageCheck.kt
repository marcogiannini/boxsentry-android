package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R
import java.text.Normalizer

/**
 * Analisi di un messaggio sospetto (SMS, email, chat): cerca le frasi tipiche delle truffe in cinque
 * lingue e controlla i link, i numeri di telefono e gli IBAN che contiene. Il testo resta sul telefono:
 * escono solo i controlli dei link, come nello strumento dei link.
 */
object MessageCheck {

    enum class Signal { URGENCY, ACCOUNT, CREDENTIALS, PARCEL, MONEY, PRIZE, FAMILY, REMOTE, AUTHORITY }

    /** Parole e frasi (minuscole, senza accenti). Le parole corte valgono solo intere, le lunghe anche come inizio di parola. */
    val KEYWORDS: Map<Signal, List<String>> = mapOf(
        Signal.URGENCY to listOf(
            "urgente", "urgenza", "immediatamente", "entro 24", "entro 48", "entro oggi", "ultimo avviso", "sospes", "bloccat", "scadut", "scade oggi", "verra chiuso", "verra disattivat", "disattivat",
            "urgent", "immediately", "within 24", "within 48", "final notice", "last warning", "suspended", "blocked", "locked", "will be closed", "deactivated",
            "immediatement", "sous 24", "sous 48", "dernier avis", "dernier rappel", "suspendu", "bloque", "sera ferme", "desactive",
            "dringend", "sofort", "innerhalb von 24", "letzte mahnung", "gesperrt", "deaktiviert", "wird geschlossen",
            "inmediatamente", "en 24 horas", "ultimo aviso", "suspendid", "bloquead", "sera cerrad", "desactivad",
        ),
        Signal.ACCOUNT to listOf(
            "il tuo conto", "la tua carta", "accesso anomalo", "accesso non autorizzato", "attivita sospetta", "attivita insolita", "verifica i tuoi dati", "aggiorna i tuoi dati", "conferma i tuoi dati", "dispositivo non riconosciuto",
            "your account", "your card", "unusual activity", "suspicious activity", "unauthorized", "unauthorised", "verify your", "confirm your", "update your",
            "votre compte", "votre carte", "activite inhabituelle", "activite suspecte", "verifiez vos", "confirmez vos", "mettre a jour vos",
            "ihr konto", "dein konto", "ihre karte", "ungewohnliche aktivitat", "verdachtige aktivitat", "bestatigen sie", "verifizieren sie", "aktualisieren sie",
            "tu cuenta", "su cuenta", "tu tarjeta", "actividad inusual", "actividad sospechosa", "verifica tus", "confirma tus", "actualiza tus",
        ),
        Signal.CREDENTIALS to listOf(
            "otp", "codice otp", "codice di verifica", "codice che hai ricevuto", "codice ricevuto", "pin", "password", "credenziali", "cvv", "numero della carta", "dati della carta",
            "verification code", "the code you received", "card number", "card details", "login details",
            "code de verification", "code recu", "mot de passe", "code pin", "cryptogramme", "numero de carte",
            "bestatigungscode", "verifizierungscode", "passwort", "kartennummer", "zugangsdaten",
            "codigo de verificacion", "codigo que has recibido", "contrasena", "numero de tarjeta", "credenciales",
        ),
        Signal.PARCEL to listOf(
            "pacco", "spedizion", "consegna", "giacenza", "dogan", "corriere",
            "parcel", "package", "delivery", "shipment", "customs", "courier",
            "colis", "livraison", "douane",
            "paket", "sendung", "zustellung", "zoll", "lieferung",
            "paquete", "envio", "entrega", "aduana", "mensajero",
        ),
        Signal.MONEY to listOf(
            "premio", "rimborso", "bonifico", "ricarica", "gift card", "buono regalo", "criptovalut", "bitcoin", "investiment", "guadagn", "eredita", "mandami", "prestami", "spese di spedizione", "spese di consegna", "pagare le spese",
            "prize", "refund", "bank transfer", "wire transfer", "send me money", "crypto", "investment", "earn", "inheritance", "shipping fee", "delivery fee", "customs fee",
            "remboursement", "virement", "carte cadeau", "investissement", "heritage", "frais de livraison", "frais de douane", "frais de port",
            "ruckerstattung", "uberweisung", "gutschein", "geschenkkarte", "krypto", "investition", "erbschaft", "versandkosten", "zollgebuhr",
            "reembolso", "transferencia", "bizum", "tarjeta regalo", "cripto", "inversion", "herencia", "gastos de envio", "tasas de aduana",
        ),
        Signal.PRIZE to listOf(
            "hai vinto", "vincitore", "sei stato selezionato",
            "you won", "you have won", "winner", "you have been selected",
            "vous avez gagne", "gagnant", "vous avez ete selectionne",
            "gewonnen", "gewinner", "sie wurden ausgewahlt",
            "has ganado", "ganador", "has sido seleccionado",
        ),
        Signal.FAMILY to listOf(
            "ciao mamma", "ciao papa", "ho cambiato numero", "nuovo numero", "telefono rotto", "mi si e rotto",
            "hi mum", "hi mom", "hi dad", "new number", "my phone broke", "lost my phone",
            "coucou maman", "salut maman", "salut papa", "nouveau numero", "telephone casse",
            "hallo mama", "hallo papa", "neue nummer", "handy kaputt", "handy ist kaputt",
            "hola mama", "hola papa", "nuevo numero", "se me rompio", "movil roto",
        ),
        Signal.REMOTE to listOf(
            "anydesk", "teamviewer", "quicksupport", "rustdesk", "airdroid", "file apk",
            "installa l'app", "scarica l'app", "installa questa app",
            "install the app", "download the app", "install this app",
            "installez l'application", "telechargez l'application",
            "installieren sie die app", "laden sie die app",
            "instala la app", "descarga la app", "instala la aplicacion",
        ),
        Signal.AUTHORITY to listOf(
            "polizia", "carabinieri", "guardia di finanza", "agenzia delle entrate", "inps", "tribunale", "multa", "sanzione", "pignoramento",
            "police", "tax office", "court",
            "gendarmerie", "impots", "amende", "ameli",
            "polizei", "finanzamt", "bussgeld", "gericht",
            "policia", "hacienda", "agencia tributaria", "dgt",
        ),
    )

    private val compiled: Map<Signal, List<Pair<String, Regex>>> = KEYWORDS.mapValues { (_, words) ->
        words.map { w ->
            val k = norm(w)
            val end = if (k.length <= 5) "\\b" else ""
            k to Regex("\\b" + Regex.escape(k) + end)
        }
    }

    /** Minuscole, senza accenti, apostrofi dritti, «ß» come «ss». */
    fun norm(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace('’', '\'').replace('`', '\'')
        .replace("ß", "ss")

    /** Segnali trovati, con le parole che li hanno fatti scattare. */
    fun signals(text: String): Map<Signal, List<String>> {
        val t = norm(text)
        return compiled.mapValues { (_, list) -> list.filter { (_, re) -> re.containsMatchIn(t) }.map { it.first } }
            .filterValues { it.isNotEmpty() }
    }

    private val TLDS = setOf("com", "it", "net", "org", "info", "xyz", "top", "link", "app", "io", "me", "ly", "co", "eu", "de", "fr", "es", "online", "site", "shop", "click", "live", "icu", "cc", "biz", "vip")

    /** Link nel testo: con http/www, oppure nomi di dominio scritti senza (es. «poste-verifica.info/login»). */
    fun urls(text: String): List<String> {
        val out = mutableListOf<String>()
        Regex("(https?://|www\\.)[^\\s<>\"']+", RegexOption.IGNORE_CASE).findAll(text).forEach { out += it.value.trimEnd('.', ',', ';', ')', '!', '?', ':') }
        val rest = Regex("(https?://|www\\.)[^\\s<>\"']+", RegexOption.IGNORE_CASE).replace(text, " ")
        Regex("(?<![@\\w.-])([a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.([a-z]{2,24}))(/[^\\s<>\"']*)?", RegexOption.IGNORE_CASE).findAll(rest).forEach { m ->
            val tld = m.groupValues[2].lowercase()
            val path = m.groupValues[3]
            if (path.length > 1 || tld in TLDS) out += m.value.trimEnd('.', ',', ';', ')', '!', '?', ':')
        }
        return out.filter { LinkCheck.valid(it) }.distinctBy { it.lowercase().removePrefix("https://").removePrefix("http://") }.take(5)
    }

    /** Segnali forti: da soli bastano per stare attenti. */
    val STRONG = setOf(Signal.REMOTE, Signal.FAMILY, Signal.PRIZE)

    /** Giudizio complessivo dai segnali trovati e dai controlli di link, numeri e IBAN. */
    fun verdict(sig: Set<Signal>, worstLink: Severity?, linkCount: Int, riskyNumber: Boolean, hasIban: Boolean): Severity {
        val s = sig
        val critical = worstLink == Severity.CRITICAL ||
            (Signal.CREDENTIALS in s && (Signal.URGENCY in s || Signal.ACCOUNT in s || linkCount > 0)) ||
            (Signal.REMOTE in s && (Signal.ACCOUNT in s || Signal.AUTHORITY in s || Signal.MONEY in s || Signal.URGENCY in s)) ||
            (Signal.FAMILY in s && (Signal.MONEY in s || hasIban)) ||
            (worstLink == Severity.WARNING && s.isNotEmpty()) ||
            (s.size >= 2 && linkCount > 0 && worstLink != Severity.OK) ||
            (Signal.PRIZE in s && (linkCount > 0 || Signal.MONEY in s)) ||
            s.size >= 3
        return when {
            critical -> Severity.CRITICAL
            s.any { it in STRONG } || s.size >= 2 || worstLink == Severity.WARNING || riskyNumber || (s.isNotEmpty() && linkCount > 0) -> Severity.WARNING
            s.isNotEmpty() -> Severity.INFO
            else -> Severity.OK
        }
    }

    /** Riassume i risultati di un controllo in un'unica riga. */
    fun summarize(title: String, items: List<Finding>): Finding {
        val worst = items.maxByOrNull { it.severity } ?: return Finding(Area.TOOLS, Severity.INFO, title)
        val notes = items.filter { it !== worst && it.severity > Severity.OK }.map { it.title }
        val detail = buildString {
            append(worst.title)
            if (worst.detail.isNotBlank()) append("\n\n").append(worst.detail)
            if (notes.isNotEmpty()) append("\n\n").append(bullets(notes))
        }
        return Finding(Area.TOOLS, worst.severity, title, detail, worst.advice)
    }

    private val SIGNAL_TEXT = mapOf(
        Signal.URGENCY to (R.string.msg_sig_urgency to R.string.msg_sig_urgency_detail),
        Signal.ACCOUNT to (R.string.msg_sig_account to R.string.msg_sig_account_detail),
        Signal.CREDENTIALS to (R.string.msg_sig_credentials to R.string.msg_sig_credentials_detail),
        Signal.PARCEL to (R.string.msg_sig_parcel to R.string.msg_sig_parcel_detail),
        Signal.MONEY to (R.string.msg_sig_money to R.string.msg_sig_money_detail),
        Signal.PRIZE to (R.string.msg_sig_prize to R.string.msg_sig_prize_detail),
        Signal.FAMILY to (R.string.msg_sig_family to R.string.msg_sig_family_detail),
        Signal.REMOTE to (R.string.msg_sig_remote to R.string.msg_sig_remote_detail),
        Signal.AUTHORITY to (R.string.msg_sig_authority to R.string.msg_sig_authority_detail),
    )

    /** Risultato veloce, solo sul telefono: per l'analisi automatica delle notifiche. */
    data class Quick(val verdict: Severity, val signals: Set<Signal>, val links: Int, val worstLink: Severity?, val riskyNumber: Boolean)

    /**
     * Analisi senza rete: segnali, link (regole sul telefono e liste di phishing già salvate),
     * numeri a pagamento e IBAN. Nessun dato del messaggio esce dal telefono.
     */
    fun quick(ctx: Context, text: String): Quick {
        val sig = signals(text).keys
        val links = urls(text)
        var worst: Severity? = null
        for (u in links.take(3)) {
            val r = runCatching { LinkCheck.check(ctx, u, network = false) }.getOrDefault(emptyList())
            val w = r.maxOfOrNull { it.severity } ?: continue
            if (worst == null || w > worst) worst = w
        }
        val home = PhoneCheck.homeRegion(ctx)
        val risky = PhoneCheck.find(text).any { n ->
            PhoneCheck.parse(n, home)?.let { it.intlNetwork || it.scamRegion || it.kind == PhoneCheck.Kind.PREMIUM } == true
        }
        val iban = IbanCheck.find(text).isNotEmpty()
        return Quick(verdict(sig, worst, links.size, risky, iban), sig, links.size, worst, risky)
    }

    /** Si avvisa solo quando la truffa è probabile, per non disturbare con i messaggi normali. */
    fun shouldAlert(q: Quick): Boolean =
        q.verdict == Severity.CRITICAL || (q.verdict == Severity.WARNING && (q.links > 0 || q.riskyNumber || q.signals.any { it in STRONG }))

    fun check(ctx: Context, text: String): List<Finding> {
        val out = mutableListOf<Finding>()
        val sig = signals(text)
        for ((s, words) in sig) {
            val (t, d) = SIGNAL_TEXT.getValue(s)
            out += Finding(Area.TOOLS, if (s in STRONG) Severity.WARNING else Severity.INFO, ctx.getString(t), ctx.getString(d) + "\n\n" + ctx.getString(R.string.msg_found_words, words.joinToString(", ") { "«$it»" }))
        }

        val links = urls(text)
        var worstLink: Severity? = null
        for (u in links.take(3)) {
            val r = runCatching { LinkCheck.check(ctx, u) }.getOrDefault(emptyList())
            if (r.isEmpty()) continue
            val host = LinkCheck.normalize(u)?.host ?: u
            val sm = summarize(ctx.getString(R.string.msg_link, host), r)
            out += sm
            if (worstLink == null || sm.severity > worstLink) worstLink = sm.severity
        }

        val ibans = IbanCheck.find(text)
        val home = PhoneCheck.homeRegion(ctx)
        for (i in ibans) out += summarize(ctx.getString(R.string.msg_iban, IbanCheck.format(i)), IbanCheck.check(ctx, i, home))

        // I numeri si cercano dopo aver tolto link e IBAN, che contengono tante cifre.
        var rest = Regex("(https?://|www\\.)[^\\s<>\"']+", RegexOption.IGNORE_CASE).replace(text, " ")
        Regex("(?<![A-Za-z0-9])[A-Za-z]{2}\\d{2}(?: ?[A-Za-z0-9]){10,34}").findAll(rest).toList().forEach { m ->
            if (IbanCheck.find(m.value).isNotEmpty()) rest = rest.replace(m.value, " ")
        }
        var riskyNumber = false
        for (n in PhoneCheck.find(rest)) {
            val r = PhoneCheck.check(ctx, n, home)
            val sm = summarize(ctx.getString(R.string.msg_number, n), r)
            if (sm.severity >= Severity.WARNING) riskyNumber = true
            out += sm
        }

        val v = verdict(sig.keys, worstLink, links.size, riskyNumber, ibans.isNotEmpty())
        val counts = ctx.getString(R.string.msg_counts, sig.size, links.size, ibans.size)
        out += when (v) {
            Severity.CRITICAL -> Finding(Area.TOOLS, v, ctx.getString(R.string.msg_verdict_bad), ctx.getString(R.string.msg_verdict_bad_detail) + "\n\n" + counts,
                listOf(ctx.getString(R.string.msg_a_dont), ctx.getString(R.string.msg_a_official), ctx.getString(R.string.msg_a_report), ctx.getString(R.string.link_a_report)))
            Severity.WARNING -> Finding(Area.TOOLS, v, ctx.getString(R.string.msg_verdict_warn), ctx.getString(R.string.msg_verdict_warn_detail) + "\n\n" + counts,
                listOf(ctx.getString(R.string.msg_a_dont), ctx.getString(R.string.msg_a_official)))
            Severity.INFO -> Finding(Area.TOOLS, v, ctx.getString(R.string.msg_verdict_info), ctx.getString(R.string.msg_verdict_info_detail) + "\n\n" + counts,
                listOf(ctx.getString(R.string.msg_a_official), ctx.getString(R.string.link_a_care)))
            else -> Finding(Area.TOOLS, Severity.OK, ctx.getString(R.string.msg_verdict_ok), ctx.getString(R.string.msg_verdict_ok_detail) + "\n\n" + counts,
                listOf(ctx.getString(R.string.link_a_care)))
        }
        return out
    }
}
