package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Controllo del mittente di un'email sospetta, come nella versione desktop.
 *
 * Sul telefono: nome visualizzato che finge di essere un'azienda, domini che imitano un marchio
 * (lettere scambiate, altri alfabeti, errori di battitura, marchio dentro un dominio non ufficiale),
 * marchio nel nome utente di una casella gratuita, estensioni molto usate per le truffe.
 * Online, con servizi gratuiti senza chiave: DNS cifrato (MX, SPF, DMARC), data di registrazione
 * (RDAP), elenco degli indirizzi usa e getta e database antispam StopForumSpam.
 */
object SenderCheck {

    data class Address(val display: String, val local: String, val domain: String)

    data class Signal(val sev: Severity, val text: String)

    /** Accetta "nome@dominio.it", "Nome Cognome <nome@dominio.it>", "mailto:nome@dominio.it". */
    fun parse(input: String): Address? {
        val t = input.trim()
        val lt = t.lastIndexOf('<')
        val gt = t.lastIndexOf('>')
        val (display, addr0) = if (lt >= 0 && gt > lt) t.substring(0, lt).trim().trim('"').trim() to t.substring(lt + 1, gt).trim() else "" to t
        val addr = addr0.removePrefix("mailto:").trim()
        val at = addr.lastIndexOf('@')
        if (at <= 0) return null
        val local = addr.substring(0, at)
        val domain = addr.substring(at + 1).trim().trimEnd('.').lowercase()
        val ok = local.isNotEmpty() && local.none { it.isWhitespace() } && domain.contains('.') && !domain.startsWith(".") &&
            !domain.contains("..") && domain.all { it.isLetterOrDigit() || it == '.' || it == '-' }
        return if (ok) Address(display, local.lowercase(), domain) else null
    }

    fun valid(input: String) = parse(input) != null

    // ───────── Dati di riferimento ─────────

