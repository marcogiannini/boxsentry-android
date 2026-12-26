package com.marcosbox.boxsentry.checks

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Protezione attiva: BoxSentry come app per i link (controlla ogni link prima di aprirlo),
 * filtro delle chiamate truffa e DNS che blocca i siti di phishing e malware.
 * Nessun permesso delicato: si usano i ruoli di sistema di Android (app predefinite).
 */
object Protection {

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    private const val K_OPEN_SAFE = "guard_open_safe"
    private const val K_BROWSER = "guard_browser"
    private const val K_BLOCK_CALLS = "guard_block_calls"

    // ───────── Preferenze ─────────

    /** Apre subito i link senza problemi, senza mostrare il risultato. */
    fun openSafe(ctx: Context) = prefs(ctx).getBoolean(K_OPEN_SAFE, true)
    fun setOpenSafe(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_OPEN_SAFE, on).apply()

    /** Rifiuta le chiamate sospette invece di avvisare soltanto. */
    fun blockCalls(ctx: Context) = prefs(ctx).getBoolean(K_BLOCK_CALLS, false)
    fun setBlockCalls(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_BLOCK_CALLS, on).apply()

    // ───────── Ruoli di sistema ─────────

    fun roleSupported(ctx: Context, role: String): Boolean =
        Build.VERSION.SDK_INT >= 29 && ctx.getSystemService(RoleManager::class.java)?.isRoleAvailable(role) == true

    private fun roleHeld(ctx: Context, role: String): Boolean =
        Build.VERSION.SDK_INT >= 29 && ctx.getSystemService(RoleManager::class.java)?.isRoleHeld(role) == true

    /** Intent di sistema per chiedere un ruolo (Android 10+), null se non disponibile. */
    fun roleRequest(ctx: Context, role: String): Intent? {
        if (!roleSupported(ctx, role)) return null
        return ctx.getSystemService(RoleManager::class.java)?.createRequestRoleIntent(role)
    }

    const val ROLE_BROWSER = "android.app.role.BROWSER"
    const val ROLE_CALLS = "android.app.role.CALL_SCREENING"

