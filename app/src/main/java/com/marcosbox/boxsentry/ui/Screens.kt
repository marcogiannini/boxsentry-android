package com.marcosbox.boxsentry.ui

import android.text.format.DateUtils
import android.text.format.Formatter
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.marcosbox.boxsentry.BuildConfig
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.Area
import com.marcosbox.boxsentry.checks.CallList
import com.marcosbox.boxsentry.checks.Changes
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.Ignored
import com.marcosbox.boxsentry.checks.Leaks
import com.marcosbox.boxsentry.checks.Protection
import com.marcosbox.boxsentry.checks.History
import com.marcosbox.boxsentry.checks.Sensitive
import com.marcosbox.boxsentry.checks.DomainCheck
import com.marcosbox.boxsentry.checks.SenderCheck
import com.marcosbox.boxsentry.checks.DnsTest
import com.marcosbox.boxsentry.checks.Severity
import com.marcosbox.boxsentry.checks.SpeedTest
import com.marcosbox.boxsentry.checks.Updater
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

// ───────────────────────── Aggiornamenti ─────────────────────────

class MonitorActions(
    val onToggle: (Boolean) -> Unit,
    val onRemoveEmail: (String) -> Unit,
)

class UpdateActions(
    val onCheck: () -> Unit,
    val onDismiss: () -> Unit,
    val onAuto: (Boolean) -> Unit,
    val onOpenPage: (String) -> Unit,
)

/** Versione nuova disponibile: novità e download dal browser. */
@Composable
private fun UpdateAvailable(u: UpdateState, a: UpdateActions, showDismiss: Boolean) {
    val rel = u.release ?: return
    SectionCard(stringResource(R.string.upd_available, rel.version), stringResource(R.string.upd_current, BuildConfig.VERSION_NAME)) {
        val notes = Updater.plainNotes(rel.notes)
        if (notes.isNotBlank()) {
            var open by rememberSaveable { mutableStateOf(false) }
            Text(stringResource(R.string.upd_news), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (open) Int.MAX_VALUE else 6,
                modifier = Modifier.clickable { open = !open },
            )
        }
        Text(stringResource(R.string.upd_how), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { a.onOpenPage(rel.apkUrl) }) { Text(stringResource(R.string.upd_download)) }
            if (showDismiss) TextButton(onClick = a.onDismiss) { Text(stringResource(R.string.upd_later)) }
        }
        TextButton(onClick = { a.onOpenPage(rel.pageUrl) }) { Text(stringResource(R.string.upd_page)) }
    }
}

@Composable
fun HomeScreen(s: UiState, onScan: () -> Unit, onOpen: (Tab) -> Unit, upd: UpdateActions, prot: ProtectionActions, onShareReport: () -> Unit, onShareReportPdf: () -> Unit) {
    var countSheet by rememberSaveable { mutableStateOf<Severity?>(null) }
    countSheet?.let { sev ->
        CountSheet(sev, s.scanFindings.filter { it.severity == sev }, onDismiss = { countSheet = null }) { tab ->
            countSheet = null
            onOpen(tab)
        }
    }
    ScreenColumn {
        if (s.update.release != null && !s.update.dismissed) UpdateAvailable(s.update, upd, showDismiss = true)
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
                        listOf(Severity.CRITICAL, Severity.WARNING, Severity.OK).forEach { sev ->
                            val items = s.scanFindings.filter { it.severity == sev }
                            CountChip(
                                sev, items.size, Modifier.weight(1f),
                                // Ogni contatore apre l'elenco dei suoi risultati, divisi per scheda.
                                onClick = { countSheet = sev },
                            )
                        }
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
                if (s.scanned && !s.scanning) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onShareReport, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.report_share)) }
                        OutlinedButton(onClick = onShareReportPdf, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.report_pdf)) }
                    }
                }
            }
        }
        ProtectionCard(s.protection, prot)
        if (s.history.size >= 2) HistoryCard(s.history)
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

/** Scheda in cui compare un risultato del controllo. */
fun tabOf(area: Area): Tab = when (area) {
    Area.DEVICE, Area.NETWORK -> Tab.PHONE
    Area.APPS -> Tab.APPS
    Area.IDENTITY -> Tab.IDENTITY
    Area.TOOLS -> Tab.TOOLS
}

@Composable
private fun tabLabel(t: Tab): String = stringResource(
    when (t) {
        Tab.PHONE -> R.string.tab_phone
        Tab.APPS -> R.string.tab_apps
        Tab.IDENTITY -> R.string.tab_identity
        Tab.TOOLS -> R.string.tab_tools
        else -> R.string.tab_home
    },
)

/** Elenco dei risultati di un contatore della Panoramica, divisi per scheda, con il pulsante per aprirla. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountSheet(sev: Severity, items: List<Finding>, onDismiss: () -> Unit, onOpen: (Tab) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.count_sheet_title, severityLabel(sev), items.size), style = MaterialTheme.typography.titleLarge, color = sev.color())
            if (items.isEmpty()) {
                Text(stringResource(R.string.count_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items.groupBy { tabOf(it.area) }.forEach { (tab, list) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(tabLabel(tab), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onOpen(tab) }) { Text(stringResource(R.string.count_go_tab, tabLabel(tab))) }
                }
                list.forEach { FindingRow(it) }
            }
        }
    }
}

/** Pagina Ko-fi per le donazioni (Marco's Box). */
const val KOFI_URL = "https://ko-fi.com/marcosbox"
const val AUTHOR_EMAIL = "info@marcosbox.com"
const val BLOG_URL = "https://marcosbox.com"
const val REPO_URL = "https://github.com/marcogiannini/boxsentry-android"

