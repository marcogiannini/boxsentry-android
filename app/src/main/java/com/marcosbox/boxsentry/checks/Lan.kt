package com.marcosbox.boxsentry.checks

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.marcosbox.boxsentry.R
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URI
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * La rete Wi-Fi di casa, come nella versione desktop: porte aperte in automatico sul router (UPnP)
 * e telecamere che si annunciano nella rete (ONVIF). Tutto resta nella rete locale.
 *
 * Le richieste HTTP al router usano un socket semplice: le app Android non possono usare HTTP
 * in chiaro con le librerie standard, e così le altre connessioni dell'app restano solo HTTPS.
 */
object Lan {

    data class Mapping(val external: Int, val protocol: String, val client: String, val internalPort: Int, val description: String)

    data class Camera(val ip: String, val info: String)

    /** Porte tipiche di telecamere e videoregistratori. */
    val CAMERA_PORTS = mapOf(554 to "RTSP", 8554 to "RTSP", 37777 to "Dahua", 34567 to "Xiongmai/XMEye", 8000 to "Hikvision SDK", 9000 to "DVR/NVR")

    private const val SSDP = "239.255.255.250"

    // ───────── HTTP minimo sulla rete locale ─────────

    data class Response(val code: Int, val body: String)

    private fun readAll(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (out.size() < 512 * 1024) {
            val n = try { input.read(buf) } catch (e: SocketTimeoutException) { -1 }
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    /** Toglie la codifica «chunked» dal corpo di una risposta HTTP/1.1. */
    fun dechunk(body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < body.size) {
            var eol = i
            while (eol + 1 < body.size && !(body[eol] == '\r'.code.toByte() && body[eol + 1] == '\n'.code.toByte())) eol++
            if (eol + 1 >= body.size) break
            val size = String(body, i, eol - i).substringBefore(';').trim().toIntOrNull(16) ?: break
            if (size == 0) break
            val start = eol + 2
            if (start + size > body.size) {
                out.write(body, start, body.size - start)
                break
            }
            out.write(body, start, size)
            i = start + size + 2
        }
        return out.toByteArray()
    }

    fun parseResponse(raw: ByteArray): Response? {
        val text = String(raw, Charsets.ISO_8859_1)
        val headEnd = text.indexOf("\r\n\r\n").takeIf { it >= 0 } ?: return null
        val head = text.substring(0, headEnd)
        val code = head.lineSequence().first().split(' ').getOrNull(1)?.toIntOrNull() ?: return null
        var body = raw.copyOfRange(headEnd + 4, raw.size)
        if (head.lines().any { it.lowercase().startsWith("transfer-encoding:") && it.lowercase().contains("chunked") }) body = dechunk(body)
        return Response(code, String(body, Charsets.UTF_8))
    }

    private fun http(network: Network?, url: String, method: String = "GET", headers: Map<String, String> = emptyMap(), body: String? = null): Response? = try {
        val u = URI(url)
        val host = u.host ?: return null
        val port = if (u.port > 0) u.port else 80
        val path = (u.rawPath?.ifEmpty { "/" } ?: "/") + (u.rawQuery?.let { "?$it" } ?: "")
        val s: Socket = network?.socketFactory?.createSocket() ?: Socket()
        s.use { sock ->
            sock.soTimeout = 4000
            sock.connect(InetSocketAddress(host, port), 3000)
            val bytes = body?.toByteArray(Charsets.UTF_8)
            val req = StringBuilder("$method $path HTTP/1.1\r\nHost: $host:$port\r\nConnection: close\r\nUser-Agent: BoxSentry-Android\r\n")
            headers.forEach { (k, v) -> req.append("$k: $v\r\n") }
            if (bytes != null) req.append("Content-Length: ${bytes.size}\r\n")
            req.append("\r\n")
            val out = sock.getOutputStream()
            out.write(req.toString().toByteArray(Charsets.ISO_8859_1))
            if (bytes != null) out.write(bytes)
            out.flush()
            parseResponse(readAll(sock.getInputStream()))
        }
    } catch (e: Exception) {
        null
    }

    // ───────── UPnP ─────────

    /** Indirizzi «LOCATION» delle risposte SSDP. */
    fun locations(responses: List<String>): List<String> = responses.mapNotNull { r ->
        r.lineSequence().firstOrNull { it.lowercase().startsWith("location:") }?.substringAfter(':')?.trim()
    }.distinct()

    data class Service(val type: String, val controlUrl: String)

    /** Servizio WANIPConnection o WANPPPConnection dalla descrizione del router. */
    fun wanService(xml: String, location: String): Service? {
        val base = Regex("<URLBase>\\s*([^<]+?)\\s*</URLBase>", RegexOption.IGNORE_CASE).find(xml)?.groupValues?.get(1) ?: location
        for (m in Regex("<service>(.*?)</service>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).findAll(xml)) {
            val block = m.groupValues[1]
            val type = Regex("<serviceType>\\s*([^<]+?)\\s*</serviceType>", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(1) ?: continue
            if (!type.contains("WANIPConnection") && !type.contains("WANPPPConnection")) continue
            val ctl = Regex("<controlURL>\\s*([^<]+?)\\s*</controlURL>", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(1) ?: continue
            val url = try { URI(base).resolve(ctl).toString() } catch (e: Exception) { continue }
            return Service(type, url)
        }
        return null
    }

    private fun xmlValue(xml: String, tag: String) = Regex("<(?:\\w+:)?$tag>\\s*([^<]*?)\\s*</(?:\\w+:)?$tag>").find(xml)?.groupValues?.get(1)

    fun parseMapping(xml: String): Mapping? {
        val ext = xmlValue(xml, "NewExternalPort")?.toIntOrNull() ?: return null
        return Mapping(
            ext,
            xmlValue(xml, "NewProtocol").orEmpty(),
            xmlValue(xml, "NewInternalClient").orEmpty(),
            xmlValue(xml, "NewInternalPort")?.toIntOrNull() ?: 0,
            xmlValue(xml, "NewPortMappingDescription").orEmpty(),
        )
    }

    private fun ssdpSearch(network: Network?): List<String> {
        val responses = mutableListOf<String>()
        try {
            DatagramSocket().use { sock ->
                network?.bindSocket(sock)
                sock.soTimeout = 700
                val group = InetAddress.getByName(SSDP)
                for (st in listOf("urn:schemas-upnp-org:device:InternetGatewayDevice:1", "urn:schemas-upnp-org:device:InternetGatewayDevice:2", "urn:schemas-upnp-org:service:WANIPConnection:1")) {
                    val msg = "M-SEARCH * HTTP/1.1\r\nHOST: $SSDP:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: $st\r\n\r\n".toByteArray()
                    sock.send(DatagramPacket(msg, msg.size, group, 1900))
                }
                val buf = ByteArray(4096)
                val end = System.currentTimeMillis() + 3000
                while (System.currentTimeMillis() < end) {
                    val p = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(p)
                        responses += String(p.data, 0, p.length, Charsets.ISO_8859_1)
                    } catch (e: SocketTimeoutException) {
                        // Si continua ad ascoltare fino alla scadenza.
                    }
                }
            }
        } catch (e: Exception) {
            // Rete senza multicast: nessuna risposta.
        }
        return responses
    }

    /** `null` = nessun router con UPnP trovato; altrimenti le porte aperte in automatico. */
    private fun upnp(network: Network?): List<Mapping>? {
        for (loc in locations(ssdpSearch(network))) {
            val desc = http(network, loc)?.takeIf { it.code == 200 }?.body ?: continue
            val svc = wanService(desc, loc) ?: continue
            val list = mutableListOf<Mapping>()
            for (i in 0 until 64) {
                val body = "<?xml version=\"1.0\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
                    "<s:Body><u:GetGenericPortMappingEntry xmlns:u=\"${svc.type}\"><NewPortMappingIndex>$i</NewPortMappingIndex></u:GetGenericPortMappingEntry></s:Body></s:Envelope>"
                val r = http(network, svc.controlUrl, "POST", mapOf("Content-Type" to "text/xml; charset=\"utf-8\"", "SOAPAction" to "\"${svc.type}#GetGenericPortMappingEntry\""), body) ?: break
                if (r.code != 200) break
                list += parseMapping(r.body) ?: break
            }
            return list
        }
        return null
    }

    // ───────── ONVIF ─────────

    /** Nome, modello e produttore dagli «scopes» ONVIF. */
    fun onvifInfo(xml: String): String {
        val parts = mutableListOf<String>()
        for (key in listOf("name/", "hardware/", "mfr/")) {
            val marker = "onvif://www.onvif.org/$key"
            val pos = xml.indexOf(marker)
            if (pos < 0) continue
            val rest = xml.substring(pos + marker.length)
            val end = rest.indexOfFirst { it == ' ' || it == '<' }.let { if (it < 0) rest.length else it }
            val v = rest.substring(0, end).replace("%20", " ")
            if (v.isNotEmpty() && v !in parts) parts += v
        }
        return parts.joinToString(" · ")
    }

    private fun cameras(network: Network?): List<Camera> {
        val out = mutableListOf<Camera>()
        try {
            DatagramSocket().use { sock ->
                network?.bindSocket(sock)
                sock.soTimeout = 500
                val id = java.util.UUID.randomUUID()
                val probe = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><e:Envelope xmlns:e=\"http://www.w3.org/2003/05/soap-envelope\" xmlns:w=\"http://schemas.xmlsoap.org/ws/2004/08/addressing\" " +
                    "xmlns:d=\"http://schemas.xmlsoap.org/ws/2005/04/discovery\" xmlns:dn=\"http://www.onvif.org/ver10/network/wsdl\"><e:Header><w:MessageID>uuid:$id</w:MessageID>" +
                    "<w:To e:mustUnderstand=\"true\">urn:schemas-xmlsoap-org:ws:2005:04:discovery</w:To><w:Action e:mustUnderstand=\"true\">http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</w:Action></e:Header>" +
                    "<e:Body><d:Probe><d:Types>dn:NetworkVideoTransmitter</d:Types></d:Probe></e:Body></e:Envelope>"
                val bytes = probe.toByteArray()
                sock.send(DatagramPacket(bytes, bytes.size, InetAddress.getByName(SSDP), 3702))
                val buf = ByteArray(16384)
                val end = System.currentTimeMillis() + 3000
                while (System.currentTimeMillis() < end) {
                    val p = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(p)
                        val xml = String(p.data, 0, p.length, Charsets.UTF_8)
                        val ip = p.address.hostAddress ?: continue
                        if (xml.contains("ProbeMatch") && out.none { it.ip == ip }) out += Camera(ip, onvifInfo(xml))
                    } catch (e: SocketTimeoutException) {
                        // Si continua ad ascoltare fino alla scadenza.
                    }
                }
            }
        } catch (e: Exception) {
            // Rete senza multicast.
        }
        return out
    }

    // ───────── Risultati ─────────

    private fun line(m: Mapping) = "${m.external}/${m.protocol} → ${m.client}:${m.internalPort}" + if (m.description.isNotBlank()) " (${m.description})" else ""

    /** Controlli della rete di casa: solo in Wi-Fi. */
    fun check(ctx: Context): List<Finding> {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return emptyList()
        val network = cm.activeNetwork ?: return emptyList()
        val caps = cm.getNetworkCapabilities(network) ?: return emptyList()
        if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return emptyList()

        val pool = Executors.newFixedThreadPool(2)
        val fu = pool.submit(Callable { upnp(network) })
        val fc = pool.submit(Callable { cameras(network) })
        val mappings = runCatching { fu.get(60, TimeUnit.SECONDS) }.getOrNull()
        val cams = runCatching { fc.get(15, TimeUnit.SECONDS) }.getOrDefault(emptyList())
        pool.shutdownNow()

        val out = mutableListOf<Finding>()
        if (mappings == null) {
            out += Finding(Area.NETWORK, Severity.OK, ctx.getString(R.string.lan_upnp_off), ctx.getString(R.string.lan_upnp_off_detail))
        } else {
            val camIps = cams.map { it.ip }.toSet()
            val exposed = mappings.filter { it.client in camIps || it.internalPort in CAMERA_PORTS }
            if (exposed.isNotEmpty()) {
                out += Finding(
                    Area.NETWORK, Severity.CRITICAL, ctx.getString(R.string.lan_upnp_cam), bullets(exposed.map { line(it) }),
                    listOf(ctx.getString(R.string.lan_upnp_cam_a1), ctx.getString(R.string.lan_upnp_cam_a2), ctx.getString(R.string.lan_upnp_cam_a3)),
                )
            }
            out += Finding(
                Area.NETWORK, Severity.WARNING, ctx.getString(R.string.lan_upnp_on),
                if (mappings.isEmpty()) ctx.getString(R.string.lan_upnp_none) else ctx.getString(R.string.lan_upnp_list) + "\n" + bullets(mappings.map { line(it) }),
                listOf(ctx.getString(R.string.lan_upnp_a1), ctx.getString(R.string.lan_upnp_a2)),
            )
        }
        out += if (cams.isEmpty()) {
            Finding(Area.NETWORK, Severity.INFO, ctx.getString(R.string.lan_cam_none), ctx.getString(R.string.lan_cam_none_detail))
        } else {
            Finding(
                Area.NETWORK, Severity.INFO, ctx.resources.getQuantityString(R.plurals.lan_cam_found, cams.size, cams.size),
                bullets(cams.map { if (it.info.isBlank()) it.ip else "${it.ip} — ${it.info}" }),
                listOf(ctx.getString(R.string.lan_cam_a1), ctx.getString(R.string.lan_cam_a2), ctx.getString(R.string.lan_cam_a3)),
            )
        }
        return out
    }
}
