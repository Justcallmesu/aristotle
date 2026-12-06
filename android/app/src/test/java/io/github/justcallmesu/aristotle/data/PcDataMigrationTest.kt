package io.github.justcallmesu.aristotle.data

import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP3: the start step as one piece: migrate every file's legacy keys to the active PC, then sweep the keys of PCs that have
 * no `pc.<id>` entry. Every file is written with `edit()` only, and a second run writes nothing.
 */
class PcDataMigrationTest {
    private val a = "dev_aaaaaaaaaaaa"
    private val b = "dev_bbbbbbbbbbbb"
    private val gone = "dev_cccccccccccc"
    private val now = 10 * 24L * 60 * 60 * 1000
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun stop() = scope.cancel()

    private fun line(at: Long, kind: String, pc: String? = null): String {
        val owner = if (pc != null) ",\"pc\":\"$pc\"" else ""
        return "{\"at\":$at,\"kind\":\"$kind\"$owner}"
    }

    private val credentials = EditCountingStore(
        mapOf(
            "pc.$a" to "sealed-a", "pc.$b" to "sealed-b", "active_pc" to a,
            "used.$a" to "5", "used.$b" to "4", "used.$gone" to "3",
        ),
    )
    private val settings = EditCountingStore(mapOf("profile.$a" to "work", "profile.$gone" to "x", "theme" to "dark"))
    private val pins = EditCountingStore(
        mapOf(
            "pins.$a.\u0000" to "[\"s1\"]", "pins.$a.work#view" to "{}",
            "pins.$b.\u0000" to "[\"s2\"]",
            "pins.$gone.\u0000" to "[\"s3\"]", "pins.$gone.work#view" to "{}",
        ),
    )
    private val drafts = EditCountingStore(
        mapOf(
            "draft:s1" to "legacy", "draft_time:s1" to "100",
            "pcdraft:$b:s1" to "B draft", "pcdraft_time:$b:s1" to "200",
            "pcdraft:$gone:s1" to "orphan", "pcdraft_time:$gone:s1" to "200",
        ),
    )
    private val history = EditCountingStore(
        mapOf(
            "entries" to listOf(line(now, "CantScan"), line(now - 1, "NotFound", b), line(now - 2, "NotFound", gone)).joinToString("\n"),
        ),
    )
    private val alerts = EditCountingStore(
        mapOf(
            "alerts_pc" to a, "alerts_after" to "40", "alerts_seen" to "30",
            "alerts_after.$b" to "7", "alerts_seen.$b" to "6",
            "alerts_after.$gone" to "9", "alerts_seen.$gone" to "9",
        ),
    )

    private fun run() = PcDataMigration(
        credentials,
        settings,
        pins,
        ChatDrafts(drafts) { Instant.ofEpochMilli(now) },
        ConnectionLog(history, scope, clock = { now }),
        StockAlertStore(alerts),
    ).run()

    private val files get() = listOf(credentials, settings, pins, drafts, history, alerts)

    @Test
    fun legacyDataMovesToTheActivePcAndTheKeysOfRemovedPcsGo() {
        run()
        assertEquals(setOf("pc.$a", "pc.$b", "active_pc", "used.$a", "used.$b"), credentials.keys())
        assertEquals(setOf("profile.$a", "theme"), settings.keys())
        assertEquals(setOf("pins.$a.\u0000", "pins.$a.work#view", "pins.$b.\u0000"), pins.keys())
        assertEquals(
            mapOf(
                "pcdraft:$a:s1" to "legacy", "pcdraft_time:$a:s1" to "100",
                "pcdraft:$b:s1" to "B draft", "pcdraft_time:$b:s1" to "200",
            ),
            drafts.map,
        )
        assertEquals(
            listOf(line(now, "CantScan", a), line(now - 1, "NotFound", b)),
            history.map["entries"]!!.lines(),
        )
        assertEquals(
            mapOf("alerts_after.$a" to "40", "alerts_seen.$a" to "30", "alerts_after.$b" to "7", "alerts_seen.$b" to "6"),
            alerts.map,
        )
    }

    @Test
    fun everyFileIsWrittenWithEditOnlyAndASecondRunWritesNothing() {
        run()
        files.forEach { assertEquals(0, it.singles) }
        // Exact counts: migration and sweep are one edit each, so a file with both a legacy key and a swept key gets two.
        assertEquals(listOf(1, 1, 1, 2, 2, 2), files.map { it.edits })
        val before = files.map { it.snapshot() }
        val edits = files.map { it.edits }
        run()
        assertEquals(before, files.map { it.snapshot() })
        assertEquals(edits, files.map { it.edits })
    }

    @Test
    fun withNoActivePcDraftsAndHistoryStayWhileTheAlertSlotMovesToItsOwnPc() {
        credentials.map.remove("active_pc")
        run()
        assertTrue(drafts.map.containsKey("draft:s1"))
        assertFalse(drafts.map.keys.any { it.startsWith("pcdraft:$a") })
        assertEquals(line(now, "CantScan"), history.map["entries"]!!.lines().first())
        assertEquals("40", alerts.map["alerts_after.$a"])
        assertFalse(alerts.map.containsKey("alerts_after"))
        // The sweep still runs.
        assertFalse(pins.keys().any { it.contains(gone) })
    }

    @Test
    fun aPointerToAnEntryThatIsGoneIsNotAnOwner() {
        credentials.map["active_pc"] = gone
        run()
        assertTrue(drafts.map.containsKey("draft:s1"))
        assertEquals(line(now, "CantScan"), history.map["entries"]!!.lines().first())
    }

    @Test
    fun legacyKeysAreNeverSweptEvenWhenNoPcIsStored() {
        credentials.map.clear()
        run()
        assertTrue(drafts.map.containsKey("draft:s1"))
        assertEquals(line(now, "CantScan"), history.map["entries"]!!.lines().first())
        assertEquals(setOf("theme"), settings.keys()) // profile.* of any PC is an orphan now; the app's own settings stay
        assertTrue(pins.keys().isEmpty())
        // The old slot named a PC with no entry: its keys moved, then the sweep removed them.
        assertTrue(alerts.keys().isEmpty())
    }
}
