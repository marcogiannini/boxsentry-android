package com.marcosbox.boxsentry.checks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.marcosbox.boxsentry.R

/**
 * Lettura di un QR code da una foto o da uno screenshot (ZXing, tutto sul telefono) e controllo di
 * quello che contiene: link, reti Wi-Fi, pagamenti SEPA (EPC), numeri, SMS, criptovalute o testo.
 */
object QrCheck {

    sealed interface Content
    data class Url(val url: String) : Content
    data class Wifi(val ssid: String, val security: String, val password: String?, val hidden: Boolean) : Content
    data class Payment(val name: String, val iban: String, val bic: String, val amount: String, val text: String) : Content
    data class Phone(val number: String) : Content
    data class Sms(val number: String, val body: String) : Content
    data class Email(val address: String) : Content
    data class Crypto(val scheme: String, val address: String) : Content
    data class Text(val text: String) : Content

    private val CRYPTO = setOf("bitcoin", "ethereum", "litecoin", "monero", "dogecoin", "tron", "bitcoincash", "solana", "usdt")

    /** Campi «CHIAVE:valore;» del formato WIFI:, con «\» come carattere di escape. */
    fun fields(body: String): Map<String, String> {
        val out = mutableMapOf<String, String>()
        val cur = StringBuilder()
        var esc = false
        fun flush() {
            val s = cur.toString()
            val i = s.indexOf(':')
            if (i > 0) out[s.substring(0, i).uppercase()] = s.substring(i + 1)
            cur.setLength(0)
        }
        for (ch in body) {
            when {
                esc -> { cur.append(ch); esc = false }
                ch == '\\' -> esc = true
                ch == ';' -> flush()
                else -> cur.append(ch)
            }
        }
        flush()
        return out
    }

    fun classify(raw: String): Content {
        val t = raw.trim()
        val low = t.lowercase()
        val scheme = low.substringBefore(':', "")
        return when {
            low.startsWith("wifi:") -> {
                val f = fields(t.substring(5))
                Wifi(f["S"].orEmpty(), f["T"].orEmpty().ifEmpty { "nopass" }, f["P"]?.takeIf { it.isNotEmpty() }, f["H"].equals("true", ignoreCase = true))
            }
            t.lines().firstOrNull()?.trim() == "BCD" && t.lines().size >= 7 -> {
                val l = t.lines().map { it.trim() }
                fun line(i: Int) = l.getOrElse(i) { "" }
                Payment(line(5), IbanCheck.compact(line(6)), line(4), line(7), listOf(line(9), line(10)).filter { it.isNotEmpty() }.joinToString(" — "))
            }
            scheme == "tel" -> Phone(t.substringAfter(':'))
            scheme == "smsto" || scheme == "mmsto" -> {
                val rest = t.substringAfter(':')
                Sms(rest.substringBefore(':'), rest.substringAfter(':', ""))
            }
            scheme == "sms" -> {
                val rest = t.substringAfter(':')
                val body = rest.substringAfter("body=", "").substringBefore('&')
                Sms(rest.substringBefore('?'), runCatching { java.net.URLDecoder.decode(body, "UTF-8") }.getOrDefault(body))
            }
            scheme == "mailto" -> Email(t.substringAfter(':').substringBefore('?'))
            low.startsWith("matmsg:") -> Email(fields(t.substring(7))["TO"].orEmpty())
            scheme in CRYPTO -> Crypto(scheme, t.substringAfter(':').substringBefore('?'))
            low.startsWith("http://") || low.startsWith("https://") || low.startsWith("www.") -> Url(t)
            !t.contains(Regex("\\s")) && t.contains('.') && LinkCheck.valid(t) -> Url(t)
            else -> Text(t)
        }
    }

    // ───────── Lettura dell'immagine ─────────

