package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Controllo di un dominio email (SPF, DKIM, DMARC, MX e DNSSEC), come nella versione desktop.
 * Senza questi record chiunque può spedire email che sembrano arrivare dal tuo dominio.
 * Si leggono solo record DNS pubblici, con il DNS cifrato di Cloudflare (Google come riserva).
 */
object DomainCheck {

    /** Selettori DKIM più usati dai servizi di posta. */
    val DKIM_SELECTORS = listOf(
        "default", "google", "selector1", "selector2", "k1", "k2", "k3", "s1", "s2", "dkim", "mail", "smtp", "mx", "email", "zoho", "zmail",
        "protonmail", "protonmail2", "protonmail3", "fm1", "fm2", "fm3", "mandrill", "mailjet", "sendgrid", "smtpapi", "everlytickey1", "aruba",
        "register", "ovh", "ionos", "key1", "key2", "sig1", "dkim1", "202301", "mxvault", "titan1", "hostinger",
    )

    /** Dominio da quello che scrive l'utente (indirizzo email, sito o dominio). */
    fun normalize(input: String): String? {
        var s = input.trim().lowercase()
        s = s.substringAfterLast('@')
        s = s.removePrefix("https://").removePrefix("http://")
        s = s.split('/', '?', '#', ':').first()
        s = s.removePrefix("www.").trimEnd('.')
        val ok = s.contains('.') && s.length <= 253 &&
            s.split('.').all { l -> l.isNotEmpty() && l.length <= 63 && !l.startsWith('-') && !l.endsWith('-') && l.all { it in 'a'..'z' || it in '0'..'9' || it == '-' } }
        return if (ok) s else null
    }

    fun valid(input: String) = normalize(input) != null

    data class Answer(val records: List<String>, val ad: Boolean)

