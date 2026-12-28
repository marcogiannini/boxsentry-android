package com.marcosbox.boxsentry.checks

import android.content.Context
import android.content.pm.PackageManager
import com.marcosbox.boxsentry.R

/**
 * Avvisi che l'utente ha scelto di non vedere più («La conosco»). Valgono per un solo controllo e una sola
 * app: se la stessa app ottiene un altro permesso, o se un'altra app ottiene lo stesso, l'avviso torna.
 * Se l'app viene disinstallata e reinstallata cambia la data di installazione e l'avviso torna.
 */
object Ignored {
    private const val K = "ignored"

    /** Controlli sulle app che si possono ignorare, app per app. */
    val APP_CHECKS = setOf("access", "admin", "notif", "sms", "side", "old", "keyboard", "overlay", "installer")

    /** Controlli del telefono che si possono ignorare: scelte consapevoli di chi sviluppa o ha il root. */
    val DEVICE_CHECKS = setOf("adb", "devopts", "root")

    data class Entry(val check: String, val pkg: String, val installed: Long)

    /** Un avviso ignorato, pronto da mostrare. */
    data class Item(val key: String, val area: Area, val label: String, val what: String)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    fun key(check: String, pkg: String = "", installed: Long = 0): String = "$check|$pkg|$installed"

    fun parse(key: String): Entry? {
        val p = key.split('|')
        if (p.size != 3 || (p[0] !in APP_CHECKS && p[0] !in DEVICE_CHECKS)) return null
        return Entry(p[0], p[1], p[2].toLongOrNull() ?: return null)
    }

    /** Blocco schermo, cifratura, patch, certificati, browser e rete non si possono ignorare. */
    fun canIgnore(f: Finding): Boolean = f.severity != Severity.OK &&
        ((f.area == Area.APPS && f.id in APP_CHECKS && f.subjects.isNotEmpty()) || (f.area == Area.DEVICE && f.id in DEVICE_CHECKS))

    fun all(ctx: Context): Set<String> = prefs(ctx).getStringSet(K, emptySet()).orEmpty().toSet()

    private fun save(ctx: Context, set: Set<String>) = prefs(ctx).edit().putStringSet(K, set).apply()

    private fun installedAt(ctx: Context, pkg: String): Long? = try {
        ctx.packageManager.getPackageInfo(pkg, 0).firstInstallTime
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    /** Ignora l'avviso [f]; per i controlli sulle app, solo per l'app [pkg]. */
    fun add(ctx: Context, f: Finding, pkg: String?) {
        if (!canIgnore(f)) return
        val key = if (f.area == Area.APPS) {
            val p = pkg?.takeIf { it in f.subjects } ?: return
            key(f.id, p, installedAt(ctx, p) ?: return)
        } else {
            key(f.id)
        }
        save(ctx, all(ctx) + key)
    }

    fun remove(ctx: Context, key: String) = save(ctx, all(ctx) - key)

    /** Nome dell'app, o il pacchetto se non è più installata. */
    fun label(ctx: Context, pkg: String): String = try {
        ctx.packageManager.getApplicationInfo(pkg, 0).loadLabel(ctx.packageManager).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        pkg
    }

    private fun what(check: String): Int = when (check) {
        "access" -> R.string.pow_access
        "admin" -> R.string.pow_admin
        "notif" -> R.string.pow_notif
        "sms" -> R.string.pow_sms
        "keyboard" -> R.string.pow_keyboard
        "overlay" -> R.string.pow_overlay
        "installer" -> R.string.pow_install
        "side" -> R.string.apps_outside_store
        "old" -> R.string.ign_old
        "adb" -> R.string.ign_adb
        "devopts" -> R.string.ign_devopts
        else -> R.string.ign_root
    }

    /** Avvisi ignorati, da mostrare e riattivare. Toglie quelli di app disinstallate o reinstallate. */
    fun items(ctx: Context): List<Item> {
        val saved = all(ctx)
        val valid = saved.mapNotNull { k -> parse(k)?.let { k to it } }.filter { (_, e) -> e.pkg.isEmpty() || installedAt(ctx, e.pkg) == e.installed }
        if (valid.size != saved.size) save(ctx, valid.map { it.first }.toSet())
        return valid.map { (k, e) ->
            val what = ctx.getString(what(e.check))
            if (e.pkg.isEmpty()) Item(k, Area.DEVICE, what, "") else Item(k, Area.APPS, label(ctx, e.pkg), what)
        }.sortedBy { it.label.lowercase() }
    }
}
