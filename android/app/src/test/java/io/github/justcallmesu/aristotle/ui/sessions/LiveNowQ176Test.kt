package io.github.justcallmesu.aristotle.ui.sessions

import io.github.justcallmesu.aristotle.data.DeviceToken
import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.HistoryGrouping
import io.github.justcallmesu.aristotle.data.InboundFrame
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.MemoryStore
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.OfflineCause
import io.github.justcallmesu.aristotle.data.PcCredentials
import io.github.justcallmesu.aristotle.data.ProfileSelection
import io.github.justcallmesu.aristotle.data.RelayLink
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.SessionPins
import io.github.justcallmesu.aristotle.data.SessionSummary
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Q176: Live now lists only chats that run or wait for an approval; a live but idle chat files under History by its last activity. */
class LiveNowQ176Test {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val now = ZonedDateTime.of(2026, 11, 3, 22, 31, 0, 0, zone)

    private fun at(mo: Int, d: Int, h: Int = 9): Double = ZonedDateTime.of(2026, mo, d, h, 0, 0, 0, zone).toEpochSecond().toDouble()

    private fun session(id: String, active: Double?, running: Boolean = false) =
        SessionSummary(sessionId = id, id = id, title = id, lastActive = active, messageCount = 3, running = running)

    private fun items(live: List<SessionSummary>, stored: List<SessionSummary> = emptyList(), pins: Set<String> = emptySet(), waiting: Set<String> = emptySet(), end: HistoryEnd = HistoryEnd.All) =
        sessionListItems(ListInput(live, stored, pins, end = end, waiting = waiting), now, Locale.ENGLISH)

    private fun shape(items: List<SessionListItem>): List<String> = items.map {
        when (it) {
            is SessionListItem.Header -> "#${it.section}"
            is SessionListItem.Row -> it.row.key
            is SessionListItem.Footer -> "footer:${it.end}"
            SessionListItem.NoMatch -> "no-match"
        }
    }

    private fun row(running: Boolean = false, waiting: Boolean = false) =
        SessionRow(key = "k", title = "t", running = running, messageCount = 1, time = null, waiting = waiting)

    @Test
    fun aRowIsInLiveNowOnlyWhenItRunsOrWaits() {
        assertTrue("running", inLiveNow(row(running = true)))
        assertTrue("waiting", inLiveNow(row(waiting = true)))
        assertTrue("both", inLiveNow(row(running = true, waiting = true)))
        assertFalse("idle", inLiveNow(row()))
    }

    @Test
    fun anIdleLiveChatLeavesLiveNowAndFilesInHistoryByItsLastActivity() {
        val live = listOf(session("run", at(11, 3), running = true), session("idle", at(10, 15)))
        val stored = listOf(session("h2", at(11, 1)), session("h1", at(10, 1)))
        assertEquals(listOf("#Live", "run", "#History", "h2", "idle", "h1"), shape(items(live, stored)))
    }

    @Test
    fun aWaitingChatStaysInLiveNowAfterTheRunningOnes() {
        val live = listOf(session("idle", at(11, 3)), session("wait", at(11, 2)), session("run", at(10, 1), running = true))
        assertEquals(listOf("#Live", "run", "wait", "#History", "idle"), shape(items(live, waiting = setOf("wait"))))
    }

    @Test
    fun anIdleLiveChatOlderThanTheLoadedHistoryEndsItAndFreshOnesLeadIt() {
        val live = listOf(session("newest", at(11, 3)), session("oldest", at(9, 1)))
        val stored = listOf(session("h", at(11, 1)))
        assertEquals(listOf("#History", "newest", "h", "oldest", "footer:More"), shape(items(live, stored, end = HistoryEnd.More)))
    }

    @Test
    fun withNothingRunningOrWaitingThereIsNoLiveHeaderAndNoLiveRows() {
        val live = listOf(session("a", at(11, 3)), session("b", at(11, 2)))
        val result = items(live)
        assertEquals(listOf("#History", "a", "b"), shape(result))
        assertTrue(homeList(result).live.isEmpty())
    }

    @Test
    fun aPinnedIdleLiveChatStaysUnderPinned() {
        val live = listOf(session("p", at(11, 3)), session("idle", at(11, 2)))
        assertEquals(listOf("#Pinned", "p", "#History", "idle"), shape(items(live, pins = setOf("p"))))
    }

    @Test
    fun anIdleLiveChatIsAHistoryRowOnItsDayAndKeepsItsClockTime() {
        val home = homeList(items(listOf(session("idle", at(11, 3, 21)))))
        assertTrue(home.live.isEmpty())
        val row = home.ledger.filterIsInstance<LedgerItem.Row>().single().row
        assertEquals(RowTime.At("21:00"), row.time)
        assertEquals(DayGroup.Today, row.day?.group)
    }

