package com.marcosbox.boxsentry.checks

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Aggiornamento dalle release di GitHub: controlla l'ultima versione pubblicata, scarica l'APK,
 * verifica l'impronta con SHA256SUMS e la firma (deve essere la stessa dell'app installata) e
 * lo passa all'installatore di Android, che chiede sempre conferma.
 */
object Updater {
    const val REPO = "marcogiannini/boxsentry-android"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"
    private const val AGENT = "BoxSentry-Android (+https://github.com/$REPO)"

    /** Store che aggiornano l'app da soli: in questo caso BoxSentry non si aggiorna da GitHub. */
    val STORES = mapOf(
        "com.android.vending" to "Google Play",
        "org.fdroid.fdroid" to "F-Droid", "org.fdroid.basic" to "F-Droid", "com.looker.droidify" to "Droid-ify",
        "com.machiav3lli.fdroid" to "Neo Store", "dev.imranr.obtainium" to "Obtainium", "com.aurora.store" to "Aurora Store",
    )

    data class Release(
        val version: String,
        val notes: String,
        val pageUrl: String,
        val apkName: String,
        val apkUrl: String,
        val apkSize: Long,
        val sumsUrl: String?,
    )

    enum class Failure { NETWORK, DOWNLOAD, HASH, SIGNATURE }

    class UpdateException(val failure: Failure) : Exception(failure.name)

    /** "v0.2.10-beta" → [0, 2, 10]. */
    fun parseVersion(v: String): List<Int> = v.trim().removePrefix("v").removePrefix("V")
        .split('.').map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

    fun isNewer(remote: String, local: String): Boolean {
        val r = parseVersion(remote)
        val l = parseVersion(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    fun parse(json: String): Release? = try {
        val o = JSONObject(json)
        val tag = o.optString("tag_name")
        val assets = o.optJSONArray("assets")
        var apk: JSONObject? = null
        var sums: String? = null
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                if (name.endsWith(".apk", ignoreCase = true) && apk == null) apk = a
                if (name == "SHA256SUMS") sums = a.optString("browser_download_url")
            }
        }
        val a = apk
        if (tag.isEmpty() || a == null || o.optBoolean("draft") || o.optBoolean("prerelease")) null
        else Release(
            version = tag.removePrefix("v"),
            notes = o.optString("body"),
            pageUrl = o.optString("html_url"),
            apkName = a.optString("name"),
            apkUrl = a.optString("browser_download_url"),
            apkSize = a.optLong("size"),
            sumsUrl = sums,
        )
    } catch (e: Exception) {
        null
    }

    /** Impronta di [name] in un file SHA256SUMS ("impronta  nome" oppure "impronta *nome"). */
    fun sha256For(sums: String, name: String): String? = sums.lines().firstNotNullOfOrNull { line ->
        val parts = line.trim().split(Regex("\\s+"), limit = 2)
        if (parts.size == 2 && parts[1].trimStart('*') == name && parts[0].length == 64) parts[0].lowercase() else null
    }

    /** Note della release in testo semplice: niente «###», elenchi con «•». */
    fun plainNotes(md: String): String = md.lines().joinToString("\n") { l ->
        val t = l.trimEnd()
        when {
            t.startsWith("#") -> t.trimStart('#').trim()
            t.trimStart().startsWith("- ") || t.trimStart().startsWith("* ") -> "• " + t.trimStart().drop(2)
            else -> t
        }.replace("**", "")
    }.trim()

    /** Store da cui è stato installato BoxSentry, se ne gestisce gli aggiornamenti. */
    fun store(ctx: Context): String? = try {
        val installer = if (Build.VERSION.SDK_INT >= 30) ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
        else @Suppress("DEPRECATION") ctx.packageManager.getInstallerPackageName(ctx.packageName)
        STORES[installer]
    } catch (e: Exception) {
        null
    }

    fun latest(): Release? {
        val r = Http.get(API, mapOf("Accept" to "application/vnd.github+json")) ?: return null
        return if (r.code == 200) parse(r.body) else null
    }

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 20000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", AGENT)
        return c
    }

    fun updateDir(ctx: Context) = File(ctx.cacheDir, "update").apply { mkdirs() }

    /** Scarica e verifica l'APK. [progress] riceve un valore da 0 a 1. */
    fun download(ctx: Context, rel: Release, progress: (Float) -> Unit): File {
        val dir = updateDir(ctx)
        dir.listFiles()?.forEach { it.delete() }
        val expected = rel.sumsUrl?.let { u -> Http.get(u)?.takeIf { it.code == 200 }?.body?.let { sha256For(it, rel.apkName) } }
            ?: throw UpdateException(Failure.HASH)
        val file = File(dir, rel.apkName.replace(Regex("[^A-Za-z0-9._-]"), "_"))
        try {
            val c = open(rel.apkUrl)
            if (c.responseCode != 200) throw UpdateException(Failure.DOWNLOAD)
            val total = c.contentLengthLong.takeIf { it > 0 } ?: rel.apkSize
            var done = 0L
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            c.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        done += n
                        if (total > 0) progress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            c.disconnect()
            val got = digest.digest().joinToString("") { "%02x".format(it) }
            if (got != expected) throw UpdateException(Failure.HASH)
        } catch (e: UpdateException) {
            file.delete()
            throw e
        } catch (e: Exception) {
            file.delete()
            throw UpdateException(Failure.DOWNLOAD)
        }
        // Stessa firma dell'app installata, altrimenti Android rifiuterebbe comunque l'aggiornamento.
        val pm = ctx.packageManager
        val newCerts = FileCheck.archiveInfo(pm, file.absolutePath)?.let { FileCheck.certs(it) }.orEmpty()
        val myCerts = FileCheck.installedInfo(pm, ctx.packageName)?.let { FileCheck.certs(it) }.orEmpty()
        val samePackage = FileCheck.archiveInfo(pm, file.absolutePath)?.packageName == ctx.packageName
        if (!samePackage || newCerts.isEmpty() || newCerts.none { it in myCerts }) {
            file.delete()
            throw UpdateException(Failure.SIGNATURE)
        }
        return file
    }
}
