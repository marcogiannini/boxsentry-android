package com.marcosbox.boxsentry.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.LinkCheck
import com.marcosbox.boxsentry.checks.Protection
import com.marcosbox.boxsentry.checks.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Controllo dei link in ingresso. Se BoxSentry è l'app predefinita per i link, ogni link toccato
 * in SMS, chat ed email passa da qui: viene controllato e poi aperto nel browser vero,
 * oppure fermato se è sospetto. Il sito non viene aperto finché l'utente non lo decide.
 */
class LinkGuardActivity : ComponentActivity() {

    private enum class Phase { CHECKING, RESULT, PICK_BROWSER }

    private var url by mutableStateOf("")
    private var phase by mutableStateOf(Phase.CHECKING)
    private var findings by mutableStateOf<List<Finding>>(emptyList())
    private var partial by mutableStateOf(false)
    private var browsers by mutableStateOf<List<Protection.Browser>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val link = intent?.dataString
        if (link.isNullOrBlank() || !(link.startsWith("http://", true) || link.startsWith("https://", true))) {
            finish()
            return
        }
        url = link
        setContent { BoxSentryTheme { GuardScreen() } }
        start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val link = intent.dataString ?: return
        url = link
        start()
    }

    private fun start() {
        phase = Phase.CHECKING
        findings = emptyList()
        val link = url
        lifecycleScope.launch {
            // Siti ufficiali noti (non accorciatori): si aprono subito, senza rete.
            val trusted = withContext(Dispatchers.Default) {
                LinkCheck.normalize(link)?.let { u -> LinkCheck.analyze(u).let { a -> a.official && !a.shortener && LinkCheck.unwrap(u) == null } } ?: false
            }
            if (trusted && Protection.openSafe(this@LinkGuardActivity)) {
                forward(quiet = true)
                return@launch
            }
            val offline = withContext(Dispatchers.Default) { runCatching { LinkCheck.check(this@LinkGuardActivity, link, network = false) }.getOrDefault(emptyList()) }
            val full = withTimeoutOrNull(9000) {
                withContext(Dispatchers.IO) { runCatching { LinkCheck.check(this@LinkGuardActivity, link) }.getOrNull() }
            }
            partial = full == null
            findings = full ?: offline
            val danger = findings.any { it.severity >= Severity.WARNING }
            if (!danger && Protection.openSafe(this@LinkGuardActivity)) {
                forward(quiet = false)
            } else {
                phase = Phase.RESULT
            }
        }
    }

    /** Passa il link al browser; se non si sa quale usare, lo chiede. */
    private fun forward(quiet: Boolean) {
        val b = Protection.targetBrowser(this)
        if (b == null) {
            browsers = Protection.browsers(this)
            phase = Phase.PICK_BROWSER
            return
        }
        if (Protection.open(this, url, b.pkg)) {
            if (!quiet) {
                Toast.makeText(this, getString(if (partial) R.string.guard_toast_partial else R.string.guard_toast_ok), Toast.LENGTH_SHORT).show()
            }
            finish()
        } else {
            browsers = Protection.browsers(this)
            phase = Phase.PICK_BROWSER
        }
    }

    @Composable
    private fun GuardScreen() {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.guard_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text(
                    url, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4,
                )
                when (phase) {
                    Phase.CHECKING -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.guard_checking), style = MaterialTheme.typography.bodyLarge)
                    }
                    Phase.RESULT -> Result()
                    Phase.PICK_BROWSER -> PickBrowser()
                }
            }
        }
    }

    @Composable
    private fun Result() {
        val worst = findings.maxOfOrNull { it.severity } ?: Severity.OK
        val danger = worst >= Severity.WARNING
        Text(
            stringResource(
                when (worst) {
                    Severity.CRITICAL -> R.string.guard_verdict_critical
                    Severity.WARNING -> R.string.guard_verdict_warning
                    else -> R.string.guard_verdict_ok
                },
            ),
            style = MaterialTheme.typography.titleMedium, color = worst.color(), fontWeight = FontWeight.Bold,
        )
        if (partial) Text(stringResource(R.string.guard_partial), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FindingList(findings.filter { it.severity != Severity.OK || !danger })
        if (danger) {
            Button(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.guard_dont_open)) }
            OutlinedButton(
                onClick = { forward(quiet = true) }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand.Crit),
            ) { Text(stringResource(R.string.guard_open_anyway)) }
        } else {
            Button(onClick = { forward(quiet = true) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.guard_open)) }
            TextButton(onClick = { finish() }) { Text(stringResource(R.string.guard_close)) }
        }
    }

    @Composable
    private fun PickBrowser() {
        Text(stringResource(R.string.guard_pick), style = MaterialTheme.typography.titleMedium)
        if (browsers.isEmpty()) {
            Text(stringResource(R.string.guard_no_browser), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { finish() }) { Text(stringResource(R.string.guard_close)) }
            return
        }
        browsers.forEach { b ->
            SectionCard {
                Text(
                    b.label, style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().clickable {
                        Protection.setBrowser(this@LinkGuardActivity, b.pkg)
                        forward(quiet = true)
                    }.padding(vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.guard_pick_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
