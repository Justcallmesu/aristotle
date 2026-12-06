package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** MP3: the connection history is kept per PC; lines of builds before MP3 are stamped once, on disk, at start. */
class ConnectionLogPerPcTest {
    private val a = "dev_aaaaaaaaaaaa"
    private val b = "dev_bbbbbbbbbbbb"
    private val lan = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val tailnet = ServerEndpoint("100.74.61.96", 8760, Network.Tailscale)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val storage = EditCountingStore()

    @Volatile
    private var now = 10 * DAY

    @After
    fun stop() = scope.cancel()

    private fun log(maxEntries: Int = ConnectionLog.MAX_ENTRIES) =
        ConnectionLog(storage, scope, clock = { now }, io = Dispatchers.Default, maxEntries = maxEntries).also { it.start() }

    private fun ConnectionLog.await(what: String, ok: (List<LogEntry>) -> Boolean) = runBlocking {
        try {
            withTimeout(5_000) { while (!ok(entries.value)) delay(5) }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            throw AssertionError("$what: ${entries.value}")
        }
    }

    private fun line(at: Long, kind: String, pc: String? = null): String {
        val owner = if (pc != null) ",\"pc\":\"$pc\"" else ""
        return "{\"at\":$at,\"kind\":\"$kind\"$owner}"
    }

    @Test
    fun unstampedLinesAreStampedOnceOnDiskInOneEdit() {
        val old = line(10 * DAY, "CantScan")
        val mine = line(10 * DAY - 1, "NotFound", b)
        storage.map["entries"] = listOf(old, "not json at all", mine, "").joinToString("\n")
        val log = ConnectionLog(storage, scope, clock = { now }, io = Dispatchers.Default)
        log.migrate(a)
        assertEquals(1, storage.edits)
        assertEquals(0, storage.singles)
        assertEquals(
            listOf("""{"at":${10 * DAY},"kind":"CantScan","pc":"$a"}""", "not json at all", mine, ""),
            storage.map["entries"]!!.split("\n"),
        )
        // Again (the next start): the same file, no write.
        val once = storage.snapshot()
        log.migrate(a)
        ConnectionLog(storage, scope, clock = { now }).migrate(a)
        assertEquals(once, storage.map)
        assertEquals(1, storage.edits)
    }

    @Test
    fun withNoActivePcTheLinesStayAsTheyAre() {
        storage.map["entries"] = line(10 * DAY, "CantScan")
        ConnectionLog(storage, scope, clock = { now }).migrate(null)
        assertEquals(line(10 * DAY, "CantScan"), storage.map["entries"])
        assertEquals(0, storage.edits)
    }

    @Test
    fun aSwitchDoesNotMoveLinesBetweenPcs() {
        storage.map["entries"] = line(10 * DAY - 10, "CantScan")
        ConnectionLog(storage, scope, clock = { now }).migrate(a)
        val log = log()
        log.record(ConnectionEvent.Connected(a, lan))
        now += 1_000
        log.record(ConnectionEvent.Connected(b, tailnet)) // the user switched to B
        log.await("three lines") { it.size == 3 }
        now += 1_000
        log.record(ConnectionEvent.Offline(a, OfflineReason.ConnectionLost)) // a late line of the PC the phone left
        log.await("four lines") { it.size == 4 }
        assertEquals(listOf(LogKind.Offline, LogKind.Connected, LogKind.CantScan), runBlocking { log.entries(a).first() }.map { it.kind })
        assertEquals(listOf(LogKind.Connected), runBlocking { log.entries(b).first() }.map { it.kind })
        // The disk holds the same attribution; a restart reads the same views.
        val restarted = log()
        restarted.await("four lines again") { it.size == 4 }
        assertEquals(3, runBlocking { restarted.entries(a).first() }.size)
        assertEquals(1, runBlocking { restarted.entries(b).first() }.size)
    }

    @Test
    fun everyKindOfEventNamesItsPc() {
        val events = listOf(
            ConnectionEvent.Connected(a, lan),
            ConnectionEvent.Switched(a, lan, tailnet),
            ConnectionEvent.Offline(a, OfflineReason.Revoked),
            ConnectionEvent.Found(a, lan, auto = true),
            ConnectionEvent.NotFound(a),
            ConnectionEvent.CantScan(a),
            ConnectionEvent.Saved(a, lan, AddressSource.FoundOnWifi),
            ConnectionEvent.Deleted(a, lan),
            ConnectionEvent.Demoted(a, lan),
        )
        assertEquals(LogKind.entries.size, events.size)
        assertEquals(List(events.size) { a }, events.map { LogEntry.of(it, 1).pc })
    }

    @Test
    fun clearOfOnePcKeepsTheOthersLinesAndTheirQueuedLines() = runBlocking {
        val log = log()
        log.record(ConnectionEvent.Connected(a, lan))
        log.record(ConnectionEvent.Connected(b, tailnet))
        log.await("A and B") { it.size == 2 }
        log.record(ConnectionEvent.Deleted(a, lan)) // queued for A before the clear: must not come back
        log.record(ConnectionEvent.Found(b, lan, auto = false)) // queued for B: must survive A's clear
        log.clear(a)
        log.await("B's queued line arrives") { lines -> lines.count { it.pc == b } == 2 }
        delay(200)
        assertEquals(emptyList<LogEntry>(), log.entries(a).first())
        assertEquals(setOf(LogKind.Connected, LogKind.Found), log.entries(b).first().map { it.kind }.toSet())
        assertTrue(storage.map["entries"]!!.lines().all { it.contains("\"pc\":\"$b\"") })
        // A starts a new history after its clear.
        log.record(ConnectionEvent.Saved(a, lan, AddressSource.FoundOnWifi))
        log.await("A again") { lines -> lines.count { it.pc == a } == 1 }
    }

