package com.marcosbox.boxsentry.checks

import java.security.SecureRandom

/** Generatore di password e passphrase (tutto sul telefono). */
object PassGen {
    private val rnd = SecureRandom()
    private const val LOWER = "abcdefghijkmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!#$%&*+-=?@_~"

    private fun charset(symbols: Boolean) = LOWER + UPPER + DIGITS + if (symbols) SYMBOLS else ""

    fun password(len: Int, symbols: Boolean): String {
        val set = charset(symbols)
        while (true) {
            val p = buildString { repeat(len) { append(set[rnd.nextInt(set.length)]) } }
            fun has(g: String) = p.any { it in g }
            if (has(LOWER) && has(UPPER) && has(DIGITS) && (!symbols || has(SYMBOLS))) return p
        }
    }

    /** Passphrase dalla lista EFF (7776 parole inglesi), con maiuscola iniziale e una cifra. */
    fun passphrase(words: List<String>, count: Int, sep: String = "-"): String {
        val picked = List(count) { words[rnd.nextInt(words.size)] }.toMutableList()
        picked[0] = picked[0].replaceFirstChar { it.uppercase() }
        return picked.joinToString(sep) + sep + rnd.nextInt(10)
    }

    fun passwordBits(len: Int, symbols: Boolean) = len * log2(charset(symbols).length.toDouble())
    fun passphraseBits(count: Int, listSize: Int) = count * log2(listSize.toDouble()) + log2(10.0)

    private fun log2(x: Double) = Math.log(x) / Math.log(2.0)
}