// ───────────────────────── Storico del punteggio ─────────────────────────

@Composable
private fun HistoryCard(points: List<History.Point>) {
    val shown = points.takeLast(30)
    val first = shown.first()
    val last = shown.last()
    val diff = last.score - first.score
    val fmt = remember { java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT) }
    SectionCard(
        stringResource(R.string.hist_title),
        stringResource(
            when {
                diff > 0 -> R.string.hist_up
                diff < 0 -> R.string.hist_down
                else -> R.string.hist_same
            },
            kotlin.math.abs(diff), fmt.format(java.util.Date(first.time)),
        ),
    ) {
        val line = MaterialTheme.colorScheme.primary
        val grid = MaterialTheme.colorScheme.outlineVariant
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val w = size.width
            val h = size.height
            listOf(0, 50, 100).forEach { v ->
                val y = h - h * v / 100f
                drawLine(grid, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), strokeWidth = 1f)
            }
            val step = if (shown.size > 1) w / (shown.size - 1) else w
            val pts = shown.mapIndexed { i, p -> androidx.compose.ui.geometry.Offset(i * step, h - h * p.score / 100f) }
            for (i in 1 until pts.size) drawLine(line, pts[i - 1], pts[i], strokeWidth = 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            pts.forEachIndexed { i, o -> drawCircle(scoreColor(shown[i].score), radius = 7f, center = o) }
        }
        Row {
            Text(fmt.format(java.util.Date(first.time)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.hist_last, last.score), style = MaterialTheme.typography.bodySmall, color = scoreColor(last.score))
        }
    }
}

// ───────────────────────── Protezione attiva ─────────────────────────

class ProtectionActions(
    val onLink: () -> Unit,
    val onDefaultApps: () -> Unit,
    val onOpenSafe: (Boolean) -> Unit,
    val onBrowser: (String) -> Unit,
    val onCalls: () -> Unit,
    val onBlockCalls: (Boolean) -> Unit,
    val onCallList: () -> Unit,
    val onDnsSettings: () -> Unit,
    val onDnsTest: () -> Unit = {},
)

