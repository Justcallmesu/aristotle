package io.github.justcallmesu.aristotle.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Minimal key-value seam so the store can be tested without Android. */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)

    /** Every key held. */
    fun keys(): Set<String>

    /**
     * Puts (a value) and removes (null) [changes] as one write: a file-backed store writes them in one commit, so a
     * kill cannot leave half of them (TS1b). [durable]: on disk before this returns; call it off the main thread then.
     */
    fun edit(changes: Map<String, String?>, durable: Boolean = false) {
        changes.forEach { (key, value) -> if (value == null) remove(key) else put(key, value) }
    }
}

/** Commits synchronously: the store only calls it off the main thread. */
class SharedPreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String) = prefs.edit(commit = true) { putString(key, value) }
    override fun remove(key: String) = prefs.edit(commit = true) { remove(key) }
    override fun keys(): Set<String> = prefs.all.keys.toSet()
    override fun edit(changes: Map<String, String?>, durable: Boolean) = prefs.edit(commit = true) {
        changes.forEach { (key, value) -> if (value == null) remove(key) else putString(key, value) }
    }
}

/** What the app knows about its pairing; drives the top-level route. */
sealed interface CredentialState {
    data object Loading : CredentialState
    data object Unpaired : CredentialState
    data class Paired(val credentials: PcCredentials) : CredentialState

    /** A pairing is stored but the Keystore could not open it right now; it is kept for a retry. */
    data object Unavailable : CredentialState
}

/**
 * Paired PCs, keyed per PC (Q25), and which one is active. The token is sealed by [codec]. All file
 * and Keystore work runs on [io], never on the caller's (main) thread. Addresses saved or deleted go to [events]
 * (the connection history, Q73); [clock] stamps an address's last success and when a PC last became active.
 *
 * Layout of the preferences file: `pc.<pcId>` the sealed entry, `active_pc` the pointer, `used.<pcId>` when that PC
 * last became active (epoch millis; a key of its own, so an older build's codec never meets an unknown field in an
 * entry). Every operation that changes more than one of them writes them in one commit.
 */
