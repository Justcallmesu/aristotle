package io.github.justcallmesu.aristotle.data.stocks

import io.github.justcallmesu.aristotle.data.CredentialState
import io.github.justcallmesu.aristotle.data.KeyValueStore
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.PcCredentials
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.serverEndpointFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// Stock alerts (protocol §20.4, TBA1 server; TSC0 §2 delivery): the phone long-polls `GET /v1/stocks/alerts`, keeps the
// cursor (`after`) and the alerts it has read, and turns the new ones into notifications. Pure apart from the models.

/**
 * One alert of the server's ring. [title] and [text] are the server's words in the phone's last language (plain text);
 * [silent] alerts are kept for the list and never notified (quiet hours or over a cap). [detail] carries the kind's
 * numbers; the phone reads only `detail.date` of a brief alert.
 */
@Serializable
data class StockAlert(
    val seq: Long = 0,
    val id: String = "",
    val kind: String = "",
    val code: String? = null,
    val title: String = "",
    val text: String = "",
    val at: String = "",
    @SerialName("data_as_of") val dataAsOf: String? = null,
    val silent: Boolean = false,
    val detail: JsonObject? = null,
) {
    val alertKind: AlertKind get() = AlertKind.of(kind)

    /** The brief's day (`detail.date`) of a `brief` alert. */
    val briefDate: String? get() = (detail?.get("date") as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

    /** The key the list is deduplicated by: the server's id, else the seq. */
    val key: String get() = id.ifEmpty { "seq:$seq" }
}

enum class AlertKind(val wire: String) {
    Level("level"),
    News("news"),
    Setup("setup"),
    Analysis("analysis"),
    Brief("brief"),
    Summary("summary"),

    /** A kind this app does not know yet: listed and notified like any alert, opening its stock or the list. */
    Other(""),
    ;

    companion object {
        fun of(wire: String): AlertKind = entries.firstOrNull { it.wire == wire && it != Other } ?: Other
    }
}

/** Today's automatic analyses (Q87: at most [cap] a day, reset at 00:00 WIB). */
@Serializable
data class AutoRuns(val date: String = "", val used: Int = 0, val cap: Int = DEFAULT_CAP, val codes: List<String> = emptyList()) {
    companion object {
        const val DEFAULT_CAP = 5
    }
}

/** `GET /v1/stocks/alerts`: items oldest first; [reset] = the cursor was ahead of the ring (the PC lost its file). */
@Serializable
data class AlertsBody(
    val seq: Long = 0,
    val items: List<StockAlert> = emptyList(),
    @SerialName("auto_runs") val autoRuns: AutoRuns? = null,
    val reset: Boolean = false,
)

/** `GET /v1/stocks/jobs` with its `auto_runs` (§20.2). */
@Serializable
data class JobsWithRuns(val jobs: List<JobView> = emptyList(), @SerialName("auto_runs") val autoRuns: AutoRuns? = null) {
    fun job(id: String): JobView? = jobs.firstOrNull { it.id == id }

    companion object {
        const val ALERTS = "alerts"
        const val BRIEF = "brief"
    }
}

/**
 * What this phone holds of the ring: [items] newest first, deduplicated, at most [AlertFeeds.MAX]; [seenSeq] the newest
 * alert the user has looked at (the list page), so Stocks home can say "N new alerts".
 */
data class AlertFeed(val items: List<StockAlert> = emptyList(), val seenSeq: Long? = null, val autoRuns: AutoRuns? = null) {
    /** Alerts after the last look; none before the first read (a first read is history, not news). */
    val unseen: Int get() = seenSeq?.let { seen -> items.count { it.seq > seen } } ?: 0
}

/** The list and notification rules, pure. */
object AlertFeeds {
    /** Alerts kept on the phone (the server keeps 300 / 7 days; its list call answers the newest 50). */
    const val MAX = 100

    /** The server holds a long-poll at most this long (§20.4 `wait` 0..50). */
    const val WAIT_SECONDS = 50

    /** Older alerts read later (the phone was away, Q109) go to the list only: a 3-hour-old stop is no heads-up. */
    const val FRESH_MILLIS = 30 * 60 * 1000L

    /** [incoming] over [current], newest first, each alert once; a [reset] ring replaces what was held (its seqs restarted). */
    fun merge(current: List<StockAlert>, incoming: List<StockAlert>, reset: Boolean): List<StockAlert> {
        val base = if (reset) emptyList() else current
        return (incoming + base).distinctBy { it.key }.sortedByDescending { it.seq }.take(MAX)
    }

    /**
     * The alerts of a long-poll answer to notify: newer than [after], not silent, at most [FRESH_MILLIS] old (a time the
     * phone cannot read is not fresh). Nothing on the first read ([after] null: history) or on a [AlertsBody.reset].
     */
    fun toNotify(body: AlertsBody, after: Long?, nowMillis: Long): List<StockAlert> {
        if (after == null || body.reset) return emptyList()
        return body.items.filter { it.seq > after && !it.silent && fresh(it, nowMillis) }
    }

    fun fresh(alert: StockAlert, nowMillis: Long): Boolean {
        val at = StockTimes.parse(alert.at)?.toInstant()?.toEpochMilli() ?: return false
        return nowMillis - at <= FRESH_MILLIS
    }
}

/**
 * When the phone long-polls (Q109): only while paired and aristotle-server answers, and then while the app is on screen
 * or the "keep connected" service keeps the process ([keepRunning]: the setting on, not stopped from the notification).
 * With "keep connected" off, alerts arrive only while the app is open; missed ones are read on the next open.
 */
object AlertPolicy {
    fun polling(paired: Boolean, serverReachable: Boolean, appVisible: Boolean, keepRunning: Boolean): Boolean =
        paired && serverReachable && (appVisible || keepRunning)

    /**
     * The PC and address to long-poll now, or null (Q109): [credentials] paired, [link] answering for that same PC
     * (MP2b: another PC's address is never long-polled with this PC's token), [visible] or [keep].
     */
    fun target(credentials: CredentialState, link: LinkState, visible: Boolean, keep: Boolean): AlertTarget? {
        val pc = (credentials as? CredentialState.Paired)?.credentials
        val endpoint = pc?.let { link.serverEndpointFor(it.pcId) }
        return if (pc != null && endpoint != null && polling(paired = true, serverReachable = true, appVisible = visible, keepRunning = keep)) AlertTarget(pc, endpoint) else null
    }
}

/** The PC and the address the alerts long-poll goes to. */
data class AlertTarget(val pc: PcCredentials, val endpoint: ServerEndpoint)

/**
 * The phone's alert state per PC (MP3): each PC's long-poll cursor (`after`, persisted so a restart neither floods nor
 * loses alerts) and last look (`seen`) live under `alerts_after.<pcId>` and `alerts_seen.<pcId>`; another PC's cursor is
 * never used. [feed] (the alerts read and the last look) is the active PC's: it is reset when a PC other than the
 * one it holds takes an answer or lists. Thread-safe: the watcher writes from its coroutine, the screens read [feed] and
 * mark it seen.
 */
class StockAlertStore(
    private val store: KeyValueStore,
    /**
     * MP4 (red-team M2): whether [pcId] is the active PC now. An answer or a list read for any other PC is dropped: a late
     * long-poll answer of the PC the user left never writes its cursor, never fills the feed and is never notified.
     */
    private val isActive: (pcId: String) -> Boolean = { true },
) {
    private val state = MutableStateFlow(AlertFeed())
    val feed: StateFlow<AlertFeed> = state.asStateFlow()

    /** The PC [feed] holds; null before the first answer. */
    private var feedPc: String? = null

    /** The PC switched to whose backlog has not been read yet ([switchedTo]); null when none waits. */
    private var catchUpPc: String? = null

    /**
     * Bumped by [clear], [clearAll] and [switchedTo]. The watcher reads it before each poll and hands it back to [take], so an answer that
     * was on its way while the user unpaired is dropped instead of writing the old PC's cursor and alerts back.
     */
    val generation: Long @Synchronized get() = epoch

    /** The cursor for [pcId]; null before the first read of that PC. */
    @Synchronized
    fun cursor(pcId: String): Long? = store.get(afterKey(pcId))?.toLongOrNull()

    /**
     * Takes one answer for [pcId] read with [after]: the list gets the items, the cursor moves to the answer's seq, and the
     * alerts to notify come back ([AlertFeeds.toNotify]). The first read of a PC (or a reset) also marks everything seen,
     * and so does the first read after a switch to [pcId] ([catchingUp], Q156): what that PC raised while the user was on
     * another one shows as seen and is never notified. An answer read under an older [generation] (a clear or a switch
     * came in between), or for a PC that is not the active one, is dropped: nothing written, nothing returned. Only
     * [pcId]'s keys are written.
     */
    @Synchronized
    fun take(pcId: String, after: Long?, body: AlertsBody, nowMillis: Long, generation: Long): List<StockAlert> {
        if (generation != epoch || !isActive(pcId)) return emptyList()
        val first = after == null || body.reset || catchingUp(pcId)
        if (catchUpPc == pcId) catchUpPc = null
        bind(pcId)
        // One commit: the cursor, the last look when this answer is a catch-up, and the PC these alerts were last read for (A1).
        store.edit(
            mapOf(afterKey(pcId) to body.seq.toString(), LAST_READ to pcId) +
                if (first) mapOf(seenKey(pcId) to body.seq.toString()) else emptyMap(),
        )
        state.update { feed ->
            feed.copy(
                items = AlertFeeds.merge(feed.items, body.items, body.reset),
                seenSeq = if (first) body.seq else feed.seenSeq,
                autoRuns = body.autoRuns ?: feed.autoRuns,
            )
        }
        return if (first) emptyList() else AlertFeeds.toNotify(body, after, nowMillis)
    }

    /**
     * True while [pcId]'s next answer is its first since the alerts were read for another PC (Q156, red-team M3, MP4
     * review 1): the watcher asks without waiting then, and [take] marks the backlog seen and notifies nothing. Two
     * causes: the user switched to it in this process ([switchedTo]), or the PC the alerts were last read for (`alerts_active`,
     * written by [take]) is another one. The second survives a restart and covers a start that lands on another PC (an
     * unreadable entry, Q159, the Keystore page's "Pair again"), and a process death between a switch and the first
     * answer. No such key (a build before it, or nothing read yet) is not another PC: the same PC after a restart notifies
     * what was raised while the app was closed.
     */
    @Synchronized
    fun catchingUp(pcId: String): Boolean = catchUpPc == pcId || store.get(LAST_READ)?.let { it != pcId } == true

    /**
     * The user switched to [pcId] (MP4, red-team M2): an answer still on its way for the PC left is dropped ([generation]
     * moves), the feed shows [pcId]'s own last look, and its next answer only catches up ([catchingUp]). Nothing is
     * deleted: every PC's cursor stays where it was.
     */
    @Synchronized
    fun switchedTo(pcId: String) {
        epoch++
        catchUpPc = pcId
        bind(pcId)
    }

    /** The list page's own read of [pcId] (newest 50, no cursor): merged in, the cursor untouched. Dropped for a PC not active. */
    @Synchronized
    fun list(pcId: String, body: AlertsBody) {
        if (!isActive(pcId)) return
        bind(pcId)
        state.update { it.copy(items = AlertFeeds.merge(it.items, body.items, reset = false), autoRuns = body.autoRuns ?: it.autoRuns) }
    }

    /** The user looked at [pcId]'s list: nothing is new any more. Ignored for a PC that is not the active one. */
    @Synchronized
    fun markSeen(pcId: String) {
        if (!isActive(pcId)) return
        bind(pcId)
        val newest = state.value.items.maxOfOrNull { it.seq } ?: return
        if ((state.value.seenSeq ?: -1) >= newest) return
        store.put(seenKey(pcId), newest.toString())
        state.update { it.copy(seenSeq = newest) }
    }

    /** Unpair of [pcId]: its cursor and last look go, and the feed too when it holds that PC. */
    @Synchronized
    fun clear(pcId: String) {
        epoch++
        store.edit(mapOf(afterKey(pcId) to null, seenKey(pcId) to null))
        if (feedPc == pcId) {
            state.value = AlertFeed()
            feedPc = null
        }
    }

    /** Every PC's cursor and last look, and the feed: for the callers that end all pairings until the switch work (MP4). */
    @Synchronized
    fun clearAll() {
        epoch++
        store.edit(store.keys().filter { it.startsWith(AFTER_PREFIX) || it.startsWith(SEEN_PREFIX) || it == LAST_READ }.associateWith { null })
        state.value = AlertFeed()
        feedPc = null
    }

    /**
     * Start step (MP3), before any reader: the one slot of builds before MP3 (`alerts_pc`, `alerts_after`, `alerts_seen`)
     * moves to the PC it names, in ONE write; when that PC already has its own keys the LARGER cursor and the LARGER last
     * look are kept, so nothing is notified twice after a rollback. A second run finds no slot and changes nothing.
     */
    @Synchronized
    fun migrate() {
        // A slot that names no PC has nothing to move to: it stays as it is.
        val pcId = store.get(LEGACY_PC)?.takeIf { it.isNotEmpty() } ?: return
        val changes = linkedMapOf<String, String?>()
        larger(afterKey(pcId), store.get(LEGACY_AFTER))?.let { changes[afterKey(pcId)] = it }
        larger(seenKey(pcId), store.get(LEGACY_SEEN))?.let { changes[seenKey(pcId)] = it }
        listOf(LEGACY_PC, LEGACY_AFTER, LEGACY_SEEN).filter { store.get(it) != null }.forEach { changes[it] = null }
        store.edit(changes)
    }

    /** Start step, after [migrate]: the keys of a PC that is not in [pcIds] go, in one write. The old slot is never touched. */
    @Synchronized
    fun sweep(pcIds: Set<String>) {
        val gone = store.keys().filter { key ->
            val owner = when {
                key.startsWith(AFTER_PREFIX) -> key.removePrefix(AFTER_PREFIX)
                key.startsWith(SEEN_PREFIX) -> key.removePrefix(SEEN_PREFIX)
                else -> return@filter false
            }
            owner !in pcIds
        }
        if (gone.isNotEmpty()) store.edit(gone.associateWith { null })
    }

    /** The value to write at [key] when [legacy] is larger than what is held there; null: leave [key] as it is. */
    private fun larger(key: String, legacy: String?): String? {
        val moved = legacy?.toLongOrNull() ?: return null
        val held = store.get(key)?.toLongOrNull()
        return if (held == null || moved > held) moved.toString() else null
    }

    /** [feed] follows [pcId]: another PC's alerts are dropped and its own last look is read. */
    private fun bind(pcId: String) {
        if (feedPc == pcId) return
        feedPc = pcId
        state.value = AlertFeed(seenSeq = store.get(seenKey(pcId))?.toLongOrNull())
    }

    private fun afterKey(pcId: String) = AFTER_PREFIX + pcId
    private fun seenKey(pcId: String) = SEEN_PREFIX + pcId

    private var epoch = 0L

    private companion object {
        /** The PC whose alerts were last read as the active one; a removed PC's id stays, so the next PC still catches up. */
        const val LAST_READ = "alerts_active"
        const val LEGACY_PC = "alerts_pc"
        const val LEGACY_AFTER = "alerts_after"
        const val LEGACY_SEEN = "alerts_seen"
        const val AFTER_PREFIX = "alerts_after."
        const val SEEN_PREFIX = "alerts_seen."
    }
}
