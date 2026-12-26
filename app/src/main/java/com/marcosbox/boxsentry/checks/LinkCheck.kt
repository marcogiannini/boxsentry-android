package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R
import org.json.JSONObject
import java.net.IDN
import java.net.URI
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Controllo di un link sospetto senza aprirlo (stessa logica della versione desktop):
 * marchi imitati, nomi quasi uguali, punycode, IP, «utente@», http, link accorciati, età del
 * dominio (RDAP) e liste di phishing (OpenPhish, Phishing Army). Il sito non viene mai contattato.
 */
object LinkCheck {

    val BRANDS: List<Pair<String, List<String>>> = listOf(
        "poste" to listOf("poste.it", "posteitaliane.it", "postepay.it"),
        "bancoposta" to listOf("poste.it", "bancoposta.it"),
        "postepay" to listOf("poste.it", "postepay.it"),
        "paypal" to listOf("paypal.com", "paypal.it", "paypal.me"),
        "amazon" to listOf("amazon.it", "amazon.com", "amzn.to", "amzn.eu", "a.co", "amazon.de", "amazon.fr", "amazon.es", "amazon.co.uk", "amazonaws.com"),
        "intesasanpaolo" to listOf("intesasanpaolo.com", "intesasanpaolo.it"),
        "unicredit" to listOf("unicredit.it", "unicredit.eu", "unicreditgroup.eu"),
        "fineco" to listOf("finecobank.com", "fineco.it"),
        "mediolanum" to listOf("bancamediolanum.it"),
        "satispay" to listOf("satispay.com"),
        "revolut" to listOf("revolut.com"),
        "nexi" to listOf("nexi.it", "nexigroup.com"),
        "telepass" to listOf("telepass.com"),
        "apple" to listOf("apple.com", "icloud.com"),
        "icloud" to listOf("icloud.com", "apple.com"),
        "microsoft" to listOf("microsoft.com", "live.com", "office.com", "microsoftonline.com"),
        "outlook" to listOf("outlook.com", "live.com", "microsoft.com", "office.com"),
        "google" to listOf("google.com", "google.it", "google.de", "google.fr", "google.es", "google.co.uk", "goo.gl", "g.co", "share.google", "youtube.com", "youtu.be"),
        "gmail" to listOf("google.com", "gmail.com"),
        "netflix" to listOf("netflix.com"),
        "facebook" to listOf("facebook.com", "fb.com", "fb.me", "fb.watch"),
        "instagram" to listOf("instagram.com"),
        "whatsapp" to listOf("whatsapp.com", "whatsapp.net", "wa.me"),
        "inps" to listOf("inps.it"),
        "agenziaentrate" to listOf("agenziaentrate.gov.it", "agenziaentrateriscossione.gov.it"),
        "vodafone" to listOf("vodafone.it", "vodafone.com"),
        "enel" to listOf("enel.it", "enel.com"),
        "aruba" to listOf("aruba.it"),
        "dhl" to listOf("dhl.com", "dhl.it", "dhl.de"),
        "brt" to listOf("brt.it"),
        "gls" to listOf("gls-italy.com", "gls-group.com", "gls-group.eu"),
        "tim" to listOf("tim.it", "telecomitalia.it"),
        "ing" to listOf("ing.it", "ing.com"),
        "hype" to listOf("hype.it"),
    )

    val SHORTENERS = setOf("bit.ly", "tinyurl.com", "t.ly", "is.gd", "cutt.ly", "rb.gy", "shorturl.at", "ow.ly", "t.co", "goo.su", "tiny.cc", "s.id", "v.gd", "buff.ly", "rebrand.ly", "bl.ink", "clck.ru",
        // Accorciatori ufficiali delle aziende: si espandono per vedere dove portano davvero.
        "share.google", "g.co", "goo.gl", "youtu.be", "amzn.to", "amzn.eu", "a.co", "fb.me", "lnkd.in", "spoti.fi", "bit.do", "qrco.de")

    data class Analysis(
        val url: String,
        val host: String,
        val domain: String,
        val brand: String? = null,
        val typo: Boolean = false,
        val punycode: Boolean = false,
        val ipHost: Boolean = false,
        val userinfo: Boolean = false,
        val http: Boolean = false,
        val shortener: Boolean = false,
        val manySubdomains: Boolean = false,
        val official: Boolean = false,
    )

