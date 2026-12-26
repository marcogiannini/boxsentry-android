package com.marcosbox.boxsentry.checks

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.os.Build
import com.marcosbox.boxsentry.R
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress

/** Rete: Wi-Fi, DNS privato, VPN, DNS falsificato, porte aperte sull'IP pubblico. */
object NetworkChecks {

    /** Nomi con indirizzi fissi: se il DNS in uso risponde altro, sta falsificando le risposte. */
    val FIXED = listOf(
        "one.one.one.one" to listOf("1.1.1.1", "1.0.0.1"),
        "dns.google" to listOf("8.8.8.8", "8.8.4.4"),
        "dns.quad9.net" to listOf("9.9.9.9", "149.112.112.112"),
    )

    /** `true` se la maggioranza dei nomi risolti ha indirizzi sbagliati. */
    fun hijacked(answers: List<List<String>?>): Boolean {
        // Un DNS che filtra (HaGeZi, AdGuard, NextDNS…) può bloccare i nomi degli altri servizi DNS
        // con 0.0.0.0 o 127.x: è un blocco voluto, non una risposta falsificata.
        val checked = FIXED.zip(answers).filter { !it.second.isNullOrEmpty() && !it.second!!.all(::isSinkhole) }
        val wrong = checked.count { (fixed, got) -> got!!.none { it in fixed.second } }
        return checked.isNotEmpty() && wrong * 2 >= checked.size && wrong > 0
    }

    /** Indirizzi con cui i DNS filtranti rispondono per un nome bloccato. */
    fun isSinkhole(ip: String): Boolean = ip == "0.0.0.0" || ip == "::" || ip == "::1" || ip.startsWith("127.")

    private fun resolve(name: String): List<String>? = try {
        InetAddress.getAllByName(name).filterIsInstance<Inet4Address>().map { it.hostAddress ?: "" }
    } catch (e: Exception) {
        null
    }

