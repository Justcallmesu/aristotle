package io.github.justcallmesu.aristotle.data.chat

import io.github.justcallmesu.aristotle.data.EditCountingStore
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** MP3: drafts are kept per PC; the keys of builds before MP3 move to the active PC, losing nothing. */
class ChatDraftsPerPcTest {
    private val a = "dev_aaaaaaaaaaaa"
    private val b = "dev_bbbbbbbbbbbb"
    private var now = 5_000L

    private fun drafts(store: EditCountingStore) = ChatDrafts(store) { Instant.ofEpochMilli(now) }

    private fun legacy() = EditCountingStore(
        mapOf(
            "draft:s1" to "typed in v2.3",
            "draft_time:s1" to "1000",
            "draft:s2" to "no time at all",
            "unrelated" to "kept",
        ),
    )

    @Test
    fun legacyDraftsMoveToTheActivePcInOneEdit() {
        val store = legacy()
        drafts(store).migrate(a)
        assertEquals(
            mapOf(
                "pcdraft:$a:s1" to "typed in v2.3",
                "pcdraft_time:$a:s1" to "1000",
                "pcdraft:$a:s2" to "no time at all",
                "pcdraft_time:$a:s2" to "5000", // a legacy draft without a time gets one: now
                "unrelated" to "kept",
            ),
            store.map,
        )
        assertEquals(1, store.edits)
        assertEquals(0, store.singles)
    }

    @Test
    fun runningTheMigrationTwiceChangesNothing() {
        val store = legacy()
        drafts(store).migrate(a)
        val once = store.snapshot()
        now = 9_000
        drafts(store).migrate(a) // a new process: the same start step again
        assertEquals(once, store.map)
        assertEquals(1, store.edits)
    }

    @Test
    fun withNoActivePcNothingMovesUntilOneExists() {
        val store = legacy()
        val before = store.snapshot()
        val drafts = drafts(store)
        drafts.migrate(null)
        assertEquals(before, store.map)
        assertEquals(0, store.edits)
        // The first access with a PC moves them.
        assertEquals("typed in v2.3", drafts.get(a, "s1"))
        assertNull(store.get("draft:s1"))
    }

    @Test
    fun aDraftTypedBeforeTheMigrationIsNeverOverwrittenByIt() {
        val store = legacy()
        val drafts = drafts(store) // the start step has not run: ChatViewModel reads early
        now = 7_000
        drafts.put(a, "s1", "typed just now")
        assertEquals("typed just now", drafts.get(a, "s1"))
        drafts.migrate(a) // the start step comes late
        assertEquals("typed just now", drafts.get(a, "s1"))
        assertEquals("7000", store.get("pcdraft_time:$a:s1"))
        assertNull(store.get("draft:s1"))
        assertEquals("no time at all", drafts.get(a, "s2"))
    }

    @Test
    fun whenLegacyAndNewHoldTheSameSessionTheNewerTimestampWins() {
        val store = EditCountingStore(
            mapOf(
                "draft:newerLegacy" to "legacy wins", "draft_time:newerLegacy" to "3000",
                "pcdraft:$a:newerLegacy" to "old new-shape", "pcdraft_time:$a:newerLegacy" to "2000",
                "draft:newerNew" to "legacy loses", "draft_time:newerNew" to "2000",
                "pcdraft:$a:newerNew" to "new-shape wins", "pcdraft_time:$a:newerNew" to "3000",
            ),
        )
        val drafts = drafts(store)
        drafts.migrate(a)
        assertEquals("legacy wins", drafts.get(a, "newerLegacy"))
        assertEquals("3000", store.get("pcdraft_time:$a:newerLegacy"))
        assertEquals("new-shape wins", drafts.get(a, "newerNew"))
        assertEquals("3000", store.get("pcdraft_time:$a:newerNew"))
        assertEquals(setOf("pcdraft:$a:newerLegacy", "pcdraft_time:$a:newerLegacy", "pcdraft:$a:newerNew", "pcdraft_time:$a:newerNew"), store.keys())
    }

    @Test
    fun unpairOfOnePcKeepsTheOthersDrafts() {
        val store = EditCountingStore()
        val drafts = drafts(store)
        drafts.put(a, "s1", "for A")
        drafts.put(b, "s1", "for B")
        drafts.put(b, "s2", "more for B")
        drafts.clear(a, durable = true)
        assertEquals("", drafts.get(a, "s1"))
        assertEquals("for B", drafts.get(b, "s1"))
        assertEquals("more for B", drafts.get(b, "s2"))
        assertFalse(store.keys().any { it.contains(a) })
    }

    @Test
    fun theShapeAnOlderBuildWritesAfterTheMigrationMigratesAgainOnTheNextStart() {
        val store = legacy()
        drafts(store).migrate(a)
        // Rolled back to an older build, which wrote a draft in its own shape; then back to this build.
        store.put("draft:s9", "written by the old build")
        store.put("draft_time:s9", "6000")
        drafts(store).migrate(a)
        assertEquals("written by the old build", drafts(store).get(a, "s9"))
        assertNull(store.get("draft:s9"))
        assertNull(store.get("draft_time:s9"))
    }

