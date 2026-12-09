package io.github.justcallmesu.aristotle.ui.sessions

import io.github.justcallmesu.aristotle.data.ActiveSession
import io.github.justcallmesu.aristotle.data.HomeApproval
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.OfflineCause
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.SessionSummary
import io.github.justcallmesu.aristotle.data.chat.PlanWindow
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home's Live now status line (Q175: approval > running > messages), New chat's enabled rule (P7) and the limits row's red (≥ 90 %). */
class HomeStatusTest {
    private val now = ZonedDateTime.of(2026, 11, 4, 10, 0, 0, 0, ZoneId.of("Asia/Jakarta"))
    private val endpoint = ServerEndpoint("100.74.61.96", 8760, Network.Tailscale)

    private fun live(id: String, running: Boolean, resolved: String? = null) =
        SessionSummary(sessionId = id, id = id, title = id, running = running, resolvedId = resolved, messageCount = 443, lastActive = 1.0)

    /** The merge Home does: the list rows with the ids `session.active_list` reported as waiting, or null for a failed read. */
    private fun leads(rows: List<SessionSummary>, active: List<ActiveSession>?, stale: Boolean = false): Map<String, LiveLead> {
        val input = ListInput(live = rows, stored = emptyList(), waiting = HomeApproval.waitingIds(active))
        return sessionListItems(input, now, Locale.ENGLISH).filterIsInstance<SessionListItem.Row>().associate { it.row.key to liveLead(it.row, stale) }
    }

    private fun waiting(id: String) = ActiveSession(id = id, status = "waiting")

    @Test
    fun aChatThatIsWaitingAndRunningReadsAsApproval() {
        assertEquals(mapOf("a" to LiveLead.Approval), leads(listOf(live("a", running = true)), listOf(waiting("a"))))
    }

    @Test
    fun aChatThatOnlyRunsReadsAsRunningAndAnIdleOneHasNoLead() {
        val rows = listOf(live("a", running = true), live("b", running = false))
        assertEquals(mapOf("a" to LiveLead.Running, "b" to LiveLead.None), leads(rows, active = emptyList()))
    }

    @Test
    fun aFailedActiveListLeavesRunningOnly() {
        val rows = listOf(live("a", running = true), live("b", running = false))
        assertEquals(mapOf("a" to LiveLead.Running, "b" to LiveLead.None), leads(rows, active = null))
    }

    @Test
    fun anIdInTheActiveListThatTheListDoesNotHaveIsIgnored() {
        val rows = listOf(live("a", running = true))
        val result = leads(rows, listOf(waiting("ghost"), waiting("another")))
        assertEquals(mapOf("a" to LiveLead.Running), result)
    }

    @Test
    fun aRowMatchesByAnyOfItsIds() {
        val rows = listOf(live("root-1", running = true, resolved = "tip-1"))
        val active = listOf(ActiveSession(id = "live-9", sessionKey = "tip-1", status = "waiting"))
        assertEquals(mapOf("root-1" to LiveLead.Approval), leads(rows, active))
    }

    @Test
    fun whenTheListIsStaleNothingReadsAsLiveAndNoApprovalIsShown() {
        val rows = listOf(live("a", running = true), live("b", running = false))
        val result = leads(rows, listOf(waiting("a"), waiting("b")), stale = true)
        assertEquals(mapOf("a" to LiveLead.WasRunning, "b" to LiveLead.None), result)
    }

    @Test
    fun newChatIsEnabledOnlyOnALiveLinkWithTheListShownAndNothingBeingCreated() {
        val online = LinkState.Online("pc", endpoint, 1)
        assertTrue(newChatEnabled(online, listShown = true, creating = false))
        assertFalse("connecting", newChatEnabled(LinkState.Connecting, listShown = true, creating = false))
        assertFalse("idle", newChatEnabled(LinkState.Idle, listShown = true, creating = false))
        assertFalse("offline", newChatEnabled(LinkState.Offline("pc", 0, OfflineCause.ConnectionLost, "", endpoint, 1, null), listShown = true, creating = false))
        assertFalse("an error page", newChatEnabled(online, listShown = false, creating = false))
        assertFalse("create under way", newChatEnabled(online, listShown = true, creating = true))
    }

    @Test
    fun aLimitValueTurnsErrorFromNinetyPercentAsShown() {
        fun high(percent: Double) = limitHigh(PlanWindow("Current session", percent, null, null))
        assertFalse(high(0.0))
        assertFalse(high(89.4))
        assertTrue("89.5 shows as 90 %", high(89.5))
        assertTrue(high(90.0))
        assertTrue(high(100.0))
    }
}