    @Test
    fun aRunningRowOfAStaleListStaysLive() {
        // A stale list has no waiting ids (the view model drops them), so this is the offline shape.
        val live = listOf(session("run", at(11, 3), running = true), session("idle", at(11, 2)))
        assertEquals(listOf("#Live", "run", "#History", "idle"), shape(items(live, waiting = emptySet())))
    }

    // ── over a fake link: the live list is read, `session.active_list` answers, the link drops ─────────────────

    private val lan = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val pc = PcCredentials("pc-1", "pc-1", listOf(lan), "F", DeviceToken("t"))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val selection = ProfileSelection(MemoryStore()).apply { follow(pc.pcId) }
    private var waitingIds: Set<String> = emptySet()

    @After
    fun stop() = scope.cancel()

    private class FakeLink : RelayLink {
        override val state = MutableStateFlow<LinkState>(LinkState.Connecting)
        override val events = MutableSharedFlow<InboundFrame>(extraBufferCapacity = 16)

        override suspend fun call(method: String, params: JsonObject): JsonElement {
            val live = (params["scope"] as? JsonPrimitive)?.content == "live"
            return when (method) {
                "runtime.describe" -> HermesJson.parseToJsonElement("""{"profile_id":"/h/.hermes"}""")
                "session.list" -> HermesJson.parseToJsonElement(
                    if (live) {
                        """{"sessions":[{"session_id":"run","title":"Run","running":true,"last_active":300},{"session_id":"idle","title":"Idle","last_active":200}]}"""
                    } else {
                        """{"sessions":[{"session_id":"h","title":"H","last_active":100}]}"""
                    },
                )
                "projects.tree" -> HermesJson.parseToJsonElement(
                    """{"projects":[{"id":"p1","label":"P","sessionCount":3,"lastActive":300,"previewSessions":[
                        {"id":"run","title":"Run","last_active":300},{"id":"idle","title":"Idle","last_active":200},{"id":"h","title":"H","last_active":100}]}],"active_id":null}""",
                )
                else -> throw AssertionError("unexpected $method")
            }
        }

        override fun respond(requestId: String, result: JsonObject) = false
        override fun retryNow() = Unit
    }

    private fun viewModel(link: FakeLink, store: MemoryStore = MemoryStore()) = SessionsViewModel(
        pc, link, selection = selection, pins = SessionPins(store), locale = { Locale.ENGLISH }, now = { now }, scope = scope,
        waitingSource = { waitingIds },
    )

    private fun waitFor(what: String, condition: () -> Boolean) = runBlocking {
        try {
            withTimeout(5_000) { while (!condition()) delay(5) }
        } catch (e: Exception) {
            throw AssertionError(what, e)
        }
    }

    private fun SessionsViewModel.live(): List<String> = uiState.value.items.orEmpty().let { homeList(it).live.map { r -> r.key } }

    private fun SessionsViewModel.history(): List<String> =
        uiState.value.ledger.orEmpty().filterIsInstance<LedgerItem.Row>().map { it.row.key }

    private fun online(link: FakeLink) {
        link.state.value = LinkState.Online("pc-1", lan, 1)
    }

    @Test
    fun anApprovalReadMovesAnIdleChatIntoLiveNowAndItsAnswerClearsItAgain() {
        waitingIds = setOf("idle")
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("waiting chat is live") { vm.live() == listOf("run", "idle") }
        assertEquals(listOf("h"), vm.history())
        waitingIds = emptySet()
        vm.refresh()
        waitFor("idle again") { vm.live() == listOf("run") }
        assertEquals(listOf("idle", "h"), vm.history())
    }

    @Test
    fun whenTheLinkDropsTheRunningChatStaysAndTheWaitingIdleOneGoesToHistory() {
        waitingIds = setOf("idle")
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("waiting chat is live") { vm.live() == listOf("run", "idle") }
        link.state.value = LinkState.Offline("pc-1", 1, OfflineCause.ConnectionLost, "", lan, 1, null)
        waitFor("stale list") { vm.live() == listOf("run") }
        assertEquals(listOf("idle", "h"), vm.history())
    }

    @Test
    fun theProjectViewShowsAnIdleLiveChatInItsProjectAndNotARunningOne() {
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("listed") { vm.uiState.value.ledger != null }
        vm.setGrouping(HistoryGrouping.Project)
        waitFor("projects") { vm.uiState.value.ledger.orEmpty().any { it is LedgerItem.ProjectHeader } }
        assertEquals(listOf("idle", "h"), vm.history())
        assertEquals(listOf("run"), vm.live())
    }
}
