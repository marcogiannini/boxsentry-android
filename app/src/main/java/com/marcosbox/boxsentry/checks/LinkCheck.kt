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
        "amazon" to listOf("amazon.it", "amazon.com", "amazon.de", "amazon.fr", "amazon.es", "amazon.co.uk", "amazonaws.com"),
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
        "google" to listOf("google.com", "google.it", "goo.gl", "youtube.com"),
        "gmail" to listOf("google.com", "gmail.com"),
        "netflix" to listOf("netflix.com"),
        "facebook" to listOf("facebook.com", "fb.com", "fb.me"),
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

    val SHORTENERS = setOf("bit.ly", "tinyurl.com", "t.ly", "is.gd", "cutt.ly", "rb.gy", "shorturl.at", "ow.ly", "t.co", "goo.su", "tiny.cc", "s.id", "v.gd", "buff.ly", "rebrand.ly", "bl.ink", "clck.ru")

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
        if (BRANDS.any { official(it.second) }) return a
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

    private fun lists(): Pair<List<String>, Set<String>>? {
        cache?.let { (t, u, d) -> if (System.currentTimeMillis() - t < 3_600_000) return u to d }
        val urls = Http.get("https://openphish.com/feed.txt", timeoutMs = 20000)?.takeIf { it.code == 200 }?.body?.lines()?.map { it.trim().lowercase() }?.filter { it.isNotEmpty() }
        val doms = Http.get("https://phishing.army/download/phishing_army_blocklist.txt", timeoutMs = 20000)?.takeIf { it.code == 200 }?.body?.lines()
            ?.map { it.trim().lowercase() }?.filter { it.isNotEmpty() && !it.startsWith("#") }?.toSet()
        if (urls == null && doms == null) return null
        val r = Triple(System.currentTimeMillis(), urls.orEmpty(), doms.orEmpty())
        cache = r
        return r.second to r.third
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

    fun check(ctx: Context, input: String): List<Finding> {
        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String = "", vararg advice: String) = out.add(Finding(Area.TOOLS, sev, title, detail, advice.toList()))
        var uri = normalize(input) ?: return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.link_invalid)))
        var a = analyze(uri)
        if (a.shortener) {
            val loc = Http.get(uri.toString(), followRedirects = false, timeoutMs = 10000)?.location
            val dest = loc?.let { try { uri.resolve(it) } catch (e: Exception) { null } }
            if (dest != null && dest.host != null) {
                f(Severity.INFO, ctx.getString(R.string.link_short), ctx.getString(R.string.link_short_detail, dest.toString()))
                uri = dest
                a = analyze(uri)
            } else {
                f(Severity.INFO, ctx.getString(R.string.link_short_unknown), "", ctx.getString(R.string.link_short_a1))
            }
        }
        val shown = ctx.getString(R.string.link_shown, a.host, a.domain)
        val l = lists()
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
        if (!a.ipHost) {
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
            if (l == null) adv += ctx.getString(R.string.link_lists_down)
            adv += ctx.getString(R.string.link_a_care)
            out += Finding(Area.TOOLS, Severity.OK, ctx.getString(R.string.link_ok), ctx.getString(R.string.link_ok_detail, shown), adv)
        }
        return out
    }
}