    fun parseDoh(json: String): Answer? = try {
        val v = JSONObject(json)
        when (v.optInt("Status", -1)) {
            0, 3 -> {
                val a = v.optJSONArray("Answer")
                val list = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("data") }.map { it.trim('"').replace("\" \"", "") }
                Answer(list, v.optBoolean("AD"))
            }
            else -> null
        }
    } catch (e: Exception) {
        null
    }

    private fun query(name: String, type: String): Answer? {
        for (base in listOf("https://cloudflare-dns.com/dns-query", "https://dns.google/resolve")) {
            val r = Http.get("$base?name=${URLEncoder.encode(name, "UTF-8")}&type=$type&do=1", mapOf("Accept" to "application/dns-json"), 10000) ?: continue
            parseDoh(r.body)?.let { return it }
        }
        return null
    }

    data class Raw(val sev: Severity, val title: Int, val titleArgs: List<Any> = emptyList(), val detail: String = "", val detailKey: Int = 0, val advice: List<Int> = emptyList())

    fun spf(txt: List<String>, hasMx: Boolean): Raw {
        val spf = txt.filter { it.lowercase().startsWith("v=spf1") }
        return when (spf.size) {
            0 -> Raw(if (hasMx) Severity.WARNING else Severity.INFO, R.string.dom_spf_none, detailKey = R.string.dom_spf_none_detail, advice = listOf(if (hasMx) R.string.dom_spf_a1 else R.string.dom_spf_a_nomail))
            1 -> {
                val one = spf[0]
                val all = one.lowercase().split(Regex("\\s+")).firstOrNull { it.endsWith("all") } ?: ""
                when (all) {
                    "+all", "all" -> Raw(Severity.CRITICAL, R.string.dom_spf_plus, detail = one, detailKey = R.string.dom_spf_plus_detail, advice = listOf(R.string.dom_spf_a_strict))
                    "?all", "" -> Raw(Severity.WARNING, R.string.dom_spf_weak, detail = one, detailKey = R.string.dom_spf_weak_detail, advice = listOf(R.string.dom_spf_a_strict))
                    "~all" -> Raw(Severity.OK, R.string.dom_spf_ok, detail = one, detailKey = R.string.dom_spf_soft)
                    else -> Raw(Severity.OK, R.string.dom_spf_ok, detail = one)
                }
            }
            else -> Raw(Severity.WARNING, R.string.dom_spf_multi, detail = bullets(spf), advice = listOf(R.string.dom_spf_a_multi))
        }
    }

    /** Valore di un tag DMARC ("p=reject; rua=…"). */
    fun tag(rec: String, name: String): String? = rec.split(';').map { it.trim() }
        .firstNotNullOfOrNull { p -> p.split('=', limit = 2).takeIf { it.size == 2 && it[0].trim().equals(name, ignoreCase = true) }?.get(1)?.trim() }

    fun dmarc(txt: List<String>): Raw {
        val rec = txt.firstOrNull { it.lowercase().startsWith("v=dmarc1") }
            ?: return Raw(Severity.WARNING, R.string.dom_dmarc_none, detailKey = R.string.dom_dmarc_none_detail, advice = listOf(R.string.dom_dmarc_a1))
        val policy = tag(rec, "p")?.lowercase().orEmpty()
        val pct = tag(rec, "pct")?.toIntOrNull() ?: 100
        return when {
            (policy == "reject" || policy == "quarantine") && pct >= 100 -> Raw(Severity.OK, R.string.dom_dmarc_ok, listOf(policy), detail = rec)
            policy == "reject" || policy == "quarantine" -> Raw(Severity.INFO, R.string.dom_dmarc_partial, listOf(pct), detail = rec, advice = listOf(R.string.dom_dmarc_a_pct))
            else -> Raw(Severity.WARNING, R.string.dom_dmarc_monitor, detail = rec, detailKey = R.string.dom_dmarc_monitor_detail, advice = listOf(R.string.dom_dmarc_a_enforce))
        }
    }

    fun check(ctx: Context, input: String): List<Finding> {
        val domain = normalize(input) ?: return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.dom_invalid)))
        val pool = Executors.newFixedThreadPool(8)
        try {
            val base = pool.submit(Callable { query(domain, "SOA") })
            val mx = pool.submit(Callable { query(domain, "MX") })
            val txt = pool.submit(Callable { query(domain, "TXT") })
            val dm = pool.submit(Callable { query("_dmarc.$domain", "TXT") })
            val dkimFutures = DKIM_SELECTORS.map { sel ->
                sel to pool.submit(Callable { query("$sel._domainkey.$domain", "TXT")?.records?.any { it.contains("p=") || it.lowercase().contains("v=dkim1") } == true })
            }
            fun <T> get(f: java.util.concurrent.Future<T>): T? = runCatching { f.get(30, TimeUnit.SECONDS) }.getOrNull()
            val b = get(base)
            val m = get(mx)
            val t = get(txt)
            val d = get(dm)
            val dkim = dkimFutures.filter { get(it.second) == true }.map { it.first }
            if (b == null || m == null || t == null || d == null) return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.dom_unavailable)))
            if (b.records.isEmpty() && m.records.isEmpty() && t.records.isEmpty()) return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.dom_notfound, domain)))

            // "0 ." (MX nullo) indica che il dominio non riceve posta.
            val servers = m.records.mapNotNull { it.split(Regex("\\s+")).getOrNull(1) }.filter { it != "." }.map { it.trimEnd('.') }
            val hasMx = servers.isNotEmpty()
            fun res(r: Raw): Finding {
                val detail = listOf(r.detail, if (r.detailKey != 0) ctx.getString(r.detailKey) else "").filter { it.isNotBlank() }.joinToString("\n\n")
                return Finding(Area.TOOLS, r.sev, ctx.getString(r.title, *r.titleArgs.toTypedArray()), detail, r.advice.map { ctx.getString(it) })
            }
            val out = mutableListOf(
                if (hasMx) Finding(Area.TOOLS, Severity.OK, ctx.getString(R.string.dom_mx_ok, domain), servers.joinToString(", "))
                else Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.dom_mx_none, domain), ctx.getString(R.string.dom_mx_none_detail)),
                res(spf(t.records, hasMx)),
                res(dmarc(d.records)),
            )
            if (hasMx) {
                out += if (dkim.isEmpty()) Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.dom_dkim_unknown), ctx.getString(R.string.dom_dkim_unknown_detail), listOf(ctx.getString(R.string.dom_dkim_a1)))
                else Finding(Area.TOOLS, Severity.OK, ctx.getString(R.string.dom_dkim_ok), ctx.getString(R.string.dom_dkim_selectors, dkim.joinToString(", ")))
            }
            out += if (b.ad || m.ad || t.ad) Finding(Area.TOOLS, Severity.OK, ctx.getString(R.string.dom_dnssec_ok))
            else Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.dom_dnssec_off), ctx.getString(R.string.dom_dnssec_off_detail), listOf(ctx.getString(R.string.dom_dnssec_a1)))
            return out
        } finally {
            pool.shutdownNow()
        }
    }
}
