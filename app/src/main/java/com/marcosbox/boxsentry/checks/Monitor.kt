package com.marcosbox.boxsentry.checks

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Controllo automatico in background: una volta al giorno rifà i controlli del telefono e delle app
 * e cerca le email scelte nei nuovi furti di dati. Avvisa con una notifica solo se c'è qualcosa di nuovo.
 */
object Monitor {
    const val WORK = "boxsentry-monitor"
    private const val CHANNEL = "monitor"
    private const val K_ON = "monitor_on"
    private const val K_EMAILS = "monitor_emails"
    private const val K_KNOWN = "monitor_known2"

    /** App installate fuori dagli store già viste. */
    private const val K_APPS = "monitor_apps"

    /** Fino alla 0.7.7: i problemi visti erano riconosciuti dal titolo. */
    private const val K_KNOWN_OLD = "monitor_known"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    fun enabled(ctx: Context) = prefs(ctx).getBoolean(K_ON, false)

    fun setEnabled(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean(K_ON, on).apply()
        if (on) schedule(ctx) else WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
    }

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<MonitorWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build())
            .setInitialDelay(6, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun emails(ctx: Context): List<String> = prefs(ctx).getStringSet(K_EMAILS, emptySet()).orEmpty().sorted()

    private fun breachKey(email: String) = "monitor_b_$email"

    /** Aggiunge un'email da tenere d'occhio; [known] = furti già visti, che non verranno notificati. */
    fun addEmail(ctx: Context, input: String, known: List<String>? = null) {
        val email = input.trim().lowercase()
        val p = prefs(ctx)
        val set = p.getStringSet(K_EMAILS, emptySet()).orEmpty().toMutableSet()
        set += email
        val e = p.edit().putStringSet(K_EMAILS, set)
        if (known != null) e.putStringSet(breachKey(email), known.map { norm(it) }.toSet())
        e.apply()
    }

    fun removeEmail(ctx: Context, email: String) {
        val p = prefs(ctx)
        val set = p.getStringSet(K_EMAILS, emptySet()).orEmpty().toMutableSet()
        set -= email
        p.edit().putStringSet(K_EMAILS, set).remove(breachKey(email)).apply()
    }

    fun norm(name: String) = name.lowercase().filter { it.isLetterOrDigit() }

    /**
     * Che cosa riguarda un problema, una voce per ogni app o certificato. Non si usa il titolo:
     * contiene numeri («3 app…», «14 mesi») che cambiano anche quando non c'è niente di nuovo.
     */
    fun keys(f: Finding): List<String> {
        val base = "${f.area.name}|${f.id.ifEmpty { f.title }}"
        return if (f.subjects.isEmpty()) listOf(base) else f.subjects.map { "$base|$it" }
    }

    /** Problemi da ricordare, con la gravità davanti: "2|APPS|sms|com.esempio.app". */
    fun encode(findings: List<Finding>): Set<String> =
        findings.filter { it.severity >= Severity.WARNING }.flatMap { f -> keys(f).map { "${f.severity.ordinal}|$it" } }.toSet()

    /**
     * Problemi (da sistemare o gravi) non ancora visti, oppure diventati più gravi.
     * Senza elenco precedente non c'è niente di «nuovo».
     */
    fun newProblems(current: List<Finding>, known: Set<String>?): List<Finding> {
        if (known == null) return emptyList()
        val seen = known.associate { it.substringAfter('|') to (it.substringBefore('|').toIntOrNull() ?: 0) }
        return current.filter { f -> f.severity >= Severity.WARNING && keys(f).any { (seen[it] ?: -1) < f.severity.ordinal } }
    }

    /** Furti non ancora visti; senza elenco precedente non c'è niente di «nuovo». */
    fun newBreaches(current: List<String>, known: Set<String>?): List<String> =
        if (known == null) emptyList() else current.filter { norm(it) !in known }

    /** Ricorda i problemi visti (anche dopo un controllo fatto a mano), così non vengono notificati. */
    fun rememberProblems(ctx: Context, findings: List<Finding>) {
        prefs(ctx).edit().putStringSet(K_KNOWN, encode(findings)).remove(K_KNOWN_OLD).apply()
    }

    /** App installate fuori dagli store non ancora viste. */
    fun newApps(current: List<String>, known: Set<String>?): List<String> = if (known == null) emptyList() else current.filter { it !in known }

    /** Ricorda le app installate fuori dagli store: verranno notificate solo quelle nuove. */
    fun rememberApps(ctx: Context, outside: List<String>) = prefs(ctx).edit().putStringSet(K_APPS, outside.toSet()).apply()

    suspend fun runOnce(ctx: Context) = withContext(Dispatchers.IO) {
        val p = prefs(ctx)
        val scan = runCatching { AppScan(ctx) }.getOrNull()
        val findings = runCatching { DeviceChecks.run(ctx) }.getOrDefault(emptyList()) +
            runCatching { if (scan == null) emptyList() else AppChecks.run(ctx, scan) }.getOrDefault(emptyList())
        val known = if (p.contains(K_KNOWN)) p.getStringSet(K_KNOWN, emptySet()).orEmpty() else null
        val fresh = newProblems(findings, known)
        // Si ricordano solo i problemi di questo giro: uno risolto e poi tornato verrà notificato di nuovo.
        if (findings.isNotEmpty()) rememberProblems(ctx, findings)
        if (fresh.isNotEmpty()) {
            notify(ctx, 1, ctx.resources.getQuantityString(R.plurals.mon_new_problems, fresh.size, fresh.size), fresh.joinToString("\n") { it.title })
        }
        // App nuove installate fuori dagli store; quelle già segnalate qui sopra non si ripetono.
        if (scan != null && scan.packages.isNotEmpty()) {
            val seen = if (p.contains(K_APPS)) p.getStringSet(K_APPS, emptySet()).orEmpty() else null
            val told = fresh.flatMap { it.subjects }.toSet()
            val added = newApps(scan.outside, seen).filter { it !in told }
            rememberApps(ctx, scan.outside)
            if (added.isNotEmpty()) {
                notify(ctx, 2, ctx.resources.getQuantityString(R.plurals.mon_new_apps, added.size, added.size), added.joinToString("\n") { scan.label(it) })
            }
        }
        for (email in emails(ctx)) {
            val list = Leaks.breaches(email) ?: continue
            val names = list.map { it.name }
            val k = breachKey(email)
            val seen = if (p.contains(k)) p.getStringSet(k, emptySet()).orEmpty() else null
            val added = newBreaches(names, seen)
            p.edit().putStringSet(k, names.map { norm(it) }.toSet()).apply()
            if (added.isNotEmpty()) {
                notify(ctx, 1000 + (email.hashCode() and 0xffff), ctx.getString(R.string.mon_breach_title, email), added.joinToString(", "))
            }
        }
    }

    private fun notify(ctx: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.mon_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            ctx, id, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(text.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (e: SecurityException) {
            // Notifiche non consentite.
        }
    }
}

class MonitorWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        runCatching { Monitor.runOnce(applicationContext) }
        return Result.success()
    }
}