class CredentialStore(
    private val storage: KeyValueStore,
    private val codec: CredentialCodec,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val events: ConnectionEvents = ConnectionEvents.None,
    private val clock: () -> Long = System::currentTimeMillis,
) : LinkMemory {
    private val mutex = Mutex()
    private val current = MutableStateFlow<CredentialState>(CredentialState.Loading)
    val state: StateFlow<CredentialState> = current.asStateFlow()

    private val listed = MutableStateFlow<List<StoredPcInfo>>(emptyList())

    /**
     * Every stored PC, most recently used first (then by pc id), from the entries' clear-text fields only: it never
     * opens the Keystore. Empty until [load]; updated by every save, remember, remove, activate and wipe.
     */
    val pcs: StateFlow<List<StoredPcInfo>> = listed.asStateFlow()

    private val pointed = MutableStateFlow<String?>(null)

    /**
     * The pc id the active pointer names (clear text, MPD2): the active PC, also while its token cannot be opened
     * ([CredentialState.Unavailable]); null when none is stored. Updated with [pcs].
     */
    val pointer: StateFlow<String?> = pointed.asStateFlow()

    /**
     * Reads the active PC. Call at start and again to retry after [CredentialState.Unavailable]. Returns true
     * when a stored pairing could never be used again and was removed, so the pair screen can say why (D28).
     * An empty pointer with entries stored (an older build removed the active PC, Q159) picks the most recently used
     * readable PC, else the first by pc id, and writes the pointer.
     */
    suspend fun load(): Boolean = open().wiped

    /** [load] with what it removed (MP4: the Q157 notice names the PC) and the state it published. */
    suspend fun open(): LoadResult = locked {
        val result = readActive()
        current.value = result.state
        refreshPcs()
        result
    }

    /** How many `pc.` entries are stored, listed or not: the count [save] caps at [MAX_PCS] (an entry that does not parse is not listed). */
    fun entryCount(): Int = storage.keys().count { it.startsWith(ENTRY_PREFIX) }

    /**
     * Throws when the Keystore cannot seal the token; nothing is stored or removed then. [replacing]: the PC entry a
     * re-pair (TS1) replaces. It stays stored and active until the new pairing is written, and is removed in the same
     * commit, so a kill leaves either pairing, never an orphaned sealed token (TS1b). [commitIf] is asked last, under
     * the lock: false (the re-pair was cancelled meanwhile) writes nothing ([SaveResult.Cancelled]).
     *
     * [SaveResult.Refused] (nothing written): [SaveRefusal.Collision], a stored entry with this pc id and a different
     * pin is never overwritten (red-team m2), a re-pair included unless the new pc id is [replacing] itself (the same pin
     * overwrites); [SaveRefusal.Full], a PC that would be one more than [MAX_PCS] (red-team m12). The PC becomes the
     * active one and its last used time is stamped.
     */
    suspend fun save(credentials: PcCredentials, replacing: String? = null, commitIf: () -> Boolean = { true }): SaveResult = locked {
        if (replacing == null || credentials.pcId != replacing) {
            val held = storage.get(entryKey(credentials.pcId))?.let(codec::peek)?.fingerprint
            if (held != null && !samePin(held, credentials.fingerprint)) return@locked SaveResult.Refused(SaveRefusal.Collision)
        }
        val adds = storage.get(entryKey(credentials.pcId)) == null && (replacing == null || storage.get(entryKey(replacing)) == null)
        if (adds && entryCount() >= MAX_PCS) return@locked SaveResult.Refused(SaveRefusal.Full)
        val sealed = codec.encode(credentials)
        if (!commitIf()) return@locked SaveResult.Cancelled
        val changes = linkedMapOf<String, String?>(
            entryKey(credentials.pcId) to sealed,
            ACTIVE_KEY to credentials.pcId,
            usedKey(credentials.pcId) to clock().toString(),
        )
        if (replacing != null && replacing != credentials.pcId) {
            changes[entryKey(replacing)] = null
            changes[usedKey(replacing)] = null
        }
        storage.edit(changes)
        current.value = CredentialState.Paired(credentials)
        refreshPcs()
        SaveResult.Saved
    }

    /**
     * Makes [pcId] the active PC. It is decoded first (red-team m4); only then the pointer moves and `Paired` is
     * published, in one commit with its last used time. [ActivateResult.Unavailable]: nothing changes, the current PC
     * stays. [ActivateResult.Unreadable]: that entry alone is removed (as [remove] does when it was the active one).
     */
    suspend fun activate(pcId: String): ActivateResult = locked {
        val stored = storage.get(entryKey(pcId)) ?: return@locked ActivateResult.Missing
        val upgraded = codec.upgrade(stored)
        when (val decoded = codec.decode(upgraded ?: stored)) {
            is DecodeResult.Ok -> {
                val changes = linkedMapOf<String, String?>()
                upgraded?.let { changes[entryKey(pcId)] = it }
                changes[ACTIVE_KEY] = pcId
                changes[usedKey(pcId)] = clock().toString()
                storage.edit(changes)
                current.value = CredentialState.Paired(decoded.credentials)
                refreshPcs()
                ActivateResult.Activated
            }
            DecodeResult.Unavailable -> ActivateResult.Unavailable
            DecodeResult.Unreadable -> {
                removeLocked(pcId)
                ActivateResult.Unreadable
            }
        }
    }

    /**
     * The PC [remove] of [pcId] would move to ([PcSwitcher.nextAfterRemoving]): the active PC when it is not [pcId], else
     * the most recently used other PC the Keystore opens, or the first one it cannot open right now (as [removeLocked]
     * picks it). Writes nothing.
     */
    suspend fun nextAfter(pcId: String): String? = locked {
        val active = storage.get(ACTIVE_KEY)
        if (active != null && active != pcId) active else pickReadable(setOf(pcId)).pcId
    }

    /**
     * Removes [pcId]: its entry and last used time in one commit. When it was the active PC the pointer moves, in that
     * same commit, to the most recently used remaining readable PC (Q157, Q159), or is cleared and the state is
     * `Unpaired` when none is left; entries met on the way that can never be read again are removed with it. When
     * the Keystore is unavailable for the next candidate the pointer moves to that candidate all the same and the
     * state is [CredentialState.Unavailable]; [load] retries that PC. Removing another PC leaves the pointer and the state alone.
     */
    suspend fun remove(pcId: String) = locked { removeLocked(pcId) }

    /** Removes the active PC's entry (revoked, or the user chose to pair again). The pointer is cleared, not moved. */
    suspend fun wipeActive() = locked {
        val changes = linkedMapOf<String, String?>()
        storage.get(ACTIVE_KEY)?.let {
            changes[entryKey(it)] = null
            changes[usedKey(it)] = null
        }
        changes[ACTIVE_KEY] = null
        storage.edit(changes)
        current.value = CredentialState.Unpaired
        refreshPcs()
    }

    private suspend fun <T> locked(block: () -> T): T = withContext(io) { mutex.withLock { block() } }

    /**
     * Stores what the link learnt (T09): [fresh] merged into the stored addresses (T09b,
     * [CredentialCodec.withLink]), the one that worked and when (Q73). No Keystore call; the sealed token is kept.
     * Written only when something changed; ignored when [pcId] is no longer stored. Each new address is reported as
     * saved.
     */
    override suspend fun remember(pcId: String, fresh: List<ServerEndpoint>, lastGood: ServerEndpoint, found: ServerEndpoint?) = locked {
        val key = entryKey(pcId)
        val stored = storage.get(key) ?: return@locked
        val linked = codec.withLink(stored, fresh, lastGood, found, clock()) ?: return@locked
        if (linked.text != stored) storage.put(key, linked.text)
        publish(pcId, linked)
        if (linked.text != stored) refreshPcs()
        linked.added.forEach { (endpoint, source) -> events.record(ConnectionEvent.Saved(pcId, endpoint, source)) }
    }

    /**
     * Deletes [endpoint] from [pcId]'s stored addresses (Q73, [CredentialCodec.withoutAddress]). False, and nothing
     * written, when it is not stored, is the only address left, or the PC is not stored.
     */
    suspend fun forgetAddress(pcId: String, endpoint: ServerEndpoint): Boolean = locked {
        val key = entryKey(pcId)
        val stored = storage.get(key) ?: return@locked false
        val linked = codec.withoutAddress(stored, endpoint) ?: return@locked false
        storage.put(key, linked.text)
        publish(pcId, linked)
        refreshPcs()
        events.record(ConnectionEvent.Deleted(pcId, endpoint))
        true
    }

    private fun publish(pcId: String, linked: LinkedEntry) {
        current.update { state ->
            val paired = (state as? CredentialState.Paired)?.credentials
            if (paired?.pcId == pcId) {
                CredentialState.Paired(
                    paired.copy(
                        addresses = linked.addresses,
                        lastGood = linked.lastGood,
                        typed = linked.typed,
                        lastGoodByKind = linked.lastGoodByKind,
                        addressInfo = linked.addressInfo,
                    ),
                )
            } else {
                state
            }
        }
    }

    /**
     * What [pickReadable] found: the PC to take over ([pcId], [credentials], [upgraded] entry text), or why none;
     * when [unavailable], [pcId] is the candidate the Keystore could not open.
     */
    private class Pick(
        val pcId: String? = null,
        val credentials: PcCredentials? = null,
        val upgraded: String? = null,
        val unavailable: Boolean = false,
        /** Entries met before the result that can never be read again. */
        val dead: List<String> = emptyList(),
    )

    /**
     * The most recently used stored PC (else by pc id) that decodes, skipping [exclude]. An entry that can never be
     * read is listed in [Pick.dead]; a Keystore that is unavailable ends the search ([Pick.unavailable]).
     */
    private fun pickReadable(exclude: Set<String>): Pick {
        val dead = mutableListOf<String>()
        for (pcId in candidates(exclude)) {
            val stored = storage.get(entryKey(pcId)) ?: continue
            val upgraded = codec.upgrade(stored)
            when (val decoded = codec.decode(upgraded ?: stored)) {
                is DecodeResult.Ok -> return Pick(pcId, decoded.credentials, upgraded, dead = dead)
                DecodeResult.Unavailable -> return Pick(pcId, unavailable = true, dead = dead)
                DecodeResult.Unreadable -> dead += pcId
            }
        }
        return Pick(dead = dead)
    }

    private fun candidates(exclude: Set<String>): List<String> {
        val keys = storage.keys()
        return keys.filter { it.startsWith(ENTRY_PREFIX) }.map { it.removePrefix(ENTRY_PREFIX) }.filter { it !in exclude }
            .sortedWith(compareByDescending<String> { lastUsed(it, keys) ?: Long.MIN_VALUE }.thenBy { it })
    }

    private fun lastUsed(pcId: String, keys: Set<String> = storage.keys()): Long? =
        if (usedKey(pcId) in keys) storage.get(usedKey(pcId))?.toLongOrNull() else null

    /**
     * The active PC and whether an entry was removed. An entry from an earlier build is upgraded in memory and
     * written back only once it decodes, so a pairing that must be wiped is never rewritten first (D28). When the
     * active one is gone or unreadable, or the pointer is empty, another stored PC takes over ([pickReadable]); the
     * removals and the new pointer are one commit.
     */
    private fun readActive(): LoadResult {
        val changes = linkedMapOf<String, String?>()
        val gone = mutableSetOf<String>()
        val removed = mutableListOf<StoredPcInfo>()
        val pointer = storage.get(ACTIVE_KEY)
        if (pointer != null) {
            val key = entryKey(pointer)
            val stored = storage.get(key)
            val upgraded = stored?.let(codec::upgrade)
            when (val decoded = (upgraded ?: stored)?.let(codec::decode) ?: DecodeResult.Unreadable) {
                is DecodeResult.Ok -> {
                    upgraded?.let { storage.put(key, it) }
                    return LoadResult(CredentialState.Paired(decoded.credentials))
                }
                DecodeResult.Unavailable -> return LoadResult(CredentialState.Unavailable)
                DecodeResult.Unreadable -> {
                    changes[key] = null
                    changes[usedKey(pointer)] = null
                    changes[ACTIVE_KEY] = null
                    gone += pointer
                    if (stored != null) removed += infoOf(pointer, stored)
                }
            }
        }
        val pick = pickReadable(gone)
        pick.dead.forEach { dead ->
            storage.get(entryKey(dead))?.let { removed += infoOf(dead, it) }
            changes[entryKey(dead)] = null
            changes[usedKey(dead)] = null
        }
        val state = when {
            pick.credentials != null -> {
                pick.upgraded?.let { changes[entryKey(pick.pcId!!)] = it }
                changes[ACTIVE_KEY] = pick.pcId
                CredentialState.Paired(pick.credentials)
            }
            pick.unavailable -> CredentialState.Unavailable
            else -> CredentialState.Unpaired
        }
        if (changes.isNotEmpty()) storage.edit(changes)
        return LoadResult(state, removed)
    }

    /** What the list knew of an entry that is being removed; only its pc id when even its clear text does not parse. */
    private fun infoOf(pcId: String, stored: String): StoredPcInfo =
        codec.peek(stored)?.copy(pcId = pcId) ?: StoredPcInfo(pcId, fingerprint = null, addresses = emptyList(), displayAddress = null)

    private fun removeLocked(pcId: String) {
        val active = storage.get(ACTIVE_KEY)
        val changes = linkedMapOf<String, String?>()
        changes[entryKey(pcId)] = null
        changes[usedKey(pcId)] = null
        if (active != pcId) {
            if (storage.keys().none { it == entryKey(pcId) || it == usedKey(pcId) }) return
            storage.edit(changes)
            refreshPcs()
            return
        }
        val pick = pickReadable(setOf(pcId))
        pick.dead.forEach { dead ->
            changes[entryKey(dead)] = null
            changes[usedKey(dead)] = null
        }
        val state = when {
            pick.credentials != null -> {
                pick.upgraded?.let { changes[entryKey(pick.pcId!!)] = it }
                changes[ACTIVE_KEY] = pick.pcId
                CredentialState.Paired(pick.credentials)
            }
            pick.unavailable -> {
                changes[ACTIVE_KEY] = pick.pcId
                CredentialState.Unavailable
            }
            else -> {
                changes[ACTIVE_KEY] = null
                CredentialState.Unpaired
            }
        }
        storage.edit(changes)
        current.value = state
        refreshPcs()
    }

    /** Rebuilds [pcs] from the stored entries' clear-text fields; no Keystore call. */
    private fun refreshPcs() {
        val keys = storage.keys()
        listed.value = keys.filter { it.startsWith(ENTRY_PREFIX) }.mapNotNull { key ->
            val id = key.removePrefix(ENTRY_PREFIX)
            val info = storage.get(key)?.let(codec::peek) ?: return@mapNotNull null
            info.copy(pcId = id, lastUsedAt = lastUsed(id, keys))
        }.sortedWith(compareByDescending<StoredPcInfo> { it.lastUsedAt ?: Long.MIN_VALUE }.thenBy { it.pcId })
        pointed.value = storage.get(ACTIVE_KEY)
    }

    private fun samePin(held: String, offered: String): Boolean {
        val a = Fingerprint.parse(held)
        val b = Fingerprint.parse(offered)
        return if (a != null && b != null) a.contentEquals(b) else held == offered
    }

    private fun entryKey(pcId: String) = ENTRY_PREFIX + pcId

    private fun usedKey(pcId: String) = USED_PREFIX + pcId

    private companion object {
        const val ACTIVE_KEY = "active_pc"
        const val ENTRY_PREFIX = "pc."
        const val USED_PREFIX = "used."
    }
}