@Composable
private fun StatusLine(on: Boolean, onText: String, offText: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SeverityDot(if (on) Severity.OK else Severity.INFO)
        Spacer(Modifier.width(6.dp))
        Text(if (on) onText else offText, style = MaterialTheme.typography.bodySmall, color = if (on) Brand.Ok else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProtTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SwitchRow(text: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Le tre protezioni attive, con lo stato e il pulsante per attivarle. */
@Composable
private fun ProtectionCard(p: ProtectionState, a: ProtectionActions) {
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var pickBrowser by rememberSaveable { mutableStateOf(false) }
    var dnsHelp by rememberSaveable { mutableStateOf(false) }
    var copied by rememberSaveable { mutableStateOf(false) }
    val active = listOf(p.linkOn, p.callOn, p.dns?.kind == Protection.DnsKind.FILTERING).count { it }
    SectionCard(stringResource(R.string.prot_title), stringResource(R.string.prot_sub, active, 3)) {
        // 1. Link
        ProtTitle(stringResource(R.string.prot_link))
        StatusLine(p.linkOn, stringResource(R.string.prot_link_on), stringResource(R.string.prot_link_off))
        if (p.linkOn) {
            SwitchRow(stringResource(R.string.prot_open_safe), stringResource(R.string.prot_open_safe_sub), p.openSafe, a.onOpenSafe)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.prot_browser, p.browser ?: stringResource(R.string.prot_browser_ask)),
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { pickBrowser = true }) { Text(stringResource(R.string.prot_browser_change)) }
            }
        } else {
            Text(stringResource(R.string.prot_link_how), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = a.onLink) { Text(stringResource(R.string.prot_turn_on)) }
                TextButton(onClick = a.onDefaultApps) { Text(stringResource(R.string.prot_default_apps)) }
            }
        }
        Spacer(Modifier.height(6.dp))

        // 2. Chiamate
        ProtTitle(stringResource(R.string.prot_calls))
        if (!p.callSupported) {
            Text(stringResource(R.string.prot_calls_unsupported), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            StatusLine(p.callOn, stringResource(R.string.prot_calls_on), stringResource(R.string.prot_calls_off))
            if (p.callOn) {
                SwitchRow(stringResource(R.string.prot_block), stringResource(R.string.prot_block_sub), p.blockCalls, a.onBlockCalls)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.cl_count, p.callList.size), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = a.onCallList) { Text(stringResource(R.string.cl_manage)) }
                }
            } else {
                Text(stringResource(R.string.prot_calls_how), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = a.onCalls) { Text(stringResource(R.string.prot_turn_on)) }
            }
        }
        Spacer(Modifier.height(6.dp))

        // 3. DNS
        ProtTitle(stringResource(R.string.prot_dns))
        val d = p.dns
        val dnsOn = d?.kind == Protection.DnsKind.FILTERING
        StatusLine(
            dnsOn,
            stringResource(R.string.prot_dns_on, d?.provider ?: d?.name ?: ""),
            when (d?.kind) {
                Protection.DnsKind.CUSTOM -> stringResource(R.string.prot_dns_custom, d?.provider ?: d?.name ?: "")
                Protection.DnsKind.PLAIN -> stringResource(R.string.prot_dns_plain, d?.provider ?: d?.name ?: "")
                Protection.DnsKind.UNKNOWN -> stringResource(R.string.prot_dns_unknown, d?.name ?: "")
                Protection.DnsKind.VPN -> stringResource(R.string.prot_dns_vpn)
                else -> stringResource(R.string.prot_dns_off)
            },
        )
        // Prova pratica: vale per qualunque DNS, anche un server di casa che dal nome non si riconosce.
        val t = d?.test
        if (t != null && t.verdict != DnsTest.Verdict.UNCLEAR) {
            Text(stringResource(R.string.dns_test_result, t.blocked, t.live), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (t != null) {
            Text(stringResource(R.string.dns_test_unclear), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (p.dnsTesting) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.dns_test_running), style = MaterialTheme.typography.bodySmall)
            }
        } else {
            TextButton(onClick = a.onDnsTest) { Text(stringResource(if (t == null) R.string.dns_test_button else R.string.dns_test_again)) }
        }
        // Con un DNS gestito dall'utente (account, server sconosciuto o VPN) non insistiamo con Quad9.
        val ownDns = d?.kind == Protection.DnsKind.CUSTOM || d?.kind == Protection.DnsKind.UNKNOWN || d?.kind == Protection.DnsKind.VPN
        if (!dnsOn && ownDns && !dnsHelp) {
            TextButton(onClick = { dnsHelp = true }) { Text(stringResource(R.string.prot_dns_alt)) }
        } else if (!dnsOn) {
            if (dnsHelp) {
                Text(stringResource(R.string.prot_dns_steps, Protection.RECOMMENDED_HOST), style = MaterialTheme.typography.bodySmall)
                SelectableMono(Protection.RECOMMENDED_HOST)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        clip.setText(androidx.compose.ui.text.AnnotatedString(Protection.RECOMMENDED_HOST))
                        copied = true
                    }) { Text(stringResource(if (copied) R.string.prot_dns_copied else R.string.prot_dns_copy)) }
                    Button(onClick = a.onDnsSettings) { Text(stringResource(R.string.prot_dns_settings)) }
                }
                Text(stringResource(R.string.prot_dns_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.prot_dns_why), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { dnsHelp = true }) { Text(stringResource(R.string.prot_dns_how)) }
            }
        }
    }
    if (pickBrowser) {
        val list = androidx.compose.runtime.remember { Protection.browsers(ctx) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pickBrowser = false },
            title = { Text(stringResource(R.string.guard_pick)) },
            text = {
                Column {
                    if (list.isEmpty()) Text(stringResource(R.string.guard_no_browser))
                    list.forEach { b ->
                        Text(
                            b.label, style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().clickable {
                                a.onBrowser(b.pkg)
                                pickBrowser = false
                            }.padding(vertical = 10.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickBrowser = false }) { Text(stringResource(R.string.guard_close)) } },
        )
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
fun PhoneScreen(s: UiState, onScan: () -> Unit, ign: IgnoreHandlers) {
    ScreenColumn {
        if (!s.scanned) {
            NotScanned(s, onScan)
            return@ScreenColumn
        }
        SectionCard(stringResource(R.string.sec_device), stringResource(R.string.sec_device_sub)) { FindingList(s.device, ign.onIgnore.takeIf { !s.scanning }) }
        SectionCard(stringResource(R.string.sec_network), stringResource(R.string.sec_network_sub)) {
            if (s.network.isEmpty()) Text(stringResource(R.string.nothing), style = MaterialTheme.typography.bodyMedium) else FindingList(s.network)
        }
        IgnoredCard(s, Area.DEVICE, ign)
        RescanButton(s, onScan)
    }
}

@Composable
private fun RescanButton(s: UiState, onScan: () -> Unit) {
    if (s.scanning) Busy(stringResource(R.string.scanning)) else OutlinedButton(onClick = onScan) { Text(stringResource(R.string.scan_again)) }
}

// ───────────────────────── Avvisi ignorati ─────────────────────────

class IgnoreHandlers(
    val onIgnore: (Finding, String?) -> Unit,
    val onRestore: (String) -> Unit,
)

/** Avvisi segnati come conosciuti, con il pulsante per riattivarli. */
@Composable
private fun IgnoredCard(s: UiState, area: Area, ign: IgnoreHandlers) {
    val items = s.ignored.filter { it.area == area }
    if (items.isEmpty()) return
    SectionCard(stringResource(R.string.ign_title), stringResource(R.string.ign_sub)) {
        items.forEach { i ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(i.label, style = MaterialTheme.typography.bodyMedium)
                    if (i.what.isNotEmpty()) Text(i.what, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { ign.onRestore(i.key) }, enabled = !s.scanning) { Text(stringResource(R.string.ign_restore)) }
            }
        }
    }
}

// ───────────────────────── App ─────────────────────────

/** App nuove e permessi ottenuti dall'ultimo controllo completo. */
@Composable
private fun ChangesCard(c: Changes.Result, onOpenApp: (String) -> Unit) {
    val fmt = remember { java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT) }
    SectionCard(stringResource(R.string.chg_title), stringResource(R.string.chg_since, fmt.format(java.util.Date(c.since)))) {
        if (c.added.isEmpty() && c.gained.isEmpty()) Text(stringResource(R.string.chg_none), style = MaterialTheme.typography.bodyMedium)
        listOf(R.string.chg_added to c.added, R.string.chg_gained to c.gained).forEach { (title, apps) ->
            if (apps.isNotEmpty()) Text(stringResource(title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            apps.forEach { app ->
                val outside = if (app.outside) stringResource(R.string.apps_outside_store) else null
                val powers = app.powers.map { stringResource(it.label) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium)
                        val info = (listOfNotNull(outside) + powers).joinToString(" · ")
                        if (info.isNotEmpty()) {
                            Text(info, style = MaterialTheme.typography.bodySmall, color = if (app.outside) Severity.WARNING.color() else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { onOpenApp(app.pkg) }) { Text(stringResource(R.string.sens_manage)) }
                }
            }
        }
    }
}

@Composable
fun AppsScreen(s: UiState, onScan: () -> Unit, ign: IgnoreHandlers, onOpenApp: (String) -> Unit) {
    ScreenColumn {
        if (!s.scanned) {
            NotScanned(s, onScan)
            return@ScreenColumn
        }
        SectionCard(stringResource(R.string.sec_apps), stringResource(R.string.sec_apps_sub)) { FindingList(s.apps, ign.onIgnore.takeIf { !s.scanning }) }
        s.changes?.let { ChangesCard(it, onOpenApp) }
        s.sensitive?.let { SensitiveCard(it, onOpenApp) }
        IgnoredCard(s, Area.APPS, ign)
        RescanButton(s, onScan)
    }
}

@Composable
private fun SensitiveCard(map: Map<Sensitive.Kind, List<Sensitive.App>>, onOpenApp: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    SectionCard(stringResource(R.string.sens_title), stringResource(R.string.sens_sub)) {
        listOf(
            Sensitive.Kind.LOCATION_ALWAYS to R.string.sens_loc_always,
            Sensitive.Kind.MICROPHONE to R.string.sens_mic,
            Sensitive.Kind.CAMERA to R.string.sens_cam,
            Sensitive.Kind.LOCATION to R.string.sens_loc,
        ).forEach { (k, title) ->
            val apps = map[k].orEmpty()
            Row(
                Modifier.fillMaxWidth().clickable(enabled = apps.isNotEmpty()) { open = if (open == k.name) null else k.name }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SeverityDot(if (k == Sensitive.Kind.LOCATION_ALWAYS && apps.isNotEmpty()) Severity.WARNING else Severity.INFO)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(apps.size.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (apps.isNotEmpty()) {
                    Icon(
                        if (open == k.name) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (open == k.name) {
                apps.forEach { app ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 18.dp)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onOpenApp(app.pkg) }) { Text(stringResource(R.string.sens_manage)) }
                    }
                }
            }
        }
        Text(stringResource(R.string.sens_tip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ───────────────────────── Identità ─────────────────────────

@Composable
fun IdentityScreen(
    s: UiState,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onMonitorEmail: (String) -> Unit,
    onPhone: (String) -> Unit,
    onLeakKey: (String) -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var keyOpen by rememberSaveable { mutableStateOf(false) }
    var key by rememberSaveable { mutableStateOf("") }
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
            val norm = email.trim().lowercase()
            if (s.emailResult != null && Leaks.validEmail(email)) {
                if (norm in s.monitorEmails) {
                    Text(stringResource(R.string.mon_email_watched), style = MaterialTheme.typography.bodySmall, color = Brand.Ok)
                } else {
                    TextButton(onClick = { onMonitorEmail(norm) }) { Text(stringResource(R.string.mon_email_add)) }
                    if (!s.monitorOn) Text(stringResource(R.string.mon_email_needs_on), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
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
        SectionCard(stringResource(R.string.sec_phone_leak), stringResource(R.string.sec_phone_leak_sub)) {
            OutlinedTextField(
                value = phone, onValueChange = { phone = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.num_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
            if (s.phoneBusy) {
                Busy(stringResource(R.string.checking))
            } else {
                Button(onClick = { onPhone(phone) }, enabled = phone.count { it.isDigit() } >= 6) { Text(stringResource(R.string.check)) }
            }
            s.phoneResult?.let { FindingList(it) }
            Text(
                stringResource(if (s.hasLeakKey) R.string.leakkey_set else R.string.leakkey_none),
                style = MaterialTheme.typography.bodySmall, color = if (s.hasLeakKey) Brand.Ok else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (keyOpen) {
                OutlinedTextField(
                    value = key, onValueChange = { key = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.leakkey_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        onLeakKey(key)
                        key = ""
                        keyOpen = false
                    }, enabled = key.isNotBlank()) { Text(stringResource(R.string.leakkey_save)) }
                    if (s.hasLeakKey) {
                        OutlinedButton(onClick = {
                            onLeakKey("")
                            keyOpen = false
                        }) { Text(stringResource(R.string.leakkey_remove)) }
                    }
                }
                Text(stringResource(R.string.leakkey_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                TextButton(onClick = { keyOpen = true }) { Text(stringResource(if (s.hasLeakKey) R.string.leakkey_change else R.string.leakkey_add)) }
            }
        }
    }
}

// ───────────────────────── Strumenti ─────────────────────────

/** Azioni che passano dall'Activity (permessi, fotocamera, scelta di file). */
class ToolActions(
    val onScanPhotos: () -> Unit,
    val onRemoveGps: () -> Unit,
    val onQrCamera: () -> Unit,
    val onQrImage: () -> Unit,
    val onPickFile: () -> Unit,
)

fun toolTitle(t: Tool): Int = when (t) {
    Tool.SCAMMED -> R.string.sec_scam
    Tool.LINK -> R.string.sec_link
    Tool.MESSAGE -> R.string.sec_msg
    Tool.SENDER -> R.string.sec_sender
    Tool.DOMAIN -> R.string.sec_domain
    Tool.QR -> R.string.sec_qr
    Tool.NUMBER -> R.string.sec_num
    Tool.IBAN -> R.string.sec_iban
    Tool.FILE -> R.string.sec_file
    Tool.SPEED -> R.string.sec_speed
    Tool.GENERATOR -> R.string.sec_gen
    Tool.PHOTOS -> R.string.sec_photos
}

private fun toolShort(t: Tool): Int = when (t) {
    Tool.SCAMMED -> R.string.tool_scam_short
    Tool.LINK -> R.string.tool_link_short
    Tool.MESSAGE -> R.string.tool_msg_short
    Tool.SENDER -> R.string.tool_sender_short
    Tool.DOMAIN -> R.string.tool_domain_short
    Tool.QR -> R.string.tool_qr_short
    Tool.NUMBER -> R.string.tool_num_short
    Tool.IBAN -> R.string.tool_iban_short
    Tool.FILE -> R.string.tool_file_short
    Tool.SPEED -> R.string.tool_speed_short
    Tool.GENERATOR -> R.string.tool_gen_short
    Tool.PHOTOS -> R.string.tool_photos_short
}

private fun toolIcon(t: Tool): ImageVector = when (t) {
    Tool.SCAMMED -> Icons.Filled.Warning
    Tool.LINK -> Icons.Filled.Share
    Tool.MESSAGE -> Icons.Filled.Email
    Tool.SENDER -> Icons.Filled.AccountCircle
    Tool.DOMAIN -> Icons.Filled.Settings
    Tool.QR -> Icons.Filled.Search
    Tool.NUMBER -> Icons.Filled.Call
    Tool.IBAN -> Icons.Filled.AccountBox
    Tool.FILE -> Icons.Filled.CheckCircle
    Tool.SPEED -> Icons.Filled.PlayArrow
    Tool.GENERATOR -> Icons.Filled.Lock
    Tool.PHOTOS -> Icons.Filled.LocationOn
}

@Composable
fun ToolsScreen(s: UiState, vm: MainViewModel, actions: ToolActions) {
    when (s.tool) {
        null -> ToolsMenu(vm::openTool)
        Tool.SCAMMED -> ScamGuide { vm.select(Tab.APPS) }
        Tool.LINK -> LinkTool(s, vm)
        Tool.MESSAGE -> MessageTool(s, vm)
        Tool.SENDER -> SenderTool(s, vm)
        Tool.DOMAIN -> DomainTool(s, vm)
        Tool.QR -> QrTool(s, actions)
        Tool.NUMBER -> NumberTool(s, vm)
        Tool.IBAN -> IbanTool(s, vm)
        Tool.FILE -> FileTool(s, vm, actions)
        Tool.SPEED -> SpeedTool(s, vm)
        Tool.GENERATOR -> GeneratorTool(s, vm)
        Tool.PHOTOS -> PhotosTool(s, actions)
    }
}

@Composable
private fun ToolsMenu(onOpen: (Tool) -> Unit) {
    ScreenColumn {
        Tool.values().forEach { t ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(t) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(toolIcon(t), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(toolTitle(t)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(toolShort(t)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ───────── «Mi hanno truffato: cosa faccio?» ─────────

@Composable
private fun ScamGuide(onApps: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(-1) }
    val cases = listOf(
        R.string.scam_card to R.string.scam_card_steps,
        R.string.scam_transfer to R.string.scam_transfer_steps,
        R.string.scam_account to R.string.scam_account_steps,
        R.string.scam_remote to R.string.scam_remote_steps,
        R.string.scam_sim to R.string.scam_sim_steps,
        R.string.scam_report to R.string.scam_report_steps,
    )
    ScreenColumn {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Brand.Crit.copy(alpha = 0.14f)),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.scam_intro_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.scam_intro), style = MaterialTheme.typography.bodyMedium)
            }
        }
        cases.forEachIndexed { i, (title, steps) ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(if (open == i) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (open == i) {
                        stringResource(steps).split("\n").filter { it.isNotBlank() }.forEachIndexed { n, line ->
                            Row {
                                Text("${n + 1}.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(24.dp))
                                Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                        }
                        if (steps == R.string.scam_remote_steps) {
                            OutlinedButton(onClick = onApps) { Text(stringResource(R.string.scam_check_apps)) }
                        }
                    }
                }
            }
        }
        Text(stringResource(R.string.scam_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PasteButton(onPaste: (String) -> Unit) {
    val clip = LocalClipboardManager.current
    OutlinedButton(onClick = { clip.getText()?.text?.let { onPaste(it.trim()) } }) { Text(stringResource(R.string.paste)) }
}

@Composable
private fun LinkTool(s: UiState, vm: MainViewModel) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_link_sub)) {
            OutlinedTextField(
                value = s.linkInput, onValueChange = vm::setLinkInput, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.link_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.linkBusy) {
                    Busy(stringResource(R.string.checking))
                } else {
                    Button(onClick = { vm.checkLink() }, enabled = s.linkInput.isNotBlank()) { Text(stringResource(R.string.check)) }
                    PasteButton(vm::setLinkInput)
                }
            }
        }
        s.linkResult?.let { FindingList(it) }
    }
}

@Composable
private fun MessageTool(s: UiState, vm: MainViewModel) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_msg_sub)) {
            OutlinedTextField(
                value = s.msgInput, onValueChange = vm::setMsgInput, minLines = 4, maxLines = 10, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.msg_hint)) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.msgBusy) {
                    Busy(stringResource(R.string.checking))
                } else {
                    Button(onClick = vm::checkMessage, enabled = s.msgInput.isNotBlank()) { Text(stringResource(R.string.check)) }
                    PasteButton(vm::setMsgInput)
                }
            }
        }
        s.msgResult?.let { FindingList(it) }
    }
}

@Composable
private fun SenderTool(s: UiState, vm: MainViewModel) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_sender_sub)) {
            OutlinedTextField(
                value = s.senderInput, onValueChange = vm::setSenderInput, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.sender_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.senderBusy) {
                    Busy(stringResource(R.string.checking))
                } else {
                    Button(onClick = vm::checkSender, enabled = SenderCheck.valid(s.senderInput)) { Text(stringResource(R.string.check)) }
                    PasteButton(vm::setSenderInput)
                }
            }
        }
        s.senderResult?.let { FindingList(it) }
    }
}

