package com.marcosbox.boxsentry

import com.marcosbox.boxsentry.checks.Area
import com.marcosbox.boxsentry.checks.DeviceChecks
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.Leaks
import com.marcosbox.boxsentry.checks.LinkCheck
import com.marcosbox.boxsentry.checks.NetworkChecks
import com.marcosbox.boxsentry.checks.PassGen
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
}
