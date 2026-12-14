package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.Prompt

/** The status stack's first line (design.md §5 Chat v3): the link when it is not plain online, or the running turn. */
enum class LiveLine { None, Link, Running }

/** Where "See all" (the Running page, TY1) sits: on the first line the status stack shows. */
enum class SeeAllPlace { None, LiveLine, Subagents, Background }

/**
 * The blocks docked above the composer, top to bottom (design.md §5 Chat v3): [approval] is the prompt the approval
 * block shows (null: no block); [stack] says whether the status stack shows, [liveLine] what its first line is.
 */
data class Dock(val approval: Prompt.Approval?, val liveLine: LiveLine, val stack: Boolean)

/** Where the approval dock is drawn: in the chat's dock, or over an opened subagent's page, which covers the chat. */
enum class DockHost { Chat, OverSubagent }

/**
 * What the screen does to [PromptSheetState] so the docked approval arms only while it can be seen, with the existing
 * actions: [Hide] and [Lower] are `hide()`, [Raise] is `openSheet()`.
 */
enum class DockMove { None, Hide, Raise, Lower }

/**
 * Where the approval block sits on screen (P17), as [ChatDock.layout] builds it: its [host], the keyboard, and in the
 * chat the lines the status stack under it draws: the live line, then per section its header plus the rows it shows
 * (0: no section). No pixel positions: those change every frame while the keyboard or a fold animates.
 */
data class DockLayout(val host: DockHost, val keyboard: Boolean, val liveLine: Boolean = false, val subagentLines: Int = 0, val processLines: Int = 0)

/**
 * What the dock remembers between frames. [hidFor]: the approval it hid because a window covered it or it moved, so the
 * next raise restores the prompts rather than raising them from the user's Back. [raisedFor] / [lowered]: the approval
 * it raised from the user's Back, and the sheet prompts that were lowered then; they go down again when that approval
 * leaves. [layout]: where the waiting approval was last settled; not kept across a rotation, which re-arms it anyway.
 */
data class DockMemory(
    val hidFor: String? = null,
    val raisedFor: String? = null,
    val lowered: Set<String> = emptySet(),
    val layout: DockLayout? = null,
)

/** The move to make now and the memory after it. */
data class DockStep(val move: DockMove, val memory: DockMemory)

/**
 * The approval dock's buttons (design.md §5 Approval dock, Q41). [off]: every button is off (the answer is on its way,
 * the prompt has not been on screen [PromptSheetLogic.ARM_MS], or the block has not held still that long, P19).
 * [confirming]: "Always allow" waits for its second step, so only Confirm / Back show. [main]: Deny then Allow once,
 * [later]: For this session then Always allow, each only when offered and both empty while confirming.
 */
data class ApprovalButtons(val off: Boolean, val confirming: Boolean, val main: List<ApprovalChoice>, val later: List<ApprovalChoice>)

/**
 * Which dock blocks show and where each prompt goes (Q174 (6)): approvals in the dock, every other prompt in the sheet.
 * Reads [PromptSheetState] as it is; it never changes how that state moves. Pure.
 */
object ChatDock {
    /** [current] and [withdrawn] as [PromptSheetState] has them; [sections]: the stack has Subagents or Background rows. */
    fun of(current: Prompt?, withdrawn: Prompt?, lead: StatusLead, sections: Boolean): Dock {
        val line = liveLine(lead)
        return Dock(approval = docked(current, withdrawn), liveLine = line, stack = line != LiveLine.None || sections)
    }

    /** An approval answered elsewhere shows first ("Answered elsewhere", as the sheet did), then the one waiting. */
    fun docked(current: Prompt?, withdrawn: Prompt?): Prompt.Approval? = when {
        withdrawn is Prompt.Approval -> withdrawn
        current is Prompt.Approval -> current
        else -> null
    }

    /** The sheet holds clarify, sudo, secret and on-PC prompts and their withdrawn state; never an approval. */
    fun sheetShows(current: Prompt?, withdrawn: Prompt?, open: Boolean): Boolean =
        if (withdrawn != null) withdrawn !is Prompt.Approval else open && current != null && current !is Prompt.Approval

    /**
     * A window sits over the chat (RD45 BLOCKER-1): the dock under it must not arm, since a tap meant for the window
     * would land on an armed button the moment it closes. Every window the chat screen opens is one argument.
     */
    fun covered(
        modelSheet: Boolean,
        modelConfirm: Boolean,
        messageSheet: Boolean,
        selectText: Boolean,
        stopDialog: Boolean,
        promptSheet: Boolean,
        attachMenu: Boolean,
    ): Boolean = modelSheet || modelConfirm || messageSheet || selectText || stopDialog || promptSheet || attachMenu

