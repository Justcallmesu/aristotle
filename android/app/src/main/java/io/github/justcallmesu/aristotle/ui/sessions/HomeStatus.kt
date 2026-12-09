package io.github.justcallmesu.aristotle.ui.sessions

import io.github.justcallmesu.aristotle.data.LinkState

/** The first part of a Live now row's status line (design.md §5 Home, Q175). The message count follows it in every case. */
enum class LiveLead { Approval, Running, WasRunning, None }

/**
 * Approval beats running, running beats the plain count. [stale]: the list is from before the link dropped, so nothing reads
 * as live: a running row says it *was* running and an approval read earlier is not shown.
 */
fun liveLead(row: SessionRow, stale: Boolean): LiveLead = when {
    stale -> if (row.running) LiveLead.WasRunning else LiveLead.None
    row.waiting -> LiveLead.Approval
    row.running -> LiveLead.Running
    else -> LiveLead.None
}

/** New chat (design.md §5, P7): drawn whenever the PC block is, but enabled only on a live link with the list showing and no create under way. */
fun newChatEnabled(link: LinkState, listShown: Boolean, creating: Boolean): Boolean =
    link is LinkState.Online && listShown && !creating
