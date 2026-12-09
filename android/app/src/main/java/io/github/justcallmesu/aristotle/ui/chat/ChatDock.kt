package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.chat.Prompt

/** The status stack's first line (design.md §5 Chat v3): the link when it is not plain online, or the running turn. */
enum class LiveLine { None, Link, Running }

/** Where "See all" (the Running page, TY1) sits: on the first line the status stack shows. */
enum class SeeAllPlace { None, LiveLine, Subagents, Background }

/**
 * The blocks docked above the composer, top to bottom (design.md §5 Chat v3): [approval] is the prompt the approval
 * block shows (null: no block); [stack] says whether the status stack shows, [liveLine] what its first line is.
 */
data class Dock(val approval: Prompt?, val liveLine: LiveLine, val stack: Boolean)

/**
 * Which dock blocks show and where each prompt goes (Q174 (6)): approvals in the dock, every other prompt in the sheet.
 * Reads [PromptSheetState] as it is; it never changes how that state moves. Pure.
 */
object ChatDock {
    /** [current] and [withdrawn] as [PromptSheetState] has them; [sections]: the stack has Subagents or Background rows. */
    fun of(current: Prompt?, withdrawn: Prompt?, lead: SubtitleLead, sections: Boolean): Dock {
        val line = liveLine(lead)
        return Dock(approval = docked(current, withdrawn), liveLine = line, stack = line != LiveLine.None || sections)
    }

    /** An approval answered elsewhere shows first ("Answered elsewhere", as the sheet did), then the one waiting. */
    fun docked(current: Prompt?, withdrawn: Prompt?): Prompt? = when {
        withdrawn is Prompt.Approval -> withdrawn
        current is Prompt.Approval -> current
        else -> null
    }

    /** The sheet holds clarify, sudo, secret and on-PC prompts and their withdrawn state; never an approval. */
    fun sheetShows(current: Prompt?, withdrawn: Prompt?, open: Boolean): Boolean =
        if (withdrawn != null) withdrawn !is Prompt.Approval else open && current != null && current !is Prompt.Approval

    /**
     * The dock cannot be lowered, but Back on an earlier sheet can leave the prompts lowered when an approval becomes
     * the current one; the dock then raises them as the waiting chip did, so its buttons arm.
     */
    fun raise(current: Prompt?, open: Boolean): Boolean = current is Prompt.Approval && !open

    /** The waiting chip re-opens a lowered sheet, so it shows only for a prompt that has one. */
    fun waitingChip(current: Prompt?): Boolean = ChatSubtitle.waitingFor(current) == WaitingFor.Answer

    /** The link is not plain online, so the first line names it (as v2's subtitle did). */
    fun linkDown(link: LinkState): Boolean = link !is LinkState.Online && link !is LinkState.Revoked

    /** A waiting prompt has its own block or chip, so the line names only the link or the running turn. */
    fun liveLine(lead: SubtitleLead): LiveLine = when (lead) {
        SubtitleLead.Link -> LiveLine.Link
        SubtitleLead.Running -> LiveLine.Running
        SubtitleLead.Waiting, SubtitleLead.None -> LiveLine.None
    }

    fun seeAll(line: LiveLine, subagents: Boolean, background: Boolean): SeeAllPlace = when {
        line != LiveLine.None -> SeeAllPlace.LiveLine
        subagents -> SeeAllPlace.Subagents
        background -> SeeAllPlace.Background
        else -> SeeAllPlace.None
    }
}
