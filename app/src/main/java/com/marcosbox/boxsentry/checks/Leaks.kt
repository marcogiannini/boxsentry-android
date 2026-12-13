package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R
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

    fun checkEmail(ctx: Context, input: String): List<Finding> {
        val email = input.trim().lowercase()
        val a = xposedOrNot(email)
        val b = leakCheck(email)
        if (a == null && b == null) return listOf(Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.leak_down)))
        val all = merge(listOfNotNull(a, b))
        if (all.isEmpty()) return listOf(Finding(Area.IDENTITY, Severity.OK, ctx.getString(R.string.leak_email_clean), ctx.getString(R.string.leak_email_clean_detail)))
        return listOf(
            Finding(
                Area.IDENTITY, Severity.WARNING,
                ctx.resources.getQuantityString(R.plurals.leak_email_found, all.size, all.size),
                bullets(all.map { if (it.date.isBlank()) it.name else "${it.name} (${it.date})" }, 30),
                listOf(ctx.getString(R.string.leak_email_a1), ctx.getString(R.string.leak_email_a2), ctx.getString(R.string.leak_email_a3)),
            ),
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
        val bits = strengthBits(password)
        out += when {
            bits < 40 -> Finding(Area.IDENTITY, Severity.WARNING, ctx.getString(R.string.pw_weak), ctx.getString(R.string.pw_bits, bits), listOf(ctx.getString(R.string.pw_a_long)))
            bits < 60 -> Finding(Area.IDENTITY, Severity.INFO, ctx.getString(R.string.pw_medium), ctx.getString(R.string.pw_bits, bits), listOf(ctx.getString(R.string.pw_a_long)))
            else -> Finding(Area.IDENTITY, Severity.OK, ctx.getString(R.string.pw_strong), ctx.getString(R.string.pw_bits, bits))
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
