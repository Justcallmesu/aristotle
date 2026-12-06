package io.github.justcallmesu.aristotle.data.stocks

import io.github.justcallmesu.aristotle.data.Backoff
import io.github.justcallmesu.aristotle.data.MemoryStore
import java.time.OffsetDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP4 (Q156, red-team M2/M3): the stock alert long-poll across a switch of the active PC. The switch runs
 * [StockAlertStore.switchedTo] (the container's active-PC change) and the watcher's target follows; both orders are
 * covered. A late answer of the PC left writes and notifies nothing; every PC's cursor survives; the new PC's backlog is
 * caught up as seen and notifies nothing.
 */
class StockAlertsSwitchTest {
    private data class Call(val pc: String, val after: Long?, val wait: Int, val answer: CompletableDeferred<StocksResult<AlertsBody>>) {
        var cancelled = false
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val target = MutableStateFlow<String?>(null)
    private val active = MutableStateFlow<String?>(null)
    private val kv = MemoryStore()
    private val store = StockAlertStore(kv, isActive = { it == active.value })
    private val calls = mutableListOf<Call>()
    private val notified = mutableListOf<Pair<String, List<Long>>>()
    private var now = OffsetDateTime.parse("2026-11-05T10:30:00+07:00").toInstant().toEpochMilli()

    private val watcher = StockAlertWatcher(
        scope = scope,
        target = target,
        pcIdOf = { it },
        poll = { pc, after, wait ->
            val call = Call(pc, after, wait, CompletableDeferred())
            calls += call
            try {
                call.answer.await()
            } catch (e: CancellationException) {
                call.cancelled = true
                throw e
            }
        },
        store = store,
        notifyFor = { pc, alerts -> notified += pc to alerts.map { it.seq } },
        clock = { now },
        pause = { },
        backoff = Backoff(random = { 1.0 }),
    )

    @After
    fun stop() = scope.cancel()

    private fun alert(seq: Long) = StockAlert(seq = seq, id = "al_$seq", kind = "level", code = "BBCA", title = "BBCA $seq", at = "2026-11-05T10:25:00+07:00")

    private fun Call.ok(seq: Long, vararg items: StockAlert) = answer.complete(StocksResult.Ok(AlertsBody(seq = seq, items = items.toList())))

    /**
     * pc1 active and polled: first read 4, a held read with the cursor 4. pc2 was last read at 10 (looked at up to 8). The
     * container never calls [StockAlertStore.switchedTo] for the first PC of a process (MP4 review 2), so neither does this.
     */
    private fun onPc1() {
        kv.map["alerts_after.pc2"] = "10"
        kv.map["alerts_seen.pc2"] = "8"
        active.value = "pc1"
        watcher.start()
        target.value = "pc1"
        calls.last().ok(4, alert(4))
        notified.clear()
        assertEquals(4L, store.cursor("pc1"))
    }

    /** The container's active-PC change ([io.github.justcallmesu.aristotle.data.ActivePcEffects.activeChanged]). */
    private fun switchTo(pc: String) {
        active.value = pc
        store.switchedTo(pc)
    }

    @Test
    fun `Q156 - switching to a PC with a backlog notifies nothing and its list shows them seen`() {
        onPc1()
        switchTo("pc2")
        target.value = "pc2"
        val catchUp = calls.last()
        assertEquals("pc2", catchUp.pc)
        assertEquals("its own cursor, not a fresh start", 10L, catchUp.after)
        assertEquals("the backlog is asked for at once", 0, catchUp.wait)
        catchUp.ok(13, alert(11), alert(12), alert(13))
        assertTrue("the backlog is not news", notified.isEmpty())
        assertEquals(13L, store.feed.value.seenSeq)
        assertEquals(listOf(13L, 12L, 11L), store.feed.value.items.map { it.seq })
        assertEquals("13", kv.map["alerts_seen.pc2"])
        // From then on pc2 is watched as usual: held, and a new alert is notified.
        val held = calls.last()
        assertEquals(13L, held.after)
        assertEquals(AlertFeeds.WAIT_SECONDS, held.wait)
        held.ok(14, alert(14))
        assertEquals(listOf("pc2" to listOf(14L)), notified)
    }

    @Test
    fun `M2 - the old PC's answer that lands after the switch, before the target moves, writes and posts nothing`() {
        onPc1()
        val held = calls.last()
        switchTo("pc2") // the credentials changed; the link still serves pc1 for a moment
        held.ok(9, alert(5), alert(9))
        assertTrue(notified.isEmpty())
        assertEquals("pc1's cursor stays where it was", 4L, store.cursor("pc1"))
        assertTrue("the feed is pc2's", store.feed.value.items.none { it.seq == 9L })
        assertEquals(8L, store.feed.value.seenSeq)
    }

    @Test
    fun `M2 - the target moving first cancels the old PC's call and its late answer is dropped`() {
        onPc1()
        val held = calls.last()
        target.value = "pc2" // the link moved before the container's change was handled
        assertTrue(held.cancelled)
        switchTo("pc2")
        held.ok(9, alert(9))
        assertTrue(notified.isEmpty())
        assertEquals(4L, store.cursor("pc1"))
    }

    @Test
    fun `M2 - every PC's cursor survives switching away and back`() {
        onPc1()
        switchTo("pc2")
        target.value = "pc2"
        calls.last().ok(13)
        switchTo("pc1")
        target.value = "pc1"
        assertEquals("pc1 resumes from its own cursor", 4L, calls.last().after)
        assertEquals(0, calls.last().wait)
        assertEquals(13L, store.cursor("pc2"))
        // pc1's backlog raised while the user was on pc2 is caught up silently too (Q156).
        calls.last().ok(6, alert(5), alert(6))
        assertTrue(notified.isEmpty())
        assertEquals(6L, store.cursor("pc1"))
    }

    @Test
    fun `a list read or a look of a PC that is not active changes nothing`() {
        onPc1()
        switchTo("pc2")
        store.list("pc1", AlertsBody(seq = 9, items = listOf(alert(9))))
        store.markSeen("pc1")
        assertTrue(store.feed.value.items.isEmpty())
        assertEquals("pc1's last look is untouched", "4", kv.map["alerts_seen.pc1"])
    }
}
