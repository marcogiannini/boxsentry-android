package com.marcosbox.boxsentry.ui

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import android.widget.RemoteViews
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.History

/** Widget per la schermata Home: ultimo punteggio e scorciatoie per link, QR code e messaggi. */
class ScoreWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, views(ctx)) }
    }

    companion object {
        private fun open(ctx: Context, code: Int, tool: String?): PendingIntent {
            val i = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (tool != null) i.putExtra(EXTRA_TOOL, tool)
            return PendingIntent.getActivity(ctx, 4000 + code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        fun views(ctx: Context): RemoteViews {
            val v = RemoteViews(ctx.packageName, R.layout.widget_score)
            val last = History.last(ctx)
            if (last == null) {
                v.setTextViewText(R.id.widget_score, ctx.getString(R.string.widget_no_score))
                v.setTextViewText(R.id.widget_when, ctx.getString(R.string.widget_tap_check))
            } else {
                v.setTextViewText(R.id.widget_score, ctx.getString(R.string.widget_score, last.score))
                val ago = DateUtils.getRelativeTimeSpanString(last.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                v.setTextViewText(R.id.widget_when, ctx.getString(R.string.widget_when, ago))
                v.setTextColor(
                    R.id.widget_score,
                    when {
                        last.score >= 85 -> 0xFF3FC15E.toInt()
                        last.score >= 60 -> 0xFFF5A524.toInt()
                        else -> 0xFFF2554F.toInt()
                    },
                )
            }
            v.setOnClickPendingIntent(R.id.widget_root, open(ctx, 0, null))
            v.setOnClickPendingIntent(R.id.widget_link, open(ctx, 1, "LINK"))
            v.setOnClickPendingIntent(R.id.widget_qr, open(ctx, 2, "QR"))
            v.setOnClickPendingIntent(R.id.widget_msg, open(ctx, 3, "MESSAGE"))
            return v
        }

        /** Aggiorna i widget sulla schermata Home dopo un controllo. */
        fun refresh(ctx: Context) {
            val m = AppWidgetManager.getInstance(ctx) ?: return
            val ids = m.getAppWidgetIds(ComponentName(ctx, ScoreWidget::class.java))
            if (ids.isNotEmpty()) m.updateAppWidget(ids, views(ctx))
        }
    }
}
