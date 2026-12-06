package io.github.justcallmesu.aristotle.data

import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

/**
 * Everything this phone keeps about a paired PC, ended together (Q60, TS1, MP4): the credential entry (token, pin,
 * addresses), the PC's settings (Hermes profile, pins and Home views, names, Home mode), the drafts typed for its
 * sessions, its stock alert keys and the server version last read from it ([ServerVersions], D48). Every per-PC key
 * only: another PC's stay. Disk writes run on [io].
 */
class PcRecords(
    private val credentials: CredentialStore,
    private val selection: ProfileSelection,
    private val pins: SessionPins,
    private val drafts: ChatDrafts,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Empties the connection history of one PC (Q73), which Unpair ends too; the other PCs' lines stay. */
    private val clearHistory: suspend (pcId: String) -> Unit = {},
    /** Copies one PC's connection history to another id (re-pair, MP3b); the old lines go with [clearHistory]. */
    private val copyHistory: suspend (from: String, to: String) -> Unit = { _, _ -> },
    private val names: PcNames? = null,
    private val homeModes: HomeModes? = null,
    /**
     * The settings file itself (`profile.`, `pcname.`, `homemode.` keys, one file shared by [selection], [names] and
     * [homeModes]): the re-pair carry-over writes those three kinds in ONE edit. Null: they are not carried (tests that
     * build records without it).
     */
    private val settings: KeyValueStore? = null,
    /** The PC's stock alert cursor and last look ([io.github.justcallmesu.aristotle.data.stocks.StockAlertStore.clear]). */
    private val clearAlerts: (pcId: String) -> Unit = {},
    /** The debug log and crash report (Q80b): only when the last PC goes (spec P14, red-team m9). */
    private val clearDebugLog: suspend () -> Unit = {},
    /** Where the steps after a re-pair's commit run: the app's scope, not the pair form's (which the commit clears). */
    private val tail: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
) {
    /**
     * Unpair of [pcId] (Q152): its settings and drafts first, on disk before the credential entry goes (one commit), so a
     * kill in between leaves the pairing without its drafts, never drafts waiting for a re-pair (TS1b). The connection
     * history goes with them (Q73). THAT PC is removed, whichever is active ([CredentialStore.remove]): when it was the
     * active one the most recently used remaining PC takes over (Q157). The PC keeps this phone until revoked there.
     */
    suspend fun unpair(pcId: String) {
        forgetData(pcId)
        clearHistory(pcId)
        credentials.remove(pcId)
        clearHistory(pcId) // a line recorded between the first clear and the removal
        names?.forget(pcId) // a name a late /v1/me wrote meanwhile (no write when there is none)
        ServerVersions.clear(pcId)
        if (credentials.pcs.value.isEmpty()) clearDebugLog()
    }

    /**
     * [pcId]'s data on this phone apart from its credential entry, history and server version, durable (on disk before it
     * returns): profile, pins and Home views, names, Home mode, drafts, stock alert keys. Every forget path runs it
     * before the entry goes.
     */
    suspend fun forgetData(pcId: String) {
        withContext(io) {
            forgetSettings(pcId, durable = true)
            drafts.clear(pcId, durable = true)
        }
        clearAlerts(pcId)
    }

    /**
     * Re-pair succeeded with [paired]: it is stored and made active and [old]'s entry removed in one commit, and only
     * then are [old]'s settings, drafts and history removed. Everything this phone keeps for [old] is carried to the new
     * id FIRST (Q153, Q162, red-team M7), each file in one durable write: profile selection, rename and Home mode (the
     * settings file, [settings]), pins and Home views (the pins file), drafts, and the connection history. A pairing that
     * never commits (cancelled, refused, killed) leaves copies under an id with no entry; the start sweep removes them
     * and [old] is intact. Nothing is copied when [paired] is a PC stored already (its own data must not be overwritten).
     * A failed save throws and leaves [old] as it was; [wanted] false (the re-pair was cancelled) commits nothing.
     */
    suspend fun replace(old: String, paired: PcCredentials, wanted: () -> Boolean = { true }): SaveResult {
        if (old != paired.pcId && wanted() && credentials.pcs.value.none { it.pcId == paired.pcId }) {
            withContext(io) { carry(old, paired.pcId) }
            copyHistory(old, paired.pcId)
        }
        val saved = credentials.save(paired, replacing = old, commitIf = wanted)
        if (saved != SaveResult.Saved) return saved
        if (old == paired.pcId) return SaveResult.Saved
        // The commit made the new PC active, which can clear the pair form's scope (its route key changes): the rest runs in
        // [tail] (the app's scope) and is awaited without being cancelled by the caller (MP5 review MINOR 3).
        val rest = tail.async {
            withContext(io) {
                forgetSettings(old, durable = true)
                drafts.clear(old, durable = true)
            }
            clearHistory(old)
            // D48: the old PC's version goes; the new PC's entry is never touched, so its first /v1/me survives this.
            ServerVersions.clear(old)
        }
        withContext(NonCancellable) { rest.await() }
        return SaveResult.Saved
    }

    /** The copy step: one write per file (drafts, pins, settings), durable, [from]'s data untouched. */
    private fun carry(from: String, to: String) {
        drafts.copy(from, to, durable = true)
        pins.copy(from, to, durable = true)
        val file = settings ?: return
        val changes = LinkedHashMap<String, String?>()
        changes.putAll(selection.carryKeys(from, to))
        names?.let { changes.putAll(it.carryKeys(from, to)) }
        homeModes?.let { changes.putAll(it.carryKeys(from, to)) }
        if (changes.isNotEmpty()) file.edit(changes, durable = true)
        names?.reload()
        homeModes?.reload()
    }

    private fun forgetSettings(pcId: String, durable: Boolean) {
        selection.forget(pcId, durable)
        pins.forget(pcId, durable)
        names?.forget(pcId, durable)
        homeModes?.forget(pcId, durable)
    }
}
