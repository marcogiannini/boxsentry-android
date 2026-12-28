package com.marcosbox.boxsentry.checks

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.marcosbox.boxsentry.BuildConfig
import com.marcosbox.boxsentry.R
import java.io.File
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

    fun text(ctx: Context, sections: List<Pair<String, List<Finding>>>, time: Long, ignored: List<Ignored.Item> = emptyList()): String {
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
        // Chi legge il report deve sapere che cosa è stato tolto dai risultati.
        if (ignored.isNotEmpty()) {
            sb.append("\n== ").append(ctx.getString(R.string.ign_title)).append(" ==\n")
            ignored.forEach { sb.append("• ").append(ignoredLine(it)).append('\n') }
        }
        sb.append('\n').append(ctx.getString(R.string.report_footer))
        return sb.toString()
    }

    private fun ignoredLine(i: Ignored.Item) = if (i.what.isEmpty()) i.label else "${i.label} — ${i.what}"

    private fun sevColor(s: Severity) = when (s) {
        Severity.OK -> Color.rgb(0x1F, 0x9D, 0x55)
        Severity.INFO -> Color.rgb(0x2F, 0x6F, 0xD0)
        Severity.WARNING -> Color.rgb(0xC9, 0x7A, 0x00)
        Severity.CRITICAL -> Color.rgb(0xC6, 0x28, 0x28)
    }

    /** Report in PDF (A4), da salvare o inviare: stesso contenuto del report in testo, con i colori. */
    fun pdf(ctx: Context, sections: List<Pair<String, List<Finding>>>, time: Long, file: File, ignored: List<Ignored.Item> = emptyList()) {
        val all = sections.flatMap { it.second }
        val pageW = 595
        val pageH = 842
        val margin = 48
        val width = pageW - 2 * margin
        val doc = PdfDocument()
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f

        fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
            y = margin.toFloat()
        }

        fun paint(size: Float, bold: Boolean = false, color: Int = Color.rgb(0x20, 0x20, 0x20)) = TextPaint().apply {
            isAntiAlias = true
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        fun block(text: String, p: TextPaint, indent: Int = 0, after: Float = 4f) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, width - indent).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            if (y + layout.height > pageH - margin) newPage()
            val c = page!!.canvas
            c.save()
            c.translate((margin + indent).toFloat(), y)
            layout.draw(c)
            c.restore()
            y += layout.height + after
        }

        newPage()
        block(ctx.getString(R.string.report_title), paint(20f, true, Color.rgb(0xE0, 0x6C, 0x00)), after = 6f)
        block(DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(Date(time)), paint(10f, color = Color.GRAY), after = 2f)
        block("${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} · BoxSentry ${BuildConfig.VERSION_NAME}", paint(10f, color = Color.GRAY), after = 14f)
        block(ctx.getString(R.string.report_score, score(all)), paint(15f, true), after = 2f)
        block(
            ctx.getString(R.string.report_counts, all.count { it.severity == Severity.CRITICAL }, all.count { it.severity == Severity.WARNING }, all.count { it.severity == Severity.OK }),
            paint(11f), after = 12f,
        )
        for ((name, items) in sections) {
            if (items.isEmpty()) continue
            y += 6f
            block(name, paint(14f, true, Color.rgb(0xE0, 0x6C, 0x00)), after = 6f)
            for (f in items.sortedByDescending { it.severity }) {
                block("● " + sevLabel(ctx, f.severity) + " — " + f.title, paint(11f, true, sevColor(f.severity)), after = 2f)
                if (f.severity >= Severity.WARNING) {
                    if (f.detail.isNotBlank()) block(f.detail, paint(9.5f, color = Color.DKGRAY), indent = 14, after = 2f)
                    f.advice.forEach { block("→ $it", paint(9.5f), indent = 14, after = 2f) }
                }
                y += 4f
            }
        }
        if (ignored.isNotEmpty()) {
            y += 6f
            block(ctx.getString(R.string.ign_title), paint(14f, true, Color.rgb(0xE0, 0x6C, 0x00)), after = 6f)
            ignored.forEach { block("• " + ignoredLine(it), paint(9.5f), indent = 14, after = 2f) }
        }
        y += 8f
        block(ctx.getString(R.string.report_footer), paint(9f, color = Color.GRAY))
        page?.let { doc.finishPage(it) }
        file.parentFile?.mkdirs()
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
    }
}
