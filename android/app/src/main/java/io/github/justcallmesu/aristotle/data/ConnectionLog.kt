package io.github.justcallmesu.aristotle.data

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Why the link went offline, as the history names it (Q73). A class only: never the server's own text. */
enum class OfflineReason { PcUnreachable, TailscaleMayBeOff, CertificateChanged, ConnectionLost, HermesNotRunning, HermesUpdated, Revoked, Superseded, AppError }

/**
 * One thing that happened to the link or to discovery (Q73). Addresses and kinds only: never a token, a fingerprint,
 * a session id or message text, so nothing secret can reach the history. The link's own events ([Connected],
 * [Switched], [Offline], [Demoted]) name the PC whose session saw them ([pcId], MP2b), so a late line of a PC the
 * phone has left is never taken for the active PC's; discovery and the address store name the PC they ran for too.
 * The stored [LogEntry] keeps it (MP3), so each PC has its own history.
 */
sealed interface ConnectionEvent {
    val pcId: String

    data class Connected(override val pcId: String, val endpoint: ServerEndpoint) : ConnectionEvent
    data class Switched(override val pcId: String, val from: ServerEndpoint, val to: ServerEndpoint) : ConnectionEvent
    data class Offline(override val pcId: String, val reason: OfflineReason) : ConnectionEvent

    /** LAN discovery verified the PC at [endpoint]; [auto]: after a Wi-Fi join, else "Find PC on this Wi-Fi". */
    data class Found(override val pcId: String, val endpoint: ServerEndpoint, val auto: Boolean) : ConnectionEvent
    data class NotFound(override val pcId: String) : ConnectionEvent
    data class CantScan(override val pcId: String) : ConnectionEvent
    data class Saved(override val pcId: String, val endpoint: ServerEndpoint, val source: AddressSource) : ConnectionEvent
    data class Deleted(override val pcId: String, val endpoint: ServerEndpoint) : ConnectionEvent

    /** A LAN address that keeps dropping is tried after Tailscale for a while ([LanFlaps]). */
    data class Demoted(override val pcId: String, val endpoint: ServerEndpoint) : ConnectionEvent
}

/** Where the link and discovery report what happened ([ConnectionLog] in the app, a fake in tests). Must not block. */
fun interface ConnectionEvents {
    fun record(event: ConnectionEvent)

    companion object {
        val None = ConnectionEvents { }
    }
}

enum class LogKind { Connected, Switched, Offline, Found, NotFound, CantScan, Saved, Deleted, Demoted }

/**
 * One stored line of the history: its time, its kind and the few fields the line shows. [pc]: the PC it belongs to (MP3);
 * null on a line an older build wrote, which the start step stamps once ([ConnectionLog.migrate]). A build that does not
 * know the field skips it (`ignoreUnknownKeys`), so a rollback reads the line unharmed.
 */
@Serializable
data class LogEntry(
    val at: Long,
    val kind: LogKind,
    val address: String? = null,
    val network: Network? = null,
    val from: String? = null,
    val reason: OfflineReason? = null,
    val source: AddressSource? = null,
    val auto: Boolean = false,
    val pc: String? = null,
) {
    companion object {
        fun of(event: ConnectionEvent, at: Long): LogEntry = lineOf(event, at).copy(pc = event.pcId)

        private fun lineOf(event: ConnectionEvent, at: Long): LogEntry = when (event) {
            is ConnectionEvent.Connected -> LogEntry(at, LogKind.Connected, event.endpoint.displayAddress, event.endpoint.network)
            is ConnectionEvent.Switched ->
                LogEntry(at, LogKind.Switched, event.to.displayAddress, event.to.network, from = event.from.displayAddress)
            is ConnectionEvent.Offline -> LogEntry(at, LogKind.Offline, reason = event.reason)
            is ConnectionEvent.Found -> LogEntry(at, LogKind.Found, event.endpoint.displayAddress, event.endpoint.network, auto = event.auto)
            is ConnectionEvent.NotFound -> LogEntry(at, LogKind.NotFound)
            is ConnectionEvent.CantScan -> LogEntry(at, LogKind.CantScan)
            is ConnectionEvent.Saved -> LogEntry(at, LogKind.Saved, event.endpoint.displayAddress, event.endpoint.network, source = event.source)
            is ConnectionEvent.Deleted -> LogEntry(at, LogKind.Deleted, event.endpoint.displayAddress, event.endpoint.network)
            is ConnectionEvent.Demoted -> LogEntry(at, LogKind.Demoted, event.endpoint.displayAddress, event.endpoint.network)
        }
    }
}

