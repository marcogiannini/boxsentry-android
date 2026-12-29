package com.marcosbox.boxsentry

import com.marcosbox.boxsentry.checks.DnsTest
import com.marcosbox.boxsentry.checks.AppChecks
import com.marcosbox.boxsentry.checks.Area
import com.marcosbox.boxsentry.checks.CallGuard
import com.marcosbox.boxsentry.checks.CallList
import com.marcosbox.boxsentry.checks.Changes
import com.marcosbox.boxsentry.checks.History
import com.marcosbox.boxsentry.checks.Sensitive
import com.marcosbox.boxsentry.checks.Protection
import com.marcosbox.boxsentry.checks.DeviceChecks
import com.marcosbox.boxsentry.checks.FileCheck
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.IbanCheck
import com.marcosbox.boxsentry.checks.Ignored
import com.marcosbox.boxsentry.checks.Leaks
import com.marcosbox.boxsentry.checks.LinkCheck
import com.marcosbox.boxsentry.checks.MessageCheck
import com.marcosbox.boxsentry.checks.MessageCheck.Signal
import com.marcosbox.boxsentry.checks.NetworkChecks
import com.marcosbox.boxsentry.checks.PassGen
import com.marcosbox.boxsentry.checks.PhoneCheck
import com.marcosbox.boxsentry.checks.QrCheck
import com.marcosbox.boxsentry.checks.Browsers
import com.marcosbox.boxsentry.checks.DomainCheck
import com.marcosbox.boxsentry.checks.Lan
import com.marcosbox.boxsentry.checks.Monitor
import com.marcosbox.boxsentry.checks.PasswordStrength
import com.marcosbox.boxsentry.checks.SenderCheck
import com.marcosbox.boxsentry.checks.SpeedTest
import com.marcosbox.boxsentry.checks.Trust
import com.marcosbox.boxsentry.checks.Updater
import com.marcosbox.boxsentry.checks.Severity
import com.marcosbox.boxsentry.checks.score
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.time.LocalDate

class ChecksTest {
    private fun f(s: Severity) = Finding(Area.DEVICE, s, "x")

    @Test fun scoreCountsPenalties() {
        assertEquals(100, score(listOf(f(Severity.OK), f(Severity.INFO))))
        assertEquals(80, score(listOf(f(Severity.CRITICAL), f(Severity.WARNING))))
        assertEquals(0, score(List(10) { f(Severity.CRITICAL) }))
    }

    @Test fun patchAge() {
        val today = LocalDate.of(2026, 12, 13)
        assertEquals(0L, DeviceChecks.patchAgeMonths("2026-12-01", today))
        assertEquals(14L, DeviceChecks.patchAgeMonths("2025-10-05", today))
        assertNull(DeviceChecks.patchAgeMonths("", today))
        assertEquals(Severity.OK, DeviceChecks.patchSeverity(2))
        assertEquals(Severity.WARNING, DeviceChecks.patchSeverity(6))
        assertEquals(Severity.CRITICAL, DeviceChecks.patchSeverity(13))
    }

    @Test fun dnsHijack() {
        val good = NetworkChecks.FIXED.map { it.second }
        assertFalse(NetworkChecks.hijacked(good))
        assertTrue(NetworkChecks.hijacked(listOf(listOf("10.0.0.1"), listOf("10.0.0.1"), listOf("10.0.0.1"))))
        assertFalse(NetworkChecks.hijacked(listOf(null, null, null)))
        // DNS filtrante che blocca gli altri servizi DNS con 0.0.0.0: non è un dirottamento.
        assertFalse(NetworkChecks.hijacked(listOf(listOf("0.0.0.0"), listOf("0.0.0.0"), listOf("9.9.9.9"))))
        assertFalse(NetworkChecks.hijacked(listOf(listOf("0.0.0.0"), listOf("127.0.0.1"), listOf("0.0.0.0"))))
    }

    @Test fun dnsTestVerdict() {
        val real = listOf("203.0.113.5")
        fun r(vararg got: List<String>?) = DnsTest.verdict(got.map { real to it })
        // Quasi tutti bloccati (nessuna risposta o 0.0.0.0): il DNS filtra.
        assertEquals(DnsTest.Verdict.FILTERS, r(null, null, listOf("0.0.0.0"), null, real).verdict)
        // Quasi tutti risolti come con un DNS non filtrato: non filtra.
        assertEquals(DnsTest.Verdict.NO_FILTER, r(real, real, real, real, null).verdict)
        // Pagina di blocco: stesso indirizzo per siti diversi.
        assertEquals(DnsTest.Verdict.FILTERS, r(listOf("146.112.61.106"), listOf("146.112.61.106"), listOf("146.112.61.106"), real).verdict)
        // Troppo pochi siti per decidere.
        assertEquals(DnsTest.Verdict.UNCLEAR, r(null, null).verdict)
    }

    @Test fun pwned() {
        val body = "0018A45C4D1DEF81644B54AB7F969B88D65:1\r\n1E4C9B93F3F0682250B6CF8331B7EE68FD8:3861493\r\n"
        assertEquals(3861493L, Leaks.pwnedCount(body, "1E4C9B93F3F0682250B6CF8331B7EE68FD8"))
        assertEquals(0L, Leaks.pwnedCount(body, "FFFF"))
        // SHA-1 di "password".
        assertEquals("5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8", Leaks.sha1Hex("password"))
        assertTrue(Leaks.validEmail("marco@example.com"))
        assertFalse(Leaks.validEmail("marco@"))
        assertTrue(Leaks.strengthBits("Correct-Horse-Battery-Staple-7") > Leaks.strengthBits("abc123"))
    }

