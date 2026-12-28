package com.marcosbox.boxsentry.checks

import android.content.Context
import android.net.ConnectivityManager
import com.marcosbox.boxsentry.R
import java.io.File
import java.net.Inet4Address
import java.security.KeyStore
import java.security.cert.X509Certificate

/**
 * Fiducia e instradamento, come nella versione desktop: certificati radice aggiunti dall'utente,
 * proxy, file hosts, e i dati della connessione (IP pubblico, operatore, server DNS).
 */
object Trust {

    // ───────── Servizi DNS pubblici noti ─────────

    val KNOWN_DNS: List<Pair<String, List<String>>> = listOf(
        "Cloudflare" to listOf("1.1.1.1", "1.0.0.1", "1.1.1.2", "1.0.0.2", "1.1.1.3", "1.0.0.3", "2606:4700:4700::"),
        "Google" to listOf("8.8.8.8", "8.8.4.4", "2001:4860:4860::"),
        "Quad9" to listOf("9.9.9.9", "9.9.9.10", "9.9.9.11", "149.112.112.112", "149.112.112.10", "149.112.112.11", "2620:fe::"),
        "OpenDNS" to listOf("208.67.222.222", "208.67.220.220", "208.67.222.123", "208.67.220.123", "2620:119:35::", "2620:119:53::"),
        "AdGuard DNS" to listOf("94.140.14.", "94.140.15.", "2a10:50c0::"),
        "NextDNS" to listOf("45.90.28.", "45.90.30.", "2a07:a8c0:", "2a07:a8c1:"),
        "Mullvad DNS" to listOf("194.242.2.", "2a07:e340::"),
        "CleanBrowsing" to listOf("185.228.168.", "185.228.169.", "2a0d:2a00:"),
        "DNS4EU" to listOf("86.54.11.", "2a13:1001::"),
        "HaGeZi DNS" to listOf("188.34.161.210", "159.69.155.94", "2a01:4f8:c17:1c66::1", "2a01:4f8:1c1c:d363::1"),
        "Control D" to listOf("76.76.2.", "76.76.10.", "2606:1a40:"),
        "dns0.eu" to listOf("193.110.81.0", "185.253.5.0", "193.110.81.1", "185.253.5.1", "2a0f:fc80::", "2a0f:fc81::"),
    )

    fun knownDns(ip: String): String? {
        val a = ip.lowercase()
        return KNOWN_DNS.firstOrNull { (_, list) -> list.any { p -> if (p.endsWith(".") || p.endsWith(":")) a.startsWith(p) else a == p } }?.first
    }

    /** Indirizzo della rete locale (privato, link-local o CGNAT). */
    fun isLocal(ip: String): Boolean {
        val a = ip.substringBefore('%').lowercase()
        if (a.contains(':')) return a.startsWith("fc") || a.startsWith("fd") || a.startsWith("fe8") || a.startsWith("fe9") || a.startsWith("fea") || a.startsWith("feb")
        val o = a.split('.').mapNotNull { it.toIntOrNull() }
        if (o.size != 4) return false
        return o[0] == 10 || (o[0] == 172 && o[1] in 16..31) || (o[0] == 192 && o[1] == 168) || (o[0] == 169 && o[1] == 254) || (o[0] == 100 && o[1] in 64..127)
    }

    /** "3269 | 79.0.0.0/10 | IT | ripencc | 2004-06-09" → 3269 */
    fun cymruOrigin(txt: String): Int? = txt.split('|').firstOrNull()?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.toIntOrNull()

    /** "3269 | IT | ripencc | 1997-11-24 | ASN-IBSNAZ, IT" → "ASN-IBSNAZ" */
    fun cymruName(txt: String): String? {
        val name = txt.split('|').getOrNull(4)?.trim() ?: return null
        val i = name.lastIndexOf(", ")
        val n = if (i > 0 && name.length - i - 2 == 2) name.substring(0, i) else name
        return n.ifEmpty { null }
    }

