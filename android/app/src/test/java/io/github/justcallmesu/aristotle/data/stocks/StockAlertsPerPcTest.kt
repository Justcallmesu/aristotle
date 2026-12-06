package io.github.justcallmesu.aristotle.data.stocks

import io.github.justcallmesu.aristotle.data.EditCountingStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** MP3: the stock alert cursor and last look are kept per PC; the one slot of builds before MP3 moves to the PC it names. */
class StockAlertsPerPcTest {
    private val a = "dev_aaaaaaaaaaaa"
    private val b = "dev_bbbbbbbbbbbb"
    private val now = 1_000_000L

    private fun alert(seq: Long) = StockAlert(seq = seq, id = "a$seq", kind = "level", title = "t", text = "x", at = "2026-01-01T00:00:00+07:00")

    private fun slot(pc: String? = a, after: String? = "40", seen: String? = "30") = EditCountingStore(
        listOfNotNull(pc?.let { "alerts_pc" to it }, after?.let { "alerts_after" to it }, seen?.let { "alerts_seen" to it }).toMap(),
    )

    @Test
    fun theSlotMovesToItsPcInOneEdit() {
        val kv = slot()
        StockAlertStore(kv).migrate()
        assertEquals(mapOf("alerts_after.$a" to "40", "alerts_seen.$a" to "30"), kv.map)
        assertEquals(1, kv.edits)
        assertEquals(0, kv.singles)
        assertEquals(40L, StockAlertStore(kv).cursor(a))
    }

    @Test
    fun runningItTwiceChangesNothing() {
        val kv = slot()
        StockAlertStore(kv).migrate()
        val once = kv.snapshot()
        StockAlertStore(kv).migrate()
        assertEquals(once, kv.map)
        assertEquals(1, kv.edits)
    }

    @Test
    fun whenThePcAlreadyHasKeysTheLargerCursorAndTheLargerLookAreKept() {
        val kv = EditCountingStore(
            mapOf(
                "alerts_pc" to a, "alerts_after" to "40", "alerts_seen" to "50",
                "alerts_after.$a" to "45", "alerts_seen.$a" to "20",
            ),
        )
        StockAlertStore(kv).migrate()
        assertEquals(mapOf("alerts_after.$a" to "45", "alerts_seen.$a" to "50"), kv.map)
        assertEquals(1, kv.edits)
    }

    @Test
    fun theSlotAnOlderBuildWritesAfterTheMigrationMigratesAgain() {
        val kv = slot()
        StockAlertStore(kv).migrate()
        // Rolled back: the older build read no cursor, took a first read and wrote its slot; then back to this build.
        kv.map["alerts_pc"] = a
        kv.map["alerts_after"] = "90"
        kv.map["alerts_seen"] = "90"
        StockAlertStore(kv).migrate()
        assertEquals(mapOf("alerts_after.$a" to "90", "alerts_seen.$a" to "90"), kv.map)
        // A rolled-back build that wrote a smaller cursor never lowers it.
        kv.map["alerts_pc"] = a
        kv.map["alerts_after"] = "5"
        StockAlertStore(kv).migrate()
        assertEquals(90L, StockAlertStore(kv).cursor(a))
    }

    @Test
    fun aSlotThatNamesNoPcStaysAsItIs() {
        val kv = slot(pc = null)
        val before = kv.snapshot()
        StockAlertStore(kv).migrate()
        assertEquals(before, kv.map)
        assertEquals(0, kv.edits)
    }

    @Test
    fun takeForOnePcNeverTouchesAnotherPcsKeys() {
        val kv = EditCountingStore(mapOf("alerts_after.$b" to "7", "alerts_seen.$b" to "6"))
        val store = StockAlertStore(kv)
        store.take(a, null, AlertsBody(seq = 4, items = listOf(alert(4))), now, store.generation)
        store.take(a, 4, AlertsBody(seq = 9, items = listOf(alert(9))), now, store.generation)
        assertEquals(9L, store.cursor(a))
        assertEquals(7L, store.cursor(b))
        assertEquals("6", kv.map["alerts_seen.$b"])
        assertEquals("4", kv.map["alerts_seen.$a"]) // the first read marked 4 seen; the later one did not move it
        assertEquals(setOf("alerts_after.$a", "alerts_seen.$a", "alerts_after.$b", "alerts_seen.$b", "alerts_active"), kv.keys()) // MP5 A1: the PC last read is one key
        assertEquals(a, kv.map["alerts_active"])
    }

    @Test
    fun theFeedIsTheActivePcsAndResetsWhenAnotherPcTakesAnAnswer() {
        val kv = EditCountingStore(mapOf("alerts_after.$b" to "7", "alerts_seen.$b" to "6"))
        val store = StockAlertStore(kv)
        store.take(a, null, AlertsBody(seq = 4, items = listOf(alert(4))), now, store.generation)
        assertEquals(listOf(4L), store.feed.value.items.map { it.seq })
        store.take(b, 7, AlertsBody(seq = 8, items = listOf(alert(8))), now, store.generation)
        assertEquals(listOf(8L), store.feed.value.items.map { it.seq })
        // MP5 A1: B's answer after A's is a catch-up (A was the PC last read): its backlog is seen, none of it is new.
        assertEquals(8L, store.feed.value.seenSeq)
        assertEquals(0, store.feed.value.unseen)
        assertEquals("8", kv.map["alerts_seen.$b"])
    }

    @Test
    fun theFeedStartsFromAnotherPcsOwnLastLookWhenItIsBound() {
        val kv = EditCountingStore(mapOf("alerts_after.$b" to "7", "alerts_seen.$b" to "6"))
        val store = StockAlertStore(kv)
        store.take(a, null, AlertsBody(seq = 4, items = listOf(alert(4))), now, store.generation)
        store.list(b, AlertsBody(seq = 8, items = listOf(alert(8))))
        assertEquals(listOf(8L), store.feed.value.items.map { it.seq })
        assertEquals(6L, store.feed.value.seenSeq) // B's own last look, not A's
        assertEquals(1, store.feed.value.unseen)
    }

    @Test
    fun clearOfOnePcKeepsTheOthersAndDropsAnAnswerOnItsWay() {
        val kv = EditCountingStore()
        val store = StockAlertStore(kv)
        store.take(a, null, AlertsBody(seq = 4, items = listOf(alert(4))), now, store.generation)
        store.take(b, null, AlertsBody(seq = 6, items = listOf(alert(6))), now, store.generation)
        val gen = store.generation
        store.clear(a)
        assertNull(store.cursor(a))
        assertEquals(6L, store.cursor(b))
        assertTrue(store.take(a, 4, AlertsBody(seq = 7, items = listOf(alert(7))), now, gen).isEmpty())
        assertNull(store.cursor(a))
        store.clearAll()
        assertTrue(kv.map.isEmpty())
    }

    @Test
    fun theSweepRemovesKeysOfPcsNoLongerStoredAndNeverTheOldSlot() {
        val kv = EditCountingStore(
            mapOf(
                "alerts_after.$a" to "1", "alerts_seen.$a" to "1",
                "alerts_after.dev_gone" to "2", "alerts_seen.dev_gone" to "2",
                "alerts_pc" to "dev_gone2", "alerts_after" to "3", "alerts_seen" to "3",
            ),
        )
        StockAlertStore(kv).sweep(setOf(a))
        assertEquals(setOf("alerts_after.$a", "alerts_seen.$a", "alerts_pc", "alerts_after", "alerts_seen"), kv.keys())
        assertEquals(1, kv.edits)
        StockAlertStore(kv).sweep(setOf(a))
        assertEquals(1, kv.edits)
    }
}
