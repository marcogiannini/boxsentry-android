package com.marcosbox.boxsentry.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.marcosbox.boxsentry.checks.AppChecks
import com.marcosbox.boxsentry.checks.AppScan
import com.marcosbox.boxsentry.checks.Area
import com.marcosbox.boxsentry.checks.Browsers
import com.marcosbox.boxsentry.checks.CallList
import com.marcosbox.boxsentry.checks.Changes
import com.marcosbox.boxsentry.checks.DeviceChecks
import com.marcosbox.boxsentry.checks.FileCheck
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.IbanCheck
import com.marcosbox.boxsentry.checks.Ignored
import com.marcosbox.boxsentry.checks.Leaks
import com.marcosbox.boxsentry.checks.score
import com.marcosbox.boxsentry.checks.LinkCheck
import com.marcosbox.boxsentry.checks.MessageCheck
import com.marcosbox.boxsentry.checks.NetworkChecks
import com.marcosbox.boxsentry.checks.PassGen
import com.marcosbox.boxsentry.checks.PhoneCheck
import com.marcosbox.boxsentry.checks.Photos
import com.marcosbox.boxsentry.checks.QrCheck
import com.marcosbox.boxsentry.checks.Report
import com.marcosbox.boxsentry.checks.SenderCheck
import com.marcosbox.boxsentry.checks.DomainCheck
import com.marcosbox.boxsentry.checks.Monitor
import com.marcosbox.boxsentry.checks.DnsTest
import com.marcosbox.boxsentry.checks.Protection
import com.marcosbox.boxsentry.checks.History
import com.marcosbox.boxsentry.checks.Sensitive
import com.marcosbox.boxsentry.checks.SpeedTest
import com.marcosbox.boxsentry.R
import com.marcosbox.boxsentry.checks.Updater
import com.marcosbox.boxsentry.BuildConfig
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab { HOME, PHONE, APPS, IDENTITY, TOOLS, ABOUT }

/** Strumenti, nell'ordine del menu. */
enum class Tool { SCAMMED, LINK, MESSAGE, SENDER, DOMAIN, QR, NUMBER, IBAN, FILE, SPEED, GENERATOR, PHOTOS }

data class FileState(
    val busy: Boolean = false,
    val expected: String = "",
    val picked: FileCheck.Picked? = null,
    val failed: Boolean = false,
)

data class UpdateState(
    val checking: Boolean = false,
    /** Versione più recente di quella installata, se c'è. */
    val release: Updater.Release? = null,
    val upToDate: Boolean = false,
    /** Il controllo fatto a mano non è riuscito (GitHub non raggiungibile). */
    val failed: Boolean = false,
    /** Store che gestisce gli aggiornamenti (F-Droid, Google Play…), se BoxSentry viene da lì. */
    val store: String? = null,
    val auto: Boolean = true,
    val dismissed: Boolean = false,
)

data class SpeedState(
    val running: Boolean = false,
    val phase: SpeedTest.Phase? = null,
    val result: SpeedTest.Result? = null,
    val failed: Boolean = false,
)

data class QrState(
    val busy: Boolean = false,
    val text: String? = null,
    val notFound: Boolean = false,
    val result: List<Finding>? = null,
)

data class PhotoState(
    val scanning: Boolean = false,
    val scanned: Int = 0,
    val found: List<Photos.Photo>? = null,
    val removed: Int? = null,
    val failed: Int = 0,
)

/** Protezione attiva: controllo dei link, filtro chiamate, DNS che blocca i siti truffa. */
data class ProtectionState(
    val linkOn: Boolean = false,
    val openSafe: Boolean = true,
    val browser: String? = null,
    val callSupported: Boolean = false,
    val callOn: Boolean = false,
    val blockCalls: Boolean = false,
    /** Numeri e prefissi bloccati dall'utente. */
    val callList: List<CallList.Rule> = emptyList(),
    val dns: Protection.Dns? = null,
    val dnsTesting: Boolean = false,
)