    /** Operatore (rete AS) di un IPv4, tramite il servizio DNS di Team Cymru su DNS cifrato. */
    fun operatorOf(ip: String): String? {
        val o = ip.split('.')
        if (o.size != 4) return null
        val asn = SenderCheck.doh("${o[3]}.${o[2]}.${o[1]}.${o[0]}.origin.asn.cymru.com", "TXT")?.firstNotNullOfOrNull { cymruOrigin(it) } ?: return null
        val name = SenderCheck.doh("AS$asn.asn.cymru.com", "TXT")?.firstNotNullOfOrNull { cymruName(it) }
        return if (name != null) "$name (AS$asn)" else "AS$asn"
    }

    /** Dati della connessione: IP pubblico, operatore, server DNS. Solo informazioni, non contano nel punteggio. */
    fun connection(ctx: Context, publicV4: String?): Finding? {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return null
        val net = cm.activeNetwork ?: return null
        val lp = cm.getLinkProperties(net)
        val lines = mutableListOf<String>()
        lp?.linkAddresses?.map { it.address }?.filterIsInstance<Inet4Address>()?.firstOrNull()?.hostAddress?.let { lines += ctx.getString(R.string.conn_local, it) }
        publicV4?.let { lines += ctx.getString(R.string.conn_public4, it) }
        val v6 = Http.get("https://api6.ipify.org", timeoutMs = 6000)?.takeIf { it.code == 200 }?.body?.trim()?.takeIf { it.contains(':') }
        lines += ctx.getString(R.string.conn_public6, v6 ?: ctx.getString(R.string.conn_none))
        publicV4?.let { ip -> operatorOf(ip)?.let { lines += ctx.getString(R.string.conn_operator, it) } }
        val dns = lp?.dnsServers.orEmpty().mapNotNull { it.hostAddress }.map { a ->
            val name = knownDns(a) ?: if (isLocal(a)) ctx.getString(R.string.conn_dns_local) else null
            if (name != null) "$a ($name)" else a
        }
        if (dns.isNotEmpty()) lines += ctx.getString(R.string.conn_dns, dns.joinToString(", "))
        if (lines.isEmpty()) return null
        return Finding(Area.NETWORK, Severity.INFO, ctx.getString(R.string.conn_title), lines.joinToString("\n"))
    }

    // ───────── Proxy ─────────

    fun proxy(ctx: Context): Finding? {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return null
        val p = cm.defaultProxy ?: cm.activeNetwork?.let { cm.getLinkProperties(it)?.httpProxy } ?: return null
        val pac = p.pacFileUrl?.toString()?.takeIf { it.isNotBlank() && it != "about:blank" && it != "null" }
        val host = p.host?.takeIf { it.isNotBlank() }
        if (pac == null && host == null) return null
        val what = pac ?: "$host:${p.port}"
        return Finding(Area.NETWORK, Severity.WARNING, ctx.getString(R.string.trust_proxy), ctx.getString(R.string.trust_proxy_detail, what), listOf(ctx.getString(R.string.trust_proxy_a1)))
    }

    // ───────── Certificati radice aggiunti dall'utente ─────────

    /** Nome leggibile dal soggetto del certificato ("CN=Foo, O=Bar" → "Foo"). */
    fun certName(subject: String): String =
        Regex("(?:^|,\\s*)CN=([^,]+)").find(subject)?.groupValues?.get(1)?.trim()
            ?: Regex("(?:^|,\\s*)O=([^,]+)").find(subject)?.groupValues?.get(1)?.trim()
            ?: subject

    /** Strumenti noti che intercettano il traffico cifrato. */
    val INTERCEPTORS = listOf("mitmproxy", "charles", "fiddler", "burp", "portswigger", "httptoolkit", "http toolkit", "proxyman", "superfish", "packet capture", "netguard", "adguard")

