package io.github.justcallmesu.aristotle.ui.pcs

import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.MAX_PCS
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.PcNames
import io.github.justcallmesu.aristotle.data.PcView
import io.github.justcallmesu.aristotle.data.SwitchResult

/**
 * One stored PC as the chip, the switch sheet and the Settings list show it (design.md §5 PC chip). [name] is the display
 * name, cut to [PcNameRules.MAX] characters (screen only); [fullName] is the same name uncut, which TalkBack reads (§5 "Long
 * names are read in full"). The name itself comes from the data layer ([PcView.name]: the user's rename, else the PC's own
 * name, else its host, port only when it is not 8760, else the pc id). [host] is the address without a port, for the sheet's
 * second line. [serverName] / [userName] are the stored names (rename dialog); [fingerprint] is the stored pin text, for the
 * duplicate-name suffix; [deviceId] names this phone on that PC (null when unknown).
 */
data class PcEntry(
    val pcId: String,
    val name: String,
    val host: String?,
    val fingerprint: String?,
    val lastUsedAt: Long?,
    val active: Boolean,
    val serverName: String?,
    val userName: String?,
    val deviceId: String?,
    val fullName: String = name,
)

object PcEntries {
    /** The screens' entries from the data layer's [PcView]s: the name is theirs, only the display cut is added here. */
    fun of(views: List<PcView>): List<PcEntry> = views.map { view ->
        PcEntry(
            pcId = view.pcId,
            name = PcNameRules.display(view.name),
            host = view.host,
            fingerprint = view.fingerprint,
            lastUsedAt = view.lastUsedAt,
            active = view.active,
            serverName = view.serverName,
            userName = view.userName,
            deviceId = view.deviceId,
            fullName = PcNameRules.clean(view.name),
        )
    }
}

/** Name rules of design.md §5 (PC chip, "Name rules"): Cc/Cf characters stripped, 32 characters, then "…". */
object PcNameRules {
    const val MAX = 32
    const val ELLIPSIS = "…"

    /** [raw] without control and format characters (bidi overrides included), trimmed: what TalkBack reads. */
    fun clean(raw: String): String = raw.filterNot { isHidden(it) }.trim()

    /** [clean] cut at [MAX] characters and ended with "…" when it was longer: what the screen shows. */
    fun display(raw: String): String {
        val clean = clean(raw)
        if (clean.codePointCount(0, clean.length) <= MAX) return clean
        return clean.substring(0, clean.offsetByCodePoints(0, MAX)).trimEnd() + ELLIPSIS
    }

    private fun isHidden(c: Char): Boolean =
        Character.getType(c).let { it == Character.CONTROL.toInt() || it == Character.FORMAT.toInt() }
}

/**
 * [name] (cut for the screen), the uncut [fullName] for TalkBack, and, for a PC whose display name another PC shares, the
 * short fingerprint [suffix] ("4F2A").
 */
data class PcLabel(val name: String, val suffix: String?, val fullName: String = name) {
    /** What the row shows: "little-boy · 4F2A". */
    val text: String get() = if (suffix == null) name else "$name · $suffix"

    /** The same with the uncut name: for a sentence that TalkBack reads where the screen shows [text]. */
    val fullText: String get() = if (suffix == null) fullName else "$fullName · $suffix"
}

object PcLabels {
    private const val SHORT = 4
    private const val LONG = 8

    /**
     * Two PCs with the same display name get a suffix: the first 4 hex digits of the pin fingerprint, 8 when those still
     * collide (§5 Name rules). A PC with a unique name has none; a PC with no stored pin cannot have one.
     */
    fun of(entries: List<PcEntry>): Map<String, PcLabel> {
        val result = HashMap<String, PcLabel>()
        for ((_, group) in entries.groupBy { it.name.lowercase() }) {
            if (group.size == 1) {
                group.single().let { result[it.pcId] = PcLabel(it.name, null, it.fullName) }
                continue
            }
            val short = group.associate { it.pcId to hex(it.fingerprint).take(SHORT) }
            for (entry in group) {
                val mine = short.getValue(entry.pcId)
                val suffix = when {
                    mine.isEmpty() -> null
                    short.values.count { it == mine } > 1 -> hex(entry.fingerprint).take(LONG)
                    else -> mine
                }
                result[entry.pcId] = PcLabel(entry.name, suffix, entry.fullName)
            }
        }
        return result
    }

    /** The pin text as upper-case hex only ("7E54 D87B …" becomes "7E54D87B…"). */
    fun hex(fingerprint: String?): String = fingerprint.orEmpty().filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }.uppercase()
}

/** The state word the chip and the sheet's active row say (§5: connected / offline / connecting). */
enum class PcState(val word: Int) {
    Connected(R.string.pc_state_connected),
    Offline(R.string.pc_state_offline),
    Connecting(R.string.pc_state_connecting),
}

/** What the chip's status text says (§5 "Status text by state"). */
sealed interface PcStatusLine {
    data class Via(val network: Network) : PcStatusLine
    data class OfflineSince(val sinceMillis: Long) : PcStatusLine
    data object Connecting : PcStatusLine

    /** The link is not online (stopped, revoked): the bare address. */
    data object Address : PcStatusLine
}

object PcChipRules {
    fun state(link: LinkState): PcState = when (link) {
        is LinkState.Online, is LinkState.HermesDown, is LinkState.HermesUpdated -> PcState.Connected
        LinkState.Idle, LinkState.Connecting -> PcState.Connecting
        is LinkState.Offline, LinkState.Stopped, is LinkState.Revoked -> PcState.Offline
    }

