package com.marcosbox.boxsentry.checks

import android.Manifest
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.view.inputmethod.InputMethodManager
import com.marcosbox.boxsentry.R

/** Situazione delle app installate, letta una volta sola e usata da tutti i controlli. Niente esce dal telefono. */
class AppScan(private val ctx: Context) {
    private val pm = ctx.packageManager
    private val self = ctx.packageName

    val packages: List<PackageInfo> = try {
        @Suppress("DEPRECATION")
        pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
    } catch (e: Exception) {
        emptyList()
    }
    private val byName = packages.associateBy { it.packageName }

    fun isSystem(pkg: String) = byName[pkg]?.applicationInfo?.let { it.flags and ApplicationInfo.FLAG_SYSTEM != 0 } ?: false

    fun label(pkg: String): String = try {
        byName[pkg]?.applicationInfo?.loadLabel(pm)?.toString() ?: pkg
    } catch (e: Exception) {
        pkg
    }

    private fun installer(pkg: String): String? = try {
        if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName
        else @Suppress("DEPRECATION") pm.getInstallerPackageName(pkg)
    } catch (e: Exception) {
        null
    }

    fun sideloaded(pkg: String) = AppChecks.isSideloaded(isSystem(pkg), installer(pkg))

    fun installedAt(pkg: String): Long = byName[pkg]?.firstInstallTime ?: 0

    /** Permessi concessi a un'app. */
    fun granted(p: PackageInfo): Set<String> {
        val perms = p.requestedPermissions ?: return emptySet()
        val flags = p.requestedPermissionsFlags ?: return emptySet()
        return perms.indices.filter { flags[it] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0 }.map { perms[it] }.toSet()
    }

    private fun interesting(pkg: String) = (byName.isEmpty() || pkg in byName) && pkg !in AppChecks.ALLOWED && pkg != self && !isSystem(pkg)

    private fun setting(name: String) = AppChecks.packagesFromSetting(Settings.Secure.getString(ctx.contentResolver, name))

    /** Servizi di accessibilità: vedono e toccano tutto ciò che c'è sullo schermo. */
    val access: List<String> by lazy { setting(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).filter { interesting(it) } }

    /** Amministratori del dispositivo: possono bloccare o cancellare il telefono e impedire la disinstallazione. */
    val admins: List<String> by lazy {
        ctx.getSystemService(DevicePolicyManager::class.java)?.activeAdmins.orEmpty().map { it.packageName }.distinct().filter { interesting(it) }
    }

    /** Lettura delle notifiche: vedono anche i codici di verifica via SMS. */
    val listeners: List<String> by lazy { setting("enabled_notification_listeners").filter { interesting(it) } }

    /** Lettura degli SMS (tranne l'app predefinita per i messaggi). */
    val sms: List<String> by lazy {
        val smsApp = try { Telephony.Sms.getDefaultSmsPackage(ctx) } catch (e: Exception) { null }
        packages.filter { Manifest.permission.READ_SMS in granted(it) }.map { it.packageName }.filter { it != smsApp && interesting(it) }
    }

    /** Tastiere attive aggiunte dall'utente: vedono tutto ciò che si scrive. */
    val keyboards: List<String> by lazy {
        try {
            ctx.getSystemService(InputMethodManager::class.java)?.enabledInputMethodList.orEmpty().map { it.packageName }.distinct()
                .filter { interesting(it) && it !in AppChecks.KEYBOARDS }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private val ops = ctx.getSystemService(AppOpsManager::class.java)

    private fun opMode(op: String, p: PackageInfo): Int {
        val uid = p.applicationInfo?.uid ?: return AppOpsManager.MODE_ERRORED
        return try {
            if (Build.VERSION.SDK_INT >= 29) ops?.unsafeCheckOpNoThrow(op, uid, p.packageName)
            else @Suppress("DEPRECATION") ops?.checkOpNoThrow(op, uid, p.packageName)
        } catch (e: Exception) {
            null
        } ?: AppOpsManager.MODE_ERRORED
    }

    /** App che possono comparire sopra le altre: è così che i virus bancari mostrano finte schermate di accesso. */
    val overlays: List<String> by lazy {
        packages.filter { p ->
            interesting(p.packageName) && p.requestedPermissions?.contains(Manifest.permission.SYSTEM_ALERT_WINDOW) == true &&
                when (opMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, p)) {
                    AppOpsManager.MODE_ALLOWED -> true
                    AppOpsManager.MODE_DEFAULT -> Manifest.permission.SYSTEM_ALERT_WINDOW in granted(p)
                    else -> false
                }
        }.map { it.packageName }
    }

    /** App a cui l'utente ha permesso di installarne altre, anche di sistema (per esempio il browser). Gli store non contano. */
    val installers: List<String> by lazy {
        packages.filter { p ->
            p.packageName != self && p.packageName !in AppChecks.ALLOWED && p.packageName !in AppChecks.TRUSTED_INSTALLERS &&
                p.requestedPermissions?.contains(Manifest.permission.REQUEST_INSTALL_PACKAGES) == true &&
                opMode("android:request_install_packages", p) == AppOpsManager.MODE_ALLOWED
        }.map { it.packageName }
    }

    /** App installate dall'utente. */
    val user: List<PackageInfo> by lazy { packages.filter { it.packageName != self && it.applicationInfo != null && !isSystem(it.packageName) } }

    val outside: List<String> by lazy { user.map { it.packageName }.filter { sideloaded(it) } }

    /** App vecchie: un targetSdk basso aggira le protezioni dei permessi delle versioni recenti. */
    val old: List<String> by lazy { user.filter { (it.applicationInfo?.targetSdkVersion ?: 99) < 28 }.map { it.packageName } }
}

/**
 * App con poteri pericolosi: servizi di accessibilità, amministratori del dispositivo, lettura
 * delle notifiche e degli SMS, app installate fuori dagli store, app molto vecchie.
 * È qui che passa quasi tutto il malware per Android (trojan bancari in testa).
 */
object AppChecks {

