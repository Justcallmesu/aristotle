package io.github.justcallmesu.aristotle

import io.github.justcallmesu.aristotle.data.ActivePcGate
import io.github.justcallmesu.aristotle.data.MemoryStore
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore
import io.github.justcallmesu.aristotle.data.stocks.StockOpen
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP5 A2 (MP4 review finding 2): the wiring the container used to hold inline (Q156, Q158). Each test fails when its piece of
 * [PcSwitchWiring] is deleted: the tray clear, the gate change, the stock catch-up, the pending taps, the posting gate, the
 * tap route.
 */
class PcSwitchWiringTest {
    private val gate = ActivePcGate()
    private val alerts = StockAlertStore(MemoryStore(), isActive = { true })
    private val tray = mutableListOf<String>()
    private var trayClears = 0
    private val openChat = MutableStateFlow<OpenChat?>(OpenChat("s1", "T", false))
    private val stockOpen = MutableStateFlow<StockOpen?>(StockOpen.Brief)
    private val openHome = MutableStateFlow(false)
    private val forgotten = mutableListOf<String>()
    private val log = mutableListOf<String>()

    private val wiring = PcSwitchWiring(
        gate = gate,
        stockAlerts = alerts,
        clearTray = { tray.clear(); trayClears++ },
        openChat = openChat,
        stockOpen = stockOpen,
        openHome = openHome,
        onForgotten = { forgotten += it },
        log = { log += it },
    )

    @Test
    fun theFirstPcOfAProcessOnlyStartsTheGate() {
        wiring.activeChanged(null, "A")
        assertEquals("A", gate.current)
        assertEquals("no tray to clear, no catch-up here", 0, trayClears)
        assertFalse(alerts.catchingUp("A"))
        assertTrue("a pending tap is not dropped", openChat.value != null && stockOpen.value != null)
        assertTrue(log.isEmpty())
    }

    @Test
    fun aSwitchClearsTheTrayWithTheGateChangeCatchesTheNewPcUpAndDropsPendingTaps() {
        wiring.activeChanged(null, "A")
        tray += "A's notification"
        val generation = alerts.generation
        wiring.activeChanged("A", "B")
        assertEquals("B", gate.current)
        assertEquals(emptyList<String>(), tray)
        assertEquals(1, trayClears)
        assertTrue("Q156: B's backlog is caught up", alerts.catchingUp("B"))
        assertTrue("an answer on its way for A is dropped", alerts.generation > generation)
        assertNull(openChat.value)
        assertNull(stockOpen.value)
        assertEquals(listOf("pc switch"), log)
    }

    @Test
    fun theTrayIsClearedWhileTheGateAlreadyNamesTheNewPc() {
        wiring.activeChanged(null, "A")
        var gateDuringClear: String? = null
        val probing = PcSwitchWiring(gate, alerts, { gateDuringClear = gate.current }, openChat, stockOpen, openHome, {})
        probing.activeChanged("A", "B")
        assertEquals("a late alert of A cannot land between the change and the clear", "B", gateDuringClear)
    }

    @Test
    fun theLastPcGoingClearsTheGateToNone() {
        wiring.activeChanged(null, "A")
        wiring.activeChanged("A", null)
        assertNull(gate.current)
        assertFalse(wiring.postFor("A") { tray += "late" })
    }

    @Test
    fun forgettingStopsTheWorkAndClearsTheTrayOnlyForThePcTheGateFollows() {
        wiring.activeChanged(null, "A")
        wiring.forgetting("B")
        assertEquals(listOf("B"), forgotten)
        assertEquals("another PC's removal leaves the tray and the pending stock tap", 0, trayClears)
        assertTrue(stockOpen.value != null)
        wiring.forgetting("A")
        assertEquals(listOf("B", "A"), forgotten)
        assertEquals(1, trayClears)
        assertNull(stockOpen.value)
    }

    @Test
    fun onlyTheActivePcsNotificationsArePosted() {
        wiring.activeChanged(null, "A")
        assertTrue(wiring.postFor("A") { tray += "A1" })
        assertFalse(wiring.postFor("B") { tray += "B1" })
        assertEquals("A", wiring.postedFor())
        wiring.activeChanged("A", "B")
        assertFalse("a late alert of the PC left is dropped", wiring.postFor("A") { tray += "A2" })
        assertTrue(wiring.postFor("B") { tray += "B2" })
        assertEquals(listOf("B2"), tray)
    }

    @Test
    fun aTapOpensForTheActivePcOrAnOlderBuildsAndHomeForAnotherPc() {
        var opened = 0
        runBlocking { wiring.tap("A", { "A" }) { opened++ } }
        runBlocking { wiring.tap(null, { "A" }) { opened++ } }
        assertEquals(2, opened)
        assertFalse(openHome.value)
        runBlocking { wiring.tap("B", { "A" }) { opened++ } }
        assertEquals("another PC's tap opens nothing", 2, opened)
        assertTrue(openHome.value)
    }

    @Test
    fun aTapWaitsForTheStoredPcsToBeRead() {
        var opened = false
        runBlocking { wiring.tap("A", { "A".also { assertFalse("asked before it opens", opened) } }) { opened = true } }
        assertTrue(opened)
    }

    /** The container only builds the wiring: its stores and its posting go through it, and it keeps no switch logic of its own. */
    @Test
    fun theContainerRoutesItsPostingAndItsTapsThroughTheWiring() {
        val root = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }.resolve("io/github/justcallmesu/aristotle")
        val container = root.resolve("AppContainer.kt").readText()
        assertEquals("the session and the stock post", 2, Regex("""wiring\.postFor\(""").findAll(container).count())
        assertTrue(container.contains("wiring.tap("))
        assertTrue(container.contains("effects = wiring"))
        assertFalse("no inline gate use is left", container.contains("gate.postIf") || container.contains("gate.change(") || container.contains("switchedTo("))
    }
}