    fun status(link: LinkState): PcStatusLine = when (link) {
        is LinkState.Online -> PcStatusLine.Via(link.endpoint.network)
        is LinkState.Offline -> PcStatusLine.OfflineSince(link.sinceMillis)
        LinkState.Idle, LinkState.Connecting -> PcStatusLine.Connecting
        else -> PcStatusLine.Address
    }

    /** `ic_cloud_off` while offline, else `ic_computer`; offline is not an error, so no colour changes (§5). */
    fun icon(link: LinkState): Int = if (link is LinkState.Offline) R.drawable.ic_cloud_off else R.drawable.ic_computer
}

/** What a tap on a sheet row did, for the sheet: close, or stay open with a line saying why. */
sealed interface PickResult {
    data object Close : PickResult
    data class Message(val text: Int) : PickResult
}

/** Q149: one tap on a row switches ([switchTo]) and closes the sheet; a tap on the active row only closes it. */
class PcPicker(private val switchTo: suspend (pcId: String) -> SwitchResult) {
    suspend fun pick(pcId: String, activePcId: String?): PickResult {
        if (pcId == activePcId) return PickResult.Close
        return when (val message = messageFor(switchTo(pcId))) {
            null -> PickResult.Close
            else -> PickResult.Message(message)
        }
    }

    companion object {
        /**
         * What a switch that did not land says: the same text in the sheet and in Settings' "Pair again" on another row (MPF
         * item 7). Null: nothing to say (landed, or the PC was forgotten and Home's banner says so, Q157).
         */
        fun messageFor(result: SwitchResult): Int? = when (result) {
            SwitchResult.Activated, SwitchResult.Unreadable -> null
            SwitchResult.Unavailable -> R.string.pc_switch_unavailable
            SwitchResult.Missing -> R.string.pc_switch_missing
        }
    }
}

object SwitchSheetRules {
    /** At [MAX_PCS] the Add row is disabled and says "Up to 8 PCs" (§5). */
    fun addDisabled(count: Int): Boolean = count >= MAX_PCS

    /**
     * A row's second line wraps instead of cutting its tail: at Large text on 393 dp "100.74.61.96 · via Tailscale · connected"
     * is wider than the 309 dp text column, and the state word is what the line is for. Three lines hold the longest measured
     * case with room for word wrapping ([SwitchSheetTest]); the row grows past its 64 dp minimum.
     */
    const val LINE_MAX_LINES = 3
}

/** What the Unpair confirm says about where Aristotle goes next (§5 Unpair one PC, Q164). */
sealed interface UnpairNext {
    /** The PC leaving is the active one; Aristotle moves to [name]. */
    data class Switches(val name: String) : UnpairNext

    /** Another PC is the active one and stays so. */
    data class Stays(val name: String) : UnpairNext

    /** No PC is left: the pair screen follows. */
    data object Last : UnpairNext
}

object UnpairRules {
    /**
     * [nextId]: `PcSwitcher.nextAfterRemoving(target)`, which is the active PC itself when [target] is not the active one.
     * [labels]: the entries' [PcLabels] (the next PC is named like its row).
     */
    fun next(target: PcEntry, nextId: String?, labels: Map<String, PcLabel>): UnpairNext {
        val name = nextId?.let { labels[it]?.text } ?: return UnpairNext.Last
        return if (target.active) UnpairNext.Switches(name) else UnpairNext.Stays(name)
    }

    /**
     * The debug log is emptied only when the last PC goes (MP4 m9, spec P14); with another PC staying the text says nothing about it.
     */
    fun mentionsLogCleared(next: UnpairNext): Boolean = next is UnpairNext.Last

    /**
     * "Your other PCs stay paired" is said only when another PC stays ([next] Switches or Stays). For the last PC it would
     * contradict "Aristotle then opens the pair screen"; while the next PC is still being looked up ([next] null) nothing is
     * claimed either.
     */
    @androidx.annotation.StringRes
    fun textRes(next: UnpairNext?): Int = when (next) {
        is UnpairNext.Switches, is UnpairNext.Stays -> R.string.pc_unpair_text
        UnpairNext.Last, null -> R.string.pc_unpair_text_last
    }

    /** The "still knows this phone" sentence; it ends with the command's colon only when a device id is known to show one (NIT 12). */
    @androidx.annotation.StringRes
    fun knowsRes(deviceId: String?): Int = if (deviceId == null) R.string.pc_unpair_knows_no_command else R.string.pc_unpair_knows
}

/** The rename dialog's rules (§5 Rename PC): 32 characters, an empty name goes back to the PC's own name, Save needs a change. */
object RenameRules {
    const val MAX = PcNameRules.MAX

    /** What the field starts with: the user's rename, else the PC's own name, else empty. */
    fun initial(entry: PcEntry): String = limit(entry.userName ?: entry.serverName.orEmpty())

    /** The length the counter shows and the limit applies to: code points, like [PcNameRules.display]'s cut. */
    fun count(input: String): Int = input.codePointCount(0, input.length)

    /** [input] cut at [MAX] code points (never in the middle of a surrogate pair). */
    fun limit(input: String): String =
        if (count(input) <= MAX) input else input.substring(0, input.offsetByCodePoints(0, MAX))

    /** What [io.github.justcallmesu.aristotle.data.PcNames.rename] gets: the cleaned name, or null for "use the PC's own name". */
    fun toStore(input: String): String? = PcNames.clean(limit(input))

    fun canSave(input: String, initial: String): Boolean = toStore(input) != toStore(initial)
}
