package io.github.justcallmesu.aristotle.data

import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore
import java.security.KeyStoreException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP4: switching the active PC and forgetting ONE PC through [PcSwitcher], wired as [io.github.justcallmesu.aristotle.AppContainer]
 * wires it (real [CredentialStore], [PcRecords], [PcForget], [PcNames], [HomeModes], [ProfileSelection], [SessionPins],
 * [ChatDrafts], [StockAlertStore] over memory stores). One test per forget caller (red-team M5 a-e) asserts exactly
 * which PC's keys go and which stay, and the active PC and notice that follow.
 */
class PcSwitcherTest {
    private val key = softwareKey()
    private var decryptFailure: Exception? = null
    private val codec = CredentialCodec(AesGcmTokenCipher({ key }, { decryptFailure?.let { throw it }; key }))
    private var now = 1_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val lanA = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val lanB = ServerEndpoint("192.168.1.77", 8760, Network.Lan)
    private val a = PcCredentials("dev_aaaaaaaaaaaa", "dev_aaaaaaaaaaaa", listOf(lanA), FP_A, DeviceToken("token-a"))
    private val b = PcCredentials("dev_bbbbbbbbbbbb", "dev_bbbbbbbbbbbb", listOf(lanB), FP_B, DeviceToken("token-b"))

    private val credentialsFile = MemoryStore()
    private val settingsFile = MemoryStore()
    private val pinsFile = MemoryStore()
    private val draftsFile = MemoryStore()
    private val alertsFile = MemoryStore()
    private val files get() = listOf(credentialsFile, settingsFile, pinsFile, draftsFile, alertsFile)

    private val history = CopyOnWriteArrayList<String>()
    private val debugLogCleared = AtomicInteger()
    private val changes = CopyOnWriteArrayList<Pair<String?, String?>>()
    private val forgotten = CopyOnWriteArrayList<String>()

    @After
    fun stop() = scope.cancel()

    /** Everything the app keeps, built over the memory files as the container builds it. */
    private inner class App(credentialsStorage: KeyValueStore = credentialsFile) {
        val credentials = CredentialStore(credentialsStorage, codec, io = Dispatchers.Unconfined, clock = { now++ })
        val names = PcNames(settingsFile) { id -> credentials.pcs.value.any { it.pcId == id } }
        val homeModes = HomeModes(settingsFile)
        val selection = ProfileSelection(settingsFile)
        val pins = SessionPins(pinsFile)
        val drafts = ChatDrafts(draftsFile)
        val alerts = StockAlertStore(alertsFile)
        val records = PcRecords(
            credentials, selection, pins, drafts,
            io = Dispatchers.Unconfined,
            clearHistory = { history += it },
            names = names,
            homeModes = homeModes,
            clearAlerts = alerts::clear,
            clearDebugLog = { debugLogCleared.incrementAndGet() },
        )
        val forgetting = PcForget(
            credentials,
            clearLogs = { pcId -> pcId?.let { history += it } },
            clearData = records::forgetData,
            clearDebugLog = { debugLogCleared.incrementAndGet() },
        )
        val switcher = PcSwitcher(
            scope = scope,
            credentials = credentials,
            names = names,
            forget = { pcId, reason ->
                when (reason) {
                    RemovalReason.Unpaired -> records.unpair(pcId)
                    else -> forgetting.forget(pcId, keepLog = reason == RemovalReason.Unreadable)
                }
            },
            effects = object : ActivePcEffects {
                override fun activeChanged(from: String?, to: String?) {
                    changes += from to to
                }

                override fun forgetting(pcId: String) {
                    forgotten += pcId
                }
            },
        )
        val revokes = Channel<String>(Channel.UNLIMITED)

        /** Starts the switcher as the container does ([PcSwitcher.start]): revokes and the active PC followed. */
        fun start(from: Flow<String> = revokes.receiveAsFlow()) {
            switcher.start(from)
        }

        /** Every per-PC key [pc] has: its entry and last use, profile, pins, name, Home mode, drafts and alert keys. */
        fun keysOf(pc: PcCredentials): Set<String> = files.flatMap { it.map.keys }.filter { pc.pcId in it }.toSet()
    }