@Composable
private fun DomainTool(s: UiState, vm: MainViewModel) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_domain_sub)) {
            OutlinedTextField(
                value = s.domainInput, onValueChange = vm::setDomainInput, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.domain_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.domainBusy) {
                    Busy(stringResource(R.string.checking))
                } else {
                    Button(onClick = vm::checkDomain, enabled = DomainCheck.valid(s.domainInput)) { Text(stringResource(R.string.check)) }
                    PasteButton(vm::setDomainInput)
                }
            }
        }
        s.domainResult?.let { FindingList(it) }
    }
}

@Composable
private fun SpeedValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SpeedTool(s: UiState, vm: MainViewModel) {
    val sp = s.speed
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_speed_sub)) {
            if (sp.running) {
                Busy(
                    stringResource(
                        when (sp.phase) {
                            SpeedTest.Phase.DOWNLOAD -> R.string.speed_download_now
                            SpeedTest.Phase.UPLOAD -> R.string.speed_upload_now
                            else -> R.string.speed_ping_now
                        },
                    ),
                )
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Button(onClick = vm::runSpeedTest) { Text(stringResource(if (sp.result == null) R.string.speed_start else R.string.speed_again)) }
            }
            if (sp.failed) Text(stringResource(R.string.speed_error), color = Brand.Warn, style = MaterialTheme.typography.bodyMedium)
        }
        sp.result?.let { r ->
            SectionCard(stringResource(R.string.speed_result), r.server?.let { stringResource(R.string.speed_server, it) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SpeedValue(stringResource(R.string.speed_down), "%.0f Mbps".format(r.downMbps), Modifier.weight(1f))
                    SpeedValue(stringResource(R.string.speed_up), "%.0f Mbps".format(r.upMbps), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SpeedValue(stringResource(R.string.speed_ping), "%.0f ms".format(r.pingMs), Modifier.weight(1f))
                    SpeedValue(stringResource(R.string.speed_jitter), "%.1f ms".format(r.jitterMs), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QrTool(s: UiState, actions: ToolActions) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_qr_sub)) {
            if (s.qr.busy) {
                Busy(stringResource(R.string.checking))
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = actions.onQrCamera) { Text(stringResource(R.string.qr_camera)) }
                    OutlinedButton(onClick = actions.onQrImage) { Text(stringResource(R.string.qr_image)) }
                }
            }
        }
        if (s.qr.notFound) {
            FindingRow(Finding(Area.TOOLS, Severity.INFO, stringResource(R.string.qr_none), stringResource(R.string.qr_none_detail)))
        }
        s.qr.text?.let { text ->
            SectionCard(stringResource(R.string.qr_content)) { SelectableMono(text, small = true) }
        }
        s.qr.result?.let { FindingList(it) }
    }
}