data class UiState(
    val tab: Tab = Tab.HOME,
    val scanning: Boolean = false,
    val scanned: Boolean = false,
    val lastScan: Long = 0,
    val device: List<Finding> = emptyList(),
    val network: List<Finding> = emptyList(),
    val apps: List<Finding> = emptyList(),
    val emailBusy: Boolean = false,
    val emailResult: List<Finding>? = null,
    val pwBusy: Boolean = false,
    val pwResult: List<Finding>? = null,
    val linkInput: String = "",
    val linkBusy: Boolean = false,
    val linkResult: List<Finding>? = null,
    val generated: String = "",
    val generatedBits: Int = 0,
    val photos: PhotoState = PhotoState(),
    val tool: Tool? = null,
    val msgInput: String = "",
    val msgBusy: Boolean = false,
    val msgResult: List<Finding>? = null,
    val qr: QrState = QrState(),
    val numInput: String = "",
    val prefixInput: String = "",
    val numResult: List<Finding>? = null,
    val ibanInput: String = "",
    val ibanResult: List<Finding>? = null,
    val file: FileState = FileState(),
    val copiedSecret: Boolean = false,
    val update: UpdateState = UpdateState(),
    val senderInput: String = "",
    val senderBusy: Boolean = false,
    val senderResult: List<Finding>? = null,
    val speed: SpeedState = SpeedState(),
    val domainInput: String = "",
    val domainBusy: Boolean = false,
    val domainResult: List<Finding>? = null,
    val monitorOn: Boolean = false,
    val monitorEmails: List<String> = emptyList(),
    val protection: ProtectionState = ProtectionState(),
    val phoneBusy: Boolean = false,
    val phoneResult: List<Finding>? = null,
    val hasLeakKey: Boolean = false,
    val sensitive: Map<Sensitive.Kind, List<Sensitive.App>>? = null,
    val history: List<History.Point> = emptyList(),
    /** Avvisi che l'utente ha detto di conoscere. */
    val ignored: List<Ignored.Item> = emptyList(),
    /** Novità tra le app rispetto al controllo precedente (null al primo). */
    val changes: Changes.Result? = null,
) {
    val scanFindings: List<Finding> get() = device + network + apps
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    private val words: List<String> by lazy {
        ctx.assets.open("eff_large_wordlist.txt").bufferedReader().readLines().map { it.substringAfter('\t').trim() }.filter { it.isNotEmpty() }
    }

    private val prefs get() = ctx.getSharedPreferences("boxsentry", Context.MODE_PRIVATE)

    init {
        val store = Updater.store(ctx)
        val auto = prefs.getBoolean("update_auto", true)
        _state.update { it.copy(update = UpdateState(store = store, auto = auto), monitorOn = Monitor.enabled(ctx), monitorEmails = Monitor.emails(ctx),
            hasLeakKey = Leaks.leakCheckKey(ctx).isNotBlank(), history = History.all(ctx)) }
        // Controllo automatico all'avvio, solo se l'app non viene da uno store che la aggiorna da solo.
        if (auto && store == null) checkUpdates(manual = false)
    }

    // ───────── Protezione attiva ─────────

    fun refreshProtection() {
        val p = ProtectionState(
            linkOn = Protection.linkGuardOn(ctx),
            openSafe = Protection.openSafe(ctx),
            browser = runCatching { Protection.targetBrowser(ctx)?.label }.getOrNull(),
            callSupported = Protection.callGuardSupported(ctx),
            callOn = Protection.callGuardOn(ctx),
            blockCalls = Protection.blockCalls(ctx),
            callList = CallList.all(ctx),
            dns = runCatching { Protection.dns(ctx) }.getOrNull(),
        )
        _state.update { it.copy(protection = p.copy(dnsTesting = it.protection.dnsTesting)) }
    }

    /** Prova pratica del DNS di questa rete (blocca i siti truffa?). */
    fun testDns() {
        if (_state.value.protection.dnsTesting) return
        _state.update { it.copy(protection = it.protection.copy(dnsTesting = true)) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { runCatching { DnsTest.run(ctx, force = true) } }
            _state.update { it.copy(protection = it.protection.copy(dnsTesting = false)) }
            refreshProtection()
        }
    }

    // ───────── Numero di telefono nei furti di dati ─────────

    fun checkPhone(number: String) {
        if (number.isBlank() || _state.value.phoneBusy) return
        _state.update { it.copy(phoneBusy = true, phoneResult = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { Leaks.checkPhone(ctx, number) }.getOrDefault(emptyList()) }
            _state.update { it.copy(phoneBusy = false, phoneResult = r) }
        }
    }

    fun setLeakKey(key: String) {
        Leaks.setLeakCheckKey(ctx, key)
        _state.update { it.copy(hasLeakKey = key.isNotBlank(), phoneResult = null) }
    }

    fun setOpenSafe(on: Boolean) {
        Protection.setOpenSafe(ctx, on)
        refreshProtection()
    }

    fun setBlockCalls(on: Boolean) {
        Protection.setBlockCalls(ctx, on)
        refreshProtection()
    }

    fun setBrowser(pkg: String) {
        Protection.setBrowser(ctx, pkg)
        refreshProtection()
    }

    /** Numero arrivato dalla notifica del filtro chiamate: si apre il controllo del numero. */
    fun checkNumberFrom(number: String) {
        _state.update { it.copy(tab = Tab.TOOLS, tool = Tool.NUMBER, numInput = number, numResult = null) }
        checkNumber()
    }

    fun select(tab: Tab) = _state.update { it.copy(tab = tab, tool = null) }

    // ───────── Aggiornamenti ─────────

    fun setAutoUpdate(on: Boolean) {
        prefs.edit().putBoolean("update_auto", on).apply()
        _state.update { it.copy(update = it.update.copy(auto = on)) }
    }

    fun checkUpdates(manual: Boolean = true) {
        if (_state.value.update.checking) return
        _state.update { it.copy(update = it.update.copy(checking = true, failed = false, upToDate = false)) }
        viewModelScope.launch {
            val rel = withContext(Dispatchers.IO) { runCatching { Updater.latest() }.getOrNull() }
            _state.update { s ->
                val u = s.update.copy(checking = false)
                s.copy(
                    update = when {
                        rel == null -> u.copy(failed = manual)
                        Updater.isNewer(rel.version, BuildConfig.VERSION_NAME) -> u.copy(release = rel, dismissed = false)
                        else -> u.copy(release = null, upToDate = manual)
                    },
                )
            }
        }
    }

    fun dismissUpdate() = _state.update { it.copy(update = it.update.copy(dismissed = true)) }

    fun openTool(tool: Tool) = _state.update { it.copy(tab = Tab.TOOLS, tool = tool) }

    fun closeTool() = _state.update { it.copy(tool = null) }

    fun scan() {
        if (_state.value.scanning) return
        _state.update { it.copy(scanning = true) }
        viewModelScope.launch {
            val device = withContext(Dispatchers.Default) { runCatching { DeviceChecks.run(ctx) }.getOrDefault(emptyList()) }
            _state.update { it.copy(device = device) }
            val appScan = withContext(Dispatchers.IO) { runCatching { AppScan(ctx) }.getOrNull() }
            val apps = withContext(Dispatchers.IO) { runCatching { if (appScan == null) emptyList() else AppChecks.run(ctx, appScan) }.getOrDefault(emptyList()) }
            val changes = withContext(Dispatchers.IO) { runCatching { appScan?.let { Changes.update(ctx, it) } }.getOrNull() }
            val ignored = withContext(Dispatchers.IO) { runCatching { Ignored.items(ctx) }.getOrDefault(emptyList()) }
            _state.update { it.copy(apps = apps, changes = changes, ignored = ignored) }
            val net = withContext(Dispatchers.IO) { runCatching { NetworkChecks.run(ctx) }.getOrDefault(emptyList()) }
            _state.update { it.copy(network = net, scanning = false, scanned = true, lastScan = System.currentTimeMillis()) }
            // Storico del punteggio e widget sulla schermata Home.
            History.record(ctx, score(_state.value.scanFindings))
            _state.update { it.copy(history = History.all(ctx)) }
            runCatching { ScoreWidget.refresh(ctx) }
            val sens = withContext(Dispatchers.IO) { runCatching { Sensitive.scan(ctx) }.getOrNull() }
            _state.update { it.copy(sensitive = sens) }
            // Il controllo automatico non notificherà i problemi che hai appena visto.
            if (Monitor.enabled(ctx)) Monitor.rememberProblems(ctx, device + apps)
            if (appScan != null && appScan.packages.isNotEmpty()) withContext(Dispatchers.IO) { runCatching { Monitor.rememberApps(ctx, appScan.outside) } }
        }
    }

    // ───────── Avvisi ignorati ─────────

    /** «La conosco»: non segnalare più questo avviso, per l'app [pkg] se riguarda le app. */
    fun ignore(f: Finding, pkg: String?) {
        if (_state.value.scanning) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { Ignored.add(ctx, f, pkg) }
            refreshFindings()
        }
    }

    fun restore(key: String) {
        if (_state.value.scanning) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { Ignored.remove(ctx, key) }
            refreshFindings()
        }
    }

    /** Ricalcola i risultati di telefono e app senza usare la rete: quello dei browser resta com'è. */
    private suspend fun refreshFindings() {
        val device = withContext(Dispatchers.IO) { runCatching { DeviceChecks.run(ctx) }.getOrNull() }
        val apps = withContext(Dispatchers.IO) { runCatching { AppChecks.run(ctx, online = false) }.getOrNull() }
        val ignored = withContext(Dispatchers.IO) { runCatching { Ignored.items(ctx) }.getOrNull() }
        // Se intanto è partito un controllo completo, i risultati aggiornati arrivano da lì.
        if (_state.value.scanning) return
        _state.update { s ->
            s.copy(
                device = device ?: s.device,
                apps = if (apps == null) s.apps else apps + s.apps.filter { it.id == Browsers.ID },
                ignored = ignored ?: s.ignored,
            )
        }
        val s = _state.value
        History.record(ctx, score(s.scanFindings))
        _state.update { it.copy(history = History.all(ctx)) }
        runCatching { ScoreWidget.refresh(ctx) }
        if (Monitor.enabled(ctx)) Monitor.rememberProblems(ctx, s.device + s.apps)
    }

    fun checkEmail(email: String) {
        if (!Leaks.validEmail(email)) return
        _state.update { it.copy(emailBusy = true, emailResult = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { Leaks.checkEmail(ctx, email) }
            _state.update { it.copy(emailBusy = false, emailResult = r) }
        }
    }

    fun checkPassword(pw: String) {
        if (pw.isEmpty()) return
        _state.update { it.copy(pwBusy = true, pwResult = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { Leaks.checkPassword(ctx, pw) }
            _state.update { it.copy(pwBusy = false, pwResult = r) }
        }
    }

    fun setLinkInput(s: String) = _state.update { it.copy(linkInput = s) }

    fun checkLink(input: String = _state.value.linkInput) {
        val url = LinkCheck.extractUrl(input) ?: input.trim()
        if (url.isEmpty()) return
        _state.update { it.copy(linkInput = url, linkBusy = true, linkResult = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { LinkCheck.check(ctx, url) }.getOrDefault(emptyList()) }
            _state.update { it.copy(linkBusy = false, linkResult = r) }
        }
    }

    /**
     * Testo ricevuto con «Condividi»: se è solo un link si controlla il link,
     * altrimenti si analizza tutto il messaggio (link compresi).
     */
    fun shared(text: String) {
        if (text.isBlank()) return
        val url = LinkCheck.extractUrl(text)
        val rest = if (url != null) text.replace(url, "").trim() else text.trim()
        if (url != null && rest.length < 25) {
            _state.update { it.copy(tab = Tab.TOOLS, tool = Tool.LINK, linkInput = url) }
            checkLink(url)
        } else {
            _state.update { it.copy(tab = Tab.TOOLS, tool = Tool.MESSAGE, msgInput = text.trim()) }
            checkMessage()
        }
    }

    /** Immagine ricevuta con «Condividi» (per esempio lo screenshot di un QR code). */
    fun sharedImage(uri: Uri) {
        _state.update { it.copy(tab = Tab.TOOLS, tool = Tool.QR) }
        qrFromUri(uri)
    }

    // ───────── Messaggio ─────────

    fun setMsgInput(s: String) = _state.update { it.copy(msgInput = s) }

    fun checkMessage() {
        val text = _state.value.msgInput.trim()
        if (text.isEmpty() || _state.value.msgBusy) return
        _state.update { it.copy(msgBusy = true, msgResult = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { MessageCheck.check(ctx, text) }.getOrDefault(emptyList()) }
            _state.update { it.copy(msgBusy = false, msgResult = r) }
        }
    }

    // ───────── QR code ─────────

    fun qrFromUri(uri: Uri) {
        _state.update { it.copy(qr = QrState(busy = true)) }
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { runCatching { QrCheck.decode(ctx, uri) }.getOrNull() }
            cameraFile().delete()
            if (text == null) {
                _state.update { it.copy(qr = QrState(notFound = true)) }
                return@launch
            }
            _state.update { it.copy(qr = QrState(busy = true, text = text)) }
            val r = withContext(Dispatchers.IO) { runCatching { QrCheck.check(ctx, text) }.getOrDefault(emptyList()) }
            _state.update { it.copy(qr = QrState(text = text, result = r)) }
        }
    }

    fun qrCameraFailed() = _state.update { it.copy(qr = QrState(notFound = true)) }

    /** File temporaneo per la foto del QR code (condiviso con la fotocamera tramite FileProvider). */
    fun cameraFile(): java.io.File = java.io.File(java.io.File(ctx.cacheDir, "qr").apply { mkdirs() }, "photo.jpg")

    // ───────── Mittente email ─────────

    fun setSenderInput(s: String) = _state.update { it.copy(senderInput = s) }

    fun checkSender() {
        val input = _state.value.senderInput.trim()
        if (!SenderCheck.valid(input) || _state.value.senderBusy) return
        _state.update { it.copy(senderBusy = true, senderResult = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { SenderCheck.check(ctx, input) }.getOrDefault(emptyList()) }
            _state.update { it.copy(senderBusy = false, senderResult = r) }
        }
    }

    // ───────── Dominio email ─────────

    fun setDomainInput(s: String) = _state.update { it.copy(domainInput = s) }

    fun checkDomain() {
        val input = _state.value.domainInput.trim()
        if (!DomainCheck.valid(input) || _state.value.domainBusy) return
        _state.update { it.copy(domainBusy = true, domainResult = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { DomainCheck.check(ctx, input) }.getOrDefault(emptyList()) }
            _state.update { it.copy(domainBusy = false, domainResult = r) }
        }
    }

    // ───────── Controllo automatico ─────────

    fun setMonitor(on: Boolean) {
        Monitor.setEnabled(ctx, on)
        val s = _state.value
        // I problemi già visti nell'ultimo controllo non verranno notificati.
        if (on && s.scanned) Monitor.rememberProblems(ctx, s.device + s.apps)
        _state.update { it.copy(monitorOn = on) }
    }

    /** Aggiunge un'email al controllo automatico; i furti già noti non vengono notificati. */
    fun monitorEmail(email: String) {
        if (!Leaks.validEmail(email)) return
        viewModelScope.launch {
            val known = withContext(Dispatchers.IO) { runCatching { Leaks.breaches(email) }.getOrNull() }
            Monitor.addEmail(ctx, email, known?.map { it.name })
            _state.update { it.copy(monitorEmails = Monitor.emails(ctx)) }
        }
    }

    fun unmonitorEmail(email: String) {
        Monitor.removeEmail(ctx, email)
        _state.update { it.copy(monitorEmails = Monitor.emails(ctx)) }
    }

    // ───────── Test di velocità ─────────

    fun runSpeedTest() {
        if (_state.value.speed.running) return
        _state.update { it.copy(speed = SpeedState(running = true)) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching { SpeedTest.run { p -> _state.update { s -> s.copy(speed = s.speed.copy(phase = p)) } } }.getOrNull()
            }
            _state.update { it.copy(speed = SpeedState(result = r, failed = r == null)) }
        }
    }

    // ───────── Report ─────────

    private fun reportSections(s: UiState) = listOf(
        ctx.getString(R.string.sec_device) to s.device,
        ctx.getString(R.string.sec_network) to s.network,
        ctx.getString(R.string.tab_apps) to s.apps,
    )

    /** Report del controllo del telefono in testo semplice, da condividere. */
    fun reportText(): String? {
        val s = _state.value
        if (!s.scanned) return null
        return Report.text(ctx, reportSections(s), s.lastScan, s.ignored)
    }

    /** Report in PDF nella cache dell'app, da condividere. */
    fun reportPdf(): java.io.File? {
        val s = _state.value
        if (!s.scanned) return null
        val f = java.io.File(java.io.File(ctx.cacheDir, "report"), "BoxSentry-report.pdf")
        return runCatching { Report.pdf(ctx, reportSections(s), s.lastScan, f, s.ignored); f }.getOrNull()
    }

    // ───────── Numero e IBAN ─────────

    fun setNumInput(s: String) = _state.update { it.copy(numInput = s, numResult = null) }

    fun checkNumber() {
        val n = _state.value.numInput
        val r = PhoneCheck.check(ctx, n)
        _state.update { it.copy(numResult = r) }
    }

    // ───────── Numeri e prefissi bloccati ─────────

    fun setPrefixInput(s: String) = _state.update { it.copy(prefixInput = s) }

    /** Numero scritto nello strumento, nella forma usata dalla lista. */
    fun listNumber(input: String): String? = CallList.number(input, PhoneCheck.homeRegion(ctx))
    fun listPrefix(input: String): CallList.Prefix? = CallList.prefix(input, PhoneCheck.homeRegion(ctx))

    fun blockNumber(input: String) {
        listNumber(input)?.let { CallList.add(ctx, CallList.Rule(it, prefix = false)) }
        refreshCallList()
    }

    fun blockPrefix() {
        val p = listPrefix(_state.value.prefixInput) ?: return
        if (p.tooShort) return
        CallList.add(ctx, CallList.Rule(p.value, prefix = true))
        _state.update { it.copy(prefixInput = "") }
        refreshCallList()
    }

    fun unblock(rule: CallList.Rule) {
        CallList.remove(ctx, rule)
        refreshCallList()
    }

    fun clearCallList() {
        CallList.clear(ctx)
        refreshCallList()
    }

    private fun refreshCallList() = _state.update { it.copy(protection = it.protection.copy(callList = CallList.all(ctx))) }

    fun setIbanInput(s: String) = _state.update { it.copy(ibanInput = s, ibanResult = null) }

    fun checkIban() {
        val r = IbanCheck.check(ctx, _state.value.ibanInput, PhoneCheck.homeRegion(ctx))
        _state.update { it.copy(ibanResult = r) }
    }

    // ───────── File ─────────

    fun setFileExpected(s: String) = _state.update { it.copy(file = it.file.copy(expected = s)) }

    fun checkFile(uri: Uri) {
        val expected = _state.value.file.expected
        _state.update { it.copy(file = FileState(busy = true, expected = expected)) }
        viewModelScope.launch {
            val p = withContext(Dispatchers.IO) { runCatching { FileCheck.check(ctx, uri, expected) }.getOrNull() }
            _state.update { it.copy(file = FileState(expected = expected, picked = p, failed = p == null)) }
        }
    }

    // ───────── Appunti ─────────

    private var clipJob: Job? = null

    /** Copia una password: segnata come «sensibile» (Android 13+) e cancellata dagli appunti dopo un minuto. */
    fun copySecret(text: String) {
        val cm = ctx.getSystemService(ClipboardManager::class.java) ?: return
        val clip = ClipData.newPlainText("BoxSentry", text)
        if (Build.VERSION.SDK_INT >= 33) {
            clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }
        runCatching { cm.setPrimaryClip(clip) }
        _state.update { it.copy(copiedSecret = true) }
        clipJob?.cancel()
        clipJob = viewModelScope.launch {
            delay(60_000)
            runCatching {
                if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip() else cm.setPrimaryClip(ClipData.newPlainText("", ""))
            }
            _state.update { it.copy(copiedSecret = false) }
        }
    }

    fun generatePassword(len: Int, symbols: Boolean) =
        _state.update { it.copy(generated = PassGen.password(len, symbols), generatedBits = PassGen.passwordBits(len, symbols).toInt()) }

    fun generatePassphrase(count: Int) = viewModelScope.launch {
        val w = withContext(Dispatchers.IO) { words }
        _state.update { it.copy(generated = PassGen.passphrase(w, count), generatedBits = PassGen.passphraseBits(count, w.size).toInt()) }
    }

    fun scanPhotos() {
        if (_state.value.photos.scanning) return
        _state.update { it.copy(photos = PhotoState(scanning = true)) }
        viewModelScope.launch {
            val (n, found) = withContext(Dispatchers.IO) {
                Photos.scan(ctx) { p -> _state.update { s -> s.copy(photos = s.photos.copy(scanned = p)) } }
            }
            _state.update { it.copy(photos = PhotoState(scanned = n, found = found)) }
        }
    }

    /** Dopo che l'utente ha concesso la modifica delle foto. */
    fun removeGps(uris: List<Uri>) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) { uris.count { Photos.removeGps(ctx, it) } }
        _state.update { s ->
            val left = s.photos.found.orEmpty().filter { p -> uris.none { it == p.uri } }
            s.copy(photos = s.photos.copy(found = left, removed = ok, failed = uris.size - ok))
        }
    }

    fun findingsFor(area: Area) = _state.value.scanFindings.filter { it.area == area }
}