    /** Marchi imitati spesso nel phishing: nome da cercare e domini ufficiali. */
    val BRANDS: List<Pair<String, List<String>>> = listOf(
        "paypal" to listOf("paypal.com", "paypal.it", "paypal.fr", "paypal.de", "paypal.es", "paypal-communication.com", "paypal.me"),
        "poste" to listOf("poste.it", "posteitaliane.it", "postevita.it", "posteassicura.it", "postepay.it"),
        "posteitaliane" to listOf("poste.it", "posteitaliane.it"),
        "postepay" to listOf("poste.it", "postepay.it"),
        "bancoposta" to listOf("poste.it", "bancoposta.it"),
        "intesasanpaolo" to listOf("intesasanpaolo.com", "intesasanpaolo.it", "isybank.com"),
        "unicredit" to listOf("unicredit.it", "unicredit.eu", "unicreditgroup.eu"),
        "mediolanum" to listOf("bancamediolanum.it", "mediolanum.it", "mediolanum.com"),
        "fineco" to listOf("finecobank.com", "fineco.it"),
        "bancobpm" to listOf("bancobpm.it"),
        "credem" to listOf("credem.it"),
        "nexi" to listOf("nexi.it", "nexigroup.com"),
        "satispay" to listOf("satispay.com"),
        "revolut" to listOf("revolut.com"),
        "hype" to listOf("hype.it"),
        "n26" to listOf("n26.com"),
        "visa" to listOf("visa.com", "visa.it", "visaeurope.com"),
        "mastercard" to listOf("mastercard.com", "mastercard.it"),
        "americanexpress" to listOf("americanexpress.com", "aexp.com"),
        "santander" to listOf("santander.com", "santander.es", "santander.de", "santanderconsumer.it"),
        "bbva" to listOf("bbva.com", "bbva.es"),
        "caixabank" to listOf("caixabank.com", "caixabank.es"),
        "sparkasse" to listOf("sparkasse.de", "sparkasse.at"),
        "commerzbank" to listOf("commerzbank.de", "commerzbank.com"),
        "deutschebank" to listOf("db.com", "deutsche-bank.de"),
        "creditagricole" to listOf("credit-agricole.fr", "credit-agricole.it", "credit-agricole.com"),
        "bnpparibas" to listOf("bnpparibas.com", "bnpparibas.fr", "bnl.it"),
        "societegenerale" to listOf("societegenerale.fr", "societegenerale.com"),
        "agenziaentrate" to listOf("agenziaentrate.gov.it", "agenziaentrate.it"),
        "inps" to listOf("inps.it", "postacert.inps.gov.it"),
        "pagopa" to listOf("pagopa.gov.it", "pagopa.it"),
        "spid" to listOf("spid.gov.it", "agid.gov.it"),
        "impots" to listOf("impots.gouv.fr"),
        "ameli" to listOf("ameli.fr", "assurance-maladie.fr"),
        "agenciatributaria" to listOf("agenciatributaria.es", "aeat.es"),
        "apple" to listOf("apple.com", "icloud.com", "me.com", "mac.com", "apple.it"),
        "icloud" to listOf("icloud.com", "apple.com"),
        "microsoft" to listOf("microsoft.com", "outlook.com", "live.com", "hotmail.com", "office.com", "microsoftonline.com", "office365.com", "xbox.com"),
        "outlook" to listOf("outlook.com", "outlook.it", "microsoft.com", "live.com"),
        "office365" to listOf("office365.com", "microsoft.com", "office.com"),
        "google" to listOf("google.com", "google.it", "gmail.com", "googlemail.com", "youtube.com", "accounts.google.com"),
        "gmail" to listOf("gmail.com", "google.com", "googlemail.com"),
        "amazon" to listOf("amazon.com", "amazon.it", "amazon.fr", "amazon.de", "amazon.es", "amazon.co.uk", "amazonaws.com", "amazonses.com", "primevideo.com"),
        "netflix" to listOf("netflix.com"),
        "spotify" to listOf("spotify.com"),
        "disneyplus" to listOf("disneyplus.com", "disney.com"),
        "facebook" to listOf("facebook.com", "facebookmail.com", "fb.com", "meta.com"),
        "instagram" to listOf("instagram.com", "mail.instagram.com", "facebookmail.com", "meta.com"),
        "whatsapp" to listOf("whatsapp.com", "whatsapp.net", "meta.com"),
        "linkedin" to listOf("linkedin.com"),
        "dropbox" to listOf("dropbox.com", "dropboxmail.com"),
        "adobe" to listOf("adobe.com"),
        "steam" to listOf("steampowered.com", "steamcommunity.com"),
        "binance" to listOf("binance.com"),
        "coinbase" to listOf("coinbase.com"),
        "ebay" to listOf("ebay.com", "ebay.it", "ebay.fr", "ebay.de", "ebay.es", "ebay.co.uk"),
        "aliexpress" to listOf("aliexpress.com", "aliexpress.it", "alibaba.com"),
        "booking" to listOf("booking.com"),
        "airbnb" to listOf("airbnb.com", "airbnb.it", "airbnb.fr", "airbnb.de", "airbnb.es"),
        "aruba" to listOf("aruba.it", "staff.aruba.it", "pec.aruba.it"),
        "dhl" to listOf("dhl.com", "dhl.it", "dhl.de", "dhl.fr", "dhl.es"),
        "fedex" to listOf("fedex.com"),
        "ups" to listOf("ups.com"),
        "brt" to listOf("brt.it"),
        "gls" to listOf("gls-italy.com", "gls-group.eu", "gls-group.com", "gls-spain.es", "gls-france.com"),
        "sda" to listOf("sda.it"),
        "laposte" to listOf("laposte.fr", "laposte.net", "lapostemobile.fr"),
        "chronopost" to listOf("chronopost.fr"),
        "correos" to listOf("correos.es"),
        "deutschepost" to listOf("deutschepost.de", "dhl.de"),
        "tim" to listOf("tim.it", "telecomitalia.it", "timgroup.com"),
        "vodafone" to listOf("vodafone.it", "vodafone.com", "vodafone.de", "vodafone.es"),
        "windtre" to listOf("windtre.it"),
        "iliad" to listOf("iliad.it", "iliad.fr"),
        "fastweb" to listOf("fastweb.it"),
        "enel" to listOf("enel.it", "enel.com", "enelenergia.it"),
        "eni" to listOf("eni.com", "eniplenitude.com"),
        "orange" to listOf("orange.fr", "orange.com"),
        "telekom" to listOf("telekom.de", "t-online.de"),
        "movistar" to listOf("movistar.es", "telefonica.com"),
    )

