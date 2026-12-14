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

/**
 * Q176: Live now holds only chats that run or wait for an approval. A live chat that does neither files under History by its
 * last activity. A stale list has no waiting rows (the view model drops the reading when the link drops), so a running
 * row stays in Live ("Was running at …") and an idle one goes to History.
 */
fun inLiveNow(row: SessionRow): Boolean = row.running || row.waiting

/** New chat (design.md §5, P7): drawn whenever the PC block is (the list is showing), but enabled only on a live link with no create under way. */
fun newChatEnabled(link: LinkState, creating: Boolean): Boolean =
    link is LinkState.Online && !creating
