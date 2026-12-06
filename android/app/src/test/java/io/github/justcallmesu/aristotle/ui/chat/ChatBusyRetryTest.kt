package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.OfflineCause
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.chat.ChatFeedState
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem
import io.github.justcallmesu.aristotle.data.chat.ChatState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Q143 in virtual time: the 15 s retry of a chat busy in another Hermes runtime. The countdown's waits are a
 * rendezvous the test releases one second at a time, so no test sleeps and a stopped countdown consumes nothing.
 */
class ChatBusyRetryTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val online = LinkState.Online("pc", ServerEndpoint("192.168.1.61", 8760, Network.Lan), 1)
    private val offline = LinkState.Offline("pc", 0, OfflineCause.ConnectionLost, "", null, 1, null)
    private val busy = ChatFeedState(ChatState("s1"), problem = ChatLoadProblem.BusyElsewhere("4001 runtime_coordination_required"))
    private val second = Channel<Unit>()

    private var ui = ChatUiState(busy, online)
    private var retries = 0

    /** Whether a retry's load is still out; [slow] retries leave it out until the test answers it. */
    private val inFlight = MutableStateFlow(false)
    private var slow = false
    private val retrier: ChatBusyRetry = ChatBusyRetry(
        work = scope,
        state = { ui },
        change = { transform ->
            ui = transform(ui)
            retrier.onState(ui)
        },
        retry = {
            retries++
            if (slow) inFlight.value = true
        },
        settled = { inFlight.first { !it } },
        intervalMs = BusyRetryLogic.INTERVAL_MS,
        sleep = { second.receive() },
    )

    @After
    fun tearDown() = scope.cancel()

    /** Lets [seconds] virtual seconds pass; only seconds somebody is waiting for count. Returns how many did. */
    private fun pass(seconds: Int): Int = (1..seconds).count { second.trySend(Unit).isSuccess }

    private fun set(feed: ChatFeedState = ui.feed, link: LinkState = ui.link) {
        ui = ui.copy(feed = feed, link = link)
        retrier.onState(ui)
    }

    @Test
    fun retriesAtFifteenAndThirtySecondsWhileVisibleAndOnline() {
        retrier.onVisible(true)
        assertEquals(15, ui.busyRetryIn)
        assertEquals(14, pass(14))
        assertEquals(0, retries)
        assertEquals(1, ui.busyRetryIn)
        pass(1)
        assertEquals(1, retries)
        assertEquals(15, ui.busyRetryIn)
        pass(14)
        assertEquals(1, retries)
        pass(1)
        assertEquals(2, retries)
    }

    @Test
    fun theCountdownCountsDownInWholeSeconds() {
        retrier.onVisible(true)
        pass(5)
        assertEquals(10, ui.busyRetryIn)
    }

    @Test
    fun underTheReattachBannerNoSecondsArePublishedAndTheWaitIsOneSleep() {
        set(feed = busy.copy(loaded = true))
        retrier.onVisible(true)
        assertNull(ui.busyRetryIn)
        assertEquals(1, pass(1))
        assertEquals(1, retries)
        assertNull(ui.busyRetryIn)
    }

    @Test
    fun nothingRunsUntilTheChatIsOnScreen() {
        assertEquals(0, pass(30))
        assertEquals(0, retries)
        assertNull(ui.busyRetryIn)
        retrier.onVisible(true)
        assertEquals(15, pass(15))
        assertEquals(1, retries)
    }

    @Test
    fun nothingRunsWhileOfflineAndItStartsWhenTheLinkIsBack() {
        set(link = offline)
        retrier.onVisible(true)
        assertEquals(0, pass(30))
        assertEquals(0, retries)
        assertNull(ui.busyRetryIn)
        set(link = online)
        assertEquals(15, ui.busyRetryIn)
        pass(15)
        assertEquals(1, retries)
    }

    @Test
    fun goingOfflineMidCountdownStopsIt() {
        retrier.onVisible(true)
        pass(10)
        set(link = offline)
        assertNull(ui.busyRetryIn)
        assertEquals(0, pass(30))
        assertEquals(0, retries)
    }

    @Test
    fun onStopStopsItAndOnStartCountsFromTheFullIntervalAgain() {
        retrier.onVisible(true)
        pass(10)
        retrier.onVisible(false)
        assertNull(ui.busyRetryIn)
        assertEquals(0, pass(30))
        assertEquals(0, retries)
        retrier.onVisible(true)
        assertEquals(15, ui.busyRetryIn)
        pass(14)
        assertEquals(0, retries)
        pass(1)
        assertEquals(1, retries)
    }

    @Test
    fun itStopsOnceTheChatLoads() {
        retrier.onVisible(true)
        pass(15)
        assertEquals(1, retries)
        set(feed = ChatFeedState(ChatState("s1"), loaded = true))
        assertNull(ui.busyRetryIn)
        assertEquals(0, pass(30))
        assertEquals(1, retries)
    }

    @Test
    fun itStopsWhenTheCauseChanges() {
        retrier.onVisible(true)
        pass(5)
        set(feed = busy.copy(problem = ChatLoadProblem.NotFound("4001 not_found")))
        assertNull(ui.busyRetryIn)
        assertEquals(0, pass(30))
        assertEquals(0, retries)
    }

    @Test
    fun aManualRetryStartsTheCountdownOver() {
        retrier.onVisible(true)
        pass(10)
        assertEquals(5, ui.busyRetryIn)
        retrier.reset()
        assertEquals(15, ui.busyRetryIn)
        pass(14)
        assertEquals(0, retries)
        pass(1)
        assertEquals(1, retries)
    }

    // AE2 review MAJOR-1: Hermes answers the retry's resume only after 20 s. Nothing counts meanwhile, so no retry
    // cancels it; the next 15 s start once it answered.
    @Test
    fun theNextCountdownWaitsUntilTheAttemptInFlightAnswered() {
        slow = true
        retrier.onVisible(true)
        assertEquals(15, pass(15))
        assertEquals(1, retries)
        assertEquals(0, pass(20))
        assertEquals(1, retries)
        assertEquals(15, ui.busyRetryIn)
        inFlight.value = false
        assertEquals(15, ui.busyRetryIn)
        assertEquals(14, pass(14))
        assertEquals(1, retries)
        pass(1)
        assertEquals(2, retries)
    }

    @Test
    fun onStopWhileAnAttemptIsInFlightEndsTheCountdown() {
        slow = true
        retrier.onVisible(true)
        pass(15)
        retrier.onVisible(false)
        assertNull(ui.busyRetryIn)
        inFlight.value = false
        assertEquals(0, pass(30))
        assertEquals(1, retries)
    }

    @Test
    fun leavingWithTheScopeEndsIt() {
        retrier.onVisible(true)
        scope.cancel()
        assertEquals(0, pass(30))
        assertEquals(0, retries)
    }

    @Test
    fun theRuleNeedsVisibleBusyAndOnline() {
        assertTrue(BusyRetryLogic.runs(true, busy, online))
        assertFalse(BusyRetryLogic.runs(false, busy, online))
        assertFalse(BusyRetryLogic.runs(true, busy, offline))
        assertFalse(BusyRetryLogic.runs(true, busy.copy(problem = ChatLoadProblem.Unknown("x")), online))
        assertFalse(BusyRetryLogic.runs(true, busy.copy(problem = null), online))
    }

    @Test
    fun theIntervalIsFifteenSecondsAndSecondsRoundUp() {
        assertEquals(15_000L, BusyRetryLogic.INTERVAL_MS)
        assertEquals(15, BusyRetryLogic.secondsLeft(15_000))
        assertEquals(1, BusyRetryLogic.secondsLeft(1))
        assertEquals(1, BusyRetryLogic.secondsLeft(1_000))
        assertEquals(2, BusyRetryLogic.secondsLeft(1_001))
    }
}
