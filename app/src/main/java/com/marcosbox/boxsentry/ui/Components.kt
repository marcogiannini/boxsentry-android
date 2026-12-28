package com.marcosbox.boxsentry.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.Ignored
import com.marcosbox.boxsentry.checks.Severity

@Composable
fun SectionCard(title: String? = null, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
fun SeverityDot(sev: Severity) {
    Box(Modifier.size(10.dp).clip(CircleShape).background(sev.color()))
}

@Composable
fun severityLabel(sev: Severity): String = stringResource(
    when (sev) {
        Severity.OK -> R.string.sev_ok
        Severity.INFO -> R.string.sev_info
        Severity.WARNING -> R.string.sev_warning
        Severity.CRITICAL -> R.string.sev_critical
    },
)

/** Un risultato: si apre toccandolo per vedere dettagli e consigli. Con [onIgnore] si può smettere di vederlo. */
@Composable
fun FindingRow(f: Finding, onIgnore: ((Finding, String?) -> Unit)? = null) {
    var open by rememberSaveable(f.title) { mutableStateOf(f.severity >= Severity.WARNING) }
    val expandable = f.detail.isNotBlank() || f.advice.isNotEmpty()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = expandable) { open = !open }
            .padding(12.dp)
            .animateContentSize(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SeverityDot(f.severity)
            Spacer(Modifier.width(10.dp))
            Text(f.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(severityLabel(f.severity), style = MaterialTheme.typography.labelSmall, color = f.severity.color())
        }
        if (open && expandable) {
            if (f.detail.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(f.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (f.advice.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.what_to_do), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                f.advice.forEach { Text("→ $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
            }
            if (onIgnore != null && Ignored.canIgnore(f)) IgnoreActions(f, onIgnore)
        }
    }
}

/** «La conosco»: una riga per ogni app del risultato, con una conferma prima di ignorare l'avviso. */
@Composable
private fun IgnoreActions(f: Finding, onIgnore: (Finding, String?) -> Unit) {
    val ctx = LocalContext.current
    var pick by rememberSaveable(f.id) { mutableStateOf(false) }
    // Pacchetto da confermare; vuoto per le impostazioni del telefono, che non riguardano un'app.
    var asking by rememberSaveable(f.id) { mutableStateOf<String?>(null) }
    Spacer(Modifier.height(4.dp))
    when {
        f.subjects.isEmpty() -> TextButton(onClick = { asking = "" }) { Text(stringResource(R.string.ign_this)) }
        !pick -> TextButton(onClick = { pick = true }) { Text(stringResource(R.string.ign_which)) }
        else -> f.subjects.forEach { pkg ->
            val label = remember(pkg) { Ignored.label(ctx, pkg) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { asking = pkg }) { Text(stringResource(R.string.ign_app)) }
            }
        }
    }
    asking?.let { pkg ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(stringResource(R.string.ign_ask)) },
            text = { Text(if (pkg.isEmpty()) stringResource(R.string.ign_ask_dev) else stringResource(R.string.ign_ask_app, remember(pkg) { Ignored.label(ctx, pkg) })) },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    onIgnore(f, pkg.ifEmpty { null })
                }) { Text(stringResource(R.string.ign_this)) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(R.string.ign_cancel)) } },
        )
    }
}

@Composable
fun FindingList(items: List<Finding>, onIgnore: ((Finding, String?) -> Unit)? = null) {
    // Prima i problemi gravi, poi quelli da sistemare, poi il resto.
    items.sortedByDescending { it.severity }.forEach { FindingRow(it, onIgnore) }
}

@Composable
fun ScoreRing(score: Int?, sizeDp: Int = 150) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val col = score?.let { scoreColor(it) } ?: track
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(sizeDp.dp)) {
        Canvas(Modifier.size(sizeDp.dp).padding(8.dp)) {
            val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 135f, 270f, false, style = stroke)
            if (score != null) drawArc(col, 135f, 270f * score / 100f, false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(score?.toString() ?: "–", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = col)
            Text("/ 100", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CountChip(sev: Severity, n: Int, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val desc = stringResource(R.string.count_open_desc, severityLabel(sev))
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = onClick != null, onClickLabel = desc, role = Role.Button) { onClick?.invoke() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(n.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = sev.color())
        Text(severityLabel(sev), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
