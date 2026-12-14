package com.marcosbox.boxsentry.checks

import android.Manifest
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.marcosbox.boxsentry.R
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/**
 * Controllo di un file (tutto sul telefono): impronte SHA-256, SHA-1 e MD5 da confrontare con quelle
 * pubblicate e, per gli APK, nome del pacchetto, firma e poteri pericolosi richiesti.
 */
object FileCheck {

    data class Hashes(val sha256: String, val sha1: String, val md5: String, val size: Long)

    data class Picked(val name: String, val size: Long, val hashes: Hashes, val findings: List<Finding>)

    /** Permessi che i virus bancari chiedono quasi sempre. */
    val RISKY_PERMISSIONS = listOf(
        Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS,
        Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS, Manifest.permission.RECORD_AUDIO,
        Manifest.permission.SYSTEM_ALERT_WINDOW, Manifest.permission.REQUEST_INSTALL_PACKAGES,
        "android.permission.REQUEST_DELETE_PACKAGES", "android.permission.QUERY_ALL_PACKAGES",
        "android.permission.MANAGE_EXTERNAL_STORAGE", "android.permission.CALL_PHONE",
        "android.permission.READ_PHONE_STATE", "android.permission.ACCESS_FINE_LOCATION",
    )

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    /** Calcola le impronte; se [copy] non è null, intanto copia il file. */
    fun hash(input: InputStream, copy: OutputStream? = null): Hashes {
        val s256 = MessageDigest.getInstance("SHA-256")
        val s1 = MessageDigest.getInstance("SHA-1")
        val m5 = MessageDigest.getInstance("MD5")
        val buf = ByteArray(64 * 1024)
        var size = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            s256.update(buf, 0, n)
            s1.update(buf, 0, n)
            m5.update(buf, 0, n)
            copy?.write(buf, 0, n)
            size += n
        }
        return Hashes(hex(s256.digest()), hex(s1.digest()), hex(m5.digest()), size)
    }

    /**
     * L'impronta incollata dall'utente: anche con «SHA256:» davanti, con il nome del file dopo
     * (come in SHA256SUMS) o con i due punti tra le coppie (come le impronte dei certificati).
     */
    fun expectedHash(s: String): String? {
        val sizes = setOf(32, 40, 64)
        for (m in Regex("[0-9a-fA-F:]+").findAll(s)) {
            val parts = m.value.split(':').filter { it.isNotEmpty() }
            if (parts.size >= 16 && parts.all { it.length == 2 }) {
                val j = parts.joinToString("")
                if (j.length in sizes) return j.lowercase()
            }
            parts.firstOrNull { it.length in sizes }?.let { return it.lowercase() }
        }
        return null
    }

    fun matches(h: Hashes, expected: String): Boolean = expected.lowercase().let { it == h.sha256 || it == h.sha1 || it == h.md5 }

    fun fingerprint(sig: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(sig).joinToString(":") { "%02X".format(it) }

    private fun nameAndSize(ctx: Context, uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment ?: "file"
        var size = -1L
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                }
            }
        } catch (e: Exception) {
            // Restano il nome dall'indirizzo e la dimensione sconosciuta.
        }
        return name to size
    }

    @Suppress("DEPRECATION")
    private fun signers(pi: PackageInfo): List<Signature> =
        if (Build.VERSION.SDK_INT >= 28) {
            val si = pi.signingInfo
            (if (si == null) null else if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory)?.toList()
                ?: pi.signatures?.toList().orEmpty()
        } else {
            pi.signatures?.toList().orEmpty()
        }

    /** Impronte SHA-256 dei certificati di firma. */
    fun certs(pi: PackageInfo): List<String> = signers(pi).map { fingerprint(it.toByteArray()) }

    @Suppress("DEPRECATION")
    private fun flagsSignatures() = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES else PackageManager.GET_SIGNATURES

    @Suppress("DEPRECATION")
    fun archiveInfo(pm: PackageManager, path: String): PackageInfo? = try {
        pm.getPackageArchiveInfo(path, PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or flagsSignatures())
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    fun installedInfo(pm: PackageManager, pkg: String): PackageInfo? = try {
        pm.getPackageInfo(pkg, flagsSignatures())
    } catch (e: Exception) {
        null
    }

    fun check(ctx: Context, uri: Uri, expectedInput: String): Picked? {
        val (name, size0) = nameAndSize(ctx, uri)
        val mime = runCatching { ctx.contentResolver.getType(uri) }.getOrNull()
        val apk = name.endsWith(".apk", ignoreCase = true) || mime == "application/vnd.android.package-archive"
        val dir = File(ctx.cacheDir, "apk").apply { mkdirs() }
        val tmp = File(dir, "check.apk")
        tmp.delete()
        val hashes: Hashes = (
            try {
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    if (apk && (size0 < 0 || size0 <= 600L * 1024 * 1024)) tmp.outputStream().use { hash(input, it) } else hash(input)
                }
            } catch (e: Exception) {
                null
            }
            ) ?: return null

        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String = "", vararg advice: String) = out.add(Finding(Area.TOOLS, sev, title, detail, advice.toList()))

        val expected = expectedHash(expectedInput)
        if (expected != null) {
            if (matches(hashes, expected)) f(Severity.OK, ctx.getString(R.string.file_match), ctx.getString(R.string.file_match_detail))
            else f(Severity.CRITICAL, ctx.getString(R.string.file_nomatch), ctx.getString(R.string.file_nomatch_detail, expected), ctx.getString(R.string.file_a_nomatch))
        } else if (expectedInput.isNotBlank()) {
            f(Severity.INFO, ctx.getString(R.string.file_expected_invalid))
        }

        if (apk && tmp.exists()) {
            try {
                out += apkFindings(ctx, tmp)
            } finally {
                tmp.delete()
            }
        }
        return Picked(name, hashes.size, hashes, out)
    }

    private fun apkFindings(ctx: Context, file: File): List<Finding> {
        val out = mutableListOf<Finding>()
        fun add(sev: Severity, title: String, detail: String = "", vararg advice: String) {
            out.add(Finding(Area.TOOLS, sev, title, detail, advice.toList()))
        }
        val pm = ctx.packageManager
        val pi = archiveInfo(pm, file.absolutePath)
        if (pi == null) {
            add(Severity.WARNING, ctx.getString(R.string.apk_unreadable), ctx.getString(R.string.apk_unreadable_detail), ctx.getString(R.string.apk_a_store))
            return out
        }
        val ai = pi.applicationInfo
        val label = try {
            ai?.sourceDir = file.absolutePath
            ai?.publicSourceDir = file.absolutePath
            ai?.loadLabel(pm)?.toString()
        } catch (e: Exception) {
            null
        } ?: pi.packageName
        val certs = signers(pi).map { fingerprint(it.toByteArray()) }
        val version = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
        val lines = mutableListOf(
            ctx.getString(R.string.apk_package, pi.packageName),
            ctx.getString(R.string.apk_version, pi.versionName ?: "?", version),
            ctx.getString(R.string.apk_target, ai?.targetSdkVersion ?: 0),
        )
        certs.firstOrNull()?.let { lines += ctx.getString(R.string.apk_cert, it) }
        add(Severity.INFO, ctx.getString(R.string.apk_title, label), lines.joinToString("\n"))

        val access = pi.services.orEmpty().any { it.permission == Manifest.permission.BIND_ACCESSIBILITY_SERVICE }
        val admin = pi.receivers.orEmpty().any { it.permission == Manifest.permission.BIND_DEVICE_ADMIN }
        val notif = pi.services.orEmpty().any { it.permission == Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE }
        val requested = pi.requestedPermissions.orEmpty().toSet()
        val risky = RISKY_PERMISSIONS.filter { it in requested }
        val sms = requested.any { it == Manifest.permission.READ_SMS || it == Manifest.permission.RECEIVE_SMS }

        val powers = buildList {
            if (access) add(ctx.getString(R.string.apk_power_access))
            if (admin) add(ctx.getString(R.string.apk_power_admin))
            if (notif) add(ctx.getString(R.string.apk_power_notif))
            if (sms) add(ctx.getString(R.string.apk_power_sms))
        }
        if (powers.isNotEmpty()) {
            val sev = if ((access || admin) && (sms || notif)) Severity.CRITICAL else Severity.WARNING
            add(sev, ctx.getString(R.string.apk_powers), bullets(powers) + "\n\n" + ctx.getString(R.string.apk_powers_detail), ctx.getString(R.string.apk_a_dont), ctx.getString(R.string.apk_a_store))
        }
        if (risky.isNotEmpty()) {
            add(Severity.INFO, ctx.getString(R.string.apk_perms, risky.size), bullets(risky.map { it.substringAfterLast('.') }))
        }

        val installed = installedInfo(pm, pi.packageName)
        if (installed != null) {
            val mine = signers(installed).map { fingerprint(it.toByteArray()) }.toSet()
            if (certs.isNotEmpty() && mine.isNotEmpty()) {
                if (certs.any { it in mine }) add(Severity.OK, ctx.getString(R.string.apk_same_cert))
                else add(Severity.WARNING, ctx.getString(R.string.apk_other_cert), ctx.getString(R.string.apk_other_cert_detail), ctx.getString(R.string.apk_a_store))
            }
        }
        if (powers.isEmpty()) add(Severity.INFO, ctx.getString(R.string.apk_care), ctx.getString(R.string.apk_care_detail), ctx.getString(R.string.apk_a_store))
        return out
    }
}
