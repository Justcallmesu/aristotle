package io.github.justcallmesu.aristotle.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Test

/** TR3: the chat top bar's subtitle (design-notes §5.2, §5.6) and the 16 dp profile mark's letter. */
class ChatSubtitleTest {
    @Test
    fun idleShowsOnlyTheProfile() {
        assertEquals(StatusLead.None, ChatStatus.lead(linkDown = false, live = true, waiting = false, running = false))
    }

    @Test
    fun aRunningTurnLeadsOnlyWhileLive() {
        assertEquals(StatusLead.Running, ChatStatus.lead(linkDown = false, live = true, waiting = false, running = true))
        // Not reattached: no verdigris (design.md §1, live work only).
        assertEquals(StatusLead.None, ChatStatus.lead(linkDown = false, live = false, waiting = false, running = true))
    }

    @Test
    fun aWaitingPromptComesBeforeTheRunningTurn() {
        assertEquals(StatusLead.Waiting, ChatStatus.lead(linkDown = false, live = true, waiting = true, running = true))
        assertEquals(StatusLead.None, ChatStatus.lead(linkDown = false, live = false, waiting = true, running = false))
    }

    @Test
    fun aDownLinkNamesItselfFirst() {
        assertEquals(StatusLead.Link, ChatStatus.lead(linkDown = true, live = false, waiting = true, running = true))
        assertEquals(StatusLead.Link, ChatStatus.lead(linkDown = true, live = false, waiting = false, running = false))
    }

    @Test
    fun theMarkIsTheFirstLetterInUpperCase() {
        assertEquals("P", ChatStatus.initial("pm"))
        assertEquals("B", ChatStatus.initial("  bkm-reports-bot"))
        assertEquals("?", ChatStatus.initial(" "))
        assertEquals("?", ChatStatus.initial(""))
    }
}