    /** Servizi di posta gratuiti: chiunque può creare un indirizzo in pochi secondi. */
    val FREE_PROVIDERS = setOf(
        "gmail.com", "googlemail.com", "outlook.com", "outlook.it", "hotmail.com", "hotmail.it", "live.com", "live.it", "msn.com",
        "yahoo.com", "yahoo.it", "yahoo.fr", "yahoo.de", "yahoo.es", "ymail.com", "icloud.com", "me.com", "libero.it", "virgilio.it",
        "tiscali.it", "alice.it", "email.it", "inwind.it", "gmx.com", "gmx.de", "gmx.net", "gmx.fr", "web.de", "t-online.de", "freenet.de",
        "orange.fr", "wanadoo.fr", "free.fr", "laposte.net", "sfr.fr", "proton.me", "protonmail.com", "pm.me", "aol.com", "yandex.com",
        "yandex.ru", "mail.ru", "zoho.com", "tutanota.com", "tuta.io", "mail.com",
    )

    /** Domini di primo livello con molto phishing in proporzione agli usi legittimi. */
    val RISKY_TLDS = setOf(
        "zip", "mov", "top", "xyz", "click", "country", "gq", "tk", "ml", "cf", "ga", "work", "support", "rest", "cam", "icu", "buzz", "monster", "sbs", "cfd",
        "lol", "quest", "bond", "cyou", "beauty", "hair", "skin", "mom",
    )

    private val SECOND_LEVEL = setOf(
        "gov.it", "edu.it", "co.uk", "org.uk", "ac.uk", "gov.uk", "com.au", "net.au", "org.au", "co.jp", "com.br", "co.nz", "co.za", "com.mx", "com.ar", "com.tr",
        "com.es", "gouv.fr", "co.in", "com.cn", "com.hk",
    )

    /** Marchi che sono anche nomi o parole comuni: nel nome visualizzato non bastano. */
    private val AMBIGUOUS = setOf("tim", "eni", "ups", "hype", "orange", "apple", "booking", "steam")

    /** "mail.poste.it" → "poste.it", "x.agenziaentrate.gov.it" → "agenziaentrate.gov.it". */
    fun registrable(domain: String): String {
        val l = domain.split('.')
        if (l.size <= 2) return domain
        val take = if (l.takeLast(2).joinToString(".") in SECOND_LEVEL) 3 else 2
        return l.takeLast(take).joinToString(".")
    }

    private fun core(reg: String) = reg.substringBefore('.')
    private fun tld(domain: String) = domain.substringAfterLast('.')
    private fun isOfficial(domain: String, official: List<String>) = official.any { domain == it || domain.endsWith(".$it") }

    /** Scheletro: i caratteri che si somigliano diventano la stessa lettera latina ("paypa1" = "paypal"). */
    fun skeleton(s: String): String {
        val mapped = s.lowercase().map { c ->
            when (c) {
                '0', 'о', 'ο', 'օ' -> 'o'
                '1', 'i', 'ı', 'í', 'ì', 'і', 'ӏ', '|', 'l', 'ⅼ' -> 'l'
                '3', 'е', 'ё', 'ε', 'è', 'é' -> 'e'
                '4', 'а', 'α', 'à', 'á', '@' -> 'a'
                '5', 'ѕ', '$' -> 's'
                '6', 'б', '8' -> 'b'
                '7' -> 't'
                '9', 'ԛ' -> 'q'
                'р', 'ρ' -> 'p'
                'с', 'ϲ' -> 'c'
                'у', 'ү' -> 'y'
                'х', 'χ' -> 'x'
                'ј' -> 'j'
                'ԁ' -> 'd'
                'һ' -> 'h'
                'к', 'κ' -> 'k'
                'м' -> 'm'
                'т', 'τ' -> 't'
                'ν' -> 'v'
                'ω', 'ш' -> 'w'
                'п' -> 'n'
                'ú', 'ù', 'υ' -> 'u'
                'ó', 'ò' -> 'o'
                else -> c
            }
        }.filter { it.isLetterOrDigit() }.joinToString("")
        return mapped.replace("rn", "m").replace("vv", "w").replace("cl", "d")
    }

