package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R
import com.nulabinc.zxcvbn.Zxcvbn
import java.util.Locale

/**
 * Robustezza di una password con zxcvbn (la stessa stima di molti password manager): riconosce
 * parole comuni, nomi, date, sequenze e righe della tastiera, e stima il tempo per indovinarla.
 * Tutto sul telefono.
 */
object PasswordStrength {
    private val zxcvbn by lazy { Zxcvbn() }

    data class Result(val score: Int, val seconds: Double, val warning: String, val suggestions: List<String>)

    fun measure(password: String, locale: Locale = Locale.getDefault()): Result {
        val s = zxcvbn.measure(password)
        val fb = s.feedback
        val warning = runCatching { fb.getWarning(locale) }.getOrNull().orEmpty()
        val tips = runCatching { fb.getSuggestions(locale) }.getOrNull().orEmpty()
        return Result(s.score, s.crackTimeSeconds.offlineSlowHashing1e4perSecond, warning, tips)
    }

    /** Unità e quantità per descrivere un tempo: (indice dell'unità, quantità). 0 = meno di un secondo, 7 = secoli. */
    fun bucket(seconds: Double): Pair<Int, Long> {
        val minute = 60.0
        val hour = 60 * minute
        val day = 24 * hour
        val month = 31 * day
        val year = 12 * month
        val century = 100 * year
        return when {
            seconds < 1 -> 0 to 0L
            seconds < minute -> 1 to Math.round(seconds)
            seconds < hour -> 2 to Math.round(seconds / minute)
            seconds < day -> 3 to Math.round(seconds / hour)
            seconds < month -> 4 to Math.round(seconds / day)
            seconds < year -> 5 to Math.round(seconds / month)
            seconds < century -> 6 to Math.round(seconds / year)
            else -> 7 to 0L
        }
    }

    fun durationText(ctx: Context, seconds: Double): String {
        val (unit, n) = bucket(seconds)
        val q = n.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return when (unit) {
            0 -> ctx.getString(R.string.pw_t_instant)
            1 -> ctx.resources.getQuantityString(R.plurals.pw_t_seconds, q, q)
            2 -> ctx.resources.getQuantityString(R.plurals.pw_t_minutes, q, q)
            3 -> ctx.resources.getQuantityString(R.plurals.pw_t_hours, q, q)
            4 -> ctx.resources.getQuantityString(R.plurals.pw_t_days, q, q)
            5 -> ctx.resources.getQuantityString(R.plurals.pw_t_months, q, q)
            6 -> ctx.resources.getQuantityString(R.plurals.pw_t_years, q, q)
            else -> ctx.getString(R.string.pw_t_centuries)
        }
    }

    fun finding(ctx: Context, password: String): Finding {
        val r = measure(password)
        val detail = buildString {
            append(ctx.getString(R.string.pw_time, durationText(ctx, r.seconds)))
            if (r.warning.isNotBlank()) append("\n\n").append(r.warning)
            if (r.suggestions.isNotEmpty()) append("\n\n").append(bullets(r.suggestions))
        }
        return when {
            r.score <= 1 -> Finding(Area.IDENTITY, Severity.WARNING, ctx.getString(R.string.pw_weak), detail, listOf(ctx.getString(R.string.pw_a_long)))
            r.score == 2 -> Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.pw_medium), detail, listOf(ctx.getString(R.string.pw_a_long)))
            else -> Finding(Area.IDENTITY, Severity.OK, ctx.getString(R.string.pw_strong), detail)
        }
    }
}