    @Test fun mergeBreaches() {
        val m = Leaks.merge(listOf(listOf(Leaks.Breach("Canva", "2019")), listOf(Leaks.Breach("canva", ""), Leaks.Breach("Adobe", "2013"))))
        assertEquals(listOf("Canva", "Adobe"), m.map { it.name })
    }

    private fun a(u: String) = LinkCheck.analyze(LinkCheck.normalize(u)!!)

    @Test fun linkBrands() {
        assertEquals("poste", a("https://poste-italiane-verifica.com/login").brand)
        assertNull(a("https://www.poste.it/prodotti").brand)
        assertNull(a("https://areariservata.bancoposta.poste.it").brand)
        val typo = a("https://paypai.com/signin")
        assertEquals("paypal", typo.brand)
        assertTrue(typo.typo)
        assertNull(a("https://example.org").brand)
    }

    @Test fun linkSignals() {
        assertTrue(a("http://192.168.1.10/login").ipHost)
        assertTrue(a("https://www.poste.it@evil.example/").userinfo)
        assertEquals("evil.example", a("https://www.poste.it@evil.example/").host)
        assertTrue(a("http://example.com").http)
        assertTrue(a("https://bit.ly/abc").shortener)
        assertTrue(a("https://xn--pypal-4ve.com").punycode)
        assertTrue(a("https://раураl.com").punycode)
        assertEquals("bbc.co.uk", LinkCheck.registrable("www.news.bbc.co.uk"))
        assertEquals("example.com", LinkCheck.registrable("a.b.example.com"))
        assertEquals(1, LinkCheck.levenshtein("paypal", "paypai"))
    }

    @Test fun extractAndValidate() {
        assertEquals("https://bit.ly/x1", LinkCheck.extractUrl("Il tuo pacco è fermo: https://bit.ly/x1. Grazie"))
        assertEquals("www.example.com/a", LinkCheck.extractUrl("vai su www.example.com/a"))
        assertNull(LinkCheck.extractUrl("nessun link qui"))
        assertNotNull(LinkCheck.normalize("example.com"))
        assertNull(LinkCheck.normalize("ftp://example.com"))
        assertTrue(LinkCheck.listed("https://evil.example/x", "evil.example", emptyList(), setOf("evil.example")))
        assertFalse(LinkCheck.listed("https://good.example/", "good.example", listOf("https://evil.example/x"), emptySet()))
        assertEquals("example.com", URI("https://example.com").host)
    }

    @Test fun generator() {
        repeat(50) {
            val p = PassGen.password(16, true)
            assertEquals(16, p.length)
            assertTrue(p.any { it.isDigit() } && p.any { it.isUpperCase() } && p.any { it.isLowerCase() })
        }
        val words = listOf("alpha", "bravo", "charlie", "delta")
        val ph = PassGen.passphrase(words, 5)
        assertEquals(6, ph.split('-').size)
        assertTrue(ph[0].isUpperCase())
        assertTrue(PassGen.passphraseBits(6, 7776) > 77)
    }

    @Test fun shortenersAndWrappers() {
        val g = a("https://share.google/shXwEW57Ya94MOr")
        assertTrue(g.shortener)
        assertTrue(g.official)
        assertNull(g.brand)
        assertTrue(a("https://goo.gl/maps/abc").shortener)
        assertTrue(a("https://www.google.it/search?q=x").official)
        assertFalse(a("https://google-verifica.com").official)
        assertEquals("evil.example", LinkCheck.unwrap(URI("https://www.google.com/url?q=https%3A%2F%2Fevil.example%2Fx&sa=D"))?.host)
        assertEquals("evil.example", LinkCheck.unwrap(URI("https://l.facebook.com/l.php?u=https%3A%2F%2Fevil.example%2F&h=AT0"))?.host)
        assertNull(LinkCheck.unwrap(URI("https://www.google.com/search?q=ciao")))
        assertEquals("https://evil.example/a?b=1&c=2", LinkCheck.pageRedirect("<html><head><meta http-equiv=\"refresh\" content=\"0; url=https://evil.example/a?b=1&amp;c=2\"></head></html>"))
        assertEquals("https://evil.example/p", LinkCheck.pageRedirect("<script>window.location.replace(\"https:\\/\\/evil.example\\/p\");</script>"))
        assertNull(LinkCheck.pageRedirect("<html>niente</html>"))
    }

    // ───────── 0.2.0: nuovi strumenti ─────────

    @Test fun iban() {
        assertEquals(1, IbanCheck.mod97("IT60X0542811101000000123456"))
        assertTrue(IbanCheck.parse("IT60 X054 2811 1010 0000 0123 456")!!.valid)
        assertTrue(IbanCheck.parse("de89 3704 0044 0532 0130 00")!!.valid)
        assertTrue(IbanCheck.parse("IBAN: GB82 WEST 1234 5698 7654 32")!!.valid)
        val typo = IbanCheck.parse("IT61X0542811101000000123456")!!
        assertFalse(typo.checksumOk)
        assertFalse(IbanCheck.parse("IT60X054281110100000012345")!!.lengthOk)
        assertFalse(IbanCheck.parse("ZZ60X0542811101000000123456")!!.knownCountry)
        assertNull(IbanCheck.parse("ciao"))
        val it = IbanCheck.parse("IT60X0542811101000000123456")!!
        assertEquals("05428", it.abi)
        assertEquals("11101", it.cab)
        assertEquals("IT60 X054 2811 1010 0000 0123 456", IbanCheck.format(it.iban))
        assertEquals(
            listOf("IT60X0542811101000000123456"),
            IbanCheck.find("Fai il bonifico su IT60 X054 2811 1010 0000 0123 456 intestato a Mario Rossi"),
        )
        assertTrue(IbanCheck.find("IBAN IT61X0542811101000000123456 sbagliato").isEmpty())
    }

