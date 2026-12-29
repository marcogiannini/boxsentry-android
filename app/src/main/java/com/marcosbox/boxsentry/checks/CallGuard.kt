package com.marcosbox.boxsentry.checks

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.ui.EXTRA_TOOL
import com.marcosbox.boxsentry.ui.MainActivity

/**
 * Filtro delle chiamate truffa (Android 10+, ruolo «app filtro chiamate»).
 * Android lo chiama solo per i numeri che non sono in rubrica. Il numero viene analizzato
 * sul telefono con le stesse regole dello strumento «Controllo numero»: niente rete.
 * I numeri e i prefissi scelti dall'utente ([CallList]) vengono sempre rifiutati.
 */
object CallGuard {

    enum class Verdict { OK, FOREIGN, SUSPICIOUS }

    /** [rule]: numero o prefisso della lista dell'utente che corrisponde a chi chiama. */
    data class Result(val verdict: Verdict, val reason: Int?, val info: PhoneCheck.Info?, val rule: CallList.Rule? = null)

    /** Giudizio sul numero che chiama. */
    fun judge(number: String, home: String, list: List<CallList.Rule> = emptyList()): Result {
        val i = PhoneCheck.parse(number, home) ?: return Result(Verdict.OK, null, null)
        CallList.match(i.display, list)?.let { return Result(Verdict.SUSPICIOUS, if (it.prefix) R.string.cl_r_prefix else R.string.cl_r_number, i, it) }
        val reason = when {
            i.intlNetwork -> R.string.call_r_satellite
            i.scamRegion -> R.string.call_r_wangiri
            i.kind == PhoneCheck.Kind.PREMIUM -> R.string.call_r_premium
            else -> null
        }
        if (reason != null) return Result(Verdict.SUSPICIOUS, reason, i)
        if (i.region != null && i.region != home && !i.nanp) return Result(Verdict.FOREIGN, null, i)
        return Result(Verdict.OK, null, i)
    }

    private const val CHANNEL = "calls"

    /** Chiamate bloccate dalla lista dell'utente: notifica silenziosa, le ha volute bloccare lui. */
    private const val CHANNEL_LIST = "calls_list"

    fun notify(ctx: Context, r: Result, blocked: Boolean) {
        val i = r.info ?: return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val mine = r.rule != null
        val channel = if (mine) CHANNEL_LIST else CHANNEL
        nm.createNotificationChannel(
            if (mine) NotificationChannel(channel, ctx.getString(R.string.cl_channel), NotificationManager.IMPORTANCE_LOW)
            else NotificationChannel(channel, ctx.getString(R.string.call_channel), NotificationManager.IMPORTANCE_HIGH),
        )
        val where = when {
            r.rule != null -> r.rule.value
            i.intlNetwork -> ctx.getString(R.string.num_intl_network_name)
            i.region != null -> PhoneCheck.countryName(i.region)
            else -> "?"
        }
        val title = ctx.getString(if (mine) R.string.cl_blocked else if (blocked) R.string.call_blocked_title else R.string.call_warn_title, i.display)
        val body = buildString {
            r.reason?.let { append(ctx.getString(it, where)) }
            if (!mine) append("\n").append(ctx.getString(R.string.call_advice))
        }
        val id = 3000 + (i.display.hashCode() and 0xfff)
        val open = PendingIntent.getActivity(
            ctx, id,
            Intent(ctx, MainActivity::class.java)
                .putExtra(EXTRA_TOOL, "NUMBER")
                .putExtra(EXTRA_NUMBER, i.display)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(body.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (mine) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (e: SecurityException) {
            // Notifiche non consentite.
        }
    }

    /** Numero da mostrare nello strumento «Controllo numero» quando si tocca la notifica. */
    const val EXTRA_NUMBER = "number"
}

class CallGuardService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        val incoming = Build.VERSION.SDK_INT < 30 || details.callDirection == Call.Details.DIRECTION_INCOMING
        val number = details.handle?.schemeSpecificPart
        val r = if (incoming && !number.isNullOrBlank()) {
            runCatching { CallGuard.judge(number, PhoneCheck.homeRegion(this), CallList.all(this)) }.getOrNull()
        } else {
            null
        }
        val block = r?.rule != null || (r?.verdict == CallGuard.Verdict.SUSPICIOUS && Protection.blockCalls(this))
        val response = CallResponse.Builder()
        if (block) {
            response.setDisallowCall(true).setRejectCall(true).setSkipCallLog(false).setSkipNotification(true)
        }
        respondToCall(details, response.build())
        // Avviso solo per i numeri sospetti: le chiamate dall'estero normali non disturbano.
        if (r != null && r.verdict == CallGuard.Verdict.SUSPICIOUS) runCatching { CallGuard.notify(this, r, block) }
    }
}