@Composable
private fun NumberTool(s: UiState, vm: MainViewModel) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_num_sub)) {
            OutlinedTextField(
                value = s.numInput, onValueChange = vm::setNumInput, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.num_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::checkNumber, enabled = s.numInput.any { it.isDigit() }) { Text(stringResource(R.string.check)) }
                PasteButton(vm::setNumInput)
            }
        }
        s.numResult?.let { result ->
            FindingList(result)
            val number = remember(s.numInput) { vm.listNumber(s.numInput) }
            if (number != null) {
                val rule = CallList.Rule(number, prefix = false)
                if (rule in s.protection.callList) {
                    OutlinedButton(onClick = { vm.unblock(rule) }) { Text(stringResource(R.string.cl_unblock)) }
                } else {
                    Button(onClick = { vm.blockNumber(s.numInput) }) { Text(stringResource(R.string.cl_block)) }
                }
            }
        }
        CallListCard(s, vm)
    }
}

/** Numeri e prefissi che l'utente ha scelto di bloccare. */
@Composable
private fun CallListCard(s: UiState, vm: MainViewModel) {
    val p = s.protection
    var askClear by rememberSaveable { mutableStateOf(false) }
    SectionCard(stringResource(R.string.cl_title), stringResource(R.string.cl_sub)) {
        when {
            !p.callSupported -> Text(stringResource(R.string.prot_calls_unsupported), style = MaterialTheme.typography.bodyMedium, color = Severity.WARNING.color())
            !p.callOn -> Text(stringResource(R.string.cl_off), style = MaterialTheme.typography.bodyMedium, color = Severity.WARNING.color())
        }
        OutlinedTextField(
            value = s.prefixInput, onValueChange = vm::setPrefixInput, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.cl_prefix_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
        val prefix = remember(s.prefixInput) { vm.listPrefix(s.prefixInput) }
        if (prefix != null) {
            if (prefix.tooShort) {
                Text(stringResource(R.string.cl_prefix_short), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.cl_prefix_preview, prefix.value), style = MaterialTheme.typography.bodySmall)
                if (prefix.wide) Text(stringResource(R.string.cl_prefix_wide), style = MaterialTheme.typography.bodySmall, color = Severity.WARNING.color())
            }
        }
        Button(onClick = vm::blockPrefix, enabled = prefix != null && !prefix.tooShort) { Text(stringResource(R.string.cl_prefix_add)) }
        p.callList.forEach { rule ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (rule.prefix) "${rule.value}…" else rule.value, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(if (rule.prefix) R.string.cl_is_prefix else R.string.cl_is_number), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { vm.unblock(rule) }) { Text(stringResource(R.string.cl_remove)) }
            }
        }
        if (p.callList.isNotEmpty()) TextButton(onClick = { askClear = true }) { Text(stringResource(R.string.cl_clear)) }
        Text(stringResource(R.string.cl_privacy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (askClear) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { askClear = false },
            text = { Text(stringResource(R.string.cl_clear_ask)) },
            confirmButton = {
                TextButton(onClick = {
                    askClear = false
                    vm.clearCallList()
                }) { Text(stringResource(R.string.cl_clear)) }
            },
            dismissButton = { TextButton(onClick = { askClear = false }) { Text(stringResource(R.string.ign_cancel)) } },
        )
    }
}

