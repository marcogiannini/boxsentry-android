package com.marcosbox.boxsentry.checks

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URLEncoder
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Prova pratica del DNS: funziona con qualunque DNS (DNS privato di Android, server di casa
 * come Pi-hole o AdGuard Home, router, VPN), perché non guarda il nome del server ma come risponde.
 *
 * Si prendono alcuni siti di phishing dalle liste che BoxSentry scarica già (OpenPhish,
 * Phishing Army). Con un DNS non filtrato (DNS su HTTPS di Cloudflare o Google) si controlla
 * quali esistono davvero; poi si chiede al DNS del telefono: se la maggior parte non si risolve,
 * o risponde 0.0.0.0 / una pagina di blocco, il DNS blocca i siti truffa.
 * Nessun sito viene aperto e non si invia niente dell'utente: solo nomi di siti truffa pubblici.
 */
object DnsTest {

    enum class Verdict { FILTERS, NO_FILTER, UNCLEAR }

    /** [live]: siti truffa che esistono davvero; [blocked]: quanti di questi il DNS ha bloccato. */
    data class Result(val verdict: Verdict, val live: Int, val blocked: Int, val time: Long = System.currentTimeMillis())

    private const val MAX_CANDIDATES = 40
    private const val WANT_LIVE = 8
    private const val MIN_LIVE = 4
    private const val CACHE_MS = 6 * 3_600_000L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    /** Firma della rete attuale: cambia se cambiano i server DNS o il DNS privato. */
    fun networkKey(ctx: Context): String? {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return null
        val net = cm.activeNetwork ?: return null
        val lp = cm.getLinkProperties(net) ?: return null
        val pdns = if (Build.VERSION.SDK_INT >= 28) "${lp.isPrivateDnsActive}|${lp.privateDnsServerName}" else ""
        return pdns + "|" + lp.dnsServers.mapNotNull { it.hostAddress }.sorted().joinToString(",")
    }

    /** Ultimo risultato per questa rete, se recente. */
    fun cached(ctx: Context): Result? {
        val key = networkKey(ctx) ?: return null
        val p = prefs(ctx)
        if (p.getString("dnstest_key", null) != key) return null
        val t = p.getLong("dnstest_time", 0)
        if (System.currentTimeMillis() - t > CACHE_MS) return null
        val v = runCatching { Verdict.valueOf(p.getString("dnstest_verdict", "") ?: "") }.getOrNull() ?: return null
        return Result(v, p.getInt("dnstest_live", 0), p.getInt("dnstest_blocked", 0), t)
    }

    private fun save(ctx: Context, r: Result) {
        val key = networkKey(ctx) ?: return
        prefs(ctx).edit().putString("dnstest_key", key).putLong("dnstest_time", r.time)
            .putString("dnstest_verdict", r.verdict.name).putInt("dnstest_live", r.live).putInt("dnstest_blocked", r.blocked).apply()
    }

    /** Esegue la prova (rete, qualche secondo). Da chiamare fuori dal thread principale. */
    fun run(ctx: Context, force: Boolean = false): Result? {
        if (!force) cached(ctx)?.let { return it }
        val candidates = LinkCheck.phishDomains(ctx)?.shuffled()?.take(MAX_CANDIDATES) ?: return null
        if (candidates.isEmpty()) return null
        val pool = Executors.newFixedThreadPool(8)
        try {
            // 1. Quali esistono davvero (DNS su HTTPS, non filtrato).
            val truth = pool.invokeAll(candidates.map { d -> Callable { d to doh(d) } }, 25, TimeUnit.SECONDS)
                .mapNotNull { f -> runCatching { f.get() }.getOrNull() }
                .filter { (_, ips) -> !ips.isNullOrEmpty() && ips.none(::isSinkhole) }
                .take(WANT_LIVE * 2)
            if (truth.size < MIN_LIVE) return Result(Verdict.UNCLEAR, truth.size, 0).also { save(ctx, it) }
            // 2. Cosa risponde il DNS del telefono.
            val sys = pool.invokeAll(truth.map { (d, ips) -> Callable { Triple(d, ips!!, system(d)) } }, 20, TimeUnit.SECONDS)
                .mapNotNull { f -> runCatching { f.get() }.getOrNull() }
            val r = verdict(sys.map { (_, real, got) -> real to got })
            save(ctx, r)
            return r
        } finally {
            pool.shutdownNow()
        }
    }

    /**
     * [answers]: per ogni sito truffa esistente, indirizzi veri e risposta del DNS del telefono
     * (null = non risolto). Un indirizzo uguale per più siti diversi e diverso da quelli veri è
     * una pagina di blocco (es. OpenDNS, CleanBrowsing).
     */
    fun verdict(answers: List<Pair<List<String>, List<String>?>>): Result {
        val blockPages = answers.flatMap { (real, got) -> got.orEmpty().filter { it !in real }.distinct() }
            .groupingBy { it }.eachCount().filterValues { it >= 2 }.keys
        val blocked = answers.count { (_, got) -> got.isNullOrEmpty() || got.all { isSinkhole(it) || it in blockPages } }
        val n = answers.size
        val v = when {
            n < MIN_LIVE -> Verdict.UNCLEAR
            blocked * 10 >= n * 6 -> Verdict.FILTERS
            blocked * 4 <= n -> Verdict.NO_FILTER
            else -> Verdict.UNCLEAR
        }
        return Result(v, n, blocked)
    }

    fun isSinkhole(ip: String): Boolean = ip == "0.0.0.0" || ip == "::" || ip == "::1" || ip.startsWith("127.")

    private fun system(host: String): List<String>? = try {
        InetAddress.getAllByName(host).filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }.ifEmpty { null }
    } catch (e: Exception) {
        null
    }

    /** Indirizzi IPv4 secondo un DNS su HTTPS non filtrato (Cloudflare, poi Google). */
    private fun doh(host: String): List<String>? {
        val q = URLEncoder.encode(host, "UTF-8")
        val urls = listOf("https://cloudflare-dns.com/dns-query?name=$q&type=A", "https://dns.google/resolve?name=$q&type=A")
        for (u in urls) {
            val r = Http.get(u, mapOf("Accept" to "application/dns-json"), timeoutMs = 6000)?.takeIf { it.code == 200 } ?: continue
            return runCatching {
                val j = JSONObject(r.body)
                val ans = j.optJSONArray("Answer") ?: return emptyList()
                (0 until ans.length()).map { ans.getJSONObject(it) }.filter { it.optInt("type") == 1 }.map { it.optString("data") }
            }.getOrNull()
        }
        return null
    }
}