    /** Distanza di Damerau-Levenshtein (allineamento ottimale). */
    fun distance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length]
    }

    /** Marchio con il nome più lungo presente nel testo, all'inizio di una parola (i nomi corti solo come parola intera). */
    private fun brandIn(text: String, minLen: Int, skip: Set<String>): Pair<String, List<String>>? {
        val words = text.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.map { skeleton(it) }
        val tails = words.indices.map { words.drop(it).joinToString("") }
        return BRANDS.filter { (b, _) -> b.length >= minLen && b !in skip }
            .filter { (b0, _) ->
                val b = skeleton(b0)
                if (b.length <= 4) b in words else words.any { it.contains(b) } || tails.any { it.startsWith(b) }
            }
            .maxByOrNull { it.first.length }
    }

    private fun label(brand: String) = BRANDS.firstOrNull { it.first == brand }?.second?.first() ?: brand

    /** Testi dei segnali: chiave della stringa e argomenti, risolti con il Context. */
    data class Raw(val sev: Severity, val key: Int, val args: List<Any> = emptyList())

    /** Controlli fatti sul telefono, senza rete. */
    fun offline(a: Address): List<Raw> {
        val out = mutableListOf<Raw>()
        val domain = a.domain
        val reg = registrable(domain)
        val core = core(reg)
        val free = reg in FREE_PROVIDERS || domain in FREE_PROVIDERS
        val official = if (free) null else BRANDS.firstOrNull { isOfficial(domain, it.second) }?.first

        if (domain.any { it.code > 127 } || domain.split('.').any { it.startsWith("xn--") }) {
            out += Raw(Severity.CRITICAL, R.string.snd_homograph, listOf(domain))
        }

        var impersonated: String? = null
        if (official != null) {
            out += Raw(Severity.OK, R.string.snd_ok_official, listOf(label(official)))
        } else if (!free) {
            val coreSk = skeleton(core)
            for ((brand, _) in BRANDS) {
                val bSk = skeleton(brand)
                if (bSk.length < 4) continue
                val sev: Severity
                val key: Int
                if (core == brand) {
                    sev = Severity.WARNING; key = R.string.snd_other_tld
                } else if (coreSk == bSk) {
                    sev = Severity.CRITICAL; key = R.string.snd_lookalike
                } else {
                    val d = distance(coreSk, bSk)
                    sev = when {
                        d == 1 && bSk.length >= 6 -> Severity.CRITICAL
                        d == 2 && bSk.length >= 8 -> Severity.WARNING
                        else -> continue
                    }
                    key = R.string.snd_typo
                }
                out += Raw(sev, key, listOf(domain, label(brand)))
                impersonated = brand
                break
            }
            val sub = domain.removeSuffix(reg)
            if (impersonated == null) {
                BRANDS.firstOrNull { (_, off) -> off.any { o -> sub.contains("$o.") || domain.startsWith("$o-") } }?.let { (brand, _) ->
                    out += Raw(Severity.CRITICAL, R.string.snd_brand_subdomain, listOf(domain, label(brand)))
                    impersonated = brand
                }
            }
            if (impersonated == null) {
                brandIn(core, 3, emptySet())?.let { (brand, _) ->
                    out += Raw(Severity.WARNING, R.string.snd_brand_in_domain, listOf(domain, label(brand)))
                    impersonated = brand
                }
            }
        }

        if (impersonated == null && official == null) {
            brandIn(a.local, 3, AMBIGUOUS)?.let { (brand, off) ->
                if (!isOfficial(domain, off)) {
                    out += Raw(Severity.WARNING, if (free) R.string.snd_brand_free else R.string.snd_brand_local, listOf(label(brand), domain))
                    impersonated = brand
                }
            }
        }

        if (a.display.isNotEmpty()) {
            val shown = a.display.lowercase()
            val other = shown.split(Regex("[\\s()\\[\\]<>\"',;]+")).firstOrNull { it.contains('@') && it.contains('.') && !it.endsWith("@$domain") }
            if (other != null) {
                out += Raw(Severity.CRITICAL, R.string.snd_display_other, listOf(other, domain))
            } else if (official == null) {
                brandIn(shown, 3, AMBIGUOUS)?.let { (brand, off) ->
                    if (!isOfficial(domain, off)) {
                        val imp = impersonated
                        if (imp != null && label(imp) == label(brand)) {
                            // Nome e dominio imitano lo stesso marchio: quasi certamente phishing.
                            for (i in out.indices) if (out[i].sev == Severity.WARNING) out[i] = out[i].copy(sev = Severity.CRITICAL)
                        } else {
                            out += Raw(Severity.CRITICAL, R.string.snd_display_brand, listOf(a.display, label(brand), domain))
                        }
                    }
                }
            }
        }

        if (free && out.none { it.sev >= Severity.WARNING }) out += Raw(Severity.INFO, R.string.snd_free, listOf(reg))
        if (tld(domain) in RISKY_TLDS) out += Raw(Severity.WARNING, R.string.snd_tld, listOf(tld(domain)))
        val digits = a.local.count { it.isDigit() }
        if (a.local.length >= 12 && digits * 3 >= a.local.length) out += Raw(Severity.INFO, R.string.snd_random_local)
        return out
    }

    fun verdict(signals: List<Severity>): Severity {
        val crit = signals.count { it == Severity.CRITICAL }
        val warn = signals.count { it == Severity.WARNING }
        return when {
            crit > 0 || warn >= 2 -> Severity.CRITICAL
            warn == 1 -> Severity.WARNING
            else -> Severity.OK
        }
    }

    // ───────── Controlli online ─────────

    private sealed interface Dns
    private data class Answers(val list: List<String>) : Dns
    private object NxDomain : Dns
    private object Unavailable : Dns

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** Risposte DNS dal servizio DNS-over-HTTPS di Cloudflare (Google come riserva). */
    fun dohAnswers(json: String): Pair<Int, List<String>>? = try {
        val v = JSONObject(json)
        val status = v.optInt("Status", -1)
        val a = v.optJSONArray("Answer")
        val list = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("data") }
            .map { it.trim('"').replace("\" \"", "") }
        status to list
    } catch (e: Exception) {
        null
    }

    fun doh(name: String, type: String): List<String>? {
        for (base in listOf("https://cloudflare-dns.com/dns-query", "https://dns.google/resolve")) {
            val r = Http.get("$base?name=${enc(name)}&type=$type", mapOf("Accept" to "application/dns-json"), 10000) ?: continue
            val (status, list) = dohAnswers(r.body) ?: continue
            if (status == 0 || status == 3) return if (status == 3) emptyList() else list
        }
        return null
    }

    private fun dns(name: String, type: String): Dns {
        for (base in listOf("https://cloudflare-dns.com/dns-query", "https://dns.google/resolve")) {
            val r = Http.get("$base?name=${enc(name)}&type=$type", mapOf("Accept" to "application/dns-json"), 10000) ?: continue
            val (status, list) = dohAnswers(r.body) ?: continue
            when (status) {
                0 -> return Answers(list)
                3 -> return NxDomain
            }
        }
        return Unavailable
    }

    private fun dnsSignals(domain: String, reg: String, out: MutableList<Raw>): Boolean {
        when (val mx = dns(domain, "MX")) {
            Unavailable -> return false
            NxDomain -> {
                out += Raw(Severity.CRITICAL, R.string.snd_nxdomain, listOf(domain))
                return true
            }
            is Answers -> if (mx.list.isEmpty() || mx.list.any { it.trim() == "0 ." || it.trim() == "0" }) {
                out += Raw(Severity.WARNING, R.string.snd_no_mx, listOf(domain))
            } else {
                out += Raw(Severity.OK, R.string.snd_ok_mx)
            }
        }
        val spf = (dns(domain, "TXT") as? Answers)?.list?.any { it.lowercase().startsWith("v=spf1") } == true
        fun dmarc(d: String) = (dns("_dmarc.$d", "TXT") as? Answers)?.list?.any { it.lowercase().startsWith("v=dmarc1") } == true
        val hasDmarc = dmarc(domain) || (reg != domain && dmarc(reg))
        out += if (spf && hasDmarc) Raw(Severity.OK, R.string.snd_ok_auth) else Raw(Severity.INFO, R.string.snd_no_auth, listOf(domain))
        return true
    }

    /** Data di registrazione da una risposta RDAP. */
    fun rdapRegistration(json: String): LocalDate? = try {
        val ev = JSONObject(json).optJSONArray("events")
        (0 until (ev?.length() ?: 0)).map { ev!!.getJSONObject(it) }.firstOrNull { it.optString("eventAction") == "registration" }
            ?.optString("eventDate")?.take(10)?.let { LocalDate.parse(it) }
    } catch (e: Exception) {
        null
    }

    private fun ageSignal(reg: String, out: MutableList<Raw>): Boolean {
        val r = Http.get("https://rdap.org/domain/$reg", mapOf("Accept" to "application/rdap+json"), 10000) ?: return false
        if (r.code != 200) return false
        val created = rdapRegistration(r.body) ?: return false
        val days = ChronoUnit.DAYS.between(created, LocalDate.now()).coerceAtLeast(0)
        val date = created.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        out += when {
            days < 30 -> Raw(Severity.CRITICAL, R.string.snd_new_domain, listOf(reg, date, days.toInt()))
            days < 180 -> Raw(Severity.WARNING, R.string.snd_young_domain, listOf(reg, date))
            else -> Raw(Severity.OK, R.string.snd_ok_age, listOf(date))
        }
        return true
    }

    private fun disposableSignal(domain: String, reg: String, out: MutableList<Raw>): Boolean {
        val url = "https://raw.githubusercontent.com/disposable-email-domains/disposable-email-domains/main/disposable_email_blocklist.conf"
        val r = Http.get(url, timeoutMs = 15000) ?: return false
        if (r.code != 200) return false
        if (r.body.lineSequence().map { it.trim() }.any { it == domain || it == reg }) out += Raw(Severity.WARNING, R.string.snd_disposable, listOf(reg))
        return true
    }

    /** StopForumSpam: (volte segnalato, ultima volta, affidabilità). */
    fun sfsParse(json: String): Triple<Long, String, Double>? = try {
        val v = JSONObject(json)
        if (v.optInt("success") != 1) null else {
            val e = v.optJSONObject("email") ?: JSONObject()
            val appears = e.optLong("appears")
            val freq = e.optLong("frequency", appears)
            Triple(if (appears > 0) maxOf(freq, 1) else 0L, e.optString("lastseen").take(10), e.optDouble("confidence", 0.0))
        }
    } catch (ex: Exception) {
        null
    }

    private fun spamSignal(email: String, out: MutableList<Raw>): Boolean {
        val r = Http.get("https://api.stopforumspam.org/api?json&email=${enc(email)}", timeoutMs = 10000) ?: return false
        val (n, last, conf) = sfsParse(r.body) ?: return false
        out += if (n == 0L) Raw(Severity.OK, R.string.snd_ok_spam) else Raw(if (conf >= 50.0) Severity.CRITICAL else Severity.WARNING, R.string.snd_spam, listOf(n, last))
        return true
    }

    fun check(ctx: Context, input: String): List<Finding> {
        val a = parse(input) ?: return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.snd_invalid)))
        val email = "${a.local}@${a.domain}"
        val reg = registrable(a.domain)
        val signals = offline(a).toMutableList()
        val ascii = a.domain.all { it.code < 128 }

        // Le richieste online partono insieme.
        val pool = Executors.newFixedThreadPool(4)
        val sDns = mutableListOf<Raw>()
        val sAge = mutableListOf<Raw>()
        val sDisp = mutableListOf<Raw>()
        val sSpam = mutableListOf<Raw>()
        val futures = listOf(
            pool.submit(Callable { ascii && dnsSignals(a.domain, reg, sDns) }),
            pool.submit(Callable { ascii && ageSignal(reg, sAge) }),
            pool.submit(Callable { disposableSignal(a.domain, reg, sDisp) }),
            pool.submit(Callable { ascii && spamSignal(email, sSpam) }),
        )
        val ok = futures.map { runCatching { it.get(30, TimeUnit.SECONDS) }.getOrDefault(false) }
        pool.shutdownNow()
        // Un dominio inesistente rende inutile la data di registrazione.
        if (sDns.any { it.sev == Severity.CRITICAL }) sAge.clear()
        signals += sDns + sAge + sDisp + sSpam
        val offline = ascii && ok.none { it }

        fun text(r: Raw) = ctx.getString(r.key, *r.args.toTypedArray())
        val sev = verdict(signals.map { it.sev })
        val problems = signals.filter { it.sev != Severity.OK }.sortedByDescending { it.sev }
        val lines = problems.map { "• ${text(it)}" } + signals.filter { it.sev == Severity.OK }.map { "✓ ${text(it)}" } +
            (if (offline) listOf("ⓘ ${ctx.getString(R.string.snd_offline)}") else emptyList())
        val detail = lines.joinToString("\n")
        val f = when (sev) {
            Severity.CRITICAL -> Finding(Area.TOOLS, Severity.CRITICAL, ctx.getString(R.string.snd_title_danger, email), detail,
                listOf(ctx.getString(R.string.snd_a_no_click), ctx.getString(R.string.snd_a_no_data), ctx.getString(R.string.msg_a_official), ctx.getString(R.string.snd_a_report), ctx.getString(R.string.link_a_report)))
            Severity.WARNING -> Finding(Area.TOOLS, Severity.WARNING, ctx.getString(R.string.snd_title_suspect, email), detail,
                listOf(ctx.getString(R.string.snd_a_no_click), ctx.getString(R.string.msg_a_official), ctx.getString(R.string.snd_a_report)))
            else -> Finding(Area.TOOLS, if (problems.isEmpty()) Severity.OK else Severity.INFO, ctx.getString(R.string.snd_title_ok, email), detail,
                listOf(ctx.getString(R.string.snd_a_spoof), ctx.getString(R.string.link_a_care)))
        }
        return listOf(f)
    }
}