    /** Primo link contenuto in un testo condiviso ("Guarda qui: https://…"). */
    fun extractUrl(text: String): String? {
        val m = Regex("(https?://|www\\.)[^\\s<>\"']+", RegexOption.IGNORE_CASE).find(text) ?: return text.trim().takeIf { valid(it) }
        return m.value.trimEnd('.', ',', ';', ')', '!', '?')
    }

    fun normalize(input: String): URI? {
        val s = input.trim().trim('<', '>', '"', '\'')
        if (s.isEmpty() || s.any { it.isWhitespace() }) return null
        val withScheme = if (s.contains("://")) s else "https://$s"
        // Caratteri non ASCII nel nome (es. «а» cirillica): si converte in punycode come fa il browser.
        val authority = withScheme.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
        val hostPart = authority.substringAfterLast('@').let { if (it.startsWith("[")) it else it.substringBefore(':') }
        val ascii = try { IDN.toASCII(hostPart) } catch (e: Exception) { return null }
        val fixed = if (ascii != hostPart && hostPart.isNotEmpty()) withScheme.replaceFirst(hostPart, ascii) else withScheme
        return try {
            val u = URI(fixed)
            if (u.scheme?.lowercase() !in setOf("http", "https") || u.host.isNullOrEmpty()) null else u
        } catch (e: Exception) {
            null
        }
    }

    fun valid(input: String): Boolean = normalize(input)?.host?.let { it.contains('.') || it.contains(':') } ?: false

    fun registrable(host: String): String {
        val labels = host.trimEnd('.').split('.')
        if (labels.size <= 2) return host
        val n = labels.size
        val take = if (labels[n - 1].length == 2 && labels[n - 2] in setOf("co", "com", "net", "org", "gov", "edu", "ac", "or", "ne")) 3 else 2
        return labels.takeLast(take).joinToString(".")
    }

    fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val cur = IntArray(b.length + 1)
            cur[0] = i + 1
            for (j in b.indices) cur[j + 1] = minOf(prev[j] + if (a[i] == b[j]) 0 else 1, prev[j + 1] + 1, cur[j] + 1)
            prev = cur
        }
        return prev[b.length]
    }

    fun analyze(u: URI): Analysis {
        val host = (u.host ?: "").trim('[', ']').lowercase()
        val domain = registrable(host)
        val ip = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host) || host.contains(':')
        var a = Analysis(
            url = u.toString(), host = host, domain = domain,
            punycode = host.split('.').any { it.startsWith("xn--") },
            ipHost = ip,
            userinfo = !u.rawUserInfo.isNullOrEmpty(),
            http = u.scheme.equals("http", ignoreCase = true),
            shortener = domain in SHORTENERS,
            manySubdomains = host.split('.').size > 5,
        )
        if (ip) return a
        fun official(list: List<String>) = list.any { d -> host == d || domain == d || host.endsWith(".$d") }
        if (BRANDS.any { official(it.second) }) return a.copy(official = true)
        val words = host.split('.', '-')
        val path = (u.rawPath ?: "").lowercase()
        for ((brand, _) in BRANDS) {
            val short = brand.length <= 4
            val inHost = if (short) brand in words else host.contains(brand)
            val inPath = !short && path.contains(brand) && !path.startsWith("/search")
            if (inHost || inPath) return a.copy(brand = brand)
        }
        val label = domain.substringBefore('.')
        for ((brand, _) in BRANDS.filter { it.first.length >= 6 }) {
            val d = levenshtein(label, brand)
            if (d in 1..(if (brand.length >= 9) 2 else 1)) {
                a = a.copy(brand = brand, typo = true)
                break
            }
        }
        return a
    }

    @Volatile private var cache: Triple<Long, List<String>, Set<String>>? = null

    private const val FRESH_MS = 3_600_000L
    private const val STALE_MS = 3L * 24 * 3_600_000L

    /**
     * Liste di phishing: in memoria per un'ora e salvate sul telefono, così il controllo dei link
     * in ingresso è veloce. Se la rete non risponde si usano quelle salvate (fino a 3 giorni).
     */
    private fun lists(ctx: Context): Pair<List<String>, Set<String>>? {
        val now = System.currentTimeMillis()
        cache?.let { (t, u, d) -> if (now - t < FRESH_MS) return u to d }
        val dir = java.io.File(ctx.cacheDir, "phish").apply { mkdirs() }
        val fu = java.io.File(dir, "openphish.txt")
        val fd = java.io.File(dir, "phishing_army.txt")
        if (fu.exists() && fd.exists() && now - minOf(fu.lastModified(), fd.lastModified()) < FRESH_MS) {
            val r = Triple(minOf(fu.lastModified(), fd.lastModified()), fu.readLines(), fd.readLines().toSet())
            cache = r
            return r.second to r.third
        }
        val urls = Http.get("https://openphish.com/feed.txt", timeoutMs = 20000)?.takeIf { it.code == 200 }?.body?.lines()?.map { it.trim().lowercase() }?.filter { it.isNotEmpty() }
        val doms = Http.get("https://phishing.army/download/phishing_army_blocklist.txt", timeoutMs = 20000)?.takeIf { it.code == 200 }?.body?.lines()
            ?.map { it.trim().lowercase() }?.filter { it.isNotEmpty() && !it.startsWith("#") }?.toSet()
        if (urls == null && doms == null) {
            // Rete assente: liste salvate, se non troppo vecchie.
            if (fu.exists() && fd.exists() && now - minOf(fu.lastModified(), fd.lastModified()) < STALE_MS) {
                return fu.readLines() to fd.readLines().toSet()
            }
            return null
        }
        runCatching {
            if (urls != null) fu.writeText(urls.joinToString("\n"))
            if (doms != null) fd.writeText(doms.joinToString("\n"))
        }
        val r = Triple(now, urls ?: (if (fu.exists()) fu.readLines() else emptyList()), doms ?: (if (fd.exists()) fd.readLines().toSet() else emptySet()))
        cache = r
        return r.second to r.third
    }

    /** Piattaforme condivise: i loro sottodomini di phishing non sono adatti alla prova del DNS. */
    private val SHARED = listOf(
        "google.com", "googleapis.com", "appspot.com", "firebaseapp.com", "web.app", "github.io", "weebly.com",
        "wixsite.com", "blogspot.com", "vercel.app", "netlify.app", "pages.dev", "workers.dev", "glitch.me",
        "000webhostapp.com", "webflow.io", "framer.app", "godaddysites.com", "square.site", "ipfs.io", "r2.dev",
    )

    /** Domini di phishing (da Phishing Army e OpenPhish) per la prova pratica del DNS. */
    fun phishDomains(ctx: Context): List<String>? {
        val (urls, doms) = lists(ctx) ?: savedLists(ctx) ?: return null
        val hosts = urls.mapNotNull { runCatching { URI(it).host?.lowercase() }.getOrNull() }
        return (doms + hosts).distinct()
            .filter { h -> h.contains('.') && !h.first().isDigit() && SHARED.none { h == it || h.endsWith(".$it") } }
    }

    /** Liste salvate sul telefono, senza rete. */
    private fun savedLists(ctx: Context): Pair<List<String>, Set<String>>? {
        cache?.let { (_, u, d) -> return u to d }
        val dir = java.io.File(ctx.cacheDir, "phish")
        val fu = java.io.File(dir, "openphish.txt")
        val fd = java.io.File(dir, "phishing_army.txt")
        if (!fu.exists() || !fd.exists() || System.currentTimeMillis() - minOf(fu.lastModified(), fd.lastModified()) > STALE_MS) return null
        return fu.readLines() to fd.readLines().toSet()
    }

    fun listed(url: String, host: String, urls: List<String>, domains: Set<String>): Boolean {
        val u = url.lowercase().trimEnd('/')
        return host in domains || urls.any { x -> x.trimEnd('/') == u || (try { URI(x).host } catch (e: Exception) { null }) == host }
    }

    private fun registered(domain: String): LocalDate? = try {
        val r = Http.get("https://rdap.org/domain/$domain") ?: return null
        val ev = JSONObject(r.body).optJSONArray("events") ?: return null
        (0 until ev.length()).map { ev.getJSONObject(it) }.firstOrNull { it.optString("eventAction") == "registration" }
            ?.optString("eventDate")?.take(10)?.let { LocalDate.parse(it) }
    } catch (e: Exception) {
        null
    }

    /** Pagine di uscita che contengono la destinazione in un parametro (es. google.com/url?q=…). */
    private val WRAPPERS: List<Triple<Regex, String, List<String>>> = listOf(
        Triple(Regex("^(www\\.)?google\\.[a-z.]+$"), "/url", listOf("q", "url")),
        Triple(Regex("^(l|lm)\\.facebook\\.com$"), "/l.php", listOf("u")),
        Triple(Regex("^l\\.instagram\\.com$"), "/", listOf("u")),
        Triple(Regex("^(www\\.)?youtube\\.com$"), "/redirect", listOf("q")),
        Triple(Regex("^l\\.messenger\\.com$"), "/l.php", listOf("u")),
        Triple(Regex("^out\\.reddit\\.com$"), "", listOf("url")),
    )

    fun queryParam(u: URI, name: String): String? = u.rawQuery?.split('&')
        ?.map { it.split('=', limit = 2) }
        ?.firstOrNull { it.size == 2 && it[0] == name }
        ?.let { java.net.URLDecoder.decode(it[1], "UTF-8") }

    /** Destinazione nascosta in una pagina di uscita, senza contattare nessuno. */
    fun unwrap(u: URI): URI? {
        val host = u.host?.lowercase() ?: return null
        val path = u.rawPath ?: ""
        for ((re, prefix, params) in WRAPPERS) {
            if (!re.matches(host) || !path.startsWith(prefix)) continue
            for (p in params) {
                val v = queryParam(u, p) ?: continue
                return normalize(v)?.takeIf { it.scheme.startsWith("http") }
            }
        }
        return null
    }

    private val META_REFRESH = Regex("<meta[^>]+http-equiv=[\"']?refresh[\"']?[^>]*content=[\"']?\\d+\\s*;\\s*url=([^\"'>\\s]+)", RegexOption.IGNORE_CASE)

    private val JS_REDIRECT = Regex("location(?:\\.href)?(?:\\.replace|\\.assign)?\\s*(?:=|\\()\\s*[\"'](https?:[^\"']+)[\"']")

    /** Destinazione scritta nella pagina (meta refresh o redirect in JavaScript). */
    fun pageRedirect(body: String): String? {
        val b = body.take(50000)
        // Il redirect in JavaScript si cerca solo nelle pagine piccole, quelle fatte apposta per reindirizzare.
        val raw = META_REFRESH.find(b)?.groupValues?.get(1)
            ?: (if (body.length < 8000) JS_REDIRECT.find(b)?.groupValues?.get(1) else null)
            ?: return null
        return raw.replace("\\/", "/").replace("\\x2F", "/", ignoreCase = true).replace("\\u002F", "/", ignoreCase = true)
            .replace("\\x3D", "=", ignoreCase = true).replace("\\x26", "&", ignoreCase = true).replace("\\u0026", "&", ignoreCase = true)
            .replace("&amp;", "&")
    }

    /**
     * Segue i reindirizzamenti di un link accorciato. Si contattano solo gli accorciatori e i siti
     * ufficiali delle aziende (es. google.com): il primo sito sconosciuto è la destinazione e non viene aperto.
     */
    fun expand(start: URI): List<URI> {
        val chain = mutableListOf(start)
        var cur = start
        repeat(8) {
            val inner = unwrap(cur)
            if (inner != null) {
                chain += inner
                cur = inner
                return@repeat
            }
            val a = analyze(cur)
            if (!a.shortener && !a.official) return chain
            val r = Http.get(cur.toString(), mapOf("User-Agent" to "Mozilla/5.0 (Linux; Android 14) BoxSentry"), timeoutMs = 10000, followRedirects = false) ?: return chain
            val loc = r.location ?: if (r.code == 200) pageRedirect(r.body) else null
            val next = loc?.let { try { cur.resolve(it.trim()) } catch (e: Exception) { null } }?.takeIf { it.host != null && it != cur } ?: return chain
            chain += next
            cur = next
        }
        return chain
    }

    /**
     * Controllo completo. Con [network] = false si usano solo le regole sul telefono (marchi imitati,
     * punycode, IP, «utente@»…) e le liste già salvate: serve come risposta immediata al controllo dei link in ingresso.
     */
    fun check(ctx: Context, input: String, network: Boolean = true): List<Finding> {
        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String = "", vararg advice: String) = out.add(Finding(Area.TOOLS, sev, title, detail, advice.toList()))
        var uri = normalize(input) ?: return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.link_invalid)))
        var a = analyze(uri)
        if (!network) {
            unwrap(uri)?.let { inner ->
                f(Severity.INFO, ctx.getString(R.string.link_short), ctx.getString(R.string.link_short_detail, inner.toString()))
                uri = inner
                a = analyze(uri)
            }
        } else if (a.shortener || unwrap(uri) != null) {
            val chain = expand(uri)
            val dest = chain.last()
            if (chain.size > 1) {
                val steps = if (chain.size > 2) "\n\n" + bullets(chain.dropLast(1).map { it.toString() }) else ""
                f(Severity.INFO, ctx.getString(R.string.link_short), ctx.getString(R.string.link_short_detail, dest.toString()) + steps)
                uri = dest
                a = analyze(uri)
            }
            if (a.shortener) {
                f(Severity.INFO, ctx.getString(R.string.link_short_unknown), "", ctx.getString(R.string.link_short_a1))
            }
        }
        val shown = ctx.getString(R.string.link_shown, a.host, a.domain)
        val l = if (network) lists(ctx) else savedLists(ctx)
        if (l != null && listed(uri.toString(), a.host, l.first, l.second)) {
            f(Severity.CRITICAL, ctx.getString(R.string.link_listed), ctx.getString(R.string.link_listed_detail, shown), ctx.getString(R.string.link_a_dont), ctx.getString(R.string.link_a_report))
        }
        a.brand?.let { brand ->
            f(Severity.WARNING, ctx.getString(if (a.typo) R.string.link_brand_typo else R.string.link_brand_name, brand), ctx.getString(R.string.link_brand_detail, shown),
                ctx.getString(R.string.link_a_dont), ctx.getString(R.string.link_a_official))
        }
        if (a.punycode) f(Severity.WARNING, ctx.getString(R.string.link_puny), ctx.getString(R.string.link_puny_detail, a.host), ctx.getString(R.string.link_a_dont))
        if (a.ipHost) f(Severity.WARNING, ctx.getString(R.string.link_ip), ctx.getString(R.string.link_ip_detail), ctx.getString(R.string.link_a_dont))
        if (a.userinfo) f(Severity.WARNING, ctx.getString(R.string.link_userinfo), ctx.getString(R.string.link_userinfo_detail, a.host), ctx.getString(R.string.link_a_dont))
        if (!a.ipHost && network) {
            val date = registered(a.domain)
            if (date != null) {
                val days = ChronoUnit.DAYS.between(date, LocalDate.now()).coerceAtLeast(0)
                if (days < 30) {
                    f(Severity.WARNING, ctx.getString(R.string.link_young, days.toInt()), ctx.getString(R.string.link_young_detail, a.domain, date.toString()), ctx.getString(R.string.link_a_dont))
                } else if (days < 180) {
                    f(Severity.INFO, ctx.getString(R.string.link_recent, date.toString()), ctx.getString(R.string.link_recent_detail))
                }
            }
        }
        if (a.http) f(Severity.INFO, ctx.getString(R.string.link_http), ctx.getString(R.string.link_http_detail))
        if (a.manySubdomains) f(Severity.INFO, ctx.getString(R.string.link_subdomains), ctx.getString(R.string.link_subdomains_detail, a.host))
        if (out.none { it.severity >= Severity.WARNING }) {
            val adv = mutableListOf<String>()
            if (l == null && network) adv += ctx.getString(R.string.link_lists_down)
            adv += ctx.getString(R.string.link_a_care)
            out += Finding(Area.TOOLS, Severity.OK, ctx.getString(R.string.link_ok), ctx.getString(R.string.link_ok_detail, shown), adv)
        }
        return out
    }
}
