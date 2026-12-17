package com.marcosbox.boxsentry.checks

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import com.marcosbox.boxsentry.R

/**
 * App con poteri pericolosi: servizi di accessibilità, amministratori del dispositivo, lettura
 * delle notifiche e degli SMS, app installate fuori dagli store, app molto vecchie.
 * È qui che passa quasi tutto il malware per Android (trojan bancari in testa).
 */
object AppChecks {

    /** Store affidabili: Play Store, F-Droid, Aurora, Samsung, Huawei, Amazon, Xiaomi. */
    val TRUSTED_INSTALLERS = setOf(
        "com.android.vending", "com.google.android.feedback", "org.fdroid.fdroid", "org.fdroid.basic", "com.aurora.store", "com.looker.droidify",
        "dev.imranr.obtainium", "com.machiav3lli.fdroid", "com.sec.android.app.samsungapps", "com.huawei.appmarket", "com.amazon.venezia",
        "com.xiaomi.market", "com.xiaomi.mipicks", "com.oppo.market", "com.heytap.market", "com.bbk.appstore", "com.google.android.packageinstaller",
    )

    /** Pacchetti di sistema o fidati che usano legittimamente questi poteri. */
    private val ALLOWED = setOf("com.google.android.gms", "com.google.android.marvin.talkback", "com.android.settings", "com.google.android.apps.accessibility.voiceaccess")

    /** "pkg/cls:pkg2/cls2" → nomi dei pacchetti. */
    fun packagesFromSetting(value: String?): List<String> =
        value.orEmpty().split(':').mapNotNull { ComponentName.unflattenFromString(it.trim())?.packageName ?: it.substringBefore('/').trim().ifEmpty { null } }.distinct()

    fun run(ctx: Context): List<Finding> {
        val pm = ctx.packageManager
        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String, vararg advice: String) = out.add(Finding(Area.APPS, sev, title, detail, advice.toList()))

        @Suppress("DEPRECATION")
        val packages: List<PackageInfo> = try {
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        } catch (e: Exception) {
            emptyList()
        }
        val byName = packages.associateBy { it.packageName }
        fun isSystem(pkg: String) = byName[pkg]?.applicationInfo?.let { it.flags and ApplicationInfo.FLAG_SYSTEM != 0 } ?: false
        fun label(pkg: String): String = try {
            byName[pkg]?.applicationInfo?.loadLabel(pm)?.toString() ?: pkg
        } catch (e: Exception) {
            pkg
        }
        fun installer(pkg: String): String? = try {
            if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName
            else @Suppress("DEPRECATION") pm.getInstallerPackageName(pkg)
        } catch (e: Exception) {
            null
        }
        fun sideloaded(pkg: String) = !isSystem(pkg) && installer(pkg) !in TRUSTED_INSTALLERS
        fun describe(pkg: String) = if (sideloaded(pkg)) "${label(pkg)} — ${ctx.getString(R.string.apps_outside_store)}" else label(pkg)
        val self = ctx.packageName

        // Servizi di accessibilità: vedono e toccano tutto ciò che c'è sullo schermo.
        val access = packagesFromSetting(Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES))
            .filter { it !in ALLOWED && it != self && !isSystem(it) }
        if (access.isNotEmpty()) {
            val sev = if (access.any { sideloaded(it) }) Severity.CRITICAL else Severity.WARNING
            f(sev, ctx.resources.getQuantityString(R.plurals.apps_access_title, access.size, access.size), bullets(access.map { describe(it) }) + "\n\n" + ctx.getString(R.string.apps_access_detail),
                ctx.getString(R.string.apps_access_a1), ctx.getString(R.string.apps_access_a2))
        } else {
            f(Severity.OK, ctx.getString(R.string.apps_access_ok), "")
        }

        // Amministratori del dispositivo: possono bloccare o cancellare il telefono e impedire la disinstallazione.
        val dpm = ctx.getSystemService(DevicePolicyManager::class.java)
        val admins = dpm?.activeAdmins.orEmpty().map { it.packageName }.distinct().filter { it !in ALLOWED && !isSystem(it) }
        if (admins.isNotEmpty()) {
            val sev = if (admins.any { sideloaded(it) }) Severity.CRITICAL else Severity.WARNING
            f(sev, ctx.resources.getQuantityString(R.plurals.apps_admin_title, admins.size, admins.size), bullets(admins.map { describe(it) }) + "\n\n" + ctx.getString(R.string.apps_admin_detail),
                ctx.getString(R.string.apps_admin_a1))
        }

        // Lettura delle notifiche: vedono anche i codici di verifica via SMS.
        val listeners = packagesFromSetting(Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners"))
            .filter { it !in ALLOWED && it != self && !isSystem(it) }
        if (listeners.isNotEmpty()) {
            val sev = if (listeners.any { sideloaded(it) }) Severity.WARNING else Severity.INFO
            f(sev, ctx.resources.getQuantityString(R.plurals.apps_notif_title, listeners.size, listeners.size), bullets(listeners.map { describe(it) }) + "\n\n" + ctx.getString(R.string.apps_notif_detail),
                ctx.getString(R.string.apps_notif_a1))
        }

        // Lettura degli SMS (tranne l'app predefinita per i messaggi).
        val smsApp = try { Telephony.Sms.getDefaultSmsPackage(ctx) } catch (e: Exception) { null }
        val sms = packages.filter { p ->
            val perms = p.requestedPermissions ?: return@filter false
            val flags = p.requestedPermissionsFlags ?: return@filter false
            perms.indices.any { i -> perms[i] == Manifest.permission.READ_SMS && flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0 }
        }.map { it.packageName }.filter { it != smsApp && !isSystem(it) && it !in ALLOWED }
        if (sms.isNotEmpty()) {
            val sev = if (sms.any { sideloaded(it) }) Severity.CRITICAL else Severity.WARNING
            f(sev, ctx.resources.getQuantityString(R.plurals.apps_sms_title, sms.size, sms.size), bullets(sms.map { describe(it) }) + "\n\n" + ctx.getString(R.string.apps_sms_detail),
                ctx.getString(R.string.apps_sms_a1))
        }

        // App installate fuori dagli store.
        val user = packages.filter { it.applicationInfo?.let { a -> a.flags and ApplicationInfo.FLAG_SYSTEM == 0 } ?: false && it.packageName != self }
        val outside = user.map { it.packageName }.filter { sideloaded(it) }
        if (outside.isNotEmpty()) {
            f(Severity.INFO, ctx.resources.getQuantityString(R.plurals.apps_side_title, outside.size, outside.size), bullets(outside.map { label(it) }) + "\n\n" + ctx.getString(R.string.apps_side_detail),
                ctx.getString(R.string.apps_side_a1))
        }

        // App vecchie: un targetSdk basso aggira le protezioni dei permessi delle versioni recenti.
        val old = user.filter { (it.applicationInfo?.targetSdkVersion ?: 99) < 28 }.map { label(it.packageName) }
        if (old.isNotEmpty()) {
            f(Severity.INFO, ctx.resources.getQuantityString(R.plurals.apps_old_title, old.size, old.size), bullets(old) + "\n\n" + ctx.getString(R.string.apps_old_detail),
                ctx.getString(R.string.apps_old_a1))
        }
        out.add(0, Finding(Area.APPS, Severity.OK, ctx.getString(R.string.apps_count, user.size)))
        // Browser e WebView da aggiornare (come nella versione desktop).
        runCatching { Browsers.check(ctx) }.getOrNull()?.let { out += it }

        return out
    }
}
