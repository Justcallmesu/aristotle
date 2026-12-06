package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Home's view (Chats or Stocks) per PC (Q162): `homemode.<pcId>` in the settings file, Chats when none is stored, and
 * forgotten with the PC. The one global key of builds before MP4 (`home_mode`) belongs to the PC active then: [migrate]
 * moves it at start. Read lazily on first use, after the start step. Thread-safe.
 */
class HomeModes(private val store: KeyValueStore) {
    private val modes = lazy { MutableStateFlow(read()) }

    /** Every PC's stored mode; a PC missing here shows [HomeMode.Chats]. */
    val all: StateFlow<Map<String, HomeMode>> get() = modes.value

    fun of(pcId: String): HomeMode = all.value[pcId] ?: HomeMode.Chats

    @Synchronized
    fun set(pcId: String, mode: HomeMode) {
        store.put(PREFIX + pcId, mode.key)
        modes.value.value = modes.value.value + (pcId to mode)
    }

    /** [pcId] is forgotten: its mode goes ([durable]: on disk before it returns). */
    @Synchronized
    fun forget(pcId: String, durable: Boolean = false) {
        if (store.get(PREFIX + pcId) != null) store.edit(mapOf(PREFIX + pcId to null), durable)
        modes.value.value = modes.value.value - pcId
    }

    /**
     * Start step: the global `home_mode` of an older build becomes [pcId]'s, in ONE write, unless that PC already has
     * its own (then the old key just goes). null (no active PC): it stays. A second run finds no old key.
     */
    @Synchronized
    fun migrate(pcId: String?) {
        if (pcId == null) return
        val legacy = store.get(LEGACY_KEY) ?: return
        val changes = linkedMapOf<String, String?>(LEGACY_KEY to null)
        if (store.get(PREFIX + pcId) == null && HomeMode.entries.any { it.key == legacy }) changes[PREFIX + pcId] = legacy
        store.edit(changes)
        if (modes.isInitialized()) modes.value.value = read()
    }

    /** The mode of [from], to write under [to] (re-pair carry-over, Q162); empty when [from] has none. Writes nothing. */
    @Synchronized
    fun carryKeys(from: String, to: String): Map<String, String?> =
        store.get(PREFIX + from)?.let { mapOf(PREFIX + to to it) } ?: emptyMap()

    /** Reads the file again, after a write that did not go through this class ([PcRecords.replace]'s carry-over). */
    @Synchronized
    fun reload() {
        if (modes.isInitialized()) modes.value.value = read()
    }

    private fun read(): Map<String, HomeMode> = store.keys().filter { it.startsWith(PREFIX) }.mapNotNull { key ->
        val mode = HomeMode.entries.firstOrNull { it.key == store.get(key) } ?: return@mapNotNull null
        key.removePrefix(PREFIX) to mode
    }.toMap()

    companion object {
        const val PREFIX = "homemode."
        const val LEGACY_KEY = "home_mode"
    }
}
