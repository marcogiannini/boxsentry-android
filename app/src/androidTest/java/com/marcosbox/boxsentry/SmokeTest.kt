package com.marcosbox.boxsentry

import android.app.LocaleManager
import android.graphics.Bitmap
import android.os.Build
import android.os.LocaleList
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.lifecycle.ViewModelProvider
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.marcosbox.boxsentry.checks.Severity
import com.marcosbox.boxsentry.ui.MainActivity
import com.marcosbox.boxsentry.ui.MainViewModel
import com.marcosbox.boxsentry.ui.Tab
import com.marcosbox.boxsentry.ui.Tool
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Prova dell'app su un emulatore (GitHub Actions): apre le schermate principali, fa il controllo
 * del telefono e di un messaggio truffa, e salva gli screenshot per F-Droid.
 * Se una schermata va in errore, il test fallisce prima della pubblicazione.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SmokeTest {

    companion object {
        /** Lingua delle schermate: -e lang it-IT (predefinita en-US). Va impostata prima di aprire l'app. */
        @BeforeClass
        @JvmStatic
        fun setLanguage() {
            val lang = InstrumentationRegistry.getArguments().getString("lang") ?: return
            if (Build.VERSION.SDK_INT >= 33) {
                val ctx = InstrumentationRegistry.getInstrumentation().targetContext
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    ctx.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(lang)
                }
                Thread.sleep(1500)
            }
        }
    }

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val ctx get() = rule.activity
    private fun s(id: Int) = ctx.getString(id)
    private var shot = 0

    /** Chiude gli avvisi di sistema dell'emulatore («… non risponde»), che coprirebbero gli screenshot. */
    private fun dismissSystemDialogs() {
        val d = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        repeat(3) {
            val b = d.findObject(By.text("Wait")) ?: d.findObject(By.text("Attendi")) ?: return
            b.click()
            Thread.sleep(500)
        }
    }

    private fun screenshot() {
        rule.waitForIdle()
        Thread.sleep(800)
        dismissSystemDialogs()
        Thread.sleep(300)
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(ctx.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        shot++
        File(dir, "$shot.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val vm get() = ViewModelProvider(rule.activity)[MainViewModel::class.java]

    /** Cambia scheda dal ViewModel dell'app: non dipende da come la barra in basso mostra le etichette. */
    private fun tab(t: Tab) {
        rule.runOnUiThread { vm.select(t) }
        rule.waitForIdle()
    }

    private fun tool(t: Tool) {
        rule.runOnUiThread { vm.openTool(t) }
        rule.waitForIdle()
    }


    @Test
    fun mainScreens() {
        try {
            flow()
        } catch (e: Throwable) {
            // In caso di errore: albero delle schermate nel log e screenshot di dove si è fermata.
            runCatching { rule.onRoot().printToLog("BoxSentrySmoke") }
            runCatching { screenshot() }
            throw e
        }
    }

    private fun flow() {
        dismissSystemDialogs()
        // Avvertenza del primo avvio.
        rule.onNodeWithText(s(R.string.disclaimer_accept)).performClick()
        rule.waitForIdle()
        // Panoramica e controllo completo del telefono.
        rule.onNodeWithText(s(R.string.scan_start)).performScrollTo().performClick()
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.scan_again)), timeoutMillis = 180_000)
        rule.onAllNodesWithText(s(R.string.scan_again)).onFirst().performScrollTo()
        rule.onNodeWithText(s(R.string.prot_title)).performScrollTo()
        screenshot()

        tab(Tab.PHONE)
        screenshot()

        tab(Tab.APPS)
        screenshot()

        // Avvisi ignorati: il debug USB (sempre attivo sull'emulatore) si nasconde e si riattiva.
        vm.state.value.device.firstOrNull { it.id == "adb" && it.severity == Severity.WARNING }?.let { adb ->
            rule.runOnUiThread { vm.ignore(adb, null) }
            rule.waitUntil(30_000) { vm.state.value.ignored.isNotEmpty() && vm.state.value.device.none { it.id == "adb" } }
            tab(Tab.PHONE)
            rule.onNodeWithText(s(R.string.ign_restore)).performScrollTo().performClick()
            rule.waitUntil(30_000) { vm.state.value.ignored.isEmpty() && vm.state.value.device.any { it.id == "adb" } }
        }

        // Strumenti: controllo di un messaggio truffa.
        tab(Tab.TOOLS)
        screenshot()
        tool(Tool.MESSAGE)
        val text = if (ctx.resources.configuration.locales[0].language == "it") {
            "Gentile cliente, il tuo conto è stato SOSPESO per un accesso anomalo. Inserisci il codice di verifica entro 24 ore: https://bit.ly/poste-verifica"
        } else {
            "Dear customer, your account has been SUSPENDED due to unusual activity. Enter the verification code within 24 hours: https://bit.ly/bank-verify"
        }
        rule.runOnUiThread {
            vm.setMsgInput(text)
            vm.checkMessage()
        }
        rule.waitUntil(60_000) { vm.state.value.msgResult != null }
        screenshot()
        rule.runOnUiThread { vm.closeTool() }

        // Numeri e prefissi bloccati: si aggiungono, si vedono e si cancellano.
        tool(Tool.NUMBER)
        rule.runOnUiThread {
            vm.setNumInput("+39 02 1234 5678")
            vm.checkNumber()
        }
        rule.onNodeWithText(s(R.string.cl_block)).performScrollTo().performClick()
        rule.runOnUiThread { vm.setPrefixInput("+39 02 9988") }
        rule.onNodeWithText(s(R.string.cl_prefix_add)).performScrollTo().performClick()
        rule.waitUntil(10_000) { vm.state.value.protection.callList.size == 2 }
        rule.onNodeWithText("+39029988…").performScrollTo()
        screenshot()
        rule.runOnUiThread { vm.clearCallList() }
        rule.waitUntil(10_000) { vm.state.value.protection.callList.isEmpty() }
        rule.runOnUiThread { vm.closeTool() }

        // Guida «Mi hanno truffato».
        tool(Tool.SCAMMED)
        rule.onNodeWithText(s(R.string.scam_card)).performClick()
        screenshot()
        rule.runOnUiThread { vm.closeTool() }

        // Identità e Informazioni si aprono senza errori.
        tab(Tab.IDENTITY)
        screenshot()
    }
}