    fun run(ctx: Context): List<Finding> {
        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String = "", vararg advice: String) = out.add(Finding(Area.NETWORK, sev, title, detail, advice.toList()))
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return out
        val net = cm.activeNetwork
        val caps = net?.let { cm.getNetworkCapabilities(it) }
        if (caps == null) {
            f(Severity.INFO, ctx.getString(R.string.net_offline))
            return out
        }
        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)

        // Sicurezza della Wi-Fi.
        if (wifi && Build.VERSION.SDK_INT >= 31) {
            val info = caps.transportInfo as? WifiInfo
            when (info?.currentSecurityType) {
                WifiInfo.SECURITY_TYPE_OPEN -> f(Severity.WARNING, ctx.getString(R.string.net_wifi_open), ctx.getString(R.string.net_wifi_open_detail), ctx.getString(R.string.net_wifi_open_a1))
                WifiInfo.SECURITY_TYPE_WEP -> f(Severity.CRITICAL, ctx.getString(R.string.net_wifi_wep), ctx.getString(R.string.net_wifi_wep_detail), ctx.getString(R.string.net_wifi_wep_a1))
                null, WifiInfo.SECURITY_TYPE_UNKNOWN -> {}
                else -> f(Severity.OK, ctx.getString(R.string.net_wifi_ok))
            }
        }

        // VPN.
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            f(Severity.INFO, ctx.getString(R.string.net_vpn), ctx.getString(R.string.net_vpn_detail))
        }

        // DNS privato (DNS su TLS) e DNS che blocca phishing e malware.
        // Prova pratica (qualche secondo, poi in memoria per 6 ore): serve quando dal nome non si
        // capisce se il DNS filtra, per esempio con un server DNS di casa.
        if (runCatching { Protection.dnsByName(ctx).kind }.getOrNull() != Protection.DnsKind.FILTERING) {
            runCatching { DnsTest.run(ctx) }
        }
        val dns = runCatching { Protection.dns(ctx) }.getOrNull()
        val test = dns?.test
        val testLine = test?.takeIf { it.verdict != DnsTest.Verdict.UNCLEAR }?.let { ctx.getString(R.string.dns_test_result, it.blocked, it.live) }
        val pdnsActive = Build.VERSION.SDK_INT >= 28 && cm.getLinkProperties(net)?.isPrivateDnsActive == true
        when {
            dns?.kind == Protection.DnsKind.FILTERING ->
                f(Severity.OK, ctx.getString(R.string.net_dns_filter_ok, dns?.provider ?: dns?.name ?: ""), listOfNotNull(dns?.name, testLine).joinToString("\n\n"))
            test?.verdict == DnsTest.Verdict.NO_FILTER ->
                f(Severity.INFO, ctx.getString(R.string.dns_test_no_filter), testLine + "\n\n" + ctx.getString(R.string.dns_test_no_filter_detail), ctx.getString(R.string.net_pdns_a1))
            dns?.kind == Protection.DnsKind.CUSTOM ->
                f(Severity.OK, ctx.getString(R.string.net_pdns_ok), ctx.getString(R.string.net_dns_custom_detail, dns.provider ?: "", dns?.name ?: ""))
            dns?.kind == Protection.DnsKind.UNKNOWN ->
                f(Severity.OK, ctx.getString(R.string.net_pdns_ok), ctx.getString(R.string.net_dns_unknown_detail, dns.name ?: ""))
            dns?.kind == Protection.DnsKind.VPN ->
                f(Severity.INFO, ctx.getString(R.string.net_dns_vpn), ctx.getString(R.string.net_dns_vpn_detail))
            pdnsActive ->
                f(Severity.INFO, ctx.getString(R.string.net_dns_plain), ctx.getString(R.string.net_dns_plain_detail, dns?.name ?: ctx.getString(R.string.net_pdns_auto)), ctx.getString(R.string.net_pdns_a1))
            Build.VERSION.SDK_INT >= 28 ->
                f(Severity.INFO, ctx.getString(R.string.net_pdns_off), ctx.getString(R.string.net_pdns_detail), ctx.getString(R.string.net_pdns_a1))
        }

        // DNS falsificato.
        val answers = FIXED.map { resolve(it.first) }
        if (hijacked(answers)) {
            val wrong = FIXED.zip(answers).filter { (fx, got) -> !got.isNullOrEmpty() && !got.all(::isSinkhole) && got.none { it in fx.second } }.map { (fx, got) -> "${fx.first} → ${got!!.joinToString(", ")}" }
            f(Severity.CRITICAL, ctx.getString(R.string.net_hijack), bullets(wrong) + "\n\n" + ctx.getString(R.string.net_hijack_detail), ctx.getString(R.string.net_hijack_a1), ctx.getString(R.string.net_pdns_a1))
        } else if (answers.any { !it.isNullOrEmpty() && !it.all(::isSinkhole) }) {
            f(Severity.OK, ctx.getString(R.string.net_dns_ok))
        }

        // Proxy impostato nel sistema o nella rete.
        Trust.proxy(ctx)?.let { out += it }

        val publicIp = Http.get("https://api.ipify.org")?.takeIf { it.code == 200 }?.body?.trim()?.takeIf { it.isNotEmpty() && !it.contains('<') }

        // La tua connessione: IP, operatore, server DNS (solo informazioni).
        Trust.connection(ctx, publicIp)?.let { out += it }

        // Porte aperte sull'IP pubblico (solo in Wi-Fi: sulla rete mobile l'IP è condiviso con altri).
        if (wifi && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            val ip = publicIp
            if (ip != null) {
                val r = Http.get("https://internetdb.shodan.io/$ip")
                when (r?.code) {
                    404 -> f(Severity.OK, ctx.getString(R.string.net_shodan_ok), ctx.getString(R.string.net_shodan_ip, ip))
                    200 -> {
                        val j = try { JSONObject(r.body) } catch (e: Exception) { null }
                        val ports = j?.optJSONArray("ports")?.let { a -> (0 until a.length()).map { a.optInt(it) } }.orEmpty()
                        val vulns = j?.optJSONArray("vulns")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()
                        when {
                            vulns.isNotEmpty() -> f(Severity.CRITICAL, ctx.getString(R.string.net_shodan_vulns, vulns.size), ctx.getString(R.string.net_shodan_ports, ip, ports.joinToString(", ")) + "\n" + bullets(vulns, 10), ctx.getString(R.string.net_shodan_a1), ctx.getString(R.string.net_shodan_a2))
                            ports.isNotEmpty() -> f(Severity.WARNING, ctx.getString(R.string.net_shodan_open, ports.size), ctx.getString(R.string.net_shodan_ports, ip, ports.joinToString(", ")), ctx.getString(R.string.net_shodan_a1), ctx.getString(R.string.net_shodan_a2))
                            else -> f(Severity.OK, ctx.getString(R.string.net_shodan_ok), ctx.getString(R.string.net_shodan_ip, ip))
                        }
                    }
                    else -> {}
                }
            }
        }
        // Router (UPnP) e telecamere nella rete Wi-Fi di casa (come nella versione desktop).
        runCatching { Lan.check(ctx) }.getOrNull()?.let { out += it }

        return out
    }
}