    /** B saved first, then A: A active. Each PC gets one of every per-PC key. [start]: the switcher follows from then on. */
    private fun twoPcs(start: Boolean = true): App = App().apply {
        runBlocking {
            credentials.load()
            credentials.save(b)
            credentials.save(a)
        }
        for (pc in listOf(a, b)) {
            settingsFile.map["profile.${pc.pcId}"] = "work"
            pins.set(pc.pcId, null, "s1", true)
            names.recordServer(pc.pcId, "name-${pc.pcId.takeLast(1)}")
            homeModes.set(pc.pcId, HomeMode.Stocks)
            drafts.put(pc.pcId, "s1", "draft")
            alertsFile.map["alerts_after.${pc.pcId}"] = "5"
            alertsFile.map["alerts_seen.${pc.pcId}"] = "5"
        }
        assertEquals(CredentialState.Paired(a), credentials.state.value)
        assertEquals(EVERY_KIND, kinds(keysOf(a)))
        assertEquals(EVERY_KIND, kinds(keysOf(b)))
        if (start) start()
    }

    /** The kind of each key: what comes before the pc id ("profile.", "pcname.server.", "pcdraft:", ...). */
    private fun kinds(keys: Set<String>): Set<String> = keys.map { key -> key.substringBefore(if (a.pcId in key) a.pcId else b.pcId) }.toSet()

    private fun <T> waitFor(flow: Flow<T>, what: (T) -> Boolean): T = runBlocking { withTimeout(5_000) { flow.first(what) } }

    private fun App.ids() = credentials.pcs.value.map { it.pcId }

    // ---- item 4: one row per forget caller (red-team M5 a-e) ----

    @Test
    fun `a - a revoke of the active PC forgets it alone and moves to the other with the banner`() {
        val app = twoPcs()
        val keptB = app.keysOf(b)
        app.revokes.trySend(a.pcId)
        waitFor(app.switcher.removed) { it != null }
        assertEquals(listOf(b.pcId), app.ids())
        assertEquals(CredentialState.Paired(b), app.credentials.state.value)
        assertEquals(emptySet<String>(), app.keysOf(a))
        assertEquals(keptB, app.keysOf(b))
        assertEquals(PcRemoved(a.pcId, "name-a", RemovalReason.Revoked), app.switcher.removed.value)
        assertNull("no pair-screen notice while a PC is left (MP2 NIT-2)", app.switcher.pairScreen.value)
        assertEquals(listOf(a.pcId), history.distinct())
        assertEquals("the debug log stays while a PC is left (m9)", 0, debugLogCleared.get())
        assertEquals(listOf(a.pcId), forgotten)
        runBlocking { withTimeout(5_000) { while (changes.lastOrNull() != (a.pcId to b.pcId)) delay(5) } }
    }

    @Test
    fun `a - a revoke of the last PC ends on the pair screen with today's notice and empties the debug log`() {
        val app = App()
        runBlocking { app.credentials.load(); app.credentials.save(a) }
        app.start()
        app.revokes.trySend(a.pcId)
        waitFor(app.switcher.pairScreen) { it != null }
        assertEquals(RemovalReason.Revoked, app.switcher.pairScreen.value)
        assertNull(app.switcher.removed.value)
        assertEquals(CredentialState.Unpaired, app.credentials.state.value)
        assertEquals(1, debugLogCleared.get())
    }

