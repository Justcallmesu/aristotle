package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A PC's names on this phone (Q154): [server] from `/v1/me` `pc.name`, [user] the user's rename (MP6). */
data class PcName(val server: String? = null, val user: String? = null) {
    /** The name to show: the user's rename, else the server's; null when neither is known (show the address). */
    val shown: String? get() = user ?: server
}

/**
 * The PC names (Q154, red-team m3), in the settings file: `pcname.server.<pcId>` is what the PC calls itself and is
 * rewritten on every connect; `pcname.user.<pcId>` is the user's rename (reserved for MP6), which the server's name never
 * overwrites. A server name is written only while [stored] says that PC is still paired, under the same lock as
 * [forget], so a `/v1/me` answer that lands after its PC was forgotten leaves no orphan. Read lazily on first use, so
 * the start step ([PcDataMigration]) has swept the file before anything is cached. Thread-safe.
 */
class PcNames(private val store: KeyValueStore, private val stored: (pcId: String) -> Boolean) {
    private val names = lazy { MutableStateFlow(read()) }

    /** Every PC's names by pc id. */
    val all: StateFlow<Map<String, PcName>> get() = names.value

    fun of(pcId: String): PcName = all.value[pcId] ?: PcName()

    /** [pcId]'s server reported [name] (`/v1/me`); kept only while [pcId] is stored. Blank or control-only names are dropped. */
    @Synchronized
    fun recordServer(pcId: String, name: String) {
        val clean = clean(name) ?: return
        if (!stored(pcId) || of(pcId).server == clean) return
        store.put(SERVER_PREFIX + pcId, clean)
        update(pcId) { it.copy(server = clean) }
    }

    /** The user's rename of [pcId] (MP6); null or blank goes back to the server's name. */
    @Synchronized
    fun rename(pcId: String, name: String?) {
        if (!stored(pcId)) return
        val clean = name?.let(::clean)
        if (clean == null) store.remove(USER_PREFIX + pcId) else store.put(USER_PREFIX + pcId, clean)
        update(pcId) { it.copy(user = clean) }
    }

    /** [pcId] is forgotten: both its names go, in one write ([durable]: on disk before it returns); no write when none is stored. */
    @Synchronized
    fun forget(pcId: String, durable: Boolean = false) {
        val keys = listOf(SERVER_PREFIX + pcId, USER_PREFIX + pcId).filter { store.get(it) != null }
        if (keys.isNotEmpty()) store.edit(keys.associateWith { null }, durable)
        names.value.value = names.value.value - pcId
    }

    /**
     * The user's rename of [from], to write under [to] (re-pair carry-over, Q153); empty when there is none. The server's name
     * is not carried: [to]'s own PC says it (pair reply, `/v1/me`). Writes nothing; [PcRecords] adds it to the one settings write.
     */
    @Synchronized
    fun carryKeys(from: String, to: String): Map<String, String?> =
        store.get(USER_PREFIX + from)?.let { mapOf(USER_PREFIX + to to it) } ?: emptyMap()

    /** Reads the file again, after a write that did not go through this class ([PcRecords.replace]'s carry-over). */
    @Synchronized
    fun reload() {
        if (names.isInitialized()) names.value.value = read()
    }

    private fun update(pcId: String, change: (PcName) -> PcName) {
        val flow = names.value
        flow.value = flow.value + (pcId to change(flow.value[pcId] ?: PcName()))
    }

    private fun read(): Map<String, PcName> {
        val result = HashMap<String, PcName>()
        store.keys().forEach { key ->
            val value = store.get(key) ?: return@forEach
            when {
                key.startsWith(SERVER_PREFIX) -> key.removePrefix(SERVER_PREFIX).let { id -> result[id] = (result[id] ?: PcName()).copy(server = value) }
                key.startsWith(USER_PREFIX) -> key.removePrefix(USER_PREFIX).let { id -> result[id] = (result[id] ?: PcName()).copy(user = value) }
            }
        }
        return result
    }

    companion object {
        const val SERVER_PREFIX = "pcname.server."
        const val USER_PREFIX = "pcname.user."

        /** At most this many characters are kept; MP6 cuts the display shorter (m3). */
        const val MAX_LENGTH = 64

        /** [name] without control or format characters (bidi overrides included, m3), trimmed and capped; null when nothing is left. */
        fun clean(name: String): String? {
            val kept = name.filterNot { Character.getType(it).let { t -> t == Character.CONTROL.toInt() || t == Character.FORMAT.toInt() } }.trim()
            return kept.take(MAX_LENGTH).trim().ifEmpty { null }
        }

        /**
         * What a PC is called on screen: its name, else its host (the port only when it is not the default 8760, never the
         * full base URL), else its pc id.
         */
        fun label(name: PcName?, address: String?, pcId: String): String =
            name?.shown ?: address?.let(::hostLabel)?.takeIf { it.isNotEmpty() } ?: pcId

        /** `https://192.168.1.5:8760` -> `192.168.1.5`; `https://host:9000` -> `host:9000`; a bare `host:port` the same way. */
        fun hostLabel(address: String): String {
            val authority = address.substringAfter("://").substringBefore('/')
            return authority.removeSuffix(":${ServerAddress.DEFAULT_PORT}")
        }
    }
}
