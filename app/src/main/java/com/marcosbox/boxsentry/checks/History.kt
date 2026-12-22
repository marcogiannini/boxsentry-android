package com.marcosbox.boxsentry.checks

import android.content.Context

/** Storico del punteggio: un valore per ogni controllo completo del telefono, al massimo [MAX]. */
object History {

    data class Point(val time: Long, val score: Int)

    const val MAX = 60
    private const val K = "score_history"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    fun encode(points: List<Point>): String = points.joinToString(";") { "${it.time}:${it.score}" }

    fun decode(s: String?): List<Point> = s.orEmpty().split(';').mapNotNull { e ->
        val (t, v) = e.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
        val time = t.toLongOrNull() ?: return@mapNotNull null
        val score = v.toIntOrNull()?.takeIf { it in 0..100 } ?: return@mapNotNull null
        Point(time, score)
    }

    /**
     * Aggiunge un punto. Più controlli nella stessa ora diventano uno solo (l'ultimo),
     * così il grafico mostra l'andamento e non le prove ripetute.
     */
    fun add(points: List<Point>, p: Point): List<Point> {
        val last = points.lastOrNull()
        val base = if (last != null && p.time - last.time in 0 until 3_600_000L) points.dropLast(1) else points
        return (base + p).takeLast(MAX)
    }

    fun all(ctx: Context): List<Point> = decode(prefs(ctx).getString(K, null))

    fun record(ctx: Context, score: Int, time: Long = System.currentTimeMillis()) {
        prefs(ctx).edit().putString(K, encode(add(all(ctx), Point(time, score)))).apply()
    }

    fun last(ctx: Context): Point? = all(ctx).lastOrNull()
}