    @Test
    fun aClearDropsTheClearedPcsQueuedLinesAndKeepsTheOthersQueuedLines() = runBlocking {
        storage.map["entries"] = listOf(line(10 * DAY - 9, "CantScan", a), line(10 * DAY - 8, "CantScan", b)).joinToString("\n")
        val log = ConnectionLog(storage, scope, clock = { now }, io = Dispatchers.Default) // not started: the queue is not drained
        log.record(ConnectionEvent.Deleted(a, lan))
        log.record(ConnectionEvent.Found(b, lan, auto = false))
        log.clear(a)
        log.start() // now the queue drains: A's line was queued before A's clear, B's was not affected by it
        log.await("B's queued line arrives") { lines -> lines.count { it.pc == b } == 2 }
        delay(200)
        assertEquals(emptyList<LogEntry>(), log.entries(a).first())
        assertEquals(setOf(LogKind.CantScan, LogKind.Found), log.entries(b).first().map { it.kind }.toSet())
    }

    @Test
    fun clearBeforeTheFirstReadFinishedNeverWritesAnEmptyFileOverTheOthers() = runBlocking {
        storage.map["entries"] = listOf(line(10 * DAY, "CantScan", a), line(10 * DAY - 5, "NotFound", b)).joinToString("\n")
        val log = ConnectionLog(storage, scope, clock = { now }, io = Dispatchers.Default) // never started
        log.clear(a)
        assertEquals(line(10 * DAY - 5, "NotFound", b), storage.map["entries"])
    }

    @Test
    fun theCapsApplyPerPc() {
        val log = log(maxEntries = 3)
        repeat(5) { i ->
            now = 10 * DAY + i
            log.record(ConnectionEvent.NotFound(a))
            log.await("A line $i") { lines -> lines.firstOrNull()?.at == now }
        }
        repeat(2) { i ->
            now = 10 * DAY + 10 + i
            log.record(ConnectionEvent.NotFound(b))
            log.await("B line $i") { lines -> lines.firstOrNull()?.at == now }
        }
        assertEquals(3, runBlocking { log.entries(a).first() }.size)
        assertEquals(2, runBlocking { log.entries(b).first() }.size)
        // The oldest of A went, not B's.
        assertEquals(listOf(10 * DAY + 4, 10 * DAY + 3, 10 * DAY + 2), runBlocking { log.entries(a).first() }.map { it.at })
    }

    @Test
    fun theSweepRemovesLinesOfPcsNoLongerStoredAndKeepsUnstampedOnes() {
        storage.map["entries"] = listOf(
            line(10 * DAY, "CantScan", a),
            line(10 * DAY - 1, "NotFound", "dev_gone"),
            line(10 * DAY - 2, "CantScan"), // not migrated yet: no active PC
            "not json",
        ).joinToString("\n")
        val log = ConnectionLog(storage, scope, clock = { now })
        log.sweep(setOf(a))
        assertEquals(listOf(line(10 * DAY, "CantScan", a), line(10 * DAY - 2, "CantScan"), "not json"), storage.map["entries"]!!.lines())
        assertEquals(1, storage.edits)
        log.sweep(setOf(a))
        assertEquals(1, storage.edits)
        log.sweep(emptySet())
        assertEquals(listOf(line(10 * DAY - 2, "CantScan"), "not json"), storage.map["entries"]!!.lines())
    }

    @Test
    fun copyRestampsOnePcsLinesToTheNewPcInOneDurableEditAndKeepsTheSource() = runBlocking {
        storage.map["entries"] = listOf(
            line(10 * DAY, "CantScan", a), line(10 * DAY - 1, "NotFound", b), line(10 * DAY - 2, "Demoted", a),
        ).joinToString("\n")
        val log = ConnectionLog(storage, scope, clock = { now }, io = Dispatchers.Default)
        log.copy(a, "dev_cccccccccccc")
        assertEquals(1, storage.edits)
        assertEquals(0, storage.singles)
        val lines = storage.map["entries"]!!.lines()
        assertEquals(5, lines.size)
        assertEquals(2, lines.count { it.contains("\"pc\":\"dev_cccccccccccc\"") })
        assertEquals(2, lines.count { it.contains("\"pc\":\"$a\"") })
        assertEquals(1, lines.count { it.contains("\"pc\":\"$b\"") })
        log.copy("dev_nobody", b) // nothing to copy: no write
        assertEquals(1, storage.edits)
    }

    @Test
    fun theLineThisBuildWritesIsTheOneTheV230DecoderIsGiven() {
        // Pinned byte for byte: the scratch test in the v2.3.0 tree decodes this very text (ignoreUnknownKeys there).
        val line = json.encodeToString(LogEntry.serializer(), LogEntry.of(ConnectionEvent.Connected("dev_aaaaaaaaaaaa", lan), 1_000))
        assertEquals(V230_LINE, line)
    }

    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    private companion object {
        const val DAY = 24L * 60 * 60 * 1000
        const val V230_LINE = """{"at":1000,"kind":"Connected","address":"192.168.1.61:8760","network":"Lan","pc":"dev_aaaaaaaaaaaa"}"""
    }
}