@Composable
private fun IbanTool(s: UiState, vm: MainViewModel) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_iban_sub)) {
            OutlinedTextField(
                value = s.ibanInput, onValueChange = vm::setIbanInput, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.iban_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false, capitalization = KeyboardCapitalization.Characters),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::checkIban, enabled = s.ibanInput.count { it.isLetterOrDigit() } >= 5) { Text(stringResource(R.string.check)) }
                PasteButton(vm::setIbanInput)
            }
        }
        s.ibanResult?.let { FindingList(it) }
    }
}

@Composable
private fun FileTool(s: UiState, vm: MainViewModel, actions: ToolActions) {
    val f = s.file
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_file_sub)) {
            OutlinedTextField(
                value = f.expected, onValueChange = vm::setFileExpected, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.file_expected_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false),
            )
            if (f.busy) {
                Busy(stringResource(R.string.file_reading))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = actions.onPickFile) { Text(stringResource(R.string.file_pick)) }
                    PasteButton(vm::setFileExpected)
                }
            }
        }
        if (f.failed) FindingRow(Finding(Area.TOOLS, Severity.INFO, stringResource(R.string.file_failed)))
        f.picked?.let { p ->
            SectionCard(p.name, Formatter.formatShortFileSize(LocalContext.current, p.size)) {
                Text("SHA-256", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                SelectableMono(p.hashes.sha256, small = true)
                Text("SHA-1", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                SelectableMono(p.hashes.sha1, small = true)
                Text("MD5", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                SelectableMono(p.hashes.md5, small = true)
            }
            if (p.findings.isNotEmpty()) FindingList(p.findings)
        }
    }
}

@Composable
private fun GeneratorTool(s: UiState, vm: MainViewModel) {
    var phrase by rememberSaveable { mutableStateOf(false) }
    var len by rememberSaveable { mutableFloatStateOf(20f) }
    var words by rememberSaveable { mutableFloatStateOf(6f) }
    var symbols by rememberSaveable { mutableStateOf(true) }
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_gen_sub)) {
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
            Button(onClick = { if (phrase) vm.generatePassphrase(words.roundToInt()) else vm.generatePassword(len.roundToInt(), symbols) }) {
                Text(stringResource(R.string.gen_do))
            }
            if (s.generated.isNotEmpty()) {
                SelectableMono(s.generated)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.gen_bits, s.generatedBits), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.copySecret(s.generated) }) { Text(stringResource(R.string.copy)) }
                }
                if (s.copiedSecret) {
                    Text(stringResource(R.string.gen_copied), style = MaterialTheme.typography.bodySmall, color = Brand.Ok)
                }
            }
        }
    }
}

