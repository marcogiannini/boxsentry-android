package com.marcosbox.boxsentry.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.CallGuard
import com.marcosbox.boxsentry.checks.Sensitive
import com.marcosbox.boxsentry.checks.Protection

/** Versione dell'avviso: se cambia il testo, va riaccettato. */
private const val DISCLAIMER_VERSION = 1

/** Strumento da aprire (nome di [Tool]), usato dalle scorciatoie e dal riquadro rapido. */
const val EXTRA_TOOL = "tool"

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePref.load(this)
        applyBars()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleShare(intent)
        setContent {
            BoxSentryTheme {
                // Barre di sistema chiare o scure come il tema scelto nell'app.
                androidx.compose.runtime.LaunchedEffect(ThemePref.mode) { applyBars() }
                App(vm)
            }
        }
    }

    private fun applyBars() {
        val dark = when (ThemePref.mode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
        val style = if (dark) {
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onResume() {
        super.onResume()
        // Lo stato dei ruoli e del DNS può cambiare nelle impostazioni di sistema.
        vm.refreshProtection()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    private fun handleShare(intent: Intent?) {
        val i = intent ?: return
        // Scorciatoie dell'icona e riquadro delle impostazioni rapide: aprono uno strumento.
        i.getStringExtra(EXTRA_TOOL)?.let { name -> runCatching { Tool.valueOf(name) }.getOrNull()?.let { vm.openTool(it) } }
        // Notifica del filtro chiamate: controllo del numero che ha chiamato.
        i.getStringExtra(CallGuard.EXTRA_NUMBER)?.let { vm.checkNumberFrom(it) }
        if (i.action != Intent.ACTION_SEND) return
        val type = i.type.orEmpty()
        when {
            type.startsWith("text/") -> i.getStringExtra(Intent.EXTRA_TEXT)?.let { vm.shared(it) }
            type.startsWith("image/") -> IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)?.let { vm.sharedImage(it) }
        }
    }
}

private fun photoPermissions(): Array<String> = buildList {
    add(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE)
    if (Build.VERSION.SDK_INT >= 29) add(Manifest.permission.ACCESS_MEDIA_LOCATION)
}.toTypedArray()

private fun hasPhotoAccess(ctx: Context): Boolean {
    val read = if (Build.VERSION.SDK_INT >= 33) {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            (Build.VERSION.SDK_INT >= 34 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED)
    } else {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
    return read
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: MainViewModel) {
    val s by vm.state.collectAsState()
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE) }
    var accepted by remember { mutableStateOf(prefs.getInt("disclaimer", 0) >= DISCLAIMER_VERSION) }
    var photoDenied by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasPhotoAccess(ctx)) vm.scanPhotos() else photoDenied = true
    }
    var pending by remember { mutableStateOf(emptyList<android.net.Uri>()) }
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) vm.removeGps(pending)
    }

    // Strumenti: si apre con la foto scattata, con un'immagine della Galleria o con un file qualsiasi.
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = cameraUri
        if (ok && u != null) vm.qrFromUri(u)
    }
    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.qrFromUri(uri)
    }
    // Permesso per le notifiche del controllo automatico (Android 13 e successivi).
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // Ruoli di sistema: app per i link e filtro chiamate.
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refreshProtection() }
    fun askRole(role: String) {
        val req = Protection.roleRequest(ctx, role)
        if (req == null) {
            Protection.openDefaultApps(ctx)
        } else {
            try {
                roleLauncher.launch(req)
            } catch (e: ActivityNotFoundException) {
                Protection.openDefaultApps(ctx)
            }
        }
    }
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val prot = ProtectionActions(
        onLink = { askRole(Protection.ROLE_BROWSER) },
        onDefaultApps = { Protection.openDefaultApps(ctx) },
        onOpenSafe = vm::setOpenSafe,
        onBrowser = vm::setBrowser,
        onCalls = {
            askNotifications()
            askRole(Protection.ROLE_CALLS)
        },
        onBlockCalls = vm::setBlockCalls,
        onCallList = { vm.openTool(Tool.NUMBER) },
        onDnsSettings = { Protection.openDnsSettings(ctx) },
        onDnsTest = vm::testDns,
    )
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.checkFile(uri)
    }

    val ign = remember(vm) { IgnoreHandlers(onIgnore = vm::ignore, onRestore = vm::restore) }

    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val upd = UpdateActions(
        onCheck = { vm.checkUpdates(manual = true) },
        onDismiss = { vm.dismissUpdate() },
        onAuto = vm::setAutoUpdate,
        onOpenPage = { url -> runCatching { uriHandler.openUri(url) } },
    )

    BackHandler(enabled = s.tab != Tab.HOME || s.tool != null) {
        if (s.tool != null) vm.closeTool() else vm.select(Tab.HOME)
    }

    if (!accepted) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.disclaimer_title)) },
            text = { Text(stringResource(R.string.disclaimer_text), modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                Button(onClick = {
                    prefs.edit().putInt("disclaimer", DISCLAIMER_VERSION).apply()
                    accepted = true
                }) { Text(stringResource(R.string.disclaimer_accept)) }
            },
            dismissButton = { TextButton(onClick = { (ctx as? Activity)?.finish() }) { Text(stringResource(R.string.disclaimer_exit)) } },
        )
    }
    if (photoDenied) {
        AlertDialog(
            onDismissRequest = { photoDenied = false },
            text = { Text(stringResource(R.string.photos_denied)) },
            confirmButton = { TextButton(onClick = { photoDenied = false }) { Text("OK") } },
        )
    }

    val tabs = listOf(
        Triple(Tab.HOME, Icons.Filled.Home, R.string.tab_home),
        Triple(Tab.PHONE, Icons.Filled.Phone, R.string.tab_phone),
        Triple(Tab.APPS, Icons.AutoMirrored.Filled.List, R.string.tab_apps),
        Triple(Tab.IDENTITY, Icons.Filled.Person, R.string.tab_identity),
        Triple(Tab.TOOLS, Icons.Filled.Build, R.string.tab_tools),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (s.tab == Tab.TOOLS && s.tool != null) {
                        IconButton(onClick = { vm.closeTool() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                    } else if (s.tab == Tab.ABOUT) {
                        IconButton(onClick = { vm.select(Tab.HOME) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                    } else {
                        Image(
                            painterResource(R.drawable.ic_logo), null,
                            Modifier.padding(start = 12.dp).size(32.dp).clip(RoundedCornerShape(8.dp)),
                        )
                    }
                },
                title = {
                    val tool = s.tool
                    Text(
                        when {
                            s.tab == Tab.ABOUT -> stringResource(R.string.about)
                            s.tab == Tab.TOOLS && tool != null -> stringResource(toolTitle(tool))
                            else -> "BoxSentry"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (s.tab != Tab.ABOUT) IconButton(onClick = { vm.select(Tab.ABOUT) }) { Icon(Icons.Filled.Info, stringResource(R.string.about)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                tabs.forEach { (tab, icon, label) -> NavItem(s.tab == tab, icon, stringResource(label)) { vm.select(tab) } }
            }
        },
    ) { pad ->
        // Con la tastiera aperta l'area si accorcia (imePadding), così la pagina scorre e il campo
        // che si sta scrivendo resta visibile sopra la tastiera.
        androidx.compose.foundation.layout.Box(Modifier.padding(pad).consumeWindowInsets(pad).imePadding()) {
            when (s.tab) {
                Tab.HOME -> HomeScreen(
                    s, vm::scan, vm::select, upd, prot,
                    onShareReport = {
                        vm.reportText()?.let { text ->
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                                .putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.report_title))
                            try {
                                ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.report_share)))
                            } catch (e: ActivityNotFoundException) {
                                // Nessuna app per condividere.
                            }
                        }
                    },
                    onShareReportPdf = {
                        vm.reportPdf()?.let { file ->
                            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                            val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
                                .putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.report_title))
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            try {
                                ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.report_pdf)))
                            } catch (e: ActivityNotFoundException) {
                                // Nessuna app per condividere.
                            }
                        }
                    },
                )
                Tab.PHONE -> PhoneScreen(s, vm::scan, ign)
                Tab.APPS -> AppsScreen(s, vm::scan, ign) { Sensitive.openApp(ctx, it) }
                Tab.IDENTITY -> IdentityScreen(s, vm::checkEmail, vm::checkPassword, vm::monitorEmail, vm::checkPhone, vm::setLeakKey)
                Tab.TOOLS -> ToolsScreen(
                    s, vm,
                    ToolActions(
                        onScanPhotos = {
                            if (hasPhotoAccess(ctx)) vm.scanPhotos() else permLauncher.launch(photoPermissions())
                        },
                        onRemoveGps = {
                            val uris = s.photos.found.orEmpty().map { it.uri }
                            if (uris.isNotEmpty()) {
                                if (Build.VERSION.SDK_INT >= 30) {
                                    // Android chiede una sola volta il permesso di modificare tutte le foto scelte.
                                    pending = uris
                                    val pi = MediaStore.createWriteRequest(ctx.contentResolver, uris)
                                    writeLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                                } else {
                                    vm.removeGps(uris)
                                }
                            }
                        },
                        onQrCamera = {
                            val file = vm.cameraFile()
                            file.delete()
                            val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                            cameraUri = u
                            try {
                                cameraLauncher.launch(u)
                            } catch (e: ActivityNotFoundException) {
                                vm.qrCameraFailed()
                            }
                        },
                        onQrImage = {
                            imageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickFile = {
                            try {
                                fileLauncher.launch(arrayOf("*/*"))
                            } catch (e: ActivityNotFoundException) {
                                // Nessuna app per scegliere i file: non succede sui telefoni normali.
                            }
                        },
                    ),
                )
                Tab.ABOUT -> AboutScreen(
                    s, upd,
                    MonitorActions(
                        onToggle = { on ->
                            if (on && Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            vm.setMonitor(on)
                        },
                        onRemoveEmail = vm::unmonitorEmail,
                    ),
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(selected: Boolean, icon: ImageVector, label: String, onClick: () -> Unit) {
    NavigationBarItem(
        selected = selected, onClick = onClick,
        icon = { Icon(icon, null) },
        label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
        alwaysShowLabel = true,
    )
}

