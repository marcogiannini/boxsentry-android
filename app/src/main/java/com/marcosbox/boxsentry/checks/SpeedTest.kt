package com.marcosbox.boxsentry.checks

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Test di velocità con i server di Cloudflare (speed.cloudflare.com), come nella versione desktop:
 * latenza e jitter, download e upload con più connessioni in parallelo.
 */
object SpeedTest {
    private const val BASE = "https://speed.cloudflare.com"
    private const val AGENT = "BoxSentry-Android (+https://github.com/marcogiannini/boxsentry-android)"
    private const val DOWN_SECS = 8
    private const val UP_SECS = 6
    private const val STREAMS = 4

    enum class Phase { PING, DOWNLOAD, UPLOAD }

    data class Result(val pingMs: Double, val jitterMs: Double, val downMbps: Double, val upMbps: Double, val server: String?)

    /** Mediana e jitter (media delle differenze tra misure consecutive). */
    fun medianJitter(samples: List<Double>): Pair<Double, Double> {
        if (samples.isEmpty()) return 0.0 to 0.0
        val s = samples.sorted()
        val median = if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
        val jitter = if (samples.size > 1) samples.zipWithNext { a, b -> Math.abs(b - a) }.sum() / (samples.size - 1) else 0.0
        return median to jitter
    }

    fun mbps(bytes: Long, secs: Double) = if (secs <= 0) 0.0 else bytes * 8.0 / secs / 1_000_000.0

    private fun open(url: String, timeout: Int = 15000): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeout
        c.readTimeout = timeout
        c.setRequestProperty("User-Agent", AGENT)
        return c
    }

    private fun server(): String? = try {
        val c = open("$BASE/meta", 8000)
        val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        c.disconnect()
        val city = j.optString("city").ifEmpty { null }
        val colo = j.optString("colo").ifEmpty { null }
        when {
            city != null && colo != null -> "$city ($colo)"
            else -> city ?: colo
        }
    } catch (e: Exception) {
        null
    }

    /** Misura per [secs] secondi con [STREAMS] connessioni; il primo secondo non conta (avvio). */
    private fun measure(secs: Int, worker: (stop: AtomicBoolean, count: (Long) -> Unit) -> Unit): Double {
        val stop = AtomicBoolean(false)
        val warm = AtomicBoolean(false)
        val bytes = AtomicLong(0)
        val threads = (0 until STREAMS).map {
            Thread {
                try {
                    worker(stop) { n -> if (warm.get() && !stop.get()) bytes.addAndGet(n) }
                } catch (e: Exception) {
                    // Una connessione che cade non ferma le altre.
                }
            }.apply { isDaemon = true; start() }
        }
        Thread.sleep(1000)
        warm.set(true)
        val window = (secs - 1).coerceAtLeast(1)
        Thread.sleep(window * 1000L)
        stop.set(true)
        threads.forEach { it.join(3000) }
        return mbps(bytes.get(), window.toDouble())
    }

    /** `null` se la rete non risponde. */
    fun run(progress: (Phase) -> Unit): Result? {
        val srv = server()
        progress(Phase.PING)
        val samples = mutableListOf<Double>()
        for (i in 0 until 11) {
            val t = System.nanoTime()
            val ok = try {
                val c = open("$BASE/__down?bytes=0", 8000)
                c.inputStream.use { it.readBytes() }
                c.disconnect()
                true
            } catch (e: Exception) {
                false
            }
            if (ok && i > 0) samples += (System.nanoTime() - t) / 1_000_000.0
        }
        if (samples.isEmpty()) return null
        val (ping, jitter) = medianJitter(samples)

        progress(Phase.DOWNLOAD)
        val down = measure(DOWN_SECS) { stop, count ->
            val buf = ByteArray(64 * 1024)
            while (!stop.get()) {
                val c = open("$BASE/__down?bytes=25000000")
                c.inputStream.use { input ->
                    while (!stop.get()) {
                        val n = input.read(buf)
                        if (n < 0) break
                        count(n.toLong())
                    }
                }
                c.disconnect()
            }
        }

        progress(Phase.UPLOAD)
        val body = ByteArray(1_000_000)
        val up = measure(UP_SECS) { stop, count ->
            while (!stop.get()) {
                val c = open("$BASE/__up")
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/octet-stream")
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { out ->
                    var off = 0
                    while (off < body.size && !stop.get()) {
                        val n = minOf(64 * 1024, body.size - off)
                        out.write(body, off, n)
                        count(n.toLong())
                        off += n
                    }
                }
                if (stop.get()) {
                    c.disconnect()
                    break
                }
                c.responseCode
                c.disconnect()
            }
        }
        if (down <= 0) return null
        return Result(ping, jitter, down, up, srv)
    }
}
