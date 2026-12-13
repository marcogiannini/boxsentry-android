package com.marcosbox.boxsentry.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.marcosbox.boxsentry.checks.AppChecks
import com.marcosbox.boxsentry.checks.Area
import com.marcosbox.boxsentry.checks.DeviceChecks
import com.marcosbox.boxsentry.checks.Finding
import com.marcosbox.boxsentry.checks.Leaks
import com.marcosbox.boxsentry.checks.LinkCheck
import com.marcosbox.boxsentry.checks.NetworkChecks
import com.marcosbox.boxsentry.checks.PassGen
import com.marcosbox.boxsentry.checks.Photos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab { HOME, PHONE, APPS, IDENTITY, TOOLS, ABOUT }

data class PhotoState(
    val scanning: Boolean = false,
    val scanned: Int = 0,
    val found: List<Photos.Photo>? = null,
    val removed: Int? = null,
    val failed: Int = 0,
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

    fun select(tab: Tab) = _state.update { it.copy(tab = tab) }

    fun scan() {
        if (_state.value.scanning) return
        _state.update { it.copy(scanning = true) }
        viewModelScope.launch {
            val device = withContext(Dispatchers.Default) { runCatching { DeviceChecks.run(ctx) }.getOrDefault(emptyList()) }
            _state.update { it.copy(device = device) }
            val apps = withContext(Dispatchers.Default) { runCatching { AppChecks.run(ctx) }.getOrDefault(emptyList()) }
            _state.update { it.copy(apps = apps) }
            val net = withContext(Dispatchers.IO) { runCatching { NetworkChecks.run(ctx) }.getOrDefault(emptyList()) }
            _state.update { it.copy(network = net, scanning = false, scanned = true, lastScan = System.currentTimeMillis()) }
        }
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

    /** Testo ricevuto con «Condividi»: si apre Strumenti e si controlla il link. */
    fun shared(text: String) {
        val url = LinkCheck.extractUrl(text) ?: return
        _state.update { it.copy(tab = Tab.TOOLS, linkInput = url) }
        checkLink(url)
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
