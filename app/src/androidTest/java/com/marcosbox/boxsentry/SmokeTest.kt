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
import com.marcosbox.boxsentry.ui.MainActivity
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

    private fun screenshot() {
        rule.waitForIdle()
        Thread.sleep(800)
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(ctx.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        shot++
        File(dir, "$shot.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tab(id: Int) {
        rule.onAllNodesWithText(s(id)).onFirst().performClick()
        rule.waitForIdle()
    }

    private fun back() {
        rule.runOnUiThread { ctx.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun mainScreens() {
        // Panoramica e controllo completo del telefono.
        rule.onNodeWithText(s(R.string.scan_start)).performScrollTo().performClick()
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.scan_again)), timeoutMillis = 180_000)
        rule.onAllNodesWithText(s(R.string.scan_again)).onFirst().performScrollTo()
        rule.onNodeWithText(s(R.string.prot_title)).performScrollTo()
        screenshot()

        tab(R.string.tab_phone)
        screenshot()

        tab(R.string.tab_apps)
        screenshot()

        // Strumenti: controllo di un messaggio truffa.
        tab(R.string.tab_tools)
        screenshot()
        rule.onNodeWithText(s(R.string.sec_msg)).performScrollTo().performClick()
        rule.onNodeWithText(s(R.string.msg_hint)).performTextInput(
            if (Build.VERSION.SDK_INT >= 33 && ctx.resources.configuration.locales[0].language == "it") {
                "Gentile cliente, il tuo conto è stato SOSPESO per un accesso anomalo. Inserisci il codice di verifica entro 24 ore: https://bit.ly/poste-verifica"
            } else {
                "Dear customer, your account has been SUSPENDED due to unusual activity. Enter the verification code within 24 hours: https://bit.ly/bank-verify"
            },
        )
        rule.onNodeWithText(s(R.string.check)).performClick()
        rule.waitUntilDoesNotExist(hasText(s(R.string.checking)), timeoutMillis = 60_000)
        screenshot()
        back()

        // Guida «Mi hanno truffato».
        rule.onNodeWithText(s(R.string.sec_scam)).performScrollTo().performClick()
        rule.onNodeWithText(s(R.string.scam_card)).performClick()
        screenshot()
        back()

        // Identità e Informazioni si aprono senza errori.
        tab(R.string.tab_identity)
        screenshot()
    }
}