    fun userCertificates(ctx: Context): Finding {
        val names = try {
            val ks = KeyStore.getInstance("AndroidCAStore")
            ks.load(null, null)
            ks.aliases().toList().filter { it.startsWith("user:") }.mapNotNull { (ks.getCertificate(it) as? X509Certificate)?.subjectX500Principal?.name?.let { s -> certName(s) } }
        } catch (e: Exception) {
            emptyList()
        }
        if (names.isEmpty()) return Finding(Area.DEVICE, Severity.OK, ctx.getString(R.string.trust_ca_ok))
        val known = names.filter { n -> INTERCEPTORS.any { n.lowercase().contains(it) } }
        val sev = if (known.isNotEmpty()) Severity.CRITICAL else Severity.WARNING
        return Finding(
            Area.DEVICE, sev,
            ctx.resources.getQuantityString(R.plurals.trust_ca_title, names.size, names.size),
            bullets(names) + "\n\n" + ctx.getString(R.string.trust_ca_detail),
            listOf(ctx.getString(R.string.trust_ca_a1), ctx.getString(R.string.trust_ca_a2)),
            id = "certificates", subjects = names,
        )
    }

    // ───────── File hosts ─────────

    /** Siti importanti: se il file hosts li devia, qualcuno sta dirottando la navigazione. */
    val IMPORTANT = listOf(
        "google.com", "gstatic.com", "googleapis.com", "android.com", "play.google.com", "android.clients.google.com",
        "paypal.com", "amazon.it", "amazon.com", "apple.com", "microsoft.com", "facebook.com", "whatsapp.com", "whatsapp.net",
    ) + LinkCheck.BRANDS.flatMap { it.second }

    data class HostsResult(val diverted: List<String>, val blocked: List<String>, val others: Int)

    fun parseHosts(text: String): HostsResult {
        val diverted = mutableListOf<String>()
        val blocked = mutableListOf<String>()
        var others = 0
        for (raw in text.lineSequence()) {
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) continue
            val parts = line.split(Regex("\\s+"))
            if (parts.size < 2) continue
            val ip = parts[0]
            for (h in parts.drop(1).map { it.lowercase().trimEnd('.') }) {
                if (h == "localhost" || h == "ip6-localhost" || h == "ip6-loopback" || h.endsWith(".localdomain")) continue
                val important = IMPORTANT.any { h == it || h.endsWith(".$it") }
                val sink = ip == "0.0.0.0" || ip.startsWith("127.") || ip == "::" || ip == "::1"
                when {
                    important && sink -> blocked += h
                    important -> diverted += "$h → $ip"
                    else -> others++
                }
            }
        }
        return HostsResult(diverted.distinct(), blocked.distinct(), others)
    }

    fun hosts(ctx: Context): Finding? {
        val text = try { File("/system/etc/hosts").readText() } catch (e: Exception) { return null }
        val r = parseHosts(text)
        return when {
            r.diverted.isNotEmpty() -> Finding(Area.DEVICE, Severity.CRITICAL, ctx.getString(R.string.trust_hosts_diverted), bullets(r.diverted) + "\n\n" + ctx.getString(R.string.trust_hosts_diverted_detail), listOf(ctx.getString(R.string.trust_hosts_a1)), "hosts_diverted", r.diverted)
            r.blocked.isNotEmpty() -> Finding(Area.DEVICE, Severity.WARNING, ctx.getString(R.string.trust_hosts_blocked), bullets(r.blocked) + "\n\n" + ctx.getString(R.string.trust_hosts_blocked_detail), listOf(ctx.getString(R.string.trust_hosts_a1)), "hosts_blocked", r.blocked)
            r.others > 0 -> Finding(Area.DEVICE, Severity.INFO, ctx.resources.getQuantityString(R.plurals.trust_hosts_others, r.others, r.others), ctx.getString(R.string.trust_hosts_others_detail))
            else -> Finding(Area.DEVICE, Severity.OK, ctx.getString(R.string.trust_hosts_ok))
        }
    }
}
