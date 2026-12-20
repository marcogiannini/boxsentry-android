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
 */
object CallGuard {

    enum class Verdict { OK, FOREIGN, SUSPICIOUS }

    data class Result(val verdict: Verdict, val reason: Int?, val info: PhoneCheck.Info?)

    /** Giudizio sul numero che chiama. */
    fun judge(number: String, home: String): Result {
        val i = PhoneCheck.parse(number, home) ?: return Result(Verdict.OK, null, null)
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

    fun notify(ctx: Context, r: Result, blocked: Boolean) {
        val i = r.info ?: return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.call_channel), NotificationManager.IMPORTANCE_HIGH))
        val where = when {
            i.intlNetwork -> ctx.getString(R.string.num_intl_network_name)
            i.region != null -> PhoneCheck.countryName(i.region)
            else -> "?"
        }
        val title = ctx.getString(if (blocked) R.string.call_blocked_title else R.string.call_warn_title, i.display)
        val body = buildString {
            r.reason?.let { append(ctx.getString(it, where)).append("\n") }
            append(ctx.getString(R.string.call_advice))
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
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(body.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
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
            runCatching { CallGuard.judge(number, PhoneCheck.homeRegion(this)) }.getOrNull()
        } else {
            null
        }
        val block = r?.verdict == CallGuard.Verdict.SUSPICIOUS && Protection.blockCalls(this)
        val response = CallResponse.Builder()
        if (block) {
            response.setDisallowCall(true).setRejectCall(true).setSkipCallLog(false).setSkipNotification(true)
        }
        respondToCall(details, response.build())
        // Avviso solo per i numeri sospetti: le chiamate dall'estero normali non disturbano.
        if (r != null && r.verdict == CallGuard.Verdict.SUSPICIOUS) runCatching { CallGuard.notify(this, r, block) }
    }
}
