package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest

/** Email nei furti di dati (XposedOrNot, LeakCheck) e password già rubate (Have I Been Pwned). */
object Leaks {

    data class Breach(val name: String, val date: String)

    fun validEmail(s: String): Boolean = Regex("^[^@\\s]+@[^@\\s]+\\.[a-zA-Z]{2,}$").matches(s.trim())

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** `null` = servizio non raggiungibile. */
    private fun xposedOrNot(email: String): List<Breach>? {
        val r = Http.get("https://api.xposedornot.com/v1/breach-analytics?email=${enc(email)}") ?: return null
        if (r.code == 404) return emptyList()
        if (r.code >= 400) return null
        return try {
            val details = JSONObject(r.body).optJSONObject("ExposedBreaches")?.optJSONArray("breaches_details") ?: return emptyList()
            (0 until details.length()).map { i ->
                val b = details.getJSONObject(i)
                Breach(b.optString("breach", "?"), b.opt("xposed_date")?.toString().orEmpty())
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun leakCheck(email: String): List<Breach>? {
        val r = Http.get("https://leakcheck.io/api/public?check=${enc(email)}") ?: return null
        return try {
            val j = JSONObject(r.body)
            if (!j.optBoolean("success")) {
                return if (j.optString("error").lowercase().contains("not found")) emptyList() else null
            }
            val sources = j.optJSONArray("sources") ?: return emptyList()
            (0 until sources.length()).map { i ->
                val s = sources.getJSONObject(i)
                Breach(s.optString("name", "?"), s.optString("date"))
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Unisce i risultati dei due servizi (stesso nome = stesso furto). */
    fun merge(lists: List<List<Breach>>): List<Breach> {
        val seen = linkedMapOf<String, Breach>()
        for (b in lists.flatten()) {
            val key = b.name.lowercase().filter { it.isLetterOrDigit() }
            if (key !in seen) seen[key] = b
        }
        return seen.values.toList()
    }

    /** Furti di dati in cui compare l'email; `null` se nessun servizio risponde. */
    fun breaches(input: String): List<Breach>? {
        val email = input.trim().lowercase()
        val a = xposedOrNot(email)
        val b = leakCheck(email)
        if (a == null && b == null) return null
        return merge(listOfNotNull(a, b))
    }

    fun checkEmail(ctx: Context, input: String): List<Finding> {
        val all = breaches(input) ?: return listOf(Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_down)))
        if (all.isEmpty()) return listOf(Finding(Area.IDENTITY, Severity.OK, ctx.getString(R.string.leak_email_clean), ctx.getString(R.string.leak_email_clean_detail)))
        val out = mutableListOf(
            Finding(
                Area.IDENTITY, Severity.WARNING,
                ctx.resources.getQuantityString(R.plurals.leak_email_found, all.size, all.size),
                bullets(all.map { if (it.date.isBlank()) it.name else "${it.name} (${it.date})" }, 30),
                listOf(ctx.getString(R.string.leak_email_a1), ctx.getString(R.string.leak_email_a2), ctx.getString(R.string.leak_email_a3)),
            ),
        )
        twoFactor(ctx, all)?.let { out += it }
        return out
    }

    // ───────── Numero di telefono nei furti di dati (come nella versione desktop) ─────────

    private const val K_LEAKCHECK = "leakcheck_key"

    fun leakCheckKey(ctx: Context): String =
        ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE).getString(K_LEAKCHECK, "").orEmpty()

    fun setLeakCheckKey(ctx: Context, key: String) =
        ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE).edit().putString(K_LEAKCHECK, key.trim()).apply()

    /** "+39 333 123 4567" → "393331234567" (prefisso internazionale + numero, solo cifre). */
    fun phoneDigits(input: String, home: String): String? {
        val i = PhoneCheck.parse(input, home) ?: return null
        val d = i.display.filter { it.isDigit() }
        return d.takeIf { i.display.startsWith("+") && d.length in 8..15 }
    }

    /** Consigli per proteggere il numero di telefono. */
    private fun phoneTips(ctx: Context) = listOf(
        ctx.getString(R.string.leak_phone_a_simswap), ctx.getString(R.string.leak_phone_a_sms2fa), ctx.getString(R.string.leak_phone_a_smishing),
        ctx.getString(R.string.leak_phone_a_social), ctx.getString(R.string.leak_phone_a_spam),
    )

    fun checkPhone(ctx: Context, input: String): List<Finding> {
        val home = PhoneCheck.homeRegion(ctx)
        val number = phoneDigits(input, home) ?: return listOf(Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_phone_invalid)))
        val out = mutableListOf<Finding>()
        val key = leakCheckKey(ctx)
        if (key.isBlank()) {
            out += Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_phone_nokey_title), ctx.getString(R.string.leak_phone_nokey_detail),
                listOf(ctx.getString(R.string.leak_phone_nokey_a1), ctx.getString(R.string.leak_phone_nokey_a2)))
            out += Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_phone_tips_title), "", phoneTips(ctx))
        } else {
            out += phoneLeaks(ctx, number, key)
        }
        // Numeri italiani: il Registro pubblico delle opposizioni blocca le telefonate commerciali.
        if (number.startsWith("39")) {
            out += Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_phone_rpo_title), ctx.getString(R.string.leak_phone_rpo_detail),
                listOf(ctx.getString(R.string.leak_phone_rpo_a1), ctx.getString(R.string.leak_phone_rpo_a2)))
        }
        return out
    }

    private fun phoneLeaks(ctx: Context, number: String, key: String): Finding {
        val shown = "+$number"
        val r = Http.get("https://leakcheck.io/api/v2/query/$number?type=phone", mapOf("X-API-Key" to key, "Accept" to "application/json"))
            ?: return Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_down))
        val j = runCatching { JSONObject(r.body) }.getOrNull() ?: JSONObject()
        val err = j.optString("error").lowercase()
        if (r.code == 401 || r.code == 403 || err.contains("key")) {
            return Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_phone_badkey), j.optString("error"))
        }
        if (r.code == 429 || err.contains("limit")) return Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_ratelimit))
        if (err.contains("not found") || (j.has("found") && j.optInt("found") == 0)) {
            return Finding(Area.IDENTITY, Severity.OK, ctx.getString(R.string.leak_phone_clean), ctx.getString(R.string.leak_phone_clean_detail, shown),
                listOf(ctx.getString(R.string.leak_phone_a_sms2fa)))
        }
        if (!j.optBoolean("success")) return Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_down))
        val arr = j.optJSONArray("result") ?: JSONArray()
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val src = o.optJSONObject("source")
            val fields = o.optJSONArray("fields")?.let { f -> (0 until f.length()).map { f.optString(it) } }.orEmpty()
            Triple(src?.optString("name", "?") ?: "?", src?.optString("breach_date").orEmpty(), fields)
        }
        val breaches = merge(listOf(list.map { Breach(it.first, it.second) }))
        val password = list.any { t -> t.third.any { it.contains("password", true) } }
        val advice = phoneTips(ctx).toMutableList()
        if (password) advice.add(0, ctx.getString(R.string.leak_phone_pw_reuse))
        return Finding(
            Area.IDENTITY, if (password) Severity.CRITICAL else Severity.WARNING,
            ctx.getString(R.string.leak_phone_found, shown, breaches.size),
            bullets(breaches.map { if (it.date.isBlank()) it.name else "${it.name} (${it.date})" }, 30),
            advice,
        )
    }

    // ───────── Verifica in due passaggi per i servizi coinvolti (2fa.directory, open source) ─────────

    /** "www.LinkedIn.com" → "linkedin". */
    fun baseName(s: String): String {
        val t = s.trim().lowercase().removePrefix("www.")
        val dot = t.lastIndexOf('.')
        if (dot > 0) {
            val tld = t.substring(dot + 1)
            if (tld.length in 2..6 && tld.all { it in 'a'..'z' }) return t.substring(0, dot)
        }
        return t
    }

    /** Per ogni servizio coinvolto che offre la verifica in due passaggi: nome e link alla guida. */
    fun match2fa(names: List<String>, directory: JSONArray): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        for (name in names) {
            val key = baseName(name)
            if (key.length < 3) continue
            for (i in 0 until directory.length()) {
                val e = directory.optJSONArray(i) ?: continue
                val n = e.optString(0)
                val d = e.optJSONObject(1) ?: continue
                val domains = mutableListOf<String>()
                d.optString("domain").takeIf { it.isNotEmpty() }?.let { domains += it }
                d.optJSONArray("additional-domains")?.let { a -> for (j in 0 until a.length()) domains += a.optString(j) }
                if (n.lowercase() != key && domains.none { baseName(it) == key }) continue
                val tfa = d.optJSONArray("tfa")
                if (tfa != null && tfa.length() > 0) {
                    val link = d.optString("documentation").ifEmpty { d.optString("domain").takeIf { it.isNotEmpty() }?.let { "https://$it" } ?: "" }
                    if (out.none { it.first == n }) out += n to link
                }
                break
            }
        }
        return out
    }

    private fun twoFactor(ctx: Context, breaches: List<Breach>): Finding? {
        val r = Http.get("https://api.2fa.directory/v3/all.json", timeoutMs = 20000)?.takeIf { it.code == 200 } ?: return null
        val dir = try { JSONArray(r.body) } catch (e: Exception) { return null }
        val hits = match2fa(breaches.map { it.name }, dir)
        if (hits.isEmpty()) return null
        return Finding(
            Area.IDENTITY, Severity.INFO,
            ctx.resources.getQuantityString(R.plurals.leak_tfa_title, hits.size, hits.size),
            ctx.getString(R.string.leak_tfa_detail) + "\n" + bullets(hits.map { (n, l) -> if (l.isEmpty()) n else "$n: $l" }, 30),
            listOf(ctx.getString(R.string.leak_tfa_a1)),
        )
    }

    fun sha1Hex(s: String): String = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02X".format(it) }

    /** Conteggio dalla risposta "SUFFISSO:NUMERO" di Have I Been Pwned. */
    fun pwnedCount(body: String, suffix: String): Long =
        body.lineSequence().map { it.trim().split(':') }.firstOrNull { it.size == 2 && it[0].equals(suffix, ignoreCase = true) }?.get(1)?.trim()?.toLongOrNull() ?: 0

    /** Robustezza stimata in bit (lunghezza × varietà di caratteri), solo sul telefono. */
    fun strengthBits(pw: String): Int {
        var pool = 0
        if (pw.any { it.isLowerCase() }) pool += 26
        if (pw.any { it.isUpperCase() }) pool += 26
        if (pw.any { it.isDigit() }) pool += 10
        if (pw.any { !it.isLetterOrDigit() }) pool += 33
        return if (pool == 0) 0 else (pw.length * (Math.log(pool.toDouble()) / Math.log(2.0))).toInt()
    }

    fun checkPassword(ctx: Context, password: String): List<Finding> {
        if (password.isEmpty()) return emptyList()
        val out = mutableListOf<Finding>()
        // Robustezza stimata con zxcvbn (parole comuni, date, sequenze, tastiera).
        out += runCatching { PasswordStrength.finding(ctx, password) }.getOrElse {
            val bits = strengthBits(password)
            Finding(Area.IDENTITY, if (bits < 40) Severity.WARNING else Severity.INFO, ctx.getString(if (bits < 40) R.string.pw_weak else R.string.pw_medium), ctx.getString(R.string.pw_bits, bits))
        }
        // Solo i primi 5 caratteri dell'impronta SHA-1 escono dal telefono (k-anonimato).
        val hash = sha1Hex(password)
        val r = Http.get("https://api.pwnedpasswords.com/range/${hash.take(5)}", mapOf("Add-Padding" to "true"))
        if (r == null || r.code != 200) {
            out += Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_down))
            return out
        }
        val count = pwnedCount(r.body, hash.drop(5))
        out += if (count == 0L) {
            Finding(Area.IDENTITY, Severity.OK, ctx.getString(R.string.pw_clean), ctx.getString(R.string.pw_clean_detail))
        } else {
            Finding(Area.IDENTITY, Severity.CRITICAL, ctx.getString(R.string.pw_pwned, count), ctx.getString(R.string.pw_pwned_detail), listOf(ctx.getString(R.string.pw_pwned_a1), ctx.getString(R.string.leak_email_a3)))
        }
        return out
    }
}
