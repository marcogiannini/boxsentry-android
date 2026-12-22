package com.marcosbox.boxsentry.checks

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.MessageCheck.Signal
import com.marcosbox.boxsentry.ui.EXTRA_TOOL
import com.marcosbox.boxsentry.ui.MainActivity

/**
 * Analisi automatica dei messaggi (facoltativa, spenta di default).
 * Legge solo le notifiche delle app di messaggi ed email, le analizza sul telefono senza rete
 * e avvisa se un messaggio sembra una truffa. Il testo non viene salvato né inviato a nessuno.
 */
object MessageGuard {

    private const val K_ON = "msg_guard_on"
    private const val CHANNEL = "scam_messages"
    const val EXTRA_TEXT = "message_text"

    /** App di messaggi, chat ed email da cui arrivano le truffe. */
    val APPS = setOf(
        "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms", "com.miui.mms",
        "com.oneplus.mms", "com.motorola.messaging", "com.android.messaging", "org.fossify.messages", "com.simplemobiletools.smsmessenger",
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
        "org.thoughtcrime.securesms", "com.facebook.orca", "com.instagram.android", "com.viber.voip", "com.skype.raider",
        "com.google.android.gm", "com.microsoft.office.outlook", "com.yahoo.mobile.client.android.mail", "ch.protonmail.android",
        "com.samsung.android.email.provider", "com.fsck.k9", "net.thunderbird.android", "eu.faircode.email", "it.libero.mail",
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    fun enabled(ctx: Context) = prefs(ctx).getBoolean(K_ON, false)
    fun setEnabled(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean(K_ON, on).apply()

    /** L'utente ha dato a BoxSentry l'accesso alle notifiche. */
    fun accessGranted(ctx: Context): Boolean {
        val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(ctx, MessageGuardService::class.java)
        return flat.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun openAccessSettings(ctx: Context) {
        val tries = buildList {
            if (Build.VERSION.SDK_INT >= 30) {
                add(Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(ctx, MessageGuardService::class.java).flattenToString(),
                ))
            }
            add(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        for (i in tries) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // Si prova la successiva.
            }
        }
    }

    /** Pagina dell'app: su Android 13+ serve «Consenti impostazioni con limitazioni» per le app scaricate fuori dagli store. */
    fun openAppInfo(ctx: Context) = Sensitive.openApp(ctx, ctx.packageName)

    /** Testo del messaggio dalla notifica (anche le conversazioni con più messaggi). */
    fun text(n: Notification): String {
        val e = n.extras ?: return ""
        val parts = mutableListOf<String>()
        e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.lastOrNull()?.let { parts += it.toString() }
        @Suppress("DEPRECATION")
        val msgs = e.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (!msgs.isNullOrEmpty()) {
            (msgs.last() as? android.os.Bundle)?.getCharSequence("text")?.let { parts += it.toString() }
        }
        if (parts.isEmpty()) {
            (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.let { parts += it.toString() }
        }
        return parts.joinToString("\n").take(2000)
    }

    private val recent = ArrayDeque<Int>()

    /** Lo stesso messaggio arriva spesso in più notifiche: si avvisa una volta sola. */
    @Synchronized
    fun seen(key: Int): Boolean {
        if (key in recent) return true
        recent.addLast(key)
        while (recent.size > 50) recent.removeFirst()
        return false
    }

    fun alert(ctx: Context, app: String, text: String, q: MessageCheck.Quick) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.mg_channel), NotificationManager.IMPORTANCE_HIGH))
        val label = runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(app, 0)).toString() }.getOrDefault(app)
        val title = ctx.getString(if (q.verdict == Severity.CRITICAL) R.string.mg_title_bad else R.string.mg_title_warn, label)
        val reasons = buildList {
            if (q.worstLink != null && q.worstLink >= Severity.WARNING) add(ctx.getString(R.string.mg_r_link))
            if (Signal.CREDENTIALS in q.signals) add(ctx.getString(R.string.mg_r_codes))
            if (Signal.FAMILY in q.signals) add(ctx.getString(R.string.mg_r_family))
            if (Signal.REMOTE in q.signals) add(ctx.getString(R.string.mg_r_remote))
            if (Signal.URGENCY in q.signals || Signal.ACCOUNT in q.signals) add(ctx.getString(R.string.mg_r_urgency))
            if (Signal.PARCEL in q.signals) add(ctx.getString(R.string.mg_r_parcel))
            if (Signal.PRIZE in q.signals) add(ctx.getString(R.string.mg_r_prize))
            if (q.riskyNumber) add(ctx.getString(R.string.mg_r_number))
        }.take(3)
        val body = (reasons.joinToString(" · ").ifBlank { ctx.getString(R.string.mg_r_generic) }) + "\n" + ctx.getString(R.string.mg_advice)
        val id = 5000 + (text.hashCode() and 0xfff)
        val open = PendingIntent.getActivity(
            ctx, id,
            Intent(ctx, MainActivity::class.java)
                .putExtra(EXTRA_TOOL, "MESSAGE")
                .putExtra(EXTRA_TEXT, text)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(body.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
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

class MessageGuardService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (!MessageGuard.enabled(this)) return
        val app = n.packageName ?: return
        val sms = runCatching { Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull()
        if (app !in MessageGuard.APPS && app != sms) return
        // Riepiloghi di gruppo e notifiche di servizio («3 nuovi messaggi») non contengono il testo.
        if (n.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY != 0) return
        val text = MessageGuard.text(n.notification)
        if (text.length < 12) return
        if (MessageGuard.seen(text.hashCode())) return
        val q = runCatching { MessageCheck.quick(this, text) }.getOrNull() ?: return
        if (MessageCheck.shouldAlert(q)) runCatching { MessageGuard.alert(this, app, text, q) }
    }
}