    @Test fun phone() {
        val it = PhoneCheck.parse("+39 899 123 456")!!
        assertEquals("IT", it.region)
        assertEquals(PhoneCheck.Kind.PREMIUM, it.kind)
        assertEquals(PhoneCheck.Kind.MOBILE, PhoneCheck.parse("333 123 4567", "IT")!!.kind)
        assertEquals("+393331234567", PhoneCheck.parse("333 123 4567", "IT")!!.display)
        assertEquals(PhoneCheck.Kind.LANDLINE, PhoneCheck.parse("0039 06 1234 5678")!!.kind)
        val tn = PhoneCheck.parse("+216 12 345 678")!!
        assertEquals("TN", tn.region)
        assertTrue(tn.scamRegion)
        val jm = PhoneCheck.parse("+1 876 555 0101")!!
        assertEquals("JM", jm.region)
        assertTrue(jm.scamRegion)
        assertFalse(jm.nanp)
        assertTrue(PhoneCheck.parse("+1 212 555 0101")!!.nanp)
        assertTrue(PhoneCheck.parse("+882 1234 5678")!!.intlNetwork)
        assertEquals("FR", PhoneCheck.parse("+33 6 12 34 56 78")!!.region)
        assertEquals(PhoneCheck.Kind.MOBILE, PhoneCheck.parse("+33 6 12 34 56 78")!!.kind)
        assertEquals(PhoneCheck.Kind.PREMIUM, PhoneCheck.parse("0900 123456", "DE")!!.kind)
        assertNull(PhoneCheck.parse("ciao"))
        assertNull(PhoneCheck.parse("12"))
        val found = PhoneCheck.find("Richiama subito il +44 7700 900123 oppure lo 899.123.456, grazie")
        assertEquals(2, found.size)
    }

    @Test fun messageSignals() {
        val sms = "Gentile cliente, il tuo conto è stato SOSPESO. Inserisci il codice di verifica entro 24 ore: https://bit.ly/x"
        val sig = MessageCheck.signals(sms)
        assertTrue(Signal.URGENCY in sig)
        assertTrue(Signal.ACCOUNT in sig)
        assertTrue(Signal.CREDENTIALS in sig)
        assertEquals(Severity.CRITICAL, MessageCheck.verdict(sig.keys, null, 1, false, false))
        val mamma = MessageCheck.signals("Ciao mamma, ho cambiato numero. Mi fai un bonifico?")
        assertTrue(Signal.FAMILY in mamma)
        assertEquals(Severity.CRITICAL, MessageCheck.verdict(mamma.keys, null, 0, false, false))
        val ok = MessageCheck.signals("Ci vediamo stasera alle 8 da Luca, porto io il dolce")
        assertTrue(ok.isEmpty())
        assertEquals(Severity.OK, MessageCheck.verdict(ok.keys, null, 0, false, false))
        assertEquals(Severity.INFO, MessageCheck.verdict(setOf(Signal.PARCEL), null, 0, false, false))
        assertEquals(Severity.WARNING, MessageCheck.verdict(setOf(Signal.PARCEL), null, 1, false, false))
        // Parole corte solo intere: «pin» non scatta in «spingere».
        assertTrue(MessageCheck.signals("devi spingere forte").isEmpty())
        assertEquals("perche e la", MessageCheck.norm("Perché È là"))
        assertTrue(Signal.MONEY in MessageCheck.signals("Sie haben eine Rückerstattung erhalten"))
        // Un vero SMS con il codice non basta per parlare di truffa; un premio mai giocato sì.
        val otp = MessageCheck.signals("Il codice OTP per accedere è 123456. Non comunicarlo a nessuno.")
        assertEquals(Severity.INFO, MessageCheck.verdict(otp.keys, null, 0, false, false))
        val prize = MessageCheck.signals("Hai vinto un iPhone 16!")
        assertEquals(Severity.WARNING, MessageCheck.verdict(prize.keys, null, 0, false, false))
        val prize2 = MessageCheck.signals("Hai vinto un iPhone 16! Ritira il premio")
        assertEquals(Severity.CRITICAL, MessageCheck.verdict(prize2.keys, null, 0, false, false))
        val pacco = MessageCheck.signals("Il tuo pacco è in giacenza. Paga 1,99 euro di spese di spedizione")
        assertEquals(Severity.CRITICAL, MessageCheck.verdict(pacco.keys, Severity.INFO, 1, false, false))
        assertEquals(Severity.WARNING, MessageCheck.verdict(pacco.keys, Severity.OK, 1, false, false))
    }

    @Test fun messageUrls() {
        val u = MessageCheck.urls("Il pacco è fermo: poste-italiane-verifica.info/pacco oppure https://bit.ly/abc. Scrivi a info@poste.it")
        assertEquals(listOf("https://bit.ly/abc", "poste-italiane-verifica.info/pacco"), u)
        assertTrue(MessageCheck.urls("Ci vediamo alle 10.30, file documento.pdf").isEmpty())
    }

    @Test fun summarizeKeepsWorst() {
        val s = MessageCheck.summarize("Link: x", listOf(Finding(Area.TOOLS, Severity.OK, "ok"), Finding(Area.TOOLS, Severity.CRITICAL, "brutto", "dettaglio", listOf("a"))))
        assertEquals(Severity.CRITICAL, s.severity)
        assertEquals(listOf("a"), s.advice)
        assertTrue(s.detail.startsWith("brutto"))
    }