    /** BoxSentry è l'app predefinita per aprire i link web. */
    fun linkGuardOn(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 29 && roleSupported(ctx, ROLE_BROWSER)) return roleHeld(ctx, ROLE_BROWSER)
        val r = ctx.packageManager.resolveActivity(webIntent(), PackageManager.MATCH_DEFAULT_ONLY)
        return r?.activityInfo?.packageName == ctx.packageName
    }

    /** Il filtro chiamate è disponibile solo da Android 10. */
    fun callGuardSupported(ctx: Context) = roleSupported(ctx, ROLE_CALLS)
    fun callGuardOn(ctx: Context) = roleHeld(ctx, ROLE_CALLS)

    /** Impostazioni delle app predefinite (per Android 8 e 9, o se la richiesta del ruolo non funziona). */
    fun openDefaultApps(ctx: Context) {
        val tries = listOf(
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (i in tries) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: ActivityNotFoundException) {
                // Si prova la successiva.
            }
        }
    }

    // ───────── Browser a cui passare i link ─────────

    private fun webIntent(url: String = "https://example.com/") =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)

    data class Browser(val pkg: String, val label: String)

    /** Browser installati, esclusa BoxSentry. */
    fun browsers(ctx: Context): List<Browser> {
        val pm = ctx.packageManager
        val found: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(webIntent(), PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(webIntent(), PackageManager.MATCH_ALL)
        }
        return found.mapNotNull { it.activityInfo }
            .filter { it.packageName != ctx.packageName }
            .distinctBy { it.packageName }
            .map { Browser(it.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    fun setBrowser(ctx: Context, pkg: String) = prefs(ctx).edit().putString(K_BROWSER, pkg).apply()

    /**
     * Browser che apre i link controllati: quello scelto nell'app, altrimenti il predefinito di sistema
     * (se non è BoxSentry), altrimenti l'unico installato. null se bisogna chiedere all'utente.
     */
    fun targetBrowser(ctx: Context): Browser? {
        val all = browsers(ctx)
        prefs(ctx).getString(K_BROWSER, null)?.let { saved -> all.firstOrNull { it.pkg == saved }?.let { return it } }
        val def = ctx.packageManager.resolveActivity(webIntent(), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        all.firstOrNull { it.pkg == def }?.let { return it }
        return all.singleOrNull()
    }

    /** Apre il link nel browser indicato. */
    fun open(ctx: Context, url: String, pkg: String): Boolean = try {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage(pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (e: Exception) {
        false
    }

    // ───────── DNS che blocca phishing e malware ─────────

    /** UNKNOWN: DNS privato attivo con un server che BoxSentry non conosce (potrebbe già bloccare i siti truffa). */
    enum class DnsKind { FILTERING, CUSTOM, PLAIN, UNKNOWN, OFF, VPN }

    /** [test]: ultima prova pratica su questa rete, se c'è. */
    data class Dns(val kind: DnsKind, val name: String? = null, val provider: String? = null, val test: DnsTest.Result? = null)

    /** Nomi host del DNS privato che bloccano phishing e malware → servizio. */
    val FILTERING_HOSTS: List<Pair<String, String>> = listOf(
        "dns.quad9.net" to "Quad9",
        "dns9.quad9.net" to "Quad9",
        "dns11.quad9.net" to "Quad9",
        "security.cloudflare-dns.com" to "Cloudflare for Families",
        "family.cloudflare-dns.com" to "Cloudflare for Families",
        "dns.adguard-dns.com" to "AdGuard DNS",
        "dns.adguard.com" to "AdGuard DNS",
        "family.adguard-dns.com" to "AdGuard DNS",
        "protective.joindns4.eu" to "DNS4EU",
        "noads.joindns4.eu" to "DNS4EU",
        "child.joindns4.eu" to "DNS4EU",
        "child-noads.joindns4.eu" to "DNS4EU",
        "security-filter-dns.cleanbrowsing.org" to "CleanBrowsing",
        "family-filter-dns.cleanbrowsing.org" to "CleanBrowsing",
        "adult-filter-dns.cleanbrowsing.org" to "CleanBrowsing",
        "base.dns.mullvad.net" to "Mullvad DNS",
        "extended.dns.mullvad.net" to "Mullvad DNS",
        "all.dns.mullvad.net" to "Mullvad DNS",
        "family.dns.mullvad.net" to "Mullvad DNS",
        "adblock.dns.mullvad.net" to "Mullvad DNS",
    )

    /** Domini di servizi che bloccano sempre phishing e malware, con qualunque server (es. HaGeZi DNS). */
    private val FILTERING_SUFFIXES = listOf(".hagezi.org" to "HaGeZi DNS")

    /** Servizi con filtri decisi dall'utente nel suo account (NextDNS, Control D). */
    private val CUSTOM_SUFFIXES = listOf(
        ".dns.nextdns.io" to "NextDNS", ".dns.controld.com" to "Control D",
        ".rethinkdns.com" to "RethinkDNS", ".d.adguard-dns.com" to "AdGuard DNS",
    )

    /** Indirizzi DNS (dal router o impostati a mano) che bloccano phishing e malware. */
    val FILTERING_IPS: Map<String, String> = mapOf(
        "9.9.9.9" to "Quad9", "149.112.112.112" to "Quad9", "9.9.9.11" to "Quad9", "149.112.112.11" to "Quad9",
        "2620:fe::fe" to "Quad9", "2620:fe::9" to "Quad9", "2620:fe::11" to "Quad9", "2620:fe::fe:11" to "Quad9",
        "1.1.1.2" to "Cloudflare for Families", "1.0.0.2" to "Cloudflare for Families",
        "1.1.1.3" to "Cloudflare for Families", "1.0.0.3" to "Cloudflare for Families",
        "188.34.161.210" to "HaGeZi DNS", "159.69.155.94" to "HaGeZi DNS",
        "2a01:4f8:c17:1c66::1" to "HaGeZi DNS", "2a01:4f8:1c1c:d363::1" to "HaGeZi DNS",
        "94.140.14.14" to "AdGuard DNS", "94.140.15.15" to "AdGuard DNS", "94.140.14.15" to "AdGuard DNS", "94.140.15.16" to "AdGuard DNS",
        "86.54.11.1" to "DNS4EU", "86.54.11.201" to "DNS4EU", "86.54.11.13" to "DNS4EU", "86.54.11.213" to "DNS4EU",
        "86.54.11.12" to "DNS4EU", "86.54.11.212" to "DNS4EU", "86.54.11.11" to "DNS4EU", "86.54.11.211" to "DNS4EU",
        "185.228.168.9" to "CleanBrowsing", "185.228.169.9" to "CleanBrowsing",
        "185.228.168.168" to "CleanBrowsing", "185.228.169.168" to "CleanBrowsing",
        "185.228.168.10" to "CleanBrowsing", "185.228.169.11" to "CleanBrowsing",
        "208.67.222.123" to "OpenDNS FamilyShield", "208.67.220.123" to "OpenDNS FamilyShield",
    )

    /** DNS privati che cifrano ma non bloccano nulla. */
    private val PLAIN_HOSTS = mapOf(
        "one.one.one.one" to "Cloudflare", "1dot1dot1dot1.cloudflare-dns.com" to "Cloudflare",
        "dns.google" to "Google", "dns10.quad9.net" to "Quad9",
        "unfiltered.adguard-dns.com" to "AdGuard DNS", "dns.mullvad.net" to "Mullvad DNS",
        "unfiltered.joindns4.eu" to "DNS4EU",
    )

    /** Nome host consigliato: Quad9, gratuito, senza registro degli IP, blocca i domini malevoli. */
    const val RECOMMENDED_HOST = "dns.quad9.net"

    /** Classifica il nome host del DNS privato. */
    fun classifyHost(host: String): Dns {
        val h = host.trim().trimEnd('.').lowercase()
        FILTERING_HOSTS.firstOrNull { it.first == h }?.let { return Dns(DnsKind.FILTERING, h, it.second) }
        FILTERING_SUFFIXES.firstOrNull { h.endsWith(it.first) || h == it.first.drop(1) }?.let { return Dns(DnsKind.FILTERING, h, it.second) }
        CUSTOM_SUFFIXES.firstOrNull { h.endsWith(it.first) }?.let { return Dns(DnsKind.CUSTOM, h, it.second) }
        PLAIN_HOSTS[h]?.let { return Dns(DnsKind.PLAIN, h, it) }
        // Server sconosciuto: non diamo per scontato che non filtri (molti usano liste come HaGeZi o OISD).
        return Dns(DnsKind.UNKNOWN, h)
    }

    /** Classifica i server DNS normali (senza DNS privato). */
    fun classifyServers(ips: List<String>): Dns? {
        val ip = ips.firstOrNull { FILTERING_IPS.containsKey(it.substringBefore('%').lowercase()) } ?: return null
        return Dns(DnsKind.FILTERING, ip, FILTERING_IPS.getValue(ip.substringBefore('%').lowercase()))
    }

    /**
     * Stato del DNS della connessione attiva, completato con la prova pratica ([DnsTest]) se è stata
     * fatta su questa rete: un server di casa (Pi-hole, AdGuard Home, router) non si riconosce dal
     * nome, ma dalla prova sì.
     */
    fun dns(ctx: Context): Dns {
        val d = dnsByName(ctx)
        val t = DnsTest.cached(ctx) ?: return d.copy(test = null)
        return when {
            d.kind != DnsKind.FILTERING && t.verdict == DnsTest.Verdict.FILTERS ->
                Dns(DnsKind.FILTERING, d.name, ctx.getString(com.marcosbox.boxsentry.R.string.dns_test_provider), test = t)
            d.kind == DnsKind.UNKNOWN && t.verdict == DnsTest.Verdict.NO_FILTER -> d.copy(kind = DnsKind.PLAIN, test = t)
            else -> d.copy(test = t)
        }
    }

    /** Stato del DNS dedotto solo dal nome o dall'indirizzo del server. */
    fun dnsByName(ctx: Context): Dns {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return Dns(DnsKind.OFF)
        val net = cm.activeNetwork ?: return Dns(DnsKind.OFF)
        val caps = cm.getNetworkCapabilities(net)
        val lp = cm.getLinkProperties(net)
        if (Build.VERSION.SDK_INT >= 28 && lp != null && lp.isPrivateDnsActive) {
            val name = lp.privateDnsServerName
            if (!name.isNullOrBlank()) return classifyHost(name)
        }
        val servers = lp?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()
        classifyServers(servers)?.let { return it }
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) return Dns(DnsKind.VPN)
        return Dns(DnsKind.OFF)
    }

    /** Apre le impostazioni di rete, dove si trova «DNS privato». */
    fun openDnsSettings(ctx: Context) {
        val tries = listOf(
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (i in tries) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: ActivityNotFoundException) {
                // Si prova la successiva.
            }
        }
    }
}
