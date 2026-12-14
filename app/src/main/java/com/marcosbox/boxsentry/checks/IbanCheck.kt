package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R

/**
 * Controllo di un IBAN (tutto sul telefono): cifre di controllo, lunghezza del Paese, Paese del conto
 * e, per l'Italia, codice ABI della banca. Un IBAN valido non dice chi è il titolare.
 */
object IbanCheck {

    /** Lunghezza dell'IBAN per Paese (registro SWIFT). */
    val LENGTHS: Map<String, Int> = (
        "AD24,AE23,AL28,AT20,AZ28,BA20,BE16,BG22,BH22,BR29,BY28,CH21,CR22,CY28,CZ24,DE22,DK18,DO28,EE20,EG29,ES24,FI18," +
            "FO18,FR27,GB22,GE22,GI23,GL18,GR27,GT28,HR21,HU28,IE22,IL23,IQ23,IS26,IT27,JO30,KW30,KZ20,LB28,LC32,LI21,LT20," +
            "LU20,LV21,MC27,MD24,ME22,MK19,MR27,MT31,MU30,NL18,NO15,PK24,PL28,PS29,PT25,QA29,RO24,RS22,SA24,SC31,SE24,SI19," +
            "SK24,SM27,ST25,SV28,TL23,TN24,TR26,UA29,VA22,VG24,XK20"
        ).split(',').associate { it.take(2) to it.drop(2).toInt() }

    /** Codici ABI delle banche italiane più diffuse. */
    val ABI = mapOf(
        "03069" to "Intesa Sanpaolo",
        "02008" to "UniCredit",
        "05034" to "Banco BPM",
        "05387" to "BPER Banca",
        "01030" to "Monte dei Paschi di Siena",
        "07601" to "Poste Italiane (BancoPosta)",
        "36081" to "PostePay (Postepay Evolution)",
        "03015" to "FinecoBank",
        "03062" to "Banca Mediolanum",
        "03268" to "Banca Sella",
    )

    /** ABI di carte prepagate con IBAN. */
    val PREPAID = setOf("36081")

    data class Result(
        val iban: String,
        val country: String,
        val knownCountry: Boolean,
        val lengthOk: Boolean,
        val checksumOk: Boolean,
        val abi: String? = null,
        val cab: String? = null,
    ) {
        val valid get() = knownCountry && lengthOk && checksumOk
    }

    /** Solo lettere e cifre, maiuscole, senza «IBAN» davanti. */
    fun compact(s: String): String {
        val c = s.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
        return if (c.startsWith("IBAN") && c.length > 8 && Regex("[A-Z]{2}\\d{2}").matches(c.substring(4, 8))) c.drop(4) else c
    }

    /** Resto della divisione per 97 dell'IBAN riordinato: vale 1 se le cifre di controllo sono giuste. */
    fun mod97(iban: String): Int {
        val r = iban.drop(4) + iban.take(4)
        var rem = 0
        for (ch in r) {
            val v = when (ch) {
                in '0'..'9' -> ch - '0'
                in 'A'..'Z' -> ch - 'A' + 10
                else -> return -1
            }
            rem = if (v >= 10) (rem * 100 + v) % 97 else (rem * 10 + v) % 97
        }
        return rem
    }

    fun parse(input: String): Result? {
        val c = compact(input)
        if (c.length < 5 || !Regex("[A-Z]{2}\\d{2}[A-Z0-9]+").matches(c)) return null
        val country = c.take(2)
        val len = LENGTHS[country]
        val italian = country == "IT" || country == "SM"
        val structured = italian && c.length == 27 && c[4] in 'A'..'Z'
        return Result(
            iban = c,
            country = country,
            knownCountry = len != null,
            lengthOk = len == c.length,
            checksumOk = mod97(c) == 1,
            abi = if (structured) c.substring(5, 10) else null,
            cab = if (structured) c.substring(10, 15) else null,
        )
    }

    fun format(iban: String) = iban.chunked(4).joinToString(" ")

    /** IBAN scritti in un testo, anche con gli spazi ogni 4 caratteri. */
    fun find(text: String): List<String> {
        val re = Regex("(?<![A-Za-z0-9])[A-Za-z]{2}\\d{2}(?: ?[A-Za-z0-9]){10,34}")
        return re.findAll(text).mapNotNull { m ->
            val c = m.value.uppercase().filter { it != ' ' }
            val len = LENGTHS[c.take(2)] ?: return@mapNotNull null
            if (c.length < len) return@mapNotNull null
            c.take(len).takeIf { mod97(it) == 1 }
        }.distinct().take(5).toList()
    }

    fun check(ctx: Context, input: String, home: String = "IT"): List<Finding> {
        val r = parse(input) ?: return listOf(Finding(Area.TOOLS, Severity.INFO, ctx.getString(R.string.iban_invalid_format), ctx.getString(R.string.iban_invalid_format_detail)))
        val out = mutableListOf<Finding>()
        fun f(sev: Severity, title: String, detail: String = "", vararg advice: String) = out.add(Finding(Area.TOOLS, sev, title, detail, advice.toList()))
        val country = PhoneCheck.countryName(r.country)
        when {
            !r.knownCountry -> f(Severity.WARNING, ctx.getString(R.string.iban_unknown_country, r.country), ctx.getString(R.string.iban_unknown_country_detail), ctx.getString(R.string.iban_a_recheck))
            !r.lengthOk -> f(Severity.WARNING, ctx.getString(R.string.iban_bad_length), ctx.getString(R.string.iban_bad_length_detail, country, LENGTHS.getValue(r.country), r.iban.length), ctx.getString(R.string.iban_a_recheck))
            !r.checksumOk -> f(Severity.WARNING, ctx.getString(R.string.iban_bad_checksum), ctx.getString(R.string.iban_bad_checksum_detail), ctx.getString(R.string.iban_a_recheck))
        }
        if (!r.valid) return out
        val lines = mutableListOf(format(r.iban), ctx.getString(R.string.iban_country, country))
        r.abi?.let { abi ->
            lines += ctx.getString(R.string.iban_abi, abi, ABI[abi] ?: ctx.getString(R.string.iban_abi_unknown))
            lines += ctx.getString(R.string.iban_cab, r.cab ?: "")
        }
        f(Severity.OK, ctx.getString(R.string.iban_valid), lines.joinToString("\n"), ctx.getString(R.string.iban_a_vop), ctx.getString(R.string.iban_a_irrevocable))
        if (r.abi in PREPAID) f(Severity.INFO, ctx.getString(R.string.iban_prepaid), ctx.getString(R.string.iban_prepaid_detail), ctx.getString(R.string.iban_a_irrevocable))
        if (r.country != home) f(Severity.INFO, ctx.getString(R.string.iban_foreign, country), ctx.getString(R.string.iban_foreign_detail), ctx.getString(R.string.iban_a_foreign))
        return out
    }
}
