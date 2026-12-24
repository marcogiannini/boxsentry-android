package com.marcosbox.boxsentry

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.marcosbox.boxsentry.ui.MainActivity
import com.marcosbox.boxsentry.ui.MainViewModel
import com.marcosbox.boxsentry.ui.Tab
import com.marcosbox.boxsentry.ui.Tool
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * Video dimostrativi per le dichiarazioni dei permessi su Google Play (QUERY_ALL_PACKAGES e foto).
 * Li lancia solo il workflow «Video per Google Play», che registra lo schermo con screenrecord:
 * i test vanno piano apposta, per far vedere ogni passaggio.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PlayVideoTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val ctx get() = rule.activity
    private fun s(id: Int) = ctx.getString(id)
    private val vm get() = ViewModelProvider(rule.activity)[MainViewModel::class.java]
    private val device get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun pause(ms: Long) {
        rule.waitForIdle()
        Thread.sleep(ms)
    }

    private fun start() {
        repeat(3) {
            val b = device.findObject(By.text("Wait")) ?: return@repeat
            b.click()
            Thread.sleep(500)
        }
        if (rule.onAllNodesWithText(s(R.string.disclaimer_accept)).fetchSemanticsNodes().isNotEmpty()) {
            pause(1500)
            rule.onNodeWithText(s(R.string.disclaimer_accept)).performClick()
        }
        pause(1500)
    }

    /** Scorre lo schermo con il dito, lentamente, come farebbe una persona. */
    private fun swipeUp(times: Int) {
        val w = device.displayWidth
        val h = device.displayHeight
        repeat(times) {
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 3, 60)
            pause(1800)
        }
    }

    /** Scheda «App»: l'elenco delle app installate serve a trovare quelle con permessi pericolosi. */
    @Test
    fun appsTab() {
        start()
        rule.onNodeWithText(s(R.string.scan_start)).performScrollTo().performClick()
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.scan_again)), timeoutMillis = 180_000)
        pause(2500)
        rule.runOnUiThread { vm.select(Tab.APPS) }
        pause(3500)
        swipeUp(3)
        // Apre l'elenco delle app che possono usare la fotocamera.
        runCatching {
            rule.onAllNodesWithText(s(R.string.sens_cam)).onFirst().performScrollTo().performClick()
            pause(3500)
        }
        swipeUp(3)
        pause(2000)
    }

    /** Strumento «Foto con la posizione GPS»: cerca le foto con le coordinate e le toglie. */
    @Test
    fun photosTool() {
        start()
        rule.runOnUiThread { vm.select(Tab.TOOLS) }
        pause(2500)
        rule.runOnUiThread { vm.openTool(Tool.PHOTOS) }
        pause(3000)
        rule.onNodeWithText(s(R.string.photos_scan)).performScrollTo().performClick()
        rule.waitUntil(60_000) { vm.state.value.photos.found != null }
        pause(4000)
        val n = vm.state.value.photos.found.orEmpty().size
        if (n > 0) {
            val label = ctx.resources.getQuantityString(R.plurals.photos_remove, n, n)
            rule.onNodeWithText(label).performScrollTo()
            pause(2500)
            rule.onNodeWithText(label).performClick()
            pause(2500)
            // Finestra di sistema che chiede il permesso di modificare le foto scelte.
            device.findObject(By.text(Pattern.compile("Allow|ALLOW|Consenti|CONSENTI")))?.click()
            rule.waitUntil(30_000) { (vm.state.value.photos.removed ?: 0) > 0 }
            pause(4000)
        }
    }
}
