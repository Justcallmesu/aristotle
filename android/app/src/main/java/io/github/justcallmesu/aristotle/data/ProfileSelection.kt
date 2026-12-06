package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

/** The selected profile of [pcId] (null = the launch profile); [pcId] null while no PC is followed. */
data class PcProfile(val pcId: String?, val profile: String?)

/**
 * The Hermes profile the phone lists and watches (spec Q25, T14), remembered per PC. null = the relay's launch
 * profile (calls without `profile`); otherwise the profile's name, as calls send it. Thread-safe.
 */
class ProfileSelection(private val store: KeyValueStore) {
    private var pcId: String? = null
    private val current = MutableStateFlow<String?>(null)
    val selected: StateFlow<String?> = current.asStateFlow()
    private val paired = MutableStateFlow(PcProfile(null, null))

    /**
     * [selected] with the PC it belongs to, published together (red-team M1): a watcher compares [PcProfile.pcId] with
     * the link's PC, so one PC's profile is never listed on another PC's socket during a switch.
     */
    val selection: StateFlow<PcProfile> = paired.asStateFlow()
    private val unserved = MutableStateFlow<String?>(null)

    /** The remembered profile the PC stopped serving, until the user has been told ([noticeShown]); null otherwise. */
    val fellBackFrom: StateFlow<String?> = unserved.asStateFlow()

    /** The active PC changed (or none is paired): its remembered profile becomes the selection. */
    @Synchronized
    fun follow(pcId: String?) {
        if (pcId == this.pcId) return
        this.pcId = pcId
        publish(pcId?.let { store.get(key(it)) }?.takeIf { it.isNotEmpty() })
    }

    /** The user picked [profile] on the active PC; remembered for the next start. */
    @Synchronized
    fun select(profile: String?) {
        val pc = pcId ?: return
        if (profile == null) store.remove(key(pc)) else store.put(key(pc), profile)
        publish(profile)
    }

    /**
     * The PC no longer serves [profile] (`profile_mismatch`): back to the launch profile, forgotten, so the listing and
     * the background watcher work again. Only if [profile] is still the selection; false when it was not.
     */
    @Synchronized
    fun fallBack(profile: String): Boolean {
        if (current.value != profile) return false
        select(null)
        unserved.value = profile
        return true
    }

    /**
     * [fallBack], only when [pcId] is the PC followed (red-team M1): a `profile_mismatch` that another PC's socket gave
     * for this PC's profile changes nothing and forgets nothing.
     */
    @Synchronized
    fun fallBack(pcId: String, profile: String): Boolean = pcId == this.pcId && fallBack(profile)

    /** [pcId] was unpaired or replaced (TS1): its remembered profile goes ([durable]: on disk before it returns); the active one falls back to the launch profile. */
    @Synchronized
    fun forget(pcId: String, durable: Boolean = false) {
        store.edit(mapOf(key(pcId) to null), durable)
        if (pcId == this.pcId) publish(null)
    }

    /** The user was told about [fellBackFrom]. */
    fun noticeShown() {
        unserved.value = null
    }

    /**
     * The key and value to write so that [to] remembers what [from] remembered (re-pair carry-over, Q153): empty when [from]
     * has none. Writes nothing; [PcRecords] adds it to the one settings write.
     */
    @Synchronized
    fun carryKeys(from: String, to: String): Map<String, String?> =
        store.get(key(from))?.takeIf { it.isNotEmpty() }?.let { mapOf(key(to) to it) } ?: emptyMap()

    private fun publish(profile: String?) {
        paired.value = PcProfile(pcId, profile)
        current.value = profile
    }

    private fun key(pcId: String) = "profile.$pcId"
}

/**
 * Pins kept on this phone only (T14). Hermes has a pin (`session.mutate sidebar {pinned}`,
 * `hermes_state_mutations.py:49-55`), but the relay cannot read it back: `session.list` rows carry no `pinned`
 * (`tui_gateway/contracts/canonical_sessions.py:171-181`), and the Desktop itself keeps its pins locally and mirrors
 * them over REST (`apps/desktop/src/store/session-pin-sync.ts:1-21`), which the relay does not carry. So a pin here is
 * this phone's, per PC and profile, and says so in the UI.
 */
class SessionPins(private val store: KeyValueStore) {
    fun of(pcId: String, profile: String?): Set<String> = read(key(pcId, profile))

    /** Pins or unpins [sessionId]; returns the profile's pins after the change. */
    @Synchronized
    fun set(pcId: String, profile: String?, sessionId: String, pinned: Boolean): Set<String> {
        val key = key(pcId, profile)
        val next = if (pinned) read(key) + sessionId else read(key) - sessionId
        if (next.isEmpty()) store.remove(key) else store.put(key, HermesJson.encodeToString(IDS, next.toList()))
        return next
    }

    /** [pcId] was unpaired or replaced (TS1): every profile's pins for it go, in one write ([durable]: on disk first). */
    @Synchronized
    fun forget(pcId: String, durable: Boolean = false) {
        val prefix = "pins.$pcId."
        store.edit(store.keys().filter { it.startsWith(prefix) }.associateWith { null }, durable)
    }

    private fun read(key: String): Set<String> =
        store.get(key)?.let { runCatching { HermesJson.decodeFromString(IDS, it) }.getOrNull() }?.toCollection(LinkedHashSet()).orEmpty()

    /**
     * Re-pair carry-over (Q153): every pin and Home view (`pins.<from>.*`, [HomeViewStore] keys included) of [from] is
     * written under [to], in one write ([durable]: on disk before it returns); [from]'s stay until [forget].
     */
    @Synchronized
    fun copy(from: String, to: String, durable: Boolean = false) {
        if (from == to) return
        val prefix = "pins.$from."
        val moved = store.keys().filter { it.startsWith(prefix) }.mapNotNull { key -> store.get(key)?.let { "pins.$to.${key.removePrefix(prefix)}" to it } }
        if (moved.isNotEmpty()) store.edit(moved.toMap(), durable)
    }

    // The launch profile has no name here (null); "\u0000" cannot be a profile name.
    private fun key(pcId: String, profile: String?) = "pins.$pcId.${profile ?: "\u0000"}"

    private companion object {
        val IDS = ListSerializer(String.serializer())
    }
}
