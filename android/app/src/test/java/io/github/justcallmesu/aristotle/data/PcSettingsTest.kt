package io.github.justcallmesu.aristotle.data

import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * MP4: the per-PC settings MP4 adds. Home's Chats/Stocks view per PC (Q162), the PC's names (Q154, red-team m3), both
 * swept with the PC at start, and the connection history refusing a late line of a PC already forgotten (red-team m7).
 */
class PcSettingsTest {
    private val a = "dev_aaaaaaaaaaaa"
    private val b = "dev_bbbbbbbbbbbb"
    private val gone = "dev_cccccccccccc"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun stop() = scope.cancel()

    @Test
    fun q162TheHomeViewIsEachPcsOwnAndChatsByDefault() {
        val store = MemoryStore()
        val modes = HomeModes(store)
        assertEquals(HomeMode.Chats, modes.of(a))
        modes.set(a, HomeMode.Stocks)
        assertEquals(HomeMode.Stocks, modes.of(a))
        assertEquals("B is untouched", HomeMode.Chats, modes.of(b))
        assertEquals(mapOf("homemode.$a" to "stocks"), store.map)
        assertEquals(HomeMode.Stocks, HomeModes(store).of(a))
        modes.forget(a)
        assertEquals(HomeMode.Chats, modes.of(a))
        assertEquals(emptyMap<String, String>(), store.map)
    }

    @Test
    fun q162TheOldGlobalViewBecomesTheActivePcsInOneWriteOnce() {
        val store = EditCountingStore(mapOf("home_mode" to "stocks", "theme" to "dark"))
        HomeModes(store).migrate(a)
        assertEquals(mapOf("homemode.$a" to "stocks", "theme" to "dark"), store.map)
        assertEquals(1, store.edits)
        assertEquals(0, store.singles)
        HomeModes(store).migrate(a)
        assertEquals("a second run writes nothing", 1, store.edits)
        // No active PC (nothing paired, or its entry unreadable): the old key waits for one.
        val waiting = EditCountingStore(mapOf("home_mode" to "stocks"))
        HomeModes(waiting).migrate(null)
        assertEquals(mapOf("home_mode" to "stocks"), waiting.map)
        // The PC already has its own view (a downgrade, then an upgrade): its own wins, the old key goes.
        val both = EditCountingStore(mapOf("home_mode" to "stocks", "homemode.$a" to "chats"))
        HomeModes(both).migrate(a)
        assertEquals(mapOf("homemode.$a" to "chats"), both.map)
    }

    @Test
    fun q154ThePcsNameIsCleanedAndTheUsersRenameWins() {
        val store = MemoryStore()
        val stored = mutableSetOf(a)
        val names = PcNames(store) { it in stored }
        names.recordServer(a, "  little\u202E-boy\u0007 ")
        assertEquals("little-boy", names.of(a).server)
        assertEquals("little-boy", store.map["pcname.server.$a"])
        names.recordServer(a, "\u0000\u200F ")
        assertEquals("a blank name changes nothing", "little-boy", names.of(a).server)
        names.recordServer(a, "x".repeat(100))
        assertEquals(PcNames.MAX_LENGTH, names.of(a).server!!.length)
        names.rename(a, "Office")
        assertEquals("Office", names.of(a).shown)
        names.recordServer(a, "new-host")
        assertEquals("the server's name never overwrites the rename", "Office", names.of(a).shown)
        names.rename(a, " ")
        assertEquals("new-host", names.of(a).shown)
        names.recordServer(b, "not stored")
        assertNull(store.map["pcname.server.$b"])
        stored.clear()
        names.recordServer(a, "late")
        assertEquals("m3: a PC forgotten meanwhile gets no name", "new-host", store.map["pcname.server.$a"])
        names.forget(a)
        assertEquals(emptyMap<String, String>(), store.map)
        assertEquals(PcName(), names.of(a))
    }

    @Test
    fun theStartSweepRemovesNamesAndHomeViewsOfPcsNoLongerStoredAndMigratesTheView() {
        val credentials = EditCountingStore(mapOf("pc.$a" to "sealed-a", "pc.$b" to "sealed-b", "active_pc" to a))
        val settings = EditCountingStore(
            mapOf(
                "home_mode" to "stocks",
                "pcname.server.$a" to "little-boy", "pcname.user.$b" to "Office", "homemode.$b" to "chats",
                "pcname.server.$gone" to "old", "pcname.user.$gone" to "Old", "homemode.$gone" to "stocks",
            ),
        )
        val run = {
            PcDataMigration(
                credentials, settings, EditCountingStore(), ChatDrafts(EditCountingStore()) { Instant.ofEpochMilli(0) },
                ConnectionLog(EditCountingStore(), scope, clock = { 0 }), StockAlertStore(EditCountingStore()), HomeModes(settings),
            ).run()
        }
        run()
        assertEquals(
            mapOf("homemode.$a" to "stocks", "pcname.server.$a" to "little-boy", "pcname.user.$b" to "Office", "homemode.$b" to "chats"),
            settings.map,
        )
        val edits = settings.edits
        run()
        assertEquals("a second start writes nothing", edits, settings.edits)
        assertEquals(0, settings.singles)
    }

    @Test
    fun m7ALateHistoryLineOfAForgottenPcIsDropped() {
        val storage = EditCountingStore()
        val stored = mutableSetOf(a, b)
        val log = ConnectionLog(storage, scope, clock = { 1_000 }, io = Dispatchers.Default, keeps = { pc -> pc == null || pc in stored }).also { it.start() }
        stored.remove(b)
        log.record(ConnectionEvent.NotFound(b)) // B's search ended after B was forgotten
        log.record(ConnectionEvent.NotFound(a))
        runBlocking { withTimeout(5_000) { while (log.entries.value.size < 1) delay(5) } }
        runBlocking { delay(100) }
        assertEquals(listOf(a), log.entries.value.map { it.pc })
    }
}
