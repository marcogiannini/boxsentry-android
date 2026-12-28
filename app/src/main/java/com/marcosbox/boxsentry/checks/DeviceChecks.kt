package com.marcosbox.boxsentry.checks

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.marcosbox.boxsentry.R
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Controlli del telefono: aggiornamenti, blocco schermo, cifratura, debug USB, root. */
object DeviceChecks {

    /** Mesi trascorsi dalla patch di sicurezza ("2026-11-01"). */
    fun patchAgeMonths(patch: String, today: LocalDate = LocalDate.now()): Long? = try {
        ChronoUnit.MONTHS.between(LocalDate.parse(patch.take(10)), today)
    } catch (e: Exception) {
        null
    }

    fun patchSeverity(months: Long): Severity = when {
        months > 12 -> Severity.CRITICAL
        months > 3 -> Severity.WARNING
        else -> Severity.OK
    }

    fun run(ctx: Context): List<Finding> {
        val out = mutableListOf<Finding>()
        fun f(id: String, sev: Severity, title: String, detail: String = "", vararg advice: String) =
            out.add(Finding(Area.DEVICE, sev, title, detail, advice.toList(), id))

        // Patch di sicurezza.
        val patch = Build.VERSION.SECURITY_PATCH
        val months = patchAgeMonths(patch)
        if (months != null) {
            when (patchSeverity(months)) {
                Severity.OK -> f("patch", Severity.OK, ctx.getString(R.string.dev_patch_ok), ctx.getString(R.string.dev_patch_date, patch))
                else -> f(
                    "patch", patchSeverity(months), ctx.getString(R.string.dev_patch_old, months.toInt()), ctx.getString(R.string.dev_patch_old_detail, patch),
                    ctx.getString(R.string.dev_patch_a1), ctx.getString(R.string.dev_patch_a2),
                )
            }
        }

        // Versione di Android: dalla 13 in giù Google non pubblica più patch.
        val release = Build.VERSION.RELEASE
        if (Build.VERSION.SDK_INT < 33) {
            f("android", Severity.WARNING, ctx.getString(R.string.dev_android_old, release), ctx.getString(R.string.dev_android_old_detail), ctx.getString(R.string.dev_patch_a2))
        } else {
            f("android", Severity.OK, ctx.getString(R.string.dev_android_ok, release))
        }

        // Blocco schermo.
        val km = ctx.getSystemService(KeyguardManager::class.java)
        if (km != null && !km.isDeviceSecure) {
            f("lock", Severity.CRITICAL, ctx.getString(R.string.dev_lock_off), ctx.getString(R.string.dev_lock_off_detail), ctx.getString(R.string.dev_lock_a1))
        } else {
            f("lock", Severity.OK, ctx.getString(R.string.dev_lock_ok))
        }

        // Cifratura (sempre attiva da Android 10, ma non sui telefoni più vecchi).
        val dpm = ctx.getSystemService(DevicePolicyManager::class.java)
        val enc = dpm?.storageEncryptionStatus
        if (enc == DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE || enc == DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED) {
            f("encryption", Severity.CRITICAL, ctx.getString(R.string.dev_enc_off), ctx.getString(R.string.dev_enc_off_detail), ctx.getString(R.string.dev_enc_a1))
        } else {
            f("encryption", Severity.OK, ctx.getString(R.string.dev_enc_ok))
        }

        // Opzioni sviluppatore e debug USB.
        val cr = ctx.contentResolver
        val adb = Settings.Global.getInt(cr, Settings.Global.ADB_ENABLED, 0) == 1
        val dev = Settings.Global.getInt(cr, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        when {
            adb -> f("adb", Severity.WARNING, ctx.getString(R.string.dev_adb_on), ctx.getString(R.string.dev_adb_detail), ctx.getString(R.string.dev_adb_a1))
            dev -> f("devopts", Severity.INFO, ctx.getString(R.string.dev_devopts_on), ctx.getString(R.string.dev_devopts_detail), ctx.getString(R.string.dev_adb_a1))
            else -> f("adb", Severity.OK, ctx.getString(R.string.dev_adb_ok))
        }

        // Root.
        if (isRooted(ctx)) {
            f("root", Severity.WARNING, ctx.getString(R.string.dev_root), ctx.getString(R.string.dev_root_detail), ctx.getString(R.string.dev_root_a1))
        }
        // Certificati radice aggiunti dall'utente e file hosts (come nella versione desktop).
        out += Trust.userCertificates(ctx)
        Trust.hosts(ctx)?.let { out += it }

        // Impostazioni che l'utente ha detto di conoscere (debug USB, opzioni sviluppatore, root).
        val ignored = Ignored.all(ctx)
        return out.filterNot { Ignored.canIgnore(it) && Ignored.key(it.id) in ignored }
    }

    private fun isRooted(ctx: Context): Boolean {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/sbin/su", "/vendor/bin/su", "/su/bin/su", "/data/local/xbin/su", "/data/local/bin/su")
        if (paths.any { File(it).exists() }) return true
        if (Build.TAGS?.contains("test-keys") == true) return true
        val managers = listOf("com.topjohnwu.magisk", "io.github.vvb2060.magisk", "me.weishu.kernelsu", "eu.chainfire.supersu", "com.koushikdutta.superuser")
        return managers.any { pkg ->
            try {
                ctx.packageManager.getPackageInfo(pkg, 0)
                true
            } catch (e: Exception) {
                false
            }
        }
    }
}