@Composable
private fun PhotosTool(s: UiState, actions: ToolActions) {
    ScreenColumn {
        SectionCard(subtitle = stringResource(R.string.sec_photos_sub)) {
            val p = s.photos
            if (p.scanning) {
                Busy(stringResource(R.string.photos_scanning, p.scanned))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Button(onClick = actions.onScanPhotos) { Text(stringResource(if (p.found == null) R.string.photos_scan else R.string.scan_again)) }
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
                    Button(onClick = actions.onRemoveGps) { Text(pluralStringResource(R.plurals.photos_remove, found.size, found.size)) }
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
private fun SelectableMono(text: String, small: Boolean = false) {
    androidx.compose.foundation.text.selection.SelectionContainer {
        Text(
            text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold,
            style = if (small) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
        )
    }
}

// ───────────────────────── Informazioni ─────────────────────────

@Composable
fun AboutScreen(s: UiState, upd: UpdateActions, mon: MonitorActions) {
    val uri = LocalUriHandler.current
    val u = s.update
    ScreenColumn {
        if (u.release != null) UpdateAvailable(u, upd, showDismiss = false)
        val ctx = LocalContext.current
        AuthorCard()
        SectionCard(stringResource(R.string.theme_title)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ThemeMode.DARK to R.string.theme_dark, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.SYSTEM to R.string.theme_system).forEach { (m, label) ->
                    FilterChip(selected = ThemePref.mode == m, onClick = { ThemePref.set(ctx, m) }, label = { Text(stringResource(label)) })
                }
            }
        }
        SectionCard(stringResource(R.string.mon_title)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.mon_switch), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.mon_switch_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = s.monitorOn, onCheckedChange = mon.onToggle)
            }
            Text(stringResource(R.string.mon_emails), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            if (s.monitorEmails.isEmpty()) {
                Text(stringResource(R.string.mon_emails_none), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                s.monitorEmails.forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(e, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { mon.onRemoveEmail(e) }) { Text(stringResource(R.string.mon_email_remove)) }
                    }
                }
            }
        }
        SectionCard(stringResource(R.string.upd_title)) {
            if (u.store != null) {
                Text(stringResource(R.string.upd_store, u.store), style = MaterialTheme.typography.bodyMedium)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.upd_auto), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.upd_auto_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = u.auto, onCheckedChange = upd.onAuto)
                }
                if (u.checking) {
                    Busy(stringResource(R.string.upd_checking))
                } else {
                    OutlinedButton(onClick = upd.onCheck) { Text(stringResource(R.string.upd_check)) }
                }
                if (u.upToDate) Text(stringResource(R.string.upd_latest, BuildConfig.VERSION_NAME), color = Brand.Ok, style = MaterialTheme.typography.bodyMedium)
                if (u.release == null && u.failed) Text(stringResource(R.string.upd_error_net), color = Brand.Warn, style = MaterialTheme.typography.bodyMedium)
            }
        }
        SectionCard("BoxSentry ${BuildConfig.VERSION_NAME}", stringResource(R.string.about_sub)) {
            Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
        }
        // Su Google Play niente link per le donazioni: le regole sui pagamenti non lo consentono.
        if (!BuildConfig.PLAY) {
            SectionCard(stringResource(R.string.donate_title)) {
                Text(stringResource(R.string.donate_text), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { uri.openUri(KOFI_URL) }) { Text(stringResource(R.string.donate_button)) }
            }
        }
        SectionCard(stringResource(R.string.about_privacy)) {
            Text(stringResource(R.string.about_privacy_text), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.about_privacy_guard), style = MaterialTheme.typography.bodyMedium)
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
                    "StopForumSpam — stopforumspam.com",
                    "disposable-email-domains — github.com/disposable-email-domains",
                    "2fa.directory — 2fa.directory",
                    "Cloudflare DNS-over-HTTPS / Speed Test — cloudflare.com",
                    "Team Cymru IP to ASN — team-cymru.com",
                    "ZXing (Apache 2.0) — github.com/zxing/zxing",
                    "GitHub Releases — github.com",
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

/** Chi ha creato l'app e come contattarlo: email, blog e codice sorgente. */
@Composable
private fun AuthorCard() {
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    SectionCard(stringResource(R.string.author_title)) {
        Text(stringResource(R.string.author_by), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.author_text), style = MaterialTheme.typography.bodyMedium)
        AuthorLink(stringResource(R.string.author_email), AUTHOR_EMAIL) {
            val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$AUTHOR_EMAIL"))
                .putExtra(Intent.EXTRA_SUBJECT, "BoxSentry ${BuildConfig.VERSION_NAME}")
            runCatching { ctx.startActivity(i) }
        }
        AuthorLink(stringResource(R.string.author_blog), "marcosbox.com") { uri.openUri(BLOG_URL) }
        AuthorLink(stringResource(R.string.author_source), "github.com/marcogiannini/boxsentry-android") { uri.openUri(REPO_URL) }
    }
}

@Composable
private fun AuthorLink(label: String, value: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}