    @Test fun qrClassify() {
        val w = QrCheck.classify("WIFI:T:WPA;S:Casa\\;Rossi;P:segreta;H:false;;") as QrCheck.Wifi
        assertEquals("Casa;Rossi", w.ssid)
        assertEquals("WPA", w.security)
        assertEquals("segreta", w.password)
        assertEquals("nopass", (QrCheck.classify("WIFI:S:Bar;;") as QrCheck.Wifi).security)
        val pay = QrCheck.classify("BCD\n002\n1\nSCT\nBPPIITRRXXX\nMario Rossi\nIT60X0542811101000000123456\nEUR12.50\n\n\nParcheggio") as QrCheck.Payment
        assertEquals("Mario Rossi", pay.name)
        assertEquals("IT60X0542811101000000123456", pay.iban)
        assertEquals("EUR12.50", pay.amount)
        assertEquals("Parcheggio", pay.text)
        assertTrue(QrCheck.classify("https://example.com/a") is QrCheck.Url)
        assertTrue(QrCheck.classify("example.com") is QrCheck.Url)
        assertEquals("+39899123456", (QrCheck.classify("SMSTO:+39899123456:ATTIVA") as QrCheck.Sms).number)
        assertEquals("+390612345678", (QrCheck.classify("tel:+390612345678") as QrCheck.Phone).number)
        assertTrue(QrCheck.classify("bitcoin:bc1qxyz?amount=0.1") is QrCheck.Crypto)
        assertTrue(QrCheck.classify("Buon compleanno!") is QrCheck.Text)
    }

    @Test fun fileHashes() {
        val h = FileCheck.hash("abc".byteInputStream())
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", h.sha256)
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", h.sha1)
        assertEquals("900150983cd24fb0d6963f7d28e17f72", h.md5)
        assertEquals(3L, h.size)
        assertEquals(h.sha256, FileCheck.expectedHash("SHA256: BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD"))
        assertEquals(h.sha256, FileCheck.expectedHash("${h.sha256}  BoxSentry-0.2.0-android.apk"))
        assertEquals(h.sha1, FileCheck.expectedHash(h.sha1.chunked(2).joinToString(":")))
        assertNull(FileCheck.expectedHash("niente"))
        assertTrue(FileCheck.matches(h, h.md5.uppercase()))
    }

    @Test fun updaterVersions() {
        assertTrue(Updater.isNewer("0.2.0", "0.1.1"))
        assertTrue(Updater.isNewer("v0.10.0", "0.9.9"))
        assertTrue(Updater.isNewer("1.0", "0.9.9"))
        assertFalse(Updater.isNewer("0.2.0", "0.2.0"))
        assertFalse(Updater.isNewer("0.1.9", "0.2.0"))
        assertFalse(Updater.isNewer("0.2", "0.2.0"))
        assertEquals(listOf(0, 2, 10), Updater.parseVersion("v0.2.10-beta"))
        val sums = "a".repeat(64) + "  BoxSentry-0.2.0-android.apk\n" + "b".repeat(64) + " *altro.apk\n"
        assertEquals("a".repeat(64), Updater.sha256For(sums, "BoxSentry-0.2.0-android.apk"))
        assertEquals("b".repeat(64), Updater.sha256For(sums, "altro.apk"))
        assertNull(Updater.sha256For(sums, "manca.apk"))
        assertEquals("Novità\n• Uno\n• Due", Updater.plainNotes("### Novità\n- **Uno**\n- Due\n"))
    }

    @Test fun updaterParse() {
        val json = """{"tag_name":"v0.2.0","html_url":"https://github.com/x/r/releases/tag/v0.2.0","body":"### Novità","draft":false,"prerelease":false,
            "assets":[{"name":"BoxSentry-0.2.0-android.apk","size":1500000,"browser_download_url":"https://github.com/x/r/releases/download/v0.2.0/BoxSentry-0.2.0-android.apk"},
            {"name":"SHA256SUMS","size":94,"browser_download_url":"https://github.com/x/r/releases/download/v0.2.0/SHA256SUMS"}]}"""
        val r = Updater.parse(json)!!
        assertEquals("0.2.0", r.version)
        assertEquals("BoxSentry-0.2.0-android.apk", r.apkName)
        assertEquals(1500000L, r.apkSize)
        assertTrue(r.sumsUrl!!.endsWith("/SHA256SUMS"))
        assertNull(Updater.parse("""{"tag_name":"v0.3.0","draft":false,"prerelease":false,"assets":[]}"""))
        assertNull(Updater.parse("non è json"))
    }

    // ───────── 0.3.0: funzioni dalla versione desktop ─────────

    private fun senderVerdict(input: String) = SenderCheck.verdict(SenderCheck.offline(SenderCheck.parse(input)!!).map { it.sev })

    @Test fun senderOffline() {
        val a = SenderCheck.parse("PayPal <avviso@pay-pal.xyz>")!!
        assertEquals("PayPal", a.display)
        assertEquals("pay-pal.xyz", a.domain)
        assertNull(SenderCheck.parse("non è un indirizzo"))
        assertEquals("poste.it", SenderCheck.registrable("mail.poste.it"))
        assertEquals("agenziaentrate.gov.it", SenderCheck.registrable("x.agenziaentrate.gov.it"))
        assertEquals(SenderCheck.skeleton("paypal"), SenderCheck.skeleton("paypa1"))
        assertEquals(SenderCheck.skeleton("paypal"), SenderCheck.skeleton("раypal"))
        assertEquals(1, SenderCheck.distance("amazom", "amazon"))
        assertEquals(Severity.OK, senderVerdict("PayPal <service@paypal.com>"))
        assertEquals(Severity.OK, senderVerdict("noreply@mail.poste.it"))
        assertEquals(Severity.CRITICAL, senderVerdict("avviso@paypa1.com"))
        assertEquals(Severity.CRITICAL, senderVerdict("info@poste.it.accesso-sicuro.com"))
        assertEquals(Severity.CRITICAL, senderVerdict("Poste Italiane <info@poste-italiane-verifica.com>"))
        assertEquals(Severity.WARNING, senderVerdict("assistenza.poste@gmail.com"))
        assertEquals(Severity.CRITICAL, senderVerdict("\"supporto@paypal.com\" <x@gmail.com>"))
        assertEquals(Severity.OK, senderVerdict("mario.rossi@gmail.com"))
    }

