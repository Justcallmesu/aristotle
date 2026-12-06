package io.github.justcallmesu.aristotle.data.stocks

import io.github.justcallmesu.aristotle.data.MemoryStore
import java.time.OffsetDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP5 A1 (MP4 review finding 1, Q156): "the PC whose alerts were last read as the active one" is persisted (`alerts_active`),
 * and the first answer for a PC that differs from it catches up silently, whatever made it the first PC of the process.
 * Each test is one "process": a [StockAlertStore] over the same preferences file; a restart builds another one.
 */
class StockAlertsLastReadTest {
    private val kv = MemoryStore()
    private val now = OffsetDateTime.parse("2026-11-05T10:30:00+07:00").toInstant().toEpochMilli()
    private var active: String? = null

    private fun process() = StockAlertStore(kv, isActive = { it == active })

    private fun alert(seq: Long) = StockAlert(seq = seq, id = "al_$seq", kind = "level", code = "BBCA", title = "BBCA $seq", at = "2026-11-05T10:25:00+07:00")

    private fun body(seq: Long, vararg items: StockAlert) = AlertsBody(seq = seq, items = items.toList())

    /** [pc] answers once with [seq] and [items], read with the cursor the store holds; the alerts it would notify. */
    private fun StockAlertStore.answer(pc: String, seq: Long, vararg items: StockAlert): List<Long> {
        active = pc
        val after = cursor(pc)
        return take(pc, after, body(seq, *items), now, generation).map { it.seq }
    }

    /** PC A was read as the active one up to 10; B was last read up to 10 as well and raised 11, 12, 13 since. */
    private fun twoPcsOneProcessAgo(): StockAlertStore {
        kv.map["alerts_after.dev_b"] = "10"
        kv.map["alerts_seen.dev_b"] = "10"
        val before = process()
        assertTrue(before.answer("dev_a", 4, alert(4)).isEmpty()) // first read
        assertEquals(listOf(5L), before.answer("dev_a", 5, alert(5)))
        assertEquals("the PC the alerts were read for is kept", "dev_a", kv.map["alerts_active"])
        return before
    }

    @Test
    fun anEntryFoundUnreadableAtStartLandsOnBAndItsBacklogIsNotNews() {
        twoPcsOneProcessAgo()
        // A is unreadable: the new process starts on B (D28).
        val restarted = process()
        active = "dev_b"
        assertTrue("the watcher asks for the backlog at once", restarted.catchingUp("dev_b"))
        assertEquals(emptyList<Long>(), restarted.answer("dev_b", 13, alert(11), alert(12), alert(13)))
        assertEquals(13L, restarted.feed.value.seenSeq)
        assertEquals("13", kv.map["alerts_seen.dev_b"])
        assertEquals("then B is the PC read", "dev_b", kv.map["alerts_active"])
        assertFalse(restarted.catchingUp("dev_b"))
        assertEquals("B's next alert is news", listOf(14L), restarted.answer("dev_b", 14, alert(14)))
    }

    @Test
    fun theKeystorePagePairAgainWithTwoPcsLandsOnTheOtherPcAndItsBacklogIsNotNews() {
        twoPcsOneProcessAgo()
        // Pair again on the Keystore page forgets A ([io.github.justcallmesu.aristotle.data.PcSwitcher.pairAgainUnavailable]); the
        // credentials move to B in the same process and the alert store only hears of A's removal.
        val sameProcess = process()
        sameProcess.clear("dev_a")
        assertTrue(sameProcess.catchingUp("dev_b"))
        assertEquals(emptyList<Long>(), sameProcess.answer("dev_b", 13, alert(11), alert(12), alert(13)))
    }

    @Test
    fun anEmptyPointerStartThatPicksBIsTheSameCase() {
        twoPcsOneProcessAgo()
        val restarted = process() // Q159: the pointer was empty, the most recently used PC is B
        assertEquals(emptyList<Long>(), restarted.answer("dev_b", 13, alert(11), alert(12), alert(13)))
        assertEquals(13L, restarted.feed.value.seenSeq)
    }

    @Test
    fun aProcessDeathBetweenASwitchAndTheNewPcsFirstAnswerStillCatchesUp() {
        val first = twoPcsOneProcessAgo()
        active = "dev_b"
        first.switchedTo("dev_b") // the process dies before B answers; the in-memory mark is gone with it
        val restarted = process()
        assertTrue(restarted.catchingUp("dev_b"))
        assertEquals(emptyList<Long>(), restarted.answer("dev_b", 13, alert(11), alert(12), alert(13)))
    }

    @Test
    fun theSamePcAfterARestartStillNotifiesWhatWasRaisedWhileTheAppWasClosed() {
        twoPcsOneProcessAgo()
        val restarted = process()
        assertFalse(restarted.catchingUp("dev_a"))
        assertEquals(listOf(6L, 7L), restarted.answer("dev_a", 7, alert(6), alert(7)))
    }

    @Test
    fun aStoreThatNeverRecordedAPcIsNotAnotherPcSoOneUpgradedPcKeepsNotifying() {
        kv.map["alerts_after.dev_a"] = "5"
        kv.map["alerts_seen.dev_a"] = "5"
        val upgraded = process()
        assertFalse(upgraded.catchingUp("dev_a"))
        assertEquals(listOf(6L), upgraded.answer("dev_a", 6, alert(6)))
    }

    @Test
    fun theUserSwitchingBackToTheLastReadPcInTheSameProcessStillCatchesUp() {
        val store = twoPcsOneProcessAgo()
        active = "dev_b"
        store.switchedTo("dev_b")
        active = "dev_a"
        store.switchedTo("dev_a") // back before B answered: A raised 6, 7 meanwhile
        assertTrue(store.catchingUp("dev_a"))
        assertEquals(emptyList<Long>(), store.answer("dev_a", 7, alert(6), alert(7)))
    }
}
