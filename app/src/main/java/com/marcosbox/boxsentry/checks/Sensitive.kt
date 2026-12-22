package com.marcosbox.boxsentry.checks

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Chi può usare microfono, fotocamera e posizione. Si leggono solo i permessi concessi alle app
 * installate: nessun dato esce dal telefono.
 */
object Sensitive {

    enum class Kind { MICROPHONE, CAMERA, LOCATION_ALWAYS, LOCATION }

    data class App(val pkg: String, val label: String, val system: Boolean)

    /** Permessi concessi → gruppi. Funzione pura, usata anche nei test. */
    fun kinds(granted: Set<String>): Set<Kind> {
        val out = mutableSetOf<Kind>()
        if (Manifest.permission.RECORD_AUDIO in granted) out += Kind.MICROPHONE
        if (Manifest.permission.CAMERA in granted) out += Kind.CAMERA
        val loc = Manifest.permission.ACCESS_FINE_LOCATION in granted || Manifest.permission.ACCESS_COARSE_LOCATION in granted
        when {
            loc && BACKGROUND in granted -> out += Kind.LOCATION_ALWAYS
            loc -> out += Kind.LOCATION
        }
        return out
    }

    private const val BACKGROUND = "android.permission.ACCESS_BACKGROUND_LOCATION"

    /**
     * App per ogni gruppo, senza BoxSentry. Le app di sistema non aggiornate dall'utente si
     * escludono: non si possono disinstallare e sono quasi sempre il telefono, la fotocamera, i servizi Google.
     */
    fun scan(ctx: Context): Map<Kind, List<App>> {
        val pm = ctx.packageManager
        val pkgs: List<PackageInfo> = if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        }
        val out = Kind.values().associateWith { mutableListOf<App>() }
        for (p in pkgs) {
            if (p.packageName == ctx.packageName) continue
            val ai = p.applicationInfo ?: continue
            val system = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0
            val updated = ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
            if (system && !updated) continue
            val perms = p.requestedPermissions ?: continue
            val flags = p.requestedPermissionsFlags ?: continue
            val granted = perms.indices.filter { flags[it] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0 }.map { perms[it] }.toSet()
            val k = kinds(granted)
            if (k.isEmpty()) continue
            val app = App(p.packageName, ai.loadLabel(pm).toString(), system)
            k.forEach { out.getValue(it) += app }
        }
        return out.mapValues { (_, v) -> v.sortedBy { it.label.lowercase() } }
    }

    /** Apre la pagina dell'app nelle impostazioni, dove si tolgono i permessi. */
    fun openApp(ctx: Context, pkg: String) {
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            // App non più installata.
        }
    }
}
