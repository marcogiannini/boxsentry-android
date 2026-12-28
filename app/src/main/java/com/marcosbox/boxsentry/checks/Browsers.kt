package com.marcosbox.boxsentry.checks

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.marcosbox.boxsentry.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Browser da aggiornare, come nella versione desktop: confronta la versione dei browser installati
 * (e di Android System WebView, che mostra le pagine dentro le app) con l'ultima versione stabile.
 * Fonti ufficiali: Google (versionhistory), Mozilla (product-details), GitHub per Brave.
 */
object Browsers {

    enum class Family { CHROMIUM, FIREFOX, BRAVE }

    data class Known(val pkg: String, val name: String, val family: Family)

    val KNOWN = listOf(
        Known("com.android.chrome", "Chrome", Family.CHROMIUM),
        Known("com.google.android.webview", "Android System WebView", Family.CHROMIUM),
        Known("com.microsoft.emmx", "Microsoft Edge", Family.CHROMIUM),
        Known("org.mozilla.firefox", "Firefox", Family.FIREFOX),
        Known("org.mozilla.focus", "Firefox Focus", Family.FIREFOX),
        Known("org.mozilla.klar", "Firefox Klar", Family.FIREFOX),
        Known("com.brave.browser", "Brave", Family.BRAVE),
    )

    /** Numero di versione che conta per la famiglia: il primo per Chromium e Firefox, il secondo per Brave (1.73.x → 73). */
    fun release(version: String, family: Family): Int? {
        val parts = version.trim().removePrefix("v").split('.', ' ', '-').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() }
        return if (family == Family.BRAVE) parts.getOrNull(1) else parts.getOrNull(0)
    }

    /** Versioni di ritardo oltre le quali segnalare (le nuove versioni arrivano a scaglioni). */
    const val TOLERANCE = 1

    fun chromeLatest(json: String): Int? = try {
        val r = JSONObject(json).optJSONArray("releases") ?: JSONArray()
        (0 until r.length()).mapNotNull { r.optJSONObject(it)?.optString("version")?.let { v -> release(v, Family.CHROMIUM) } }.maxOrNull()
    } catch (e: Exception) {
        null
    }

    fun firefoxLatest(json: String): Int? = try {
        release(JSONObject(json).optString("version"), Family.FIREFOX)
    } catch (e: Exception) {
        null
    }

    fun braveLatest(json: String): Int? = try {
        val a = JSONArray(json)
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }
            .filter { it.optString("name").startsWith("Release ") && !it.optBoolean("prerelease") }
            .mapNotNull { release(it.optString("tag_name"), Family.BRAVE) }.maxOrNull()
    } catch (e: Exception) {
        null
    }

    private fun latest(family: Family): Int? = when (family) {
        Family.CHROMIUM -> Http.get("https://versionhistory.googleapis.com/v1/chrome/platforms/android/channels/stable/versions/all/releases?filter=endtime=none", timeoutMs = 10000)
            ?.takeIf { it.code == 200 }?.let { chromeLatest(it.body) }
        Family.FIREFOX -> Http.get("https://product-details.mozilla.org/1.0/mobile_versions.json", timeoutMs = 10000)?.takeIf { it.code == 200 }?.let { firefoxLatest(it.body) }
        Family.BRAVE -> Http.get("https://api.github.com/repos/brave/brave-browser/releases?per_page=40", mapOf("Accept" to "application/vnd.github+json"), 10000)
            ?.takeIf { it.code == 200 }?.let { braveLatest(it.body) }
    }

    @Suppress("DEPRECATION")
    private fun installedVersion(pm: PackageManager, pkg: String): String? = try {
        val pi = pm.getPackageInfo(pkg, 0)
        if (pi.applicationInfo?.enabled == false) null else pi.versionName
    } catch (e: Exception) {
        null
    }

    data class Item(val name: String, val installed: String, val latest: Int?, val behind: Int)

    /** Nome del controllo nei risultati. */
    const val ID = "browsers"

    fun check(ctx: Context): Finding? {
        val pm = ctx.packageManager
        val found = KNOWN.mapNotNull { k -> installedVersion(pm, k.pkg)?.let { k to it } }
        if (found.isEmpty()) return null
        val latest = found.map { it.first.family }.distinct().associateWith { runCatching { latest(it) }.getOrNull() }
        if (latest.values.all { it == null }) return null
        val items = found.map { (k, v) ->
            val l = latest[k.family]
            val mine = release(v, k.family)
            Item(k.name, v, l, if (l != null && mine != null) l - mine else 0)
        }
        val old = items.filter { it.behind > TOLERANCE }
        val lines = items.map { i ->
            if (i.latest == null) "${i.name} ${i.installed}"
            else ctx.getString(if (i.behind > TOLERANCE) R.string.br_line_old else R.string.br_line_ok, i.name, i.installed, i.latest)
        }
        if (old.isEmpty()) return Finding(Area.APPS, Severity.OK, ctx.getString(R.string.br_ok), bullets(lines), id = ID)
        val sev = if (old.any { it.behind >= 6 }) Severity.CRITICAL else Severity.WARNING
        val advice = mutableListOf(ctx.getString(R.string.br_a1))
        if (old.any { it.name.contains("WebView") }) advice += ctx.getString(R.string.br_a_webview)
        if (Build.VERSION.SDK_INT < 29) advice += ctx.getString(R.string.br_a_android)
        return Finding(
            Area.APPS, sev,
            ctx.resources.getQuantityString(R.plurals.br_old, old.size, old.size),
            bullets(lines) + "\n\n" + ctx.getString(R.string.br_old_detail),
            advice,
            id = ID, subjects = old.map { it.name },
        )
    }
}
