package com.marcosbox.boxsentry.checks

import android.content.Context

/**
 * Numeri e prefissi che l'utente ha scelto di bloccare. Si salva il minimo: solo il numero o il prefisso,
 * nella memoria privata dell'app. Niente date, note o registro delle chiamate; niente rete, e la lista
 * non compare nel report.
 */
object CallList {

    /** Numero intero ("+390212345678") o inizio dei numeri da bloccare ("+3902123"). */
    data class Rule(val value: String, val prefix: Boolean)

    /** [tooShort]: bloccherebbe un Paese intero o troppi numeri. [wide]: valido, ma molto ampio. */
    data class Prefix(val value: String, val tooShort: Boolean, val wide: Boolean)

    private const val K = "call_list"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    fun encode(rules: List<Rule>): Set<String> = rules.map { (if (it.prefix) "p|" else "n|") + it.value }.toSet()

    fun decode(set: Set<String>): List<Rule> = set.mapNotNull { s ->
        val v = s.drop(2)
        when {
            !Regex("\\+?\\d+").matches(v) -> null
            s.startsWith("p|") -> Rule(v, true)
            s.startsWith("n|") -> Rule(v, false)
            else -> null
        }
    }.sortedWith(compareBy({ !it.prefix }, { it.value }))

    fun all(ctx: Context): List<Rule> = decode(prefs(ctx).getStringSet(K, emptySet()).orEmpty().toSet())

    private fun save(ctx: Context, rules: List<Rule>) = prefs(ctx).edit().putStringSet(K, encode(rules)).apply()

    fun add(ctx: Context, rule: Rule) = save(ctx, all(ctx) + rule)
    fun remove(ctx: Context, rule: Rule) = save(ctx, all(ctx) - rule)
    fun clear(ctx: Context) = prefs(ctx).edit().remove(K).apply()

    /** Numero nella forma usata per il confronto, null se non è valido. */
    fun number(input: String, home: String): String? = PhoneCheck.parse(input, home)?.display

    /** Prefisso nella forma usata per il confronto, null se non contiene un prefisso. */
    fun prefix(input: String, home: String): Prefix? {
        val v = PhoneCheck.prefix(input, home) ?: return null
        val code = PhoneCheck.homeCode(home)
        // Cifre dopo il prefisso del Paese, per i numeri nazionali.
        val national = if (code.isNotEmpty() && v.startsWith("+$code")) v.length - 1 - code.length else null
        val digits = v.removePrefix("+").length
        // «+39» da solo bloccherebbe tutte le chiamate italiane; «+44» o «+216» un altro Paese: si può, ma è ampio.
        val tooShort = if (national != null) national < 2 else digits < 2
        return Prefix(v, tooShort, wide = if (national != null) national < 5 else digits < 6)
    }

    /** Regola che corrisponde al numero (già normalizzato), prima i numeri interi. */
    fun match(normalized: String, rules: List<Rule>): Rule? =
        rules.firstOrNull { !it.prefix && it.value == normalized } ?: rules.firstOrNull { it.prefix && normalized.startsWith(it.value) }
}