    @Test fun senderOnlineParsing() {
        assertEquals(LocalDate.of(2026, 12, 1), SenderCheck.rdapRegistration("""{"events":[{"eventAction":"registration","eventDate":"2026-12-01T10:00:00Z"}]}"""))
        assertEquals(Triple(3L, "2026-11-30", 80.0), SenderCheck.sfsParse("""{"success":1,"email":{"appears":1,"frequency":3,"lastseen":"2026-11-30 10:00:00","confidence":80}}"""))
        assertEquals(0L, SenderCheck.sfsParse("""{"success":1,"email":{"appears":0,"frequency":0}}""")!!.first)
        val (status, answers) = SenderCheck.dohAnswers("""{"Status":0,"Answer":[{"data":"\"v=spf1 include:_spf.google.com ~all\""}]}""")!!
        assertEquals(0, status)
        assertEquals(listOf("v=spf1 include:_spf.google.com ~all"), answers)
    }

    @Test fun trustHelpers() {
        assertEquals("Cloudflare", Trust.knownDns("1.1.1.1"))
        assertEquals("AdGuard DNS", Trust.knownDns("94.140.14.14"))
        assertNull(Trust.knownDns("151.99.125.2"))
        assertTrue(Trust.isLocal("192.168.1.1"))
        assertTrue(Trust.isLocal("100.70.1.2"))
        assertTrue(Trust.isLocal("fe80::1%wlan0"))
        assertFalse(Trust.isLocal("8.8.8.8"))
        assertEquals(3269, Trust.cymruOrigin("3269 | 79.0.0.0/10 | IT | ripencc | 2004-06-09"))
        assertEquals("ASN-IBSNAZ", Trust.cymruName("3269 | IT | ripencc | 1997-11-24 | ASN-IBSNAZ, IT"))
        assertEquals("mitmproxy", Trust.certName("CN=mitmproxy,O=mitmproxy"))
        assertEquals("ACME", Trust.certName("O=ACME,C=IT"))
        val h = Trust.parseHosts("127.0.0.1 localhost\n::1 ip6-localhost\n0.0.0.0 ads.example.com tracker.example.net\n1.2.3.4 www.poste.it\n0.0.0.0 android.clients.google.com # blocco\n")
        assertEquals(listOf("www.poste.it → 1.2.3.4"), h.diverted)
        assertEquals(listOf("android.clients.google.com"), h.blocked)
        assertEquals(2, h.others)
    }

    @Test fun speedMath() {
        val (m, j) = SpeedTest.medianJitter(listOf(20.0, 22.0, 21.0, 30.0))
        assertEquals(21.5, m, 1e-9)
        assertEquals((2.0 + 1.0 + 9.0) / 3.0, j, 1e-9)
        assertEquals(100.0, SpeedTest.mbps(12_500_000, 1.0), 1e-9)
    }

    @Test fun twoFactorDirectory() {
        assertEquals("linkedin", Leaks.baseName("www.LinkedIn.com"))
        assertEquals("canva", Leaks.baseName("Canva"))
        val dir = org.json.JSONArray("""[["LinkedIn",{"domain":"linkedin.com","documentation":"https://www.linkedin.com/help/linkedin/answer/544","tfa":["sms","totp"]}],
            ["Dropbox",{"domain":"dropbox.com","tfa":["totp"]}],["Senza",{"domain":"senza.example"}]]""")
        val hits = Leaks.match2fa(listOf("LinkedIn", "dropbox.com", "Senza", "Sconosciuto"), dir)
        assertEquals(listOf("LinkedIn" to "https://www.linkedin.com/help/linkedin/answer/544", "Dropbox" to "https://dropbox.com"), hits)
    }

    // ───────── 0.4.0 ─────────

    @Test fun passwordStrength() {
        assertTrue(PasswordStrength.measure("password").score <= 1)
        assertTrue(PasswordStrength.measure("qwerty123").score <= 1)
        assertTrue(PasswordStrength.measure("cavallo-batteria-graffetta-lampione-sole").score >= 3)
        assertEquals(0 to 0L, PasswordStrength.bucket(0.5))
        assertEquals(2 to 5L, PasswordStrength.bucket(300.0))
        assertEquals(4 to 3L, PasswordStrength.bucket(3 * 86400.0))
        assertEquals(7, PasswordStrength.bucket(1e12).first)
    }

    @Test fun browsers() {
        assertEquals(131, Browsers.release("131.0.6778.135", Browsers.Family.CHROMIUM))
        assertEquals(73, Browsers.release("1.73.104", Browsers.Family.BRAVE))
        assertEquals(133, Browsers.release("133.0.3", Browsers.Family.FIREFOX))
        assertEquals(131, Browsers.chromeLatest("""{"releases":[{"version":"131.0.6778.135"},{"version":"130.0.1"}]}"""))
        assertEquals(133, Browsers.firefoxLatest("""{"version":"133.0.3"}"""))
        assertEquals(73, Browsers.braveLatest("""[{"name":"Release v1.73.104","tag_name":"v1.73.104"},{"name":"Nightly v1.75.1","tag_name":"v1.75.1"},{"name":"Release v1.72.5","tag_name":"v1.72.5"}]"""))
    }