    @Test
    fun anEmptyOrLonelyLegacyKeyIsDroppedNotMoved() {
        val store = EditCountingStore(mapOf("draft:s1" to "", "draft_time:s1" to "1", "draft_time:gone" to "2"))
        drafts(store).migrate(a)
        assertEquals(emptyMap<String, String>(), store.map)
    }

    @Test
    fun theSweepRemovesDraftsOfPcsNoLongerStoredAndNeverLegacyKeys() {
        val store = EditCountingStore(
            mapOf(
                "pcdraft:$a:s1" to "keep", "pcdraft_time:$a:s1" to "1",
                "pcdraft:dev_gone:s1" to "orphan", "pcdraft_time:dev_gone:s1" to "1",
                "draft:s7" to "legacy stays", "draft_time:s7" to "1",
                "unrelated" to "kept",
            ),
        )
        drafts(store).sweep(setOf(a))
        assertEquals(setOf("pcdraft:$a:s1", "pcdraft_time:$a:s1", "draft:s7", "draft_time:s7", "unrelated"), store.keys())
        assertEquals(1, store.edits)
        drafts(store).sweep(setOf(a))
        assertEquals(1, store.edits) // nothing left to sweep: no write
    }

    @Test
    fun pruneCoversEveryPcsDrafts() {
        val store = EditCountingStore()
        now = 1_000
        val drafts = drafts(store)
        drafts.put(a, "old", "old A")
        drafts.put(b, "old", "old B")
        now = 1_000 + 31L * 24 * 60 * 60 * 1000
        drafts.put(b, "new", "new B")
        drafts.prune()
        assertEquals("", drafts.get(a, "old"))
        assertEquals("", drafts.get(b, "old"))
        assertEquals("new B", drafts.get(b, "new"))
    }

    @Test
    fun aLegacyDraftWithoutATimeNeverBeatsTheDraftThePcHolds() {
        val store = EditCountingStore(
            mapOf(
                "draft:s1" to "legacy, no time",
                "pcdraft:$a:s1" to "held", "pcdraft_time:$a:s1" to "1",
                "draft:s2" to "legacy, no time", // nothing held: it moves
            ),
        )
        drafts(store).migrate(a)
        assertEquals("held", store.get("pcdraft:$a:s1"))
        assertEquals("1", store.get("pcdraft_time:$a:s1"))
        assertEquals("legacy, no time", store.get("pcdraft:$a:s2"))
        assertNull(store.get("draft:s1"))
    }

    @Test
    fun copyMovesEveryDraftAndTimeToTheNewPcInOneDurableEditAndKeepsTheSource() {
        val store = EditCountingStore()
        val drafts = drafts(store)
        now = 100; drafts.put(a, "s1", "one")
        now = 200; drafts.put(a, "s2", "two")
        drafts.put(b, "s1", "for B")
        val edits = store.edits
        drafts.copy(a, "dev_cccccccccccc", durable = true)
        assertEquals(edits + 1, store.edits)
        assertEquals("one", drafts.get("dev_cccccccccccc", "s1"))
        assertEquals("two", drafts.get("dev_cccccccccccc", "s2"))
        assertEquals("100", store.get("pcdraft_time:dev_cccccccccccc:s1"))
        assertEquals("200", store.get("pcdraft_time:dev_cccccccccccc:s2"))
        assertEquals("one", drafts.get(a, "s1"))
        assertEquals("for B", drafts.get(b, "s1"))
        drafts.clear(a, durable = true)
        assertEquals("one", drafts.get("dev_cccccccccccc", "s1"))
    }

    @Test
    fun copyKeepsTheNewerDraftWhenTheNewPcAlreadyHoldsOne() {
        val store = EditCountingStore(
            mapOf(
                "pcdraft:$a:newer" to "from A", "pcdraft_time:$a:newer" to "300",
                "pcdraft:$b:newer" to "held old", "pcdraft_time:$b:newer" to "200",
                "pcdraft:$a:older" to "from A old", "pcdraft_time:$a:older" to "100",
                "pcdraft:$b:older" to "held new", "pcdraft_time:$b:older" to "200",
            ),
        )
        val drafts = drafts(store)
        drafts.copy(a, b)
        assertEquals("from A", drafts.get(b, "newer"))
        assertEquals("300", store.get("pcdraft_time:$b:newer"))
        assertEquals("held new", drafts.get(b, "older"))
    }

    @Test
    fun copyWithNothingToCopyWritesNothing() {
        val store = EditCountingStore(mapOf("pcdraft:$b:s1" to "x", "pcdraft_time:$b:s1" to "1"))
        drafts(store).copy(a, b, durable = true)
        assertEquals(0, store.edits)
    }
}
