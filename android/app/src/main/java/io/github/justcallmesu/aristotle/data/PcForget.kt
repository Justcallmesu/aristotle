package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map

/**
 * Forgetting one PC that ended on its own or was given up (D28, red-team B1/M5, MP4): a revoke, an entry that can never
 * be read again, the Keystore page's "Pair again". Only that PC's data goes: [clearData] (its settings, pins, Home views,
 * names, Home mode, drafts and stock alert keys, on disk first), [clearLogs] (its connection history), then its credential
 * entry, then its server version. [clearDebugLog] (the debug log and crash report, red-team m9 / spec P14) runs only when
 * no PC is left and the caller asks for it. The screens' own clears stay with the caller ([PcSwitcher]).
 */
class PcForget(
    private val credentials: CredentialStore,
    private val clearLogs: suspend (pcId: String?) -> Unit,
    private val clearData: suspend (pcId: String) -> Unit = {},
    private val clearDebugLog: suspend () -> Unit = {},
) {
    /**
     * [pcId] refused this phone's token ([LinkState.Revoked]): that PC's entry alone goes, whichever PC is active by the
     * time this runs (B1: the clears suspend, and the user may switch meanwhile). When it is the active one the store
     * moves to another stored PC, or to `Unpaired` when none is left ([CredentialStore.remove]).
     */
    suspend fun revoked(pcId: String) = forget(pcId)

    /**
     * [pcId] goes (any caller but Settings' Unpair, which is [PcRecords.unpair]). [keepLog]: the debug log stays even when
     * this was the last PC (an entry found unreadable at start: the log is what explains it).
     */
    suspend fun forget(pcId: String, keepLog: Boolean = false) = forget(pcId, keepLog) { credentials.remove(pcId) }

    /** The active PC's entry goes and the pointer is cleared (no pc id known: the Keystore page with nothing pointed). */
    suspend fun active() = forget((credentials.state.value as? CredentialState.Paired)?.credentials?.pcId, keepLog = false) { credentials.wipeActive() }

    /** [pcId]: the PC whose data goes, null when it is not known (the Keystore is unavailable). */
    private suspend fun forget(pcId: String?, keepLog: Boolean, removeEntry: suspend () -> Unit) {
        pcId?.let { clearData(it) }
        clearLogs(pcId)
        removeEntry()
        if (pcId != null) ServerVersions.clear(pcId) else ServerVersions.clearAll()
        if (!keepLog && credentials.pcs.value.isEmpty()) clearDebugLog()
    }

    companion object {
        /** The PCs the link says revoked this phone, in order, each named by its own session (never "the active PC"). */
        fun revokes(link: Flow<LinkState>): Flow<String> = link.filterIsInstance<LinkState.Revoked>().map { it.pcId }
    }
}