    @Test fun domainCheck() {
        assertEquals("studiotecnicogiannini.it", DomainCheck.normalize("https://www.studiotecnicogiannini.it/contatti"))
        assertEquals("marcosbox.com", DomainCheck.normalize("Marco@MarcosBox.com"))
        assertNull(DomainCheck.normalize("ciao"))
        assertEquals(Severity.CRITICAL, DomainCheck.spf(listOf("v=spf1 +all"), true).sev)
        assertEquals(Severity.WARNING, DomainCheck.spf(listOf("v=spf1 include:x ?all"), true).sev)
        assertEquals(Severity.OK, DomainCheck.spf(listOf("v=spf1 include:_spf.google.com ~all"), true).sev)
        assertEquals(Severity.WARNING, DomainCheck.spf(emptyList(), true).sev)
        assertEquals(Severity.INFO, DomainCheck.spf(emptyList(), false).sev)
        assertEquals(Severity.WARNING, DomainCheck.spf(listOf("v=spf1 a -all", "v=spf1 mx -all"), true).sev)
        assertEquals("reject", DomainCheck.tag("v=DMARC1; p=reject; rua=mailto:a@b.it", "p"))
        assertEquals(Severity.OK, DomainCheck.dmarc(listOf("v=DMARC1; p=reject")).sev)
        assertEquals(Severity.INFO, DomainCheck.dmarc(listOf("v=DMARC1; p=quarantine; pct=50")).sev)
        assertEquals(Severity.WARNING, DomainCheck.dmarc(listOf("v=DMARC1; p=none")).sev)
        assertEquals(Severity.WARNING, DomainCheck.dmarc(emptyList()).sev)
        val a = DomainCheck.parseDoh("""{"Status":0,"AD":true,"Answer":[{"data":"10 mx.example.com."}]}""")!!
        assertTrue(a.ad)
        assertEquals(listOf("10 mx.example.com."), a.records)
    }

    @Test fun lanParsing() {
        val ssdp = "HTTP/1.1 200 OK\r\nCACHE-CONTROL: max-age=120\r\nLocation: http://192.168.1.1:5000/rootDesc.xml\r\nST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n\r\n"
        assertEquals(listOf("http://192.168.1.1:5000/rootDesc.xml"), Lan.locations(listOf(ssdp, ssdp)))
        val desc = "<root><device><serviceList><service><serviceType>urn:schemas-upnp-org:service:Layer3Forwarding:1</serviceType><controlURL>/ctl/L3F</controlURL></service>" +
            "<service><serviceType>urn:schemas-upnp-org:service:WANIPConnection:1</serviceType><controlURL>/ctl/IPConn</controlURL></service></serviceList></device></root>"
        val svc = Lan.wanService(desc, "http://192.168.1.1:5000/rootDesc.xml")!!
        assertEquals("urn:schemas-upnp-org:service:WANIPConnection:1", svc.type)
        assertEquals("http://192.168.1.1:5000/ctl/IPConn", svc.controlUrl)
        val soap = "<s:Envelope><s:Body><u:GetGenericPortMappingEntryResponse><NewRemoteHost></NewRemoteHost><NewExternalPort>8554</NewExternalPort><NewProtocol>TCP</NewProtocol>" +
            "<NewInternalPort>554</NewInternalPort><NewInternalClient>192.168.1.50</NewInternalClient><NewPortMappingDescription>IPCam</NewPortMappingDescription></u:GetGenericPortMappingEntryResponse></s:Body></s:Envelope>"
        assertEquals(Lan.Mapping(8554, "TCP", "192.168.1.50", 554, "IPCam"), Lan.parseMapping(soap))
        assertEquals("ciao mondo", String(Lan.dechunk("4\r\nciao\r\n6\r\n mondo\r\n0\r\n\r\n".toByteArray())))
        val r = Lan.parseResponse("HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n3\r\nabc\r\n0\r\n\r\n".toByteArray())!!
        assertEquals(200, r.code)
        assertEquals("abc", r.body)
        assertEquals("IPC · HI3518 · Acme", Lan.onvifInfo("<d:Scopes>onvif://www.onvif.org/name/IPC onvif://www.onvif.org/hardware/HI3518 onvif://www.onvif.org/mfr/Acme</d:Scopes>"))
    }

    @Test fun monitorDiff() {
        val a = Finding(Area.DEVICE, Severity.WARNING, "Patch vecchia")
        val b = Finding(Area.APPS, Severity.CRITICAL, "App pericolosa")
        val ok = Finding(Area.DEVICE, Severity.OK, "Blocco schermo")
        assertTrue(Monitor.newProblems(listOf(a, b, ok), null).isEmpty())
        assertEquals(listOf(b), Monitor.newProblems(listOf(a, b, ok), Monitor.encode(listOf(a))))
        assertTrue(Monitor.newBreaches(listOf("LinkedIn"), null).isEmpty())
        assertEquals(listOf("Canva"), Monitor.newBreaches(listOf("LinkedIn", "Canva"), setOf(Monitor.norm("linkedin"))))
    }

