package io.github.justcallmesu.aristotle.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.justcallmesu.aristotle.data.AppSettings
import io.github.justcallmesu.aristotle.data.AuthPurpose
import io.github.justcallmesu.aristotle.data.AuthResult
import io.github.justcallmesu.aristotle.data.ConnectionHistory
import io.github.justcallmesu.aristotle.data.FindPhase
import io.github.justcallmesu.aristotle.data.FindState
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.LockTimeout
import io.github.justcallmesu.aristotle.data.LogEntry
import io.github.justcallmesu.aristotle.data.PcSearch
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.TextSize
import io.github.justcallmesu.aristotle.data.ThemeChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The sheet or dialog open over Settings. */
enum class SettingsSheet { Theme, TextSize, Language, Unpair, LockTimeout }

/** Why the app lock switch did not move (TS2). */
enum class LockNotice {
    /** The phone has no PIN, pattern or password: the lock has nothing to ask for, so it stays off. */
    NoScreenLock,
}

/**
 * The Settings screen's state (Q60, TS1): the app settings and the link come straight from their owners; this holds
 * which picker or confirmation is open. Theme and text size apply as soon as they are picked ([AppSettings] flows).
 * The app lock (Q61, TS2) moves only after [prove] passed, both ways: off without a check would also drop the fresh
 * checks before the terminal, "Always allow" and sudo/secret answers. [search]: "Find PC on this Wi-Fi" (Q65), run
 * only when the user taps it. [scope]: the ViewModel's own unless a test passes one. [history]: the connection history
 * (Q73); [deleteAddress] deletes a saved address of the active PC after the user confirmed it.
 */
class SettingsViewModel(
    private val settings: AppSettings,
    val link: StateFlow<LinkState>,
    private val prove: suspend (AuthPurpose) -> AuthResult = { AuthResult.Failed },
    private val search: PcSearch? = null,
    scope: CoroutineScope? = null,
    private val history: ConnectionHistory? = null,
    private val deleteAddress: (suspend (ServerEndpoint) -> Boolean)? = null,
    /** The active PC's id: the history shows and clears this PC's lines (MP3). */
    private val activePc: StateFlow<String?> = MutableStateFlow(null),
) : ViewModel() {
    private val work: CoroutineScope = scope ?: viewModelScope
    val keepConnected: StateFlow<Boolean> = settings.keepConnected
    val theme: StateFlow<ThemeChoice> = settings.theme
    val textSize: StateFlow<TextSize> = settings.textSize
    val appLock: StateFlow<Boolean> = settings.appLock
    val lockTimeout: StateFlow<LockTimeout> = settings.lockTimeout
    val showTerminal: StateFlow<Boolean> = settings.showTerminal

    private val open = MutableStateFlow<SettingsSheet?>(null)
    val sheet: StateFlow<SettingsSheet?> = open.asStateFlow()

    private val notice = MutableStateFlow<LockNotice?>(null)
    val lockNotice: StateFlow<LockNotice?> = notice.asStateFlow()

    private var checking: Job? = null

    private val finding = MutableStateFlow<FindState>(FindState.Idle)
    val find: StateFlow<FindState> = finding.asStateFlow()
    private var findJob: Job? = null

    /** The search whose phases and result the row shows; a search cancelled by a switch writes nothing after it. */
    private var findRun: Any? = null

    init {
        // MP4 (red-team M4): a search runs for the PC active when it started; a switch cancels it and clears its result.
        work.launch {
            var shown = activePc.value
            activePc.collect { pcId ->
                if (pcId == shown) return@collect
                shown = pcId
                findRun = null
                findJob?.cancel()
                findJob = null
                finding.value = FindState.Idle
            }
        }
    }

    /** "Find PC on this Wi-Fi": one search at a time; the row shows its phase, then the result. */
    fun findPc() {
        val search = search ?: return
        if (finding.value is FindState.Looking) return
        finding.value = FindState.Looking(FindPhase.Announcement)
        val run = Any().also { findRun = it }
        fun show(state: FindState) {
            if (findRun === run) finding.value = state
        }
        findJob = work.launch {
            val result = try {
                search.find { phase -> show(FindState.Looking(phase)) }
            } catch (e: CancellationException) {
                show(FindState.Idle)
                throw e
            } catch (_: Exception) {
                FindState.NotFound
            }
            show(result)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val historyEntries: StateFlow<List<LogEntry>> =
        if (history == null) {
            MutableStateFlow(emptyList())
        } else {
            activePc.flatMapLatest { pcId -> if (pcId == null) flowOf(emptyList()) else history.entries(pcId) }
                .stateIn(work, SharingStarted.Eagerly, emptyList())
        }

    fun clearHistory() {
        val history = history ?: return
        val pcId = activePc.value ?: return
        work.launch { history.clear(pcId) }
    }

    private val deleting = MutableStateFlow<ServerEndpoint?>(null)

    /** The saved address whose delete waits for the user's confirmation. */
    val pendingDelete: StateFlow<ServerEndpoint?> = deleting.asStateFlow()

    fun askDelete(endpoint: ServerEndpoint) {
        deleting.value = endpoint
    }

    fun cancelDelete() {
        deleting.value = null
    }

    fun confirmDelete() {
        val endpoint = deleting.value ?: return
        deleting.value = null
        val delete = deleteAddress ?: return
        work.launch { delete(endpoint) }
    }

    fun show(sheet: SettingsSheet) {
        open.value = sheet
    }

    fun close() {
        open.value = null
        deleting.value = null
    }

    fun setKeepConnected(on: Boolean) = settings.setKeepConnected(on)

    fun pickTheme(choice: ThemeChoice) {
        settings.setTheme(choice)
        close()
    }

    fun pickTextSize(choice: TextSize) {
        settings.setTextSize(choice)
        close()
    }

    /**
     * The app lock switch. [screenLockSet] false: on is refused with [LockNotice.NoScreenLock] and nothing is asked.
     * Otherwise the switch moves only when the check passes; off also goes through when the phone's screen lock is
     * gone (nothing to check, as in [io.github.justcallmesu.aristotle.data.AuthBroker]).
     */
    fun setAppLock(on: Boolean, screenLockSet: Boolean) {
        if (on == settings.appLock.value || checking?.isActive == true) return
        if (on && !screenLockSet) {
            notice.value = LockNotice.NoScreenLock
            return
        }
        notice.value = null
        checking = work.launch {
            val result = prove(if (on) AuthPurpose.TurnOn else AuthPurpose.TurnOff)
            when {
                result == AuthResult.Passed -> settings.setAppLock(on)
                result == AuthResult.NoScreenLock && !on -> settings.setAppLock(false)
                result == AuthResult.NoScreenLock -> notice.value = LockNotice.NoScreenLock
                else -> Unit
            }
        }
    }

    fun pickLockTimeout(choice: LockTimeout) {
        settings.setLockTimeout(choice)
        close()
    }

    fun setShowTerminal(on: Boolean) = settings.setShowTerminal(on)
}