    /**
     * The dock cannot be lowered, so the screen moves the prompt state for it (P12): a covered approval is hidden
     * (disarmed); one left lowered, by a window or by Back on an earlier sheet, is raised once nothing covers it, which
     * starts its arming time from zero. An open approval whose [layout] changed ([rearm], P17) is hidden and raised the
     * same way. Sheet prompts the user had lowered stay lowered after that approval leaves (RD45 MINOR-3); ones lowered
     * only because the dock hid the approval come back. [waiting]: the keys of the prompts this phone has not answered;
     * [loaded]: the chat has its first snapshot.
     */
    fun step(
        memory: DockMemory,
        current: Prompt?,
        waiting: Set<String>,
        open: Boolean,
        loaded: Boolean,
        covered: Boolean,
        layout: DockLayout,
    ): DockStep {
        if (!loaded) return DockStep(DockMove.None, memory)
        if (current == null) return DockStep(DockMove.None, DockMemory())
        if (current is Prompt.Approval) {
            // A hide keeps the old layout, so a frame that still sees the approval open hides it again, not settles it.
            val hide = DockStep(DockMove.Hide, memory.copy(hidFor = current.key))
            val placed = memory.copy(layout = layout)
            return when {
                covered -> if (open) hide else DockStep(DockMove.None, placed)
                open && rearm(memory.layout, layout) -> hide
                open -> DockStep(DockMove.None, placed.copy(hidFor = null))
                memory.hidFor != null || memory.raisedFor == current.key -> DockStep(DockMove.Raise, placed)
                else -> DockStep(DockMove.Raise, placed.copy(raisedFor = current.key, lowered = waiting - current.key))
            }
        }
        return when {
            // Only while nothing new arrived since the raise: a new prompt raises the sheets, as it always does.
            current.key in memory.lowered && memory.lowered.containsAll(waiting) ->
                if (open) DockStep(DockMove.Lower, memory) else DockStep(DockMove.None, DockMemory())
            memory.hidFor != null && !open -> if (covered) DockStep(DockMove.None, memory) else DockStep(DockMove.Raise, memory)
            else -> DockStep(DockMove.None, DockMemory())
        }
    }

    /** While a subagent's page covers the chat the approval is drawn over that page (v2's sheet rose over it too). */
    fun host(subagentPage: Boolean): DockHost = if (subagentPage) DockHost.OverSubagent else DockHost.Chat

    /**
     * The approval moved under the finger since [before] (P17): a new host, the keyboard, or a stack line that came,
     * went, folded or unfolded. Each is one change, not a frame of an animation. Nothing to compare yet: no move.
     */
    fun rearm(before: DockLayout?, now: DockLayout): Boolean = before != null && before != now

    /**
     * [DockLayout] from what the screen draws. [stack]: the status stack is drawn; [subagents] / [processes]: each
     * section's rows, shown while it is open ([rowsShown]).
     */
    fun layout(
        host: DockHost,
        keyboard: Boolean,
        stack: Boolean,
        liveLine: Boolean,
        subagents: Int,
        subagentsOpen: Boolean,
        processes: Int,
        processesOpen: Boolean,
    ): DockLayout {
        // Over a subagent's page the block sits at the screen's bottom: the stack under the page does not move it.
        if (host == DockHost.OverSubagent || !stack) return DockLayout(host, keyboard)
        fun lines(rows: Int, open: Boolean) = when {
            rows == 0 -> 0
            rowsShown(open, keyboard) -> 1 + rows
            else -> 1
        }
        return DockLayout(host, keyboard, liveLine, lines(subagents, subagentsOpen), lines(processes, processesOpen))
    }

    /** A stack section shows its rows while it is open and the keyboard is down; with the keyboard up only headers show. */
    fun rowsShown(open: Boolean, keyboard: Boolean): Boolean = open && !keyboard

    /** [prompt]'s buttons as [sheet] has them; [answerable] as [ChatUiState.answerable] says, [still] as [ApprovalStill.accepts]. */
    fun buttons(prompt: Prompt.Approval, sheet: PromptSheetState, answerable: Boolean, still: Boolean): ApprovalButtons {
        val confirming = sheet.confirmAlways == prompt.key
        val off = promptBusy(sheet, prompt.key) || !promptArmed(sheet, prompt.key, answerable) || !still
        // During the "Always allow" confirmation Deny and Allow once would arm and then be dropped (D38).
        val offered = if (confirming) emptyList() else prompt.choices
        return ApprovalButtons(
            off = off,
            confirming = confirming,
            main = listOf(ApprovalChoice.Deny, ApprovalChoice.Once).filter { it in offered },
            later = listOf(ApprovalChoice.Session, ApprovalChoice.Always).filter { it in offered },
        )
    }

    /**
     * The room the approval block may take: the dock area less what the status stack took, which is measured first,
     * so a tall approval scrolls in its block and never squeezes the stack's first row away (RD45 MINOR-2).
     */
    fun approvalRoom(area: Int, stack: Int): Int = (area - stack).coerceAtLeast(0)

    /** The waiting chip re-opens a lowered sheet, so it shows only for a prompt that has one. */
    fun waitingChip(current: Prompt?): Boolean = ChatStatus.waitingFor(current) == WaitingFor.Answer

    /** The link is not plain online, so the first line names it (as v2's subtitle did). */
    fun linkDown(link: LinkState): Boolean = link !is LinkState.Online && link !is LinkState.Revoked

    /** A waiting prompt has its own block or chip, so the line names only the link or the running turn. */
    fun liveLine(lead: StatusLead): LiveLine = when (lead) {
        StatusLead.Link -> LiveLine.Link
        StatusLead.Running -> LiveLine.Running
        StatusLead.Waiting, StatusLead.None -> LiveLine.None
    }

    fun seeAll(line: LiveLine, subagents: Boolean, background: Boolean): SeeAllPlace = when {
        line != LiveLine.None -> SeeAllPlace.LiveLine
        subagents -> SeeAllPlace.Subagents
        background -> SeeAllPlace.Background
        else -> SeeAllPlace.None
    }
}