    @Test fun monitorIgnoresNumbersInTitles() {
        fun apps(sev: Severity, vararg pkgs: String) = Finding(Area.APPS, sev, "${pkgs.size} app con l'accessibilità", id = "access", subjects = pkgs.toList())
        fun patch(sev: Severity, months: Int) = Finding(Area.DEVICE, sev, "Patch vecchie di $months mesi", id = "patch")
        val three = Monitor.encode(listOf(apps(Severity.WARNING, "a", "b", "c")))
        // Un'app in meno non è un problema nuovo; un'app al posto di un'altra sì.
        assertTrue(Monitor.newProblems(listOf(apps(Severity.WARNING, "a", "b")), three).isEmpty())
        assertEquals(1, Monitor.newProblems(listOf(apps(Severity.WARNING, "a", "b", "d")), three).size)
        // Il mese che passa non è un problema nuovo; la gravità che sale sì, quella che scende no.
        val old = Monitor.encode(listOf(patch(Severity.WARNING, 5)))
        assertTrue(Monitor.newProblems(listOf(patch(Severity.WARNING, 6)), old).isEmpty())
        assertEquals(1, Monitor.newProblems(listOf(patch(Severity.CRITICAL, 13)), old).size)
        assertTrue(Monitor.newProblems(listOf(patch(Severity.WARNING, 5)), Monitor.encode(listOf(patch(Severity.CRITICAL, 13)))).isEmpty())
    }

    @Test fun monitorNewApps() {
        assertTrue(Monitor.newApps(listOf("a", "b"), null).isEmpty())
        assertEquals(listOf("b"), Monitor.newApps(listOf("a", "b"), setOf("a", "c")))
    }

    @Test fun ignoredWarnings() {
        assertEquals(Ignored.Entry("access", "com.example", 123), Ignored.parse(Ignored.key("access", "com.example", 123)))
        assertEquals(Ignored.Entry("adb", "", 0), Ignored.parse(Ignored.key("adb")))
        assertNull(Ignored.parse("lock||0"))
        assertNull(Ignored.parse("access|com.example"))
        fun app(id: String, sev: Severity, vararg p: String) = Finding(Area.APPS, sev, "x", id = id, subjects = p.toList())
        fun dev(id: String, sev: Severity) = Finding(Area.DEVICE, sev, "x", id = id)
        assertTrue(Ignored.canIgnore(app("access", Severity.CRITICAL, "a")))
        assertTrue(Ignored.canIgnore(dev("adb", Severity.WARNING)))
        // Le protezioni di base restano sempre segnalate.
        listOf("lock", "encryption", "patch", "android", "certificates", "hosts_diverted").forEach { assertFalse(it, Ignored.canIgnore(dev(it, Severity.CRITICAL))) }
        assertFalse(Ignored.canIgnore(app("browsers", Severity.WARNING, "Chrome")))
        assertFalse(Ignored.canIgnore(app("access", Severity.OK)))
    }

    @Test fun appChanges() {
        val p = Changes.Power.values()
        val before = mapOf("a" to Changes.Snap(1, setOf(p[0])), "b" to Changes.Snap(2, emptySet()), "c" to Changes.Snap(3, setOf(p[1])), "gone" to Changes.Snap(4, emptySet()))
        assertEquals(before, Changes.decode(Changes.encode(before)))
        assertTrue(Changes.decode(setOf("rotto", "a|x|")).isEmpty())
        val now = mapOf(
            "a" to Changes.Snap(1, setOf(p[0], p[2])), // permesso in più
            "b" to Changes.Snap(9, setOf(p[3])), // reinstallata
            "c" to Changes.Snap(3, emptySet()), // permesso tolto
            "d" to Changes.Snap(10, emptySet()), // nuova
        )
        val (added, gained) = Changes.diff(before, now)
        assertEquals(setOf("b", "d"), added)
        assertEquals(mapOf("a" to setOf(p[2])), gained)
    }

    @Test fun sideloadedApps() {
        // APK aperto dal browser o dalla chat: lo installa l'installatore di Android, che non è uno store.
        assertTrue(AppChecks.isSideloaded(false, "com.google.android.packageinstaller"))
        assertTrue(AppChecks.isSideloaded(false, null))
        assertFalse(AppChecks.isSideloaded(false, "com.android.vending"))
        assertFalse(AppChecks.isSideloaded(false, "org.fdroid.fdroid"))
        assertFalse(AppChecks.isSideloaded(true, null))
    }

    @Test fun dnsClassification() {
        assertEquals(Protection.DnsKind.FILTERING, Protection.classifyHost("dns.quad9.net").kind)
        assertEquals("Quad9", Protection.classifyHost("DNS.Quad9.net.").provider)
        assertEquals(Protection.DnsKind.FILTERING, Protection.classifyHost("security.cloudflare-dns.com").kind)
        assertEquals(Protection.DnsKind.PLAIN, Protection.classifyHost("one.one.one.one").kind)
        assertEquals("Google", Protection.classifyHost("dns.google").provider)
        assertEquals(Protection.DnsKind.PLAIN, Protection.classifyHost("dns10.quad9.net").kind)
        assertEquals(Protection.DnsKind.CUSTOM, Protection.classifyHost("abc123.dns.nextdns.io").kind)
        assertEquals(Protection.DnsKind.FILTERING, Protection.classifyHost("root.hagezi.org").kind)
        assertEquals("HaGeZi DNS", Protection.classifyHost("wurzn.hagezi.org").provider)
        assertEquals(Protection.DnsKind.UNKNOWN, Protection.classifyHost("dns.esempio-sconosciuto.it").kind)
        assertEquals(Protection.DnsKind.FILTERING, Protection.classifyServers(listOf("188.34.161.210"))?.kind)
        assertEquals("Cloudflare for Families", Protection.classifyServers(listOf("192.168.1.1", "1.1.1.2"))?.provider)
        assertNull(Protection.classifyServers(listOf("8.8.8.8", "1.1.1.1")))
    }

