package com.marcosbox.boxsentry.checks

import android.content.Context
import com.marcosbox.boxsentry.R

/**
 * Che cosa è cambiato tra le app dall'ultimo controllo completo: app nuove e app che hanno ottenuto
 * permessi delicati. L'elenco resta nella memoria privata dell'app e non esce dal telefono.
 */
object Changes {
    enum class Power(val label: Int) {
        ACCESS(R.string.pow_access), ADMIN(R.string.pow_admin), NOTIF(R.string.pow_notif), SMS(R.string.pow_sms),
        KEYBOARD(R.string.pow_keyboard), OVERLAY(R.string.pow_overlay), INSTALL(R.string.pow_install),
        MICROPHONE(R.string.sens_mic), CAMERA(R.string.sens_cam), LOCATION(R.string.sens_loc),
    }

    /** Un'app come era al momento del controllo. */
    data class Snap(val installed: Long, val powers: Set<Power>)

    /** App nuova o cambiata; [powers] sono i permessi delicati (solo quelli nuovi, se l'app c'era già). */
    data class App(val pkg: String, val label: String, val outside: Boolean, val powers: List<Power>)

    data class Result(val since: Long, val added: List<App>, val gained: List<App>)

    private const val K_APPS = "changes_apps"
    private const val K_TIME = "changes_time"

    fun encode(snap: Map<String, Snap>): Set<String> =
        snap.map { (pkg, s) -> "$pkg|${s.installed}|${s.powers.joinToString(",") { it.name }}" }.toSet()

    fun decode(set: Set<String>): Map<String, Snap> = set.mapNotNull { line ->
        val p = line.split('|')
        val time = p.getOrNull(1)?.toLongOrNull()
        if (p.size != 3 || time == null) null
        else p[0] to Snap(time, p[2].split(',').mapNotNull { n -> Power.values().firstOrNull { it.name == n } }.toSet())
    }.toMap()

    /** App nuove (o reinstallate) e permessi ottenuti dalle app che c'erano già. */
    fun diff(before: Map<String, Snap>, now: Map<String, Snap>): Pair<Set<String>, Map<String, Set<Power>>> {
        val added = now.filter { (pkg, s) -> before[pkg]?.installed != s.installed }.keys
        val gained = now.filterKeys { it !in added }
            .mapValues { (pkg, s) -> s.powers - before.getValue(pkg).powers }
            .filterValues { it.isNotEmpty() }
        return added to gained
    }

    private fun snapshot(scan: AppScan): Map<String, Snap> = scan.user.associate { p ->
        val pkg = p.packageName
        val powers = mutableSetOf<Power>()
        if (pkg in scan.access) powers += Power.ACCESS
        if (pkg in scan.admins) powers += Power.ADMIN
        if (pkg in scan.listeners) powers += Power.NOTIF
        if (pkg in scan.sms) powers += Power.SMS
        if (pkg in scan.keyboards) powers += Power.KEYBOARD
        if (pkg in scan.overlays) powers += Power.OVERLAY
        if (pkg in scan.installers) powers += Power.INSTALL
        val kinds = Sensitive.kinds(scan.granted(p))
        if (Sensitive.Kind.MICROPHONE in kinds) powers += Power.MICROPHONE
        if (Sensitive.Kind.CAMERA in kinds) powers += Power.CAMERA
        if (Sensitive.Kind.LOCATION in kinds || Sensitive.Kind.LOCATION_ALWAYS in kinds) powers += Power.LOCATION
        pkg to Snap(p.firstInstallTime, powers)
    }

    /** Confronta con il controllo precedente e salva la situazione di adesso. Null al primo controllo. */
    fun update(ctx: Context, scan: AppScan): Result? {
        val now = snapshot(scan)
        if (now.isEmpty()) return null
        val p = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)
        val before = p.getStringSet(K_APPS, null)?.let { decode(it) }
        val since = p.getLong(K_TIME, 0)
        p.edit().putStringSet(K_APPS, encode(now)).putLong(K_TIME, System.currentTimeMillis()).apply()
        if (before == null) return null
        val (added, gained) = diff(before, now)
        fun app(pkg: String, powers: Set<Power>) = App(pkg, scan.label(pkg), scan.sideloaded(pkg), powers.sorted())
        return Result(
            since,
            added.map { app(it, now.getValue(it).powers) }.sortedBy { it.label.lowercase() },
            gained.map { (pkg, powers) -> app(pkg, powers) }.sortedBy { it.label.lowercase() },
        )
    }
}