/** The history as Settings reads it: one PC's lines at a time. */
interface ConnectionHistory {
    /** [pcId]'s lines, newest first. */
    fun entries(pcId: String): Flow<List<LogEntry>>

    /** Clears [pcId]'s lines and what is still queued for it; other PCs' lines stay. */
    suspend fun clear(pcId: String)
}

/**
 * The connection history on this phone (Q73): append-only, newest first, at most [maxEntries] lines and none older than
 * [maxAgeMillis] per PC (pruned on every write and on load; MP3: each PC has its own lines and its own cap). Kept in its own
 * app-private preferences file, which the backup rules exclude like the credentials (`res/xml/data_extraction_rules.xml`),
 * so it survives restarts and never leaves the phone. [record] only queues: a bounded queue (the oldest event goes when it
 * is full) is written on [io] by one coroutine, so the link never waits for a disk. [paired] false (no PC is paired, e.g.
 * after Unpair) drops the event. [clear] (Unpair, "Clear history") clears one PC's lines and drops what is still queued for
 * that PC only.
 */
class ConnectionLog(
    private val storage: KeyValueStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val maxEntries: Int = MAX_ENTRIES,
    private val maxAgeMillis: Long = MAX_AGE_MILLIS,
    private val paired: () -> Boolean = { true },
    /** MP4 (red-team m7): a line of a PC that is not stored (forgotten meanwhile) is dropped, like one after Unpair. */
    private val keeps: (pcId: String?) -> Boolean = { true },
) : ConnectionEvents, ConnectionHistory {
    private class Pending(val entry: LogEntry, val generation: Int)

    private val queue = Channel<Pending>(QUEUE, BufferOverflow.DROP_OLDEST)
    private val mutex = Mutex()
    private val current = MutableStateFlow<List<LogEntry>>(emptyList())

    /** Every PC's lines, newest first (the views are [entries] of one PC). */
    val entries: StateFlow<List<LogEntry>> = current.asStateFlow()

    /** Per PC: bumped by [clear], so a line queued before it is dropped; another PC's queue is not touched. */
    private val generations = ConcurrentHashMap<String, Int>()

    private val json = Json { ignoreUnknownKeys = true }

    override fun entries(pcId: String): Flow<List<LogEntry>> = current.map { lines -> lines.filter { it.pc == pcId } }.distinctUntilChanged()

    /** Reads the stored history, then writes what is queued; call once, after [migrate] and [sweep]. */
    fun start(): Job = scope.launch(io) {
        mutex.withLock { current.value = prune(read()) }
        for (pending in queue) {
            mutex.withLock {
                if (pending.generation != generationOf(pending.entry.pc) || !paired() || !keeps(pending.entry.pc)) return@withLock
                val next = prune(listOf(pending.entry) + current.value)
                write(next)
                current.value = next
            }
        }
    }

    override fun record(event: ConnectionEvent) {
        if (!paired()) return
        val line = LogEntry.of(event, clock())
        if (!keeps(line.pc)) return
        queue.trySend(Pending(line, generationOf(line.pc)))
    }

    override suspend fun clear(pcId: String) = withContext(io) {
        mutex.withLock {
            generations.merge(pcId, 1, Int::plus)
            // From the file, not from memory: a clear before start() finished must not write an empty history over the others.
            val rest = prune(read()).filter { it.pc != pcId }
            storage.edit(mapOf(KEY to encode(rest)), durable = true)
            current.value = rest
        }
    }

    /**
     * Re-pair (Q153, MP3b): [from]'s lines are copied to [to], re-stamped, in ONE durable write; [from]'s lines stay until
     * [clear]. Read from the file, like [clear].
     */
    suspend fun copy(from: String, to: String) = withContext(io) {
        if (from == to) return@withContext
        mutex.withLock {
            val all = read()
            val copies = all.filter { it.pc == from }.map { it.copy(pc = to) }
            if (copies.isEmpty()) return@withLock
            val next = prune((all + copies).sortedByDescending { it.at })
            storage.edit(mapOf(KEY to encode(next)), durable = true)
            current.value = next
        }
    }

    /**
     * Start step (MP3), before [start]: every line with no `pc` is stamped with [activePc] on disk, in ONE write; a second
     * run finds nothing to stamp. Never done at read time, so a switch cannot move a line between PCs. Without an active
     * PC the lines stay as they are. A line this build cannot parse is left alone.
     */
    fun migrate(activePc: String?) {
        if (activePc == null) return
        val text = storage.get(KEY) ?: return
        var changed = false
        val lines = text.lineSequence().map { line ->
            val stamped = if (line.isBlank()) null else parse(line)?.takeIf { ownerOf(it) == null }
            if (stamped == null) {
                line
            } else {
                changed = true
                json.encodeToString(JsonObject.serializer(), JsonObject(stamped + ("pc" to JsonPrimitive(activePc))))
            }
        }.toList()
        if (changed) storage.edit(mapOf(KEY to lines.joinToString("\n")))
    }

    /** Start step, after [migrate]: the lines of a PC that is not in [pcIds] go, in one write. Unstamped lines stay. */
    fun sweep(pcIds: Set<String>) {
        val text = storage.get(KEY) ?: return
        var changed = false
        val kept = text.lineSequence().filter { line ->
            val owner = if (line.isBlank()) null else parse(line)?.let(::ownerOf)
            (owner == null || owner in pcIds).also { if (!it) changed = true }
        }.toList()
        if (changed) storage.edit(mapOf(KEY to kept.joinToString("\n").ifBlank { null }))
    }

    private fun generationOf(pc: String?): Int = generations[pc.orEmpty()] ?: 0

    private fun parse(line: String): JsonObject? = runCatching { json.parseToJsonElement(line) as? JsonObject }.getOrNull()

    private fun ownerOf(line: JsonObject): String? = (line["pc"] as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** Age first, then at most [maxEntries] lines per PC (the order of [entries] is kept). */
    private fun prune(entries: List<LogEntry>): List<LogEntry> {
        val now = clock()
        val counts = HashMap<String?, Int>()
        return entries
            .filter { now - it.at < maxAgeMillis && it.at <= now + MAX_AHEAD_MILLIS }
            .filter { (counts.merge(it.pc, 1, Int::plus) ?: 1) <= maxEntries }
    }

    /** One JSON object per line; a line this build cannot read is skipped, never the whole history. */
    private fun read(): List<LogEntry> = storage.get(KEY).orEmpty().lineSequence()
        .filter { it.isNotBlank() }
        .mapNotNull { line -> runCatching { json.decodeFromString(LogEntry.serializer(), line) }.getOrNull() }
        .sortedByDescending { it.at }
        .toList()

    private fun write(entries: List<LogEntry>) {
        storage.put(KEY, encode(entries) ?: "")
    }

    private fun encode(entries: List<LogEntry>): String? =
        entries.joinToString("\n") { json.encodeToString(LogEntry.serializer(), it) }.ifEmpty { null }

    companion object {
        const val MAX_ENTRIES = 200
        const val MAX_AGE_MILLIS = 7L * 24 * 60 * 60 * 1000
        private const val QUEUE = 64

        /** A line dated further ahead than this (the clock was moved back) is dropped like an old one. */
        const val MAX_AHEAD_MILLIS = 24L * 60 * 60 * 1000
        private const val KEY = "entries"
    }
}