    @Test fun callJudgement() {
        assertEquals(CallGuard.Verdict.SUSPICIOUS, CallGuard.judge("+216 22 123 456", "IT").verdict)
        assertEquals(CallGuard.Verdict.SUSPICIOUS, CallGuard.judge("+881 6 1234 5678", "IT").verdict)
        assertEquals(CallGuard.Verdict.SUSPICIOUS, CallGuard.judge("+1 876 555 1234", "IT").verdict)
        assertEquals(CallGuard.Verdict.SUSPICIOUS, CallGuard.judge("899 123 456", "IT").verdict)
        assertEquals(CallGuard.Verdict.OK, CallGuard.judge("+39 333 123 4567", "IT").verdict)
        assertEquals(CallGuard.Verdict.OK, CallGuard.judge("06 1234 5678", "IT").verdict)
        assertEquals(CallGuard.Verdict.OK, CallGuard.judge("+1 212 555 1234", "IT").verdict)
        assertEquals(CallGuard.Verdict.FOREIGN, CallGuard.judge("+33 6 12 34 56 78", "IT").verdict)
        assertEquals(CallGuard.Verdict.OK, CallGuard.judge("", "IT").verdict)
    }

    @Test fun callListRules() {
        val number = CallList.Rule(CallList.number("02 1234 5678", "IT")!!, prefix = false)
        assertEquals("+390212345678", number.value)
        assertEquals("+390299", CallList.prefix("02 99", "IT")!!.value)
        assertEquals("+390299", CallList.prefix("0039 02 99*", "IT")!!.value)
        assertEquals("+33162", CallList.prefix("01 62", "FR")!!.value)
        assertEquals("+442079", CallList.prefix("020 79", "GB")!!.value)
        assertEquals("+442079460000", CallList.number("020 7946 0000", "GB"))
        assertNull(CallList.prefix("", "IT"))
        assertNull(CallList.prefix("abc", "IT"))
        // Mai tutta l'Italia; i prefissi ampi si possono bloccare, ma con un avviso.
        assertTrue(CallList.prefix("+39", "IT")!!.tooShort)
        assertTrue(CallList.prefix("0", "IT")!!.tooShort)
        assertTrue(CallList.prefix("02", "IT")!!.let { !it.tooShort && it.wide })
        assertTrue(CallList.prefix("+216", "IT")!!.let { !it.tooShort && it.wide })
        assertTrue(CallList.prefix("02 9988", "IT")!!.let { !it.tooShort && !it.wide })

        val rules = listOf(number, CallList.Rule("+390299", prefix = true))
        assertEquals(rules.toSet(), CallList.decode(CallList.encode(rules)).toSet())
        assertTrue(CallList.decode(setOf("x|123", "n|abc", "p|", "")).isEmpty())
        // Lo stesso numero, scritto con o senza prefisso internazionale.
        assertEquals(number, CallGuard.judge("+39 02 12345678", "IT", rules).rule)
        assertEquals(number, CallGuard.judge("0212345678", "IT", rules).rule)
        assertEquals(true, CallGuard.judge("0299887766", "IT", rules).rule?.prefix)
        // Un numero più lungo non è lo stesso numero; gli altri passano.
        assertNull(CallGuard.judge("02123456789", "IT", rules).rule)
        assertEquals(CallGuard.Verdict.OK, CallGuard.judge("06 1234 5678", "IT", rules).verdict)
        assertEquals(CallGuard.Verdict.SUSPICIOUS, CallGuard.judge("899 123 456", "IT", rules).verdict)
    }

    @Test fun scoreHistory() {
        val a = History.Point(1_000_000L, 70)
        val b = History.Point(1_000_000L + 600_000L, 80) // stessa ora: sostituisce
        val c = History.Point(1_000_000L + 7_200_000L, 90)
        val h = History.add(History.add(History.add(emptyList(), a), b), c)
        assertEquals(listOf(b, c), h)
        assertEquals(h, History.decode(History.encode(h)))
        assertEquals(listOf(a), History.decode("x;1000000:70;5:200;"))
        var many = emptyList<History.Point>()
        repeat(100) { many = History.add(many, History.Point(it * 4_000_000L, it % 100)) }
        assertEquals(History.MAX, many.size)
    }

    @Test fun sensitiveKinds() {
        assertEquals(setOf(Sensitive.Kind.MICROPHONE, Sensitive.Kind.LOCATION), Sensitive.kinds(setOf("android.permission.RECORD_AUDIO", "android.permission.ACCESS_COARSE_LOCATION")))
        assertEquals(setOf(Sensitive.Kind.LOCATION_ALWAYS, Sensitive.Kind.CAMERA), Sensitive.kinds(setOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_BACKGROUND_LOCATION", "android.permission.CAMERA")))
        assertTrue(Sensitive.kinds(setOf("android.permission.ACCESS_BACKGROUND_LOCATION")).isEmpty())
    }

    @Test fun phoneDigits() {
        assertEquals("393331234567", Leaks.phoneDigits("+39 333 123 4567", "IT"))
        assertEquals("393331234567", Leaks.phoneDigits("333 1234567", "IT"))
        assertEquals("393331234567", Leaks.phoneDigits("0039 333 1234567", "IT"))
        assertNull(Leaks.phoneDigits("12", "IT"))
    }

    @Test fun messageAlert() {
        val sig = setOf(MessageCheck.Signal.URGENCY)
        assertFalse(MessageCheck.shouldAlert(MessageCheck.Quick(Severity.INFO, sig, 0, null, false)))
        assertFalse(MessageCheck.shouldAlert(MessageCheck.Quick(Severity.WARNING, setOf(MessageCheck.Signal.URGENCY, MessageCheck.Signal.ACCOUNT), 0, null, false)))
        assertTrue(MessageCheck.shouldAlert(MessageCheck.Quick(Severity.WARNING, sig, 1, Severity.INFO, false)))
        assertTrue(MessageCheck.shouldAlert(MessageCheck.Quick(Severity.CRITICAL, emptySet(), 0, null, false)))
    }
}
