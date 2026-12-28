package com.marcosbox.boxsentry.checks

/** Gravità di un risultato, come nella versione desktop. */
enum class Severity { OK, INFO, WARNING, CRITICAL }

/** Area del controllo. */
enum class Area { DEVICE, NETWORK, APPS, IDENTITY, TOOLS }

data class Finding(
    val area: Area,
    val severity: Severity,
    val title: String,
    val detail: String = "",
    val advice: List<String> = emptyList(),
    /** Nome fisso del controllo: il titolo cambia con la lingua e con i numeri che contiene. */
    val id: String = "",
    /** Che cosa riguarda (pacchetti delle app, certificati…): serve a capire se c'è davvero qualcosa di nuovo. */
    val subjects: List<String> = emptyList(),
)

/** Punteggio 0–100: −15 per ogni problema grave, −5 per ogni problema da sistemare. */
fun score(findings: List<Finding>): Int {
    val penalty = findings.sumOf {
        when (it.severity) {
            Severity.CRITICAL -> 15
            Severity.WARNING -> 5
            else -> 0
        }.toInt()
    }
    return (100 - penalty).coerceAtLeast(0)
}

/** Elenco puntato per i dettagli. */
fun bullets(items: List<String>, max: Int = 20): String {
    val shown = items.take(max).joinToString("\n") { "• $it" }
    return if (items.size > max) "$shown\n• … (+${items.size - max})" else shown
}