    /** Legge il QR code da un'immagine (foto o screenshot). */
    fun decode(ctx: Context, uri: Uri): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = ctx.contentResolver.openInputStream(uri) ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null
        // Prima a circa 2000 pixel, poi più piccola: i QR molto grandi si leggono meglio rimpiccioliti.
        for (target in listOf(2000, 1000, 600)) {
            var sample = 1
            while (longest / (sample * 2) >= target) sample *= 2
            val bmp = ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: continue
            val text = decode(bmp)
            bmp.recycle()
            if (text != null) return text
            if (longest / sample <= target) break
        }
        return null
    }

    fun decode(bmp: Bitmap): String? {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val src: LuminanceSource = RGBLuminanceSource(w, h, px)
        val hints = mapOf<DecodeHintType, Any>(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        )
        for (s in listOf(src, src.invert())) {
            for (bin in listOf(HybridBinarizer(s), GlobalHistogramBinarizer(s))) {
                try {
                    return QRCodeReader().decode(BinaryBitmap(bin), hints).text
                } catch (e: Exception) {
                    // Si prova il metodo successivo.
                }
            }
        }
        return null
    }

    // ───────── Controllo del contenuto ─────────

    fun check(ctx: Context, raw: String): List<Finding> {
        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String = "", vararg advice: String) = out.add(Finding(Area.TOOLS, sev, title, detail, advice.toList()))
        when (val c = classify(raw)) {
            is Url -> {
                f(Severity.INFO, ctx.getString(R.string.qr_url), c.url, ctx.getString(R.string.qr_a_sticker))
                out += LinkCheck.check(ctx, c.url)
            }
            is Wifi -> {
                val sec = c.security.uppercase()
                val detail = ctx.getString(R.string.qr_wifi_detail, sec, c.password ?: "—")
                when {
                    sec == "NOPASS" -> f(Severity.WARNING, ctx.getString(R.string.qr_wifi_open, c.ssid), detail + "\n\n" + ctx.getString(R.string.net_wifi_open_detail), ctx.getString(R.string.net_wifi_open_a1))
                    sec == "WEP" -> f(Severity.WARNING, ctx.getString(R.string.qr_wifi_wep, c.ssid), detail + "\n\n" + ctx.getString(R.string.net_wifi_wep_detail), ctx.getString(R.string.net_wifi_wep_a1))
                    else -> f(Severity.OK, ctx.getString(R.string.qr_wifi, c.ssid), detail, ctx.getString(R.string.qr_a_wifi_public))
                }
            }
            is Payment -> {
                f(Severity.INFO, ctx.getString(R.string.qr_pay), ctx.getString(R.string.qr_pay_detail, c.name, IbanCheck.format(c.iban), c.amount.ifEmpty { "—" }, c.text.ifEmpty { "—" }),
                    ctx.getString(R.string.qr_a_sticker), ctx.getString(R.string.qr_a_pay))
                out += IbanCheck.check(ctx, c.iban, PhoneCheck.homeRegion(ctx))
            }
            is Phone -> {
                f(Severity.INFO, ctx.getString(R.string.qr_phone, c.number))
                out += PhoneCheck.check(ctx, c.number)
            }
            is Sms -> {
                f(Severity.INFO, ctx.getString(R.string.qr_sms, c.number), c.body.ifEmpty { "—" }, ctx.getString(R.string.qr_a_sms))
                out += PhoneCheck.check(ctx, c.number)
            }
            is Email -> f(Severity.INFO, ctx.getString(R.string.qr_email, c.address), "", ctx.getString(R.string.link_a_care))
            is Crypto -> f(Severity.WARNING, ctx.getString(R.string.qr_crypto, c.scheme), ctx.getString(R.string.qr_crypto_detail, c.address), ctx.getString(R.string.qr_a_crypto))
            is Text -> {
                f(Severity.INFO, ctx.getString(R.string.qr_text))
                out += MessageCheck.check(ctx, c.text)
            }
        }
        return out
    }
}
