package com.marcosbox.boxsentry.ui

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.marcosbox.boxsentry.BuildConfig
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.Area
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.Leaks
import com.marcosbox.boxsentry.checks.Severity
import com.marcosbox.boxsentry.checks.score
import kotlin.math.roundToInt

@Composable
fun ScreenColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
private fun Busy(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NotScanned(s: UiState, onScan: () -> Unit) {
    SectionCard {
        Text(stringResource(R.string.not_scanned), style = MaterialTheme.typography.bodyMedium)
        if (s.scanning) Busy(stringResource(R.string.scanning)) else Button(onClick = onScan) { Text(stringResource(R.string.scan_start)) }
    }
}

private fun issues(items: List<Finding>) = items.count { it.severity >= Severity.WARNING }

// ───────────────────────── Panoramica ─────────────────────────

@Composable
fun HomeScreen(s: UiState, onScan: () -> Unit, onOpen: (Tab) -> Unit) {
    ScreenColumn {
        SectionCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val sc = if (s.scanned) score(s.scanFindings) else null
                ScoreRing(sc)
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(
                        when {
                            sc == null -> R.string.home_intro
                            sc >= 85 -> R.string.home_good
                            sc >= 60 -> R.string.home_fair
                            else -> R.string.home_bad
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (s.scanned) {
                    Text(
                        stringResource(R.string.last_scan, DateUtils.getRelativeTimeSpanString(s.lastScan).toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CountChip(Severity.CRITICAL, s.scanFindings.count { it.severity == Severity.CRITICAL }, Modifier.weight(1f))
                        CountChip(Severity.WARNING, s.scanFindings.count { it.severity == Severity.WARNING }, Modifier.weight(1f))
                        CountChip(Severity.OK, s.scanFindings.count { it.severity == Severity.OK }, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (s.scanning) {
                    Busy(stringResource(R.string.scanning))
                } else {
                    Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(if (s.scanned) R.string.scan_again else R.string.scan_start))
                    }
                }
            }
        }
        if (s.scanned) {
            AreaRow(stringResource(R.string.tab_phone), s.device + s.network) { onOpen(Tab.PHONE) }
            AreaRow(stringResource(R.string.tab_apps), s.apps) { onOpen(Tab.APPS) }
        }
        SectionCard(stringResource(R.string.tab_identity), stringResource(R.string.home_identity)) {
            OutlinedButton(onClick = { onOpen(Tab.IDENTITY) }) { Text(stringResource(R.string.open)) }
        }
        SectionCard(stringResource(R.string.tab_tools), stringResource(R.string.home_tools)) {
            OutlinedButton(onClick = { onOpen(Tab.TOOLS) }) { Text(stringResource(R.string.open)) }
        }
    }
}

@Composable
private fun AreaRow(name: String, items: List<Finding>, onClick: () -> Unit) {
    val n = issues(items)
    val worst = items.maxOfOrNull { it.severity } ?: Severity.OK
    SectionCard {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
            SeverityDot(if (n == 0) Severity.OK else worst)
            Spacer(Modifier.width(10.dp))
            Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                if (n == 0) stringResource(R.string.area_ok) else pluralStringResource(R.plurals.area_issues, n, n),
                style = MaterialTheme.typography.bodyMedium,
                color = if (n == 0) Brand.Ok else worst.color(),
            )
        }
    }
}

// ───────────────────────── Telefono e rete ─────────────────────────

@Composable
fun PhoneScreen(s: UiState, onScan: () -> Unit) {
    ScreenColumn {
        if (!s.scanned) {
            NotScanned(s, onScan)
            return@ScreenColumn
        }
        SectionCard(stringResource(R.string.sec_device), stringResource(R.string.sec_device_sub)) { FindingList(s.device) }
        SectionCard(stringResource(R.string.sec_network), stringResource(R.string.sec_network_sub)) {
            if (s.network.isEmpty()) Text(stringResource(R.string.nothing), style = MaterialTheme.typography.bodyMedium) else FindingList(s.network)
        }
        RescanButton(s, onScan)
    }
}

@Composable
private fun RescanButton(s: UiState, onScan: () -> Unit) {
    if (s.scanning) Busy(stringResource(R.string.scanning)) else OutlinedButton(onClick = onScan) { Text(stringResource(R.string.scan_again)) }
}

// ───────────────────────── App ─────────────────────────

@Composable
fun AppsScreen(s: UiState, onScan: () -> Unit) {
    ScreenColumn {
        if (!s.scanned) {
            NotScanned(s, onScan)
            return@ScreenColumn
        }
        SectionCard(stringResource(R.string.sec_apps), stringResource(R.string.sec_apps_sub)) { FindingList(s.apps) }
        RescanButton(s, onScan)
    }
}

// ───────────────────────── Identità ─────────────────────────

@Composable
fun IdentityScreen(s: UiState, onEmail: (String) -> Unit, onPassword: (String) -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    ScreenColumn {
        SectionCard(stringResource(R.string.sec_email), stringResource(R.string.sec_email_sub)) {
            OutlinedTextField(
                value = email, onValueChange = { email = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.email_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            if (s.emailBusy) {
                Busy(stringResource(R.string.checking))
            } else {
                Button(onClick = { onEmail(email) }, enabled = Leaks.validEmail(email)) { Text(stringResource(R.string.check)) }
            }
            s.emailResult?.let { FindingList(it) }
        }
        SectionCard(stringResource(R.string.sec_password), stringResource(R.string.sec_password_sub)) {
            OutlinedTextField(
                value = pw, onValueChange = { pw = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.password_hint)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            )
            if (s.pwBusy) {
                Busy(stringResource(R.string.checking))
            } else {
                Button(onClick = { onPassword(pw) }, enabled = pw.isNotEmpty()) { Text(stringResource(R.string.check)) }
            }
            s.pwResult?.let { FindingList(it) }
        }
    }
}

// ───────────────────────── Strumenti ─────────────────────────

@Composable
fun ToolsScreen(
    s: UiState,
    onLinkInput: (String) -> Unit,
    onLink: () -> Unit,
    onPassword: (Int, Boolean) -> Unit,
    onPassphrase: (Int) -> Unit,
    onScanPhotos: () -> Unit,
    onRemoveGps: () -> Unit,
) {
    val clip = LocalClipboardManager.current
    ScreenColumn {
        SectionCard(stringResource(R.string.sec_link), stringResource(R.string.sec_link_sub)) {
            OutlinedTextField(
                value = s.linkInput, onValueChange = onLinkInput, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.link_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.linkBusy) {
                    Busy(stringResource(R.string.checking))
                } else {
                    Button(onClick = onLink, enabled = s.linkInput.isNotBlank()) { Text(stringResource(R.string.check)) }
                    OutlinedButton(onClick = { clip.getText()?.text?.let { onLinkInput(it.trim()) } }) { Text(stringResource(R.string.paste)) }
                }
            }
            s.linkResult?.let { FindingList(it) }
        }

        var phrase by rememberSaveable { mutableStateOf(false) }
        var len by rememberSaveable { mutableFloatStateOf(20f) }
        var words by rememberSaveable { mutableFloatStateOf(6f) }
        var symbols by rememberSaveable { mutableStateOf(true) }
        SectionCard(stringResource(R.string.sec_gen), stringResource(R.string.sec_gen_sub)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !phrase, onClick = { phrase = false }, label = { Text(stringResource(R.string.gen_password)) })
                FilterChip(selected = phrase, onClick = { phrase = true }, label = { Text(stringResource(R.string.gen_passphrase)) })
            }
            if (phrase) {
                Text(stringResource(R.string.gen_words, words.roundToInt()), style = MaterialTheme.typography.bodyMedium)
                Slider(value = words, onValueChange = { words = it }, valueRange = 4f..10f, steps = 5)
            } else {
                Text(stringResource(R.string.gen_length, len.roundToInt()), style = MaterialTheme.typography.bodyMedium)
                Slider(value = len, onValueChange = { len = it }, valueRange = 8f..64f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.gen_symbols), modifier = Modifier.weight(1f))
                    Switch(checked = symbols, onCheckedChange = { symbols = it })
                }
            }
            Button(onClick = { if (phrase) onPassphrase(words.roundToInt()) else onPassword(len.roundToInt(), symbols) }) {
                Text(stringResource(R.string.gen_do))
            }
            if (s.generated.isNotEmpty()) {
                SelectableMono(s.generated)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.gen_bits, s.generatedBits), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { clip.setText(AnnotatedString(s.generated)) }) { Text(stringResource(R.string.copy)) }
                }
            }
        }

        SectionCard(stringResource(R.string.sec_photos), stringResource(R.string.sec_photos_sub)) {
            val p = s.photos
            if (p.scanning) {
                Busy(stringResource(R.string.photos_scanning, p.scanned))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Button(onClick = onScanPhotos) { Text(stringResource(if (p.found == null) R.string.photos_scan else R.string.scan_again)) }
            }
            p.found?.let { found ->
                if (found.isEmpty()) {
                    FindingRow(Finding(Area.TOOLS, Severity.OK, stringResource(R.string.photos_none), pluralStringResource(R.plurals.photos_scanned, p.scanned, p.scanned)))
                } else {
                    FindingRow(
                        Finding(
                            Area.TOOLS, Severity.WARNING,
                            pluralStringResource(R.plurals.photos_found, found.size, found.size),
                            found.take(15).joinToString("\n") { "• ${it.name} (%.4f, %.4f)".format(it.lat, it.lon) } + if (found.size > 15) "\n• … (+${found.size - 15})" else "",
                            listOf(stringResource(R.string.photos_a1), stringResource(R.string.photos_a2)),
                        ),
                    )
                    Button(onClick = onRemoveGps) { Text(pluralStringResource(R.plurals.photos_remove, found.size, found.size)) }
                }
            }
            p.removed?.let { n ->
                Text(pluralStringResource(R.plurals.photos_removed, n, n), color = Brand.Ok, style = MaterialTheme.typography.bodyMedium)
                if (p.failed > 0) Text(pluralStringResource(R.plurals.photos_failed, p.failed, p.failed), color = Brand.Warn, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SelectableMono(text: String) {
    androidx.compose.foundation.text.selection.SelectionContainer {
        Text(text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
    }
}

// ───────────────────────── Informazioni ─────────────────────────

@Composable
fun AboutScreen() {
    val uri = LocalUriHandler.current
    ScreenColumn {
        SectionCard("BoxSentry ${BuildConfig.VERSION_NAME}", stringResource(R.string.about_sub)) {
            Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { uri.openUri("https://github.com/marcogiannini/boxsentry-android") }) { Text("GitHub") }
                OutlinedButton(onClick = { uri.openUri("https://marcosbox.com") }) { Text("Marco's Box") }
            }
        }
        SectionCard(stringResource(R.string.about_privacy)) {
            Text(stringResource(R.string.about_privacy_text), style = MaterialTheme.typography.bodyMedium)
        }
        SectionCard(stringResource(R.string.about_services)) {
            Text(
                listOf(
                    "XposedOrNot — xposedornot.com",
                    "LeakCheck — leakcheck.io",
                    "Have I Been Pwned (Pwned Passwords) — haveibeenpwned.com",
                    "Shodan InternetDB — internetdb.shodan.io",
                    "ipify — ipify.org",
                    "OpenPhish — openphish.com",
                    "Phishing Army — phishing.army",
                    "RDAP — rdap.org",
                    "EFF Large Wordlist (CC BY 3.0) — eff.org",
                ).joinToString("\n") { "• $it" },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        SectionCard(stringResource(R.string.disclaimer_title)) {
            Text(stringResource(R.string.disclaimer_text), style = MaterialTheme.typography.bodyMedium)
        }
        Text(stringResource(R.string.about_license), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
