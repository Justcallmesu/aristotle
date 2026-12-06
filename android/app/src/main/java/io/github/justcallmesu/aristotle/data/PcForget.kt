package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map

/**
 * What forgetting a PC does to what is stored (D28, red-team B1): the connection history and the debug log go first
 * ([clearLogs]: a pairing that ended leaves no log behind), then the credential entry, then the server versions. The
 * screens' own clears (notifications, stock state, the pair notice) stay with the caller. MP4 makes the clears per PC.
 */
class PcForget(private val credentials: CredentialStore, private val clearLogs: suspend (pcId: String?) -> Unit) {
    /**
     * [pcId] refused this phone's token ([LinkState.Revoked]): that PC's entry alone goes, whichever PC is active by the
     * time this runs (B1: the clears suspend, and the user may switch meanwhile). When it is the active one the store
     * moves to another stored PC, or to `Unpaired` when none is left ([CredentialStore.remove]).
     */
    suspend fun revoked(pcId: String) = forget(pcId) { credentials.remove(pcId) }

    /** "Pair again" (Home's connection page, the Keystore page): the active PC's entry goes and the pointer is cleared. */
    suspend fun active() = forget((credentials.state.value as? CredentialState.Paired)?.credentials?.pcId) { credentials.wipeActive() }

    /** [pcId]: the PC whose history goes (MP3), null when it is not known (the Keystore is unavailable). */
    private suspend fun forget(pcId: String?, removeEntry: suspend () -> Unit) {
        clearLogs(pcId)
        removeEntry()
        ServerVersions.clearAll()
    }

    companion object {
        /** The PCs the link says revoked this phone, in order, each named by its own session (never "the active PC"). */
        fun revokes(link: Flow<LinkState>): Flow<String> = link.filterIsInstance<LinkState.Revoked>().map { it.pcId }
    }
}
