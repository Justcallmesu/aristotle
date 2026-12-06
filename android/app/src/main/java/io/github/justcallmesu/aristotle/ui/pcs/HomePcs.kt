package io.github.justcallmesu.aristotle.ui.pcs

import io.github.justcallmesu.aristotle.data.AddPcResult
import io.github.justcallmesu.aristotle.data.PcRemoved
import io.github.justcallmesu.aristotle.data.SwitchResult

/** What Home's PC chip, its switch sheet and the removal banner ask of the app (MP4 `PcSwitcher`, MP5 `addPc`). */
interface HomePcActions {
    /** Q149: makes [pcId] the active PC; the sheet closes on [SwitchResult.Activated] and [SwitchResult.Unreadable]. */
    suspend fun switchTo(pcId: String): SwitchResult

    /** "Add a PC": the pair form over the stored PCs, or [AddPcResult.LimitReached] with nothing started. */
    fun addPc(): AddPcResult

    /** The banner's "Pair again" (Q157): opens the pair form for a PC that removed this phone, and dismisses the banner. */
    fun pairAgainRemoved(removed: PcRemoved)

    /** The banner's close button. */
    fun dismissRemoved()
}

/** Everything Home's head needs about the PCs: the stored [entries] (most recently used first), the banner and the [actions]. */
class HomePcs(
    val entries: List<PcEntry>,
    val removed: PcRemoved?,
    val actions: HomePcActions,
) {
    val active: PcEntry? = entries.firstOrNull { it.active }
    val labels: Map<String, PcLabel> = PcLabels.of(entries)

    /** The banner's body names the PC the app is on now, not the one that left (§5). */
    val activeLabel: String? = active?.let { labels[it.pcId]?.text }

    /** [activeLabel] with the uncut name, for TalkBack. */
    val activeFullLabel: String? = active?.let { labels[it.pcId]?.fullText }
}