    @Test
    fun `a - a revoke of a PC no longer stored changes nothing`() {
        val app = twoPcs()
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Unpaired) }
        app.switcher.removedShown()
        app.revokes.trySend(b.pcId)
        app.revokes.trySend(a.pcId)
        waitFor(app.switcher.pairScreen) { it != null }
        assertEquals("b's late revoke was skipped, a's went", listOf(b.pcId, a.pcId), forgotten)
    }

    @Test
    fun `b - an entry found unreadable at start is forgotten alone, the app opens the other PC and keeps the debug log`() {
        twoPcs()
        credentialsFile.map["pc.${a.pcId}"] = "{not json" // A is the pointer
        val restarted = App()
        runBlocking { restarted.switcher.load() }
        assertEquals(CredentialState.Paired(b), restarted.credentials.state.value)
        assertEquals(emptySet<String>(), restarted.keysOf(a))
        assertEquals(EVERY_KIND, kinds(restarted.keysOf(b)))
        assertEquals(PcRemoved(a.pcId, "name-a", RemovalReason.Unreadable), restarted.switcher.removed.value)
        assertNull(restarted.switcher.pairScreen.value)
        assertEquals(0, debugLogCleared.get())
    }

    @Test
    fun `b - switching to an unreadable PC forgets it alone and keeps the current one`() {
        val app = twoPcs()
        runBlocking { assertEquals(SwitchResult.Activated, app.switcher.switchTo(b.pcId)) }
        credentialsFile.map["pc.${a.pcId}"] = "{not json"
        val keptB = app.keysOf(b)
        runBlocking { assertEquals(SwitchResult.Unreadable, app.switcher.switchTo(a.pcId)) }
        assertEquals(CredentialState.Paired(b), app.credentials.state.value)
        assertEquals(emptySet<String>(), app.keysOf(a))
        assertEquals(keptB, app.keysOf(b))
        assertEquals(RemovalReason.Unreadable, app.switcher.removed.value?.reason)
    }

    @Test
    fun `b - the last PC found unreadable at start goes to the pair screen with the Pair again notice`() {
        App().apply { runBlocking { credentials.load(); credentials.save(a) } }
        credentialsFile.map["pc.${a.pcId}"] = "{not json"
        val restarted = App()
        runBlocking { restarted.switcher.load() }
        assertEquals(CredentialState.Unpaired, restarted.credentials.state.value)
        assertEquals(RemovalReason.Unreadable, restarted.switcher.pairScreen.value)
        assertEquals("the log explains what happened (D28)", 0, debugLogCleared.get())
    }

    @Test
    fun `c - Home's Pair again asks for that PC's re-pair form and forgets nothing`() {
        val app = twoPcs()
        val before = files.map { it.map.toMap() }
        app.switcher.pairAgain(a.pcId)
        assertEquals(a.pcId, app.switcher.repairRequest.value)
        assertEquals(before, files.map { it.map.toMap() })
        assertTrue(forgotten.isEmpty())
        app.switcher.repairShown(a.pcId)
        assertNull(app.switcher.repairRequest.value)
        app.switcher.pairAgain("dev_unknown00000")
        assertNull("a PC not stored is ignored", app.switcher.repairRequest.value)
        app.switcher.pairAgain(a.pcId)
        runBlocking { app.switcher.switchTo(b.pcId) }
        waitFor(app.switcher.repairRequest) { it == null }
    }

    @Test
    fun `d - the Keystore page's Pair again forgets the PC the pointer names and moves to the other`() {
        twoPcs()
        decryptFailure = KeyStoreException("busy")
        val restarted = App()
        runBlocking { restarted.switcher.load() }
        assertEquals(CredentialState.Unavailable, restarted.credentials.state.value)
        assertEquals("the pointer still names A", a.pcId, restarted.switcher.activePcId.value)
        decryptFailure = null
        val keptB = restarted.keysOf(b)
        runBlocking { assertTrue(restarted.switcher.pairAgainUnavailable()) }
        assertEquals(CredentialState.Paired(b), restarted.credentials.state.value)
        assertEquals(emptySet<String>(), restarted.keysOf(a))
        assertEquals(keptB, restarted.keysOf(b))
        assertEquals(PcRemoved(a.pcId, "name-a", RemovalReason.PairAgain), restarted.switcher.removed.value)
        assertEquals(0, debugLogCleared.get())
    }

    @Test
    fun `d - with one PC the Keystore page's Pair again ends on the pair screen as before`() {
        App().apply { runBlocking { credentials.load(); credentials.save(a) } }
        decryptFailure = KeyStoreException("busy")
        val restarted = App()
        runBlocking { restarted.switcher.load() }
        assertEquals(CredentialState.Unavailable, restarted.credentials.state.value)
        runBlocking { assertTrue(restarted.switcher.pairAgainUnavailable()) }
        assertEquals(CredentialState.Unpaired, restarted.credentials.state.value)
        assertEquals(emptyMap<String, String>(), credentialsFile.map)
        assertEquals(RemovalReason.PairAgain, restarted.switcher.pairScreen.value)
        assertEquals(1, debugLogCleared.get())
    }

    @Test
    fun `e - Unpair of a PC that is not active removes THAT PC and keeps the active one`() {
        val app = twoPcs()
        val keptA = app.keysOf(a)
        assertEquals("A stays active", a.pcId, runBlocking { app.switcher.nextAfterRemoving(b.pcId) })
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Unpaired) }
        assertEquals(CredentialState.Paired(a), app.credentials.state.value)
        assertEquals(emptySet<String>(), app.keysOf(b))
        assertEquals(keptA, app.keysOf(a))
        assertEquals(listOf(b.pcId), history.distinct())
        assertEquals(PcRemoved(b.pcId, "name-b", RemovalReason.Unpaired), app.switcher.removed.value)
        assertEquals(0, debugLogCleared.get())
    }

    @Test
    fun `e - Unpair of the active PC moves to the one nextAfterRemoving named`() {
        val app = twoPcs()
        val next = runBlocking { app.switcher.nextAfterRemoving(a.pcId) }
        assertEquals(b.pcId, next)
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        assertEquals(CredentialState.Paired(b), app.credentials.state.value)
        assertEquals(emptySet<String>(), app.keysOf(a))
        assertEquals(EVERY_KIND, kinds(app.keysOf(b)))
    }

    @Test
    fun `e - Unpair of the last PC ends on the pair screen, empties the debug log and names nothing next`() {
        val app = App()
        runBlocking { app.credentials.load(); app.credentials.save(a) }
        assertNull(runBlocking { app.switcher.nextAfterRemoving(a.pcId) })
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        assertEquals(CredentialState.Unpaired, app.credentials.state.value)
        assertEquals(RemovalReason.Unpaired, app.switcher.pairScreen.value)
        assertNull(app.switcher.removed.value)
        assertEquals(1, debugLogCleared.get())
    }

    @Test
    fun `Q164 - a second removal replaces the first banner`() {
        val app = twoPcs()
        val c = PcCredentials("dev_cccccccccccc", "dev_cccccccccccc", listOf(lanA), FP_C, DeviceToken("token-c"))
        runBlocking { app.credentials.save(c) }
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Revoked) }
        assertEquals(PcRemoved(b.pcId, "name-b", RemovalReason.Revoked), app.switcher.removed.value)
        app.switcher.removedShown()
        assertNull(app.switcher.removed.value)
    }

    // ---- MP5 Part A: MP4 review findings 3 and 4 ----

    /** Makes [pc]'s entry unreadable for good while it stays listed (its pin no longer parses; its clear text still does). */
    private fun breakPin(pc: PcCredentials, fp: String) {
        val key = "pc.${pc.pcId}"
        credentialsFile.map[key] = credentialsFile.map.getValue(key).replace(fp, "garbage")
    }

    @Test
    fun `A3 R1 - a revoke racing the user's own Unpair of the same PC forgets it once and names it once`() {
        val app = twoPcs()
        app.revokes.trySend(a.pcId)
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        runBlocking { delay(300) }
        assertEquals("A was forgotten once", listOf(a.pcId), forgotten)
        assertEquals(a.pcId, app.switcher.removed.value?.pcId)
        assertEquals("the name, not a raw pc id", "name-a", app.switcher.removed.value?.name)
        assertNull(app.switcher.pairScreen.value)
        assertEquals(listOf(b.pcId), app.ids())
    }

    @Test
    fun `A3 R1 - two removals of the same PC, the one that takes the removal lock second finds it gone`() {
        val app = twoPcs()
        val first = scope.launch { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        val second = scope.launch { app.switcher.remove(a.pcId, RemovalReason.Revoked) }
        runBlocking { first.join(); second.join() }
        assertEquals(listOf(a.pcId), forgotten)
        assertEquals(listOf(a.pcId), history.distinct())
        assertEquals("name-a", app.switcher.removed.value?.name)
    }

    @Test
    fun `A3 R2 - a second remove of a PC already gone announces nothing and forgets nothing again`() {
        val app = twoPcs()
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Unpaired) }
        app.switcher.removedShown()
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Unpaired) }
        assertNull("no banner named by a raw pc id", app.switcher.removed.value)
        assertEquals(listOf(b.pcId), forgotten)
        assertEquals(listOf(b.pcId), history.distinct())
    }

    @Test
    fun `A4 N - an unreadable PC met on the way to the next one is forgotten with its data and announced`() {
        val c = PcCredentials("dev_cccccccccccc", "dev_cccccccccccc", listOf(lanA), FP_C, DeviceToken("token-c"))
        val app = twoPcs()
        runBlocking { app.credentials.save(c); app.credentials.activate(b.pcId); app.credentials.activate(a.pcId) } // last use: A, B, C
        assertEquals(listOf(a.pcId, b.pcId, c.pcId), app.ids())
        app.names.recordServer(c.pcId, "name-c")
        app.homeModes.set(c.pcId, HomeMode.Stocks)
        breakPin(b, FP_B)
        assertEquals("the removal skips B and lands on C", c.pcId, runBlocking { app.switcher.nextAfterRemoving(a.pcId) })
        val keptC = app.keysOf(c)
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        assertEquals(listOf(c.pcId), app.ids())
        assertEquals(CredentialState.Paired(c), app.credentials.state.value)
        assertEquals("B's six per-PC keys are gone, not left for the next sweep", emptySet<String>(), app.keysOf(b))
        assertEquals(emptySet<String>(), app.keysOf(a))
        assertEquals(keptC, app.keysOf(c))
        assertEquals("the banner names the PC that was lost silently before", PcRemoved(b.pcId, "name-b", RemovalReason.Unreadable), app.switcher.removed.value)
        assertEquals(listOf(a.pcId, b.pcId), forgotten)
        assertEquals(listOf(a.pcId, b.pcId), history.distinct())
    }

    @Test
    fun `A4 - nextAfterRemoving answers the PC the removal lands on, the active one when another PC goes`() {
        val app = twoPcs()
        assertEquals(b.pcId, runBlocking { app.switcher.nextAfterRemoving(a.pcId) })
        breakPin(b, FP_B)
        assertNull("the only other PC cannot be read: none", runBlocking { app.switcher.nextAfterRemoving(a.pcId) })
        assertEquals(a.pcId, runBlocking { app.switcher.nextAfterRemoving(b.pcId) })
    }

    @Test
    fun `A4 - removing the active PC when every other entry is unreadable ends on the pair screen and names the lost PCs`() {
        val app = twoPcs()
        breakPin(b, FP_B)
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        assertEquals(CredentialState.Unpaired, app.credentials.state.value)
        assertEquals(emptyList<String>(), app.ids())
        assertEquals(RemovalReason.Unreadable, app.switcher.pairScreen.value)
        assertEquals(listOf(a.pcId, b.pcId), forgotten)
        assertEquals(emptySet<String>(), app.keysOf(b))
    }

    // ---- MP5 item 6: Add a PC ----

    @Test
    fun `item 6 - Add a PC asks for the pair form while fewer than 8 PCs are stored and starts nothing at 8`() {
        val app = twoPcs()
        assertEquals(AddPcResult.Started, app.switcher.addPc())
        assertTrue(app.switcher.addRequest.value)
        app.switcher.addShown()
        assertFalse(app.switcher.addRequest.value)
        for (i in 3..8) {
            val pc = PcCredentials("dev_pc${i}pc${i}pc${i}", "dev_pc${i}pc${i}pc${i}", listOf(lanA), "${i}E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA2", DeviceToken("t$i"))
            assertEquals(SaveResult.Saved, runBlocking { app.credentials.save(pc) })
        }
        assertEquals(MAX_PCS, app.ids().size)
        assertEquals(AddPcResult.LimitReached, app.switcher.addPc())
        assertFalse("pairing does not start", app.switcher.addRequest.value)
    }

    // ---- Q159: PCs stored, none active ----

    @Test
    fun `Q159 - with PCs stored and none active the start opens the one used last`() {
        val app = twoPcs(start = false)
        runBlocking { assertEquals(SwitchResult.Activated, app.switcher.switchTo(b.pcId)) } // B used last
        credentialsFile.map.remove("active_pc") // an older build removed the active one and left no pointer
        val restarted = App()
        runBlocking { restarted.switcher.load() }
        assertEquals(CredentialState.Paired(b), restarted.credentials.state.value)
        assertEquals(b.pcId, credentialsFile.map["active_pc"])
        assertEquals(listOf(a.pcId, b.pcId), restarted.ids().sorted())
        assertNull("nothing was removed", restarted.switcher.removed.value)
        assertNull(restarted.switcher.pairScreen.value)
    }

    // ---- item 1: the switch API ----

    @Test
    fun `switchTo answers each outcome and pcs shows names, addresses, last use and the active flag`() {
        val app = twoPcs()
        val views = waitFor(app.switcher.pcs) { list -> list.size == 2 && list.all { it.serverName != null } }
        assertEquals(listOf(a.pcId, b.pcId), views.map { it.pcId })
        assertEquals(listOf("name-a", "name-b"), views.map { it.name })
        assertEquals(listOf(true, false), views.map { it.active })
        assertEquals(listOf(true, true), views.mapIndexed { i, view -> view.address.orEmpty().contains(listOf("192.168.1.61", "192.168.1.77")[i]) })
        assertTrue(views.all { it.lastUsedAt != null })
        assertEquals(a.pcId, app.switcher.activePcId.value)

        runBlocking { assertEquals(SwitchResult.Missing, app.switcher.switchTo("dev_unknown00000")) }
        decryptFailure = KeyStoreException("busy")
        runBlocking { assertEquals(SwitchResult.Unavailable, app.switcher.switchTo(b.pcId)) }
        assertEquals(CredentialState.Paired(a), app.credentials.state.value)
        decryptFailure = null
        runBlocking { assertEquals(SwitchResult.Activated, app.switcher.switchTo(b.pcId)) }
        assertEquals(CredentialState.Paired(b), app.credentials.state.value)
        assertEquals(b.pcId, app.switcher.activePcId.value)
        waitFor(app.switcher.pcs) { list -> list.firstOrNull()?.pcId == b.pcId && list.first().active }
    }

    @Test
    fun `a PC with no name yet shows its address, the user's rename wins over the server's name`() {
        val app = App()
        runBlocking { app.credentials.load(); app.credentials.save(a) }
        assertTrue(waitFor(app.switcher.pcs) { it.isNotEmpty() }.single().name.contains("192.168.1.61"))
        app.names.recordServer(a.pcId, "little-boy")
        waitFor(app.switcher.pcs) { it.single().name == "little-boy" }
        app.names.rename(a.pcId, "Office")
        waitFor(app.switcher.pcs) { it.single().name == "Office" }
        app.names.recordServer(a.pcId, "renamed-host")
        val view = waitFor(app.switcher.pcs) { it.single().serverName == "renamed-host" }.single()
        assertEquals("Office", view.name)
    }

    @Test
    fun `m3 - a server name that arrives after its PC was forgotten writes nothing`() {
        val app = twoPcs()
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Unpaired) }
        app.names.recordServer(b.pcId, "late")
        assertTrue(settingsFile.map.keys.none { b.pcId in it })
    }

    // ---- item 2: the active-PC change ----

    @Test
    fun `every active-PC change is reported once - first PC, switch, removal fallback, last removal`() {
        val app = twoPcs()
        runBlocking { withTimeout(5_000) { while (changes.isEmpty()) delay(5) } }
        runBlocking { app.switcher.switchTo(b.pcId) }
        runBlocking { withTimeout(5_000) { while (changes.size < 2) delay(5) } }
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Revoked) }
        runBlocking { withTimeout(5_000) { while (changes.size < 3) delay(5) } }
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        runBlocking { withTimeout(5_000) { while (changes.size < 4) delay(5) } }
        delay100()
        assertEquals(listOf(null to a.pcId, a.pcId to b.pcId, b.pcId to a.pcId, a.pcId to null), changes.toList())
    }

    private fun delay100() = runBlocking { delay(100) }

    // ---- MP6b ----

    @Test
    fun `MP6b item 4 - the 8 PC cap counts the pc entries, listed or not, like save does`() {
        val app = twoPcs()
        for (i in 3..7) {
            val pc = PcCredentials("dev_pc${i}pc${i}pc${i}", "dev_pc${i}pc${i}pc${i}", listOf(lanA), "${i}E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA2", DeviceToken("t$i"))
            assertEquals(SaveResult.Saved, runBlocking { app.credentials.save(pc) })
        }
        credentialsFile.map["pc.dev_unparseable000"] = "{not json" // stored, never listed
        assertEquals(7, app.ids().size)
        assertEquals(8, app.credentials.entryCount())
        assertEquals(AddPcResult.LimitReached, app.switcher.addPc())
        assertFalse(app.switcher.addRequest.value)
    }

    @Test
    fun `MP6b item 4 - an Add a PC request is cleared by a switch`() {
        val app = twoPcs()
        runBlocking { withTimeout(5_000) { while (changes.isEmpty()) delay(5) } }
        assertEquals(AddPcResult.Started, app.switcher.addPc())
        runBlocking { assertEquals(SwitchResult.Activated, app.switcher.switchTo(b.pcId)) }
        runBlocking { withTimeout(5_000) { while (changes.size < 2) delay(5) } }
        assertFalse("a switch ends a pending Add a PC", app.switcher.addRequest.value)
    }

    @Test
    fun `MP6b item 4 - an Add a PC request is cleared when no PC is left`() {
        val app = App()
        runBlocking { app.credentials.load(); app.credentials.save(a) }
        app.start()
        runBlocking { withTimeout(5_000) { while (changes.isEmpty()) delay(5) } }
        assertEquals(AddPcResult.Started, app.switcher.addPc())
        runBlocking { app.switcher.remove(a.pcId, RemovalReason.Unpaired) }
        runBlocking { withTimeout(5_000) { while (changes.size < 2) delay(5) } }
        assertFalse(app.switcher.addRequest.value)
    }

    @Test
    fun `MP6b item 5 - Pair again on another PC switches and records the request in one call that the switch cannot clear`() {
        val app = twoPcs() // A active
        runBlocking { withTimeout(5_000) { while (changes.isEmpty()) delay(5) } }
        runBlocking { assertEquals(SwitchResult.Activated, app.switcher.switchAndPairAgain(b.pcId)) }
        runBlocking { withTimeout(5_000) { while (changes.size < 2) delay(5) } }
        assertEquals(CredentialState.Paired(b), app.credentials.state.value)
        assertEquals("the request survives the switch's own follow-up", b.pcId, app.switcher.repairRequest.value)
        // The request is for B only: a later switch clears it as before.
        runBlocking { app.switcher.switchTo(a.pcId) }
        runBlocking { withTimeout(5_000) { while (changes.size < 3) delay(5) } }
        assertNull(app.switcher.repairRequest.value)
    }

    @Test
    fun `MP6b item 5 - a switch that fails records no request, the active PC just asks`() {
        val app = twoPcs()
        runBlocking { withTimeout(5_000) { while (changes.isEmpty()) delay(5) } }
        decryptFailure = KeyStoreException("busy")
        runBlocking { assertEquals(SwitchResult.Unavailable, app.switcher.switchAndPairAgain(b.pcId)) }
        assertNull(app.switcher.repairRequest.value)
        decryptFailure = null
        runBlocking { assertEquals(SwitchResult.Missing, app.switcher.switchAndPairAgain("dev_unknown00000")) }
        assertNull(app.switcher.repairRequest.value)
        runBlocking { assertEquals(SwitchResult.Activated, app.switcher.switchAndPairAgain(a.pcId)) }
        assertEquals(a.pcId, app.switcher.repairRequest.value)
        // A failed switch left nothing behind that a later, plain switch would turn into a request.
        app.switcher.repairShown(a.pcId)
        runBlocking { app.switcher.switchTo(b.pcId) }
        runBlocking { withTimeout(5_000) { while (changes.size < 2) delay(5) } }
        assertNull(app.switcher.repairRequest.value)
    }

    @Test
    fun `MPF item 8 - a switch that throws leaves no re-pair marker for a later plain switch`() {
        val flaky = object : KeyValueStore by credentialsFile {
            var fail = false
            override fun edit(changes: Map<String, String?>, durable: Boolean) {
                if (fail) throw IllegalStateException("disk")
                credentialsFile.edit(changes, durable)
            }
        }
        val app = App(flaky)
        runBlocking { app.credentials.load(); app.credentials.save(b); app.credentials.save(a) }
        app.start()
        runBlocking { withTimeout(5_000) { while (changes.isEmpty()) delay(5) } }
        flaky.fail = true
        assertThrows(IllegalStateException::class.java) { runBlocking { app.switcher.switchAndPairAgain(b.pcId) } }
        flaky.fail = false
        runBlocking { assertEquals(SwitchResult.Activated, app.switcher.switchTo(b.pcId)) }
        runBlocking { withTimeout(5_000) { while (changes.size < 2) delay(5) } }
        assertEquals(CredentialState.Paired(b), app.credentials.state.value)
        assertNull("a plain switch does not open B's re-pair form unasked", app.switcher.repairRequest.value)
    }

    @Test
    fun `MP6b item 7 - a PC without a name is called by its host, the port only when it is not 8760, never the base URL`() {
        assertEquals("192.168.1.5", PcNames.label(null, "https://192.168.1.5:8760", "dev_x"))
        assertEquals("192.168.1.5:9000", PcNames.label(null, "https://192.168.1.5:9000", "dev_x"))
        assertEquals("[fd7a::1]", PcNames.label(null, "https://[fd7a::1]:8760", "dev_x"))
        assertEquals("dev_x", PcNames.label(null, null, "dev_x"))
        assertEquals("dev_x", PcNames.label(null, "", "dev_x"))
        assertEquals("little-boy", PcNames.label(PcName(server = "little-boy"), "https://192.168.1.5:8760", "dev_x"))
    }

    @Test
    fun `MP6b item 7 - the banner and the list call a nameless PC by host`() {
        val app = App()
        runBlocking { app.credentials.load(); app.credentials.save(a); app.credentials.save(b) } // b active, no names
        app.start()
        val view = waitFor(app.switcher.pcs) { it.size == 2 }.first { it.pcId == a.pcId }
        assertEquals("192.168.1.61", view.name)
        runBlocking { app.switcher.remove(b.pcId, RemovalReason.Revoked) }
        assertEquals("192.168.1.77", app.switcher.removed.value?.name)
    }

    @Test
    fun `Q158 - the gate posts only the active PC's notifications and clears the tray with the change`() {
        val gate = ActivePcGate()
        val tray = mutableListOf<String>()
        gate.follow("A")
        assertTrue(gate.postIf("A") { tray += "A1" })
        assertFalse(gate.postIf("B") { tray += "B1" })
        gate.change("B") { tray.clear() }
        assertFalse("a late alert of the PC left is dropped", gate.postIf("A") { tray += "A2" })
        assertTrue(gate.postIf("B") { tray += "B2" })
        assertEquals(listOf("B2"), tray)
    }

    @Test
    fun `Q158 m6 - a tap opens only for the active PC, another PC's tap opens Home`() {
        assertEquals(TapRoute.Open, NotificationTaps.route("A", "A"))
        assertEquals(TapRoute.Home, NotificationTaps.route("B", "A"))
        assertEquals(TapRoute.Home, NotificationTaps.route("B", null))
        assertEquals("an older build's tap names no PC", TapRoute.Open, NotificationTaps.route(null, "A"))
    }

    // ---- item 3: revoke as an event ----

    @Test
    fun `a revoke of A followed at once by a switch to B still removes A, and A is dialled at most twice`() {
        val app = twoPcs(start = false)
        val dials = AtomicInteger()
        val link = LinkManager(scope, app.credentials.state, RefusingA(dials), StillNetwork(), memory = LinkMemory { _, _, _, _ -> })
        // The user (or anything) switches to B the moment A's revoke is published: the state never shows Revoked(A) again.
        scope.launch { link.state.first { it is LinkState.Revoked }; app.credentials.activate(b.pcId) }
        link.start()
        val online = waitFor(link.state) { it is LinkState.Online } as LinkState.Online
        assertEquals(b.pcId, online.pcId)
        // Only now does anyone listen for revokes: a state collector would see Online(B) and miss A.
        app.start(link.revokes)
        waitFor(app.credentials.pcs) { list -> list.none { it.pcId == a.pcId } }
        assertEquals(listOf(b.pcId), app.ids())
        assertEquals(CredentialState.Paired(b), app.credentials.state.value)
        runBlocking { delay(300) }
        assertTrue("A was dialled ${dials.get()} times", dials.get() <= 2)
    }

    /** A's server refuses the token (HTTP 401 on the upgrade); B's answers with `gateway.ready`. Counts A's dials. */
    private inner class RefusingA(private val dials: AtomicInteger) : LinkDialer {
        override fun openRelay(pc: PcCredentials, endpoint: ServerEndpoint): RelayChannel =
            if (pc.pcId == a.pcId) {
                dials.incrementAndGet()
                Scripted(RelayEvent.Failed(401, ConnectionProblem.Unreachable))
            } else {
                Scripted(RelayEvent.Opened, READY)
            }

        override suspend fun addresses(pc: PcCredentials, endpoint: ServerEndpoint): List<ServerEndpoint>? = null
    }

    private class Scripted(vararg events: RelayEvent) : RelayChannel {
        private val incoming = Channel<RelayEvent>(Channel.UNLIMITED).apply { events.forEach { trySend(it) } }
        override fun events(): Flow<RelayEvent> = incoming.receiveAsFlow()
        override fun send(text: String) = true
        override fun cancel() = Unit
    }

    private class StillNetwork : NetworkWatch {
        override val changes: Flow<Unit> = MutableSharedFlow()
        override fun prefersLan() = true
        override fun vpnUp() = false
        override fun localNetworks() = setOf(1L)
    }

    private companion object {
        const val FP_A = "7E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA7"
        const val FP_B = "1E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA1"
        const val FP_C = "2E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA2"
        val READY = RelayEvent.Text("""{"jsonrpc":"2.0","method":"event","params":{"type":"gateway.ready","session_id":"","payload":{}}}""")
        val EVERY_KIND = setOf(
            "pc.", "used.", "profile.", "pins.", "pcname.server.", "homemode.", "pcdraft:", "pcdraft_time:", "alerts_after.", "alerts_seen.",
        )
    }
}