    /**
     * Store affidabili: Play Store, F-Droid, Aurora, Samsung, Huawei, Amazon, Xiaomi.
     * «com.google.android.packageinstaller» NON va messo qui: non è uno store, è l'installatore di
     * Android che apre gli APK scaricati dal browser o ricevuti in chat.
     */
    val TRUSTED_INSTALLERS = setOf(
        "com.android.vending", "com.google.android.feedback", "org.fdroid.fdroid", "org.fdroid.basic", "com.aurora.store", "com.looker.droidify",
        "dev.imranr.obtainium", "com.machiav3lli.fdroid", "com.sec.android.app.samsungapps", "com.huawei.appmarket", "com.amazon.venezia",
        "com.xiaomi.market", "com.xiaomi.mipicks", "com.oppo.market", "com.heytap.market", "com.bbk.appstore",
    )

    /** Pacchetti di sistema o fidati che usano legittimamente questi poteri. */
    val ALLOWED = setOf("com.google.android.gms", "com.google.android.marvin.talkback", "com.android.settings", "com.google.android.apps.accessibility.voiceaccess")

    /** App non di sistema che non arriva da uno store affidabile. */
    fun isSideloaded(system: Boolean, installer: String?): Boolean = !system && installer !in TRUSTED_INSTALLERS

    /** "pkg/cls:pkg2/cls2" → nomi dei pacchetti. */
    fun packagesFromSetting(value: String?): List<String> =
        value.orEmpty().split(':').mapNotNull { ComponentName.unflattenFromString(it.trim())?.packageName ?: it.substringBefore('/').trim().ifEmpty { null } }.distinct()

    /** Tastiere del produttore di Android, spesso installate o aggiornate da Google Play. */
    val KEYBOARDS = setOf("com.google.android.inputmethod.latin")

    /**
     * Risultati per la scheda App. Gli avvisi ignorati dall'utente non compaiono e non contano nel punteggio.
     * Con [online] falso si salta il controllo dei browser, l'unico che usa la rete.
     */
    fun run(ctx: Context, scan: AppScan = AppScan(ctx), online: Boolean = true): List<Finding> {
        val out = mutableListOf<Finding>()
        val ignored = Ignored.all(ctx)
        fun describe(pkg: String) = if (scan.sideloaded(pkg)) "${scan.label(pkg)} — ${ctx.getString(R.string.apps_outside_store)}" else scan.label(pkg)

        /** Un risultato per un elenco di app; la gravità sale se una è stata installata fuori dagli store. */
        fun f(id: String, all: List<String>, title: Int, detail: Int, store: Severity, side: Severity, vararg advice: Int, line: (String) -> String = ::describe) {
            val pkgs = all.filter { Ignored.key(id, it, scan.installedAt(it)) !in ignored }
            if (pkgs.isEmpty()) return
            out += Finding(
                Area.APPS, if (pkgs.any { scan.sideloaded(it) }) side else store,
                ctx.resources.getQuantityString(title, pkgs.size, pkgs.size),
                bullets(pkgs.map(line)) + "\n\n" + ctx.getString(detail),
                advice.map { ctx.getString(it) }, id, pkgs,
            )
        }

        out += Finding(Area.APPS, Severity.OK, ctx.getString(R.string.apps_count, scan.user.size))
        f("access", scan.access, R.plurals.apps_access_title, R.string.apps_access_detail, Severity.WARNING, Severity.CRITICAL, R.string.apps_access_a1, R.string.apps_access_a2)
        if (scan.access.isEmpty()) out += Finding(Area.APPS, Severity.OK, ctx.getString(R.string.apps_access_ok), id = "access")
        f("admin", scan.admins, R.plurals.apps_admin_title, R.string.apps_admin_detail, Severity.WARNING, Severity.CRITICAL, R.string.apps_admin_a1)
        f("notif", scan.listeners, R.plurals.apps_notif_title, R.string.apps_notif_detail, Severity.INFO, Severity.WARNING, R.string.apps_notif_a1)
        f("sms", scan.sms, R.plurals.apps_sms_title, R.string.apps_sms_detail, Severity.WARNING, Severity.CRITICAL, R.string.apps_sms_a1)
        f("keyboard", scan.keyboards, R.plurals.apps_kbd_title, R.string.apps_kbd_detail, Severity.INFO, Severity.WARNING, R.string.apps_kbd_a1)
        f("overlay", scan.overlays, R.plurals.apps_over_title, R.string.apps_over_detail, Severity.INFO, Severity.WARNING, R.string.apps_over_a1)
        f("installer", scan.installers, R.plurals.apps_inst_title, R.string.apps_inst_detail, Severity.INFO, Severity.WARNING, R.string.apps_inst_a1)
        f("side", scan.outside, R.plurals.apps_side_title, R.string.apps_side_detail, Severity.INFO, Severity.INFO, R.string.apps_side_a1, line = scan::label)
        f("old", scan.old, R.plurals.apps_old_title, R.string.apps_old_detail, Severity.INFO, Severity.INFO, R.string.apps_old_a1, line = scan::label)
        // Browser e WebView da aggiornare (come nella versione desktop).
        if (online) runCatching { Browsers.check(ctx) }.getOrNull()?.let { out += it }
        return out
    }
}
