package com.marcosbox.boxsentry.checks

import android.content.Context
import android.os.Build
import com.marcosbox.boxsentry.BuildConfig
import com.marcosbox.boxsentry.R
import java.text.DateFormat
import java.util.Date

/** Report della sicurezza in testo semplice, da condividere (come il report della versione desktop). */
object Report {

    private fun sevLabel(ctx: Context, s: Severity) = ctx.getString(
        when (s) {
            Severity.OK -> R.string.sev_ok
            Severity.INFO -> R.string.sev_info
            Severity.WARNING -> R.string.sev_warning
            Severity.CRITICAL -> R.string.sev_critical
        },
    )

    fun text(ctx: Context, sections: List<Pair<String, List<Finding>>>, time: Long): String {
        val all = sections.flatMap { it.second }
        val sb = StringBuilder()
        sb.append(ctx.getString(R.string.report_title)).append('\n')
        sb.append(DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(Date(time))).append('\n')
        sb.append("${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} · BoxSentry ${BuildConfig.VERSION_NAME}\n\n")
        sb.append(ctx.getString(R.string.report_score, score(all))).append('\n')
        sb.append(ctx.getString(R.string.report_counts, all.count { it.severity == Severity.CRITICAL }, all.count { it.severity == Severity.WARNING }, all.count { it.severity == Severity.OK })).append('\n')
        for ((name, items) in sections) {
            if (items.isEmpty()) continue
            sb.append("\n== ").append(name).append(" ==\n")
            for (f in items.sortedByDescending { it.severity }) {
                sb.append("[").append(sevLabel(ctx, f.severity)).append("] ").append(f.title).append('\n')
                if (f.severity >= Severity.WARNING) {
                    f.advice.forEach { sb.append("   → ").append(it).append('\n') }
                }
            }
        }
        sb.append('\n').append(ctx.getString(R.string.report_footer))
        return sb.toString()
    }
}
