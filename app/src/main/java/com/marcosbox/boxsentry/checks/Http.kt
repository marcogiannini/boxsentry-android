package com.marcosbox.boxsentry.checks

import java.net.HttpURLConnection
import java.net.URL

/** Risposta HTTP minima: codice e testo. */
data class HttpResult(val code: Int, val body: String, val location: String? = null)

object Http {
    private const val AGENT = "BoxSentry-Android (+https://github.com/marcogiannini/boxsentry-android)"

    fun get(url: String, headers: Map<String, String> = emptyMap(), timeoutMs: Int = 15000, followRedirects: Boolean = true): HttpResult? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = followRedirects
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs
        c.setRequestProperty("User-Agent", AGENT)
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        val code = c.responseCode
        val stream = if (code >= 400) c.errorStream else c.inputStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        val loc = c.getHeaderField("Location")
        c.disconnect()
        HttpResult(code, body, loc)
    } catch (e: Exception) {
        null
    }
}
