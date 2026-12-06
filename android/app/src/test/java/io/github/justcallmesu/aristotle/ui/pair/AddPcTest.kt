package io.github.justcallmesu.aristotle.ui.pair

import io.github.justcallmesu.aristotle.data.AesGcmTokenCipher
import io.github.justcallmesu.aristotle.data.CertificateSource
import io.github.justcallmesu.aristotle.data.ConnectionLog
import io.github.justcallmesu.aristotle.data.CredentialCodec
import io.github.justcallmesu.aristotle.data.CredentialState
import io.github.justcallmesu.aristotle.data.CredentialStore
import io.github.justcallmesu.aristotle.data.DeviceToken
import io.github.justcallmesu.aristotle.data.Fingerprint
import io.github.justcallmesu.aristotle.data.HistoryGrouping
import io.github.justcallmesu.aristotle.data.HomeMode
import io.github.justcallmesu.aristotle.data.HomeModes
import io.github.justcallmesu.aristotle.data.HomeView
import io.github.justcallmesu.aristotle.data.HomeViewStore
import io.github.justcallmesu.aristotle.data.KeyValueStore
import io.github.justcallmesu.aristotle.data.MAX_PCS
import io.github.justcallmesu.aristotle.data.MemoryStore
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.PairResult
import io.github.justcallmesu.aristotle.data.PairingApi
import io.github.justcallmesu.aristotle.data.PcCredentials
import io.github.justcallmesu.aristotle.data.PcDataMigration
import io.github.justcallmesu.aristotle.data.PcNames
import io.github.justcallmesu.aristotle.data.PcRecords
import io.github.justcallmesu.aristotle.data.ProbeResult
import io.github.justcallmesu.aristotle.data.ProfileSelection
import io.github.justcallmesu.aristotle.data.SaveResult
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.SessionPins
import io.github.justcallmesu.aristotle.data.StoredPairMatcher
import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.data.softwareKey
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore
import java.security.KeyStoreException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP5: Add a PC, the same PC again, the Replace dialog, the full carry-over, the save result and the cap, through the real
 * [PairViewModel], [CredentialStore], [PcRecords] and [StoredPairMatcher] over memory files. A "phone" is the set of stores a
 * process builds over the files; a restart builds another one over the same files.
 */
class AddPcTest {
    private val lan = ServerEndpoint("192.168.1.23", 8760, Network.Lan)
    private val key = softwareKey()
    private var now = 1_000L

    private val credentialsFile = MemoryStore()
    private val settingsFile = MemoryStore()
    private val pinsFile = MemoryStore()
    private val draftsFile = MemoryStore()
    private val historyFile = MemoryStore()

    /** The PC that answers the pairing: its pin is what the probe returns, its name what the reply carries. */
    private val newPin = ByteArray(32) { 1 }
    private val otherPin = ByteArray(32) { 2 }
    private val newId = "dev_new000000000"
    private val oldId = "dev_old000000000"
    private var pcName: String? = "little-boy"
    private var answer: () -> PairResult = { PairResult.Paired(newId, DeviceToken("new-token"), listOf(lan), pcName) }
    private var slow: CompletableDeferred<Unit>? = null
    private val pairing = PairingApi { _, _, _, _ ->
        slow?.await()
        answer()
    }
    private val probe = CertificateSource { ProbeResult.Certificate(newPin) }

    /** Stops the credential commit like a kill would: the exception is thrown instead of the write. */
    private class KillableFile(private val inner: KeyValueStore) : KeyValueStore by inner {
        var killed = false
        override fun edit(changes: Map<String, String?>, durable: Boolean) {
            if (killed && changes.keys.any { it.startsWith("pc.") }) throw IllegalStateException("killed")
            inner.edit(changes, durable)
        }
    }

    private inner class Phone(unavailable: Boolean = false) {
        val file = KillableFile(credentialsFile)
        private val cipher = AesGcmTokenCipher(encryptKey = { key }, decryptKey = { if (unavailable) throw KeyStoreException("busy") else key })
        val credentials = CredentialStore(file, CredentialCodec(cipher), io = Dispatchers.Unconfined, clock = { now++ })
        val names = PcNames(settingsFile) { id -> credentials.pcs.value.any { it.pcId == id } }
        val homeModes = HomeModes(settingsFile)
        val selection = ProfileSelection(settingsFile)
        val pins = SessionPins(pinsFile)
        val homeViews = HomeViewStore(pinsFile)
        val drafts = ChatDrafts(draftsFile)
        val log = ConnectionLog(historyFile, CoroutineScope(SupervisorJob()), clock = { 1_000_000L }, io = Dispatchers.Unconfined)
        val alerts = StockAlertStore(MemoryStore())
        val records = PcRecords(
            credentials, selection, pins, drafts,
            io = Dispatchers.Unconfined,
            clearHistory = { log.clear(it) },
            copyHistory = { from, to -> log.copy(from, to) },
            names = names,
            homeModes = homeModes,
            settings = settingsFile,
        )

        init {
            runBlocking { credentials.load() }
        }

        fun form(replacing: String? = null, savePairing: (suspend (PcCredentials, String?, () -> Boolean) -> SaveResult)? = null): PairViewModel = PairViewModel(
            credentials, pairing, probe, "POCO X5 Pro 5G", CoroutineScope(Dispatchers.Unconfined),
            savePairing = savePairing ?: { paired, old, wanted ->
                if (old == null) credentials.save(paired, commitIf = wanted) else records.replace(old, paired, wanted)
            },
            replacing = replacing,
            matcher = StoredPairMatcher({ credentials.pcs.value }, names),
            recordName = names::recordServer,
        )

        fun pair(vm: PairViewModel): PairViewModel {
            vm.onAddressChange("192.168.1.23")
            vm.onCodeChange("k7q2m9xd")
            vm.onContinue()
            vm.onFingerprintMatches()
            return vm
        }

        /** [pc] stored, with one of every kind of data this phone keeps for a PC (profile, pins, views, mode, rename, drafts, history). */
        fun seed(pc: PcCredentials, serverName: String? = "little-boy") {
            runBlocking { credentials.save(pc) }
            serverName?.let { names.recordServer(pc.pcId, it) }
            names.rename(pc.pcId, "Office")
            settingsFile.put("profile.${pc.pcId}", "work")
            pins.set(pc.pcId, null, "s1", pinned = true)
            homeViews.set(pc.pcId, "work", HomeView(grouping = HistoryGrouping.Project))
            homeModes.set(pc.pcId, HomeMode.Stocks)
            drafts.put(pc.pcId, "s1", "half a thought")
            historyFile.put("entries", (historyFile.get("entries")?.plus("\n") ?: "") + historyLine(pc.pcId))
        }

        fun assertCarried(id: String) {
            assertEquals("profile", "work", settingsFile.get("profile.$id"))
            assertEquals("pins", setOf("s1"), pins.of(id, null))
            assertEquals("Home views", HistoryGrouping.Project, homeViews.of(id, "work").grouping)
            assertEquals("home mode", HomeMode.Stocks, homeModes.of(id))
            assertEquals("rename", "Office", names.of(id).user)
            assertEquals("drafts", "half a thought", drafts.get(id, "s1"))
            assertTrue("history", historyLines().contains(historyLine(id)))
        }

        fun assertNothingOf(id: String) {
            assertNull("profile", settingsFile.get("profile.$id"))
            assertEquals("pins", emptySet<String>(), pins.of(id, null))
            assertEquals("Home views", HomeView(), homeViews.of(id, "work"))
            assertEquals("home mode", HomeMode.Chats, homeModes.of(id))
            assertNull("rename", names.of(id).user)
            assertNull("server name", names.of(id).server)
            assertEquals("drafts", "", drafts.get(id, "s1"))
            assertFalse("history", historyLines().contains(historyLine(id)))
            assertTrue("every key", (settingsFile.map.keys + pinsFile.map.keys + draftsFile.map.keys).none { id in it })
        }

        fun ids(): List<String> = credentials.pcs.value.map { it.pcId }

        fun active(): String? = (credentials.state.value as? CredentialState.Paired)?.credentials?.pcId
    }

    private fun historyLine(pc: String) = "{\"at\":999000,\"kind\":\"CantScan\",\"pc\":\"$pc\"}"

    private fun historyLines(): List<String> = historyFile.get("entries").orEmpty().lines().filter { it.isNotEmpty() }

    private fun pc(id: String, pin: ByteArray, text: String = Fingerprint.format(pin)) =
        PcCredentials(pcId = id, deviceId = id, addresses = listOf(lan), fingerprint = text, token = DeviceToken("token-$id"), lastGood = lan)

    /** The stored PC whose pin is [otherPin] (a different certificate) and whose server name is little-boy. */
    private val old = pc(oldId, otherPin)

    // ---- item 1: Add a PC ----

    @Test
    fun addAPcKeepsTheExistingPcAndItsDataAndTheNewOneBecomesActive() {
        val phone = Phone()
        phone.seed(old, serverName = "little-boy")
        pcName = "second-pc" // another PC: a new pin and another name
        val vm = phone.pair(phone.form())
        assertEquals(listOf(newId, oldId), phone.ids())
        assertEquals("the new PC is the active one", newId, phone.active())
        phone.assertCarried(oldId)
        assertEquals("the new PC starts empty: nothing was carried", "", phone.drafts.get(newId, "s1"))
        assertEquals("its own name, from the pair reply", "second-pc", phone.names.of(newId).server)
        assertNull(phone.names.of(newId).user)
        assertEquals("still busy: the app leaves this screen", true, vm.uiState.value.busy)
        assertNull(vm.uiState.value.replaceOffer)
    }

    @Test
    fun addAPcWhileNoneIsStoredIsAPlainFirstPairing() {
        val phone = Phone()
        phone.pair(phone.form())
        assertEquals(listOf(newId), phone.ids())
        assertEquals("little-boy", phone.names.of(newId).server)
    }

    @Test
    fun backFromAddAPcStoresNothingAndLeavesEveryPcAndItsDataAsItWas() {
        val phone = Phone()
        phone.seed(old)
        slow = CompletableDeferred()
        val vm = phone.pair(phone.form())
        assertEquals(true, vm.uiState.value.busy)
        vm.cancel() // Back
        slow!!.complete(Unit) // the PC accepted after Back
        assertEquals(listOf(oldId), phone.ids())
        assertEquals(oldId, phone.active())
        phone.assertCarried(oldId)
        assertNull(credentialsFile.get("pc.$newId"))
        assertFalse(vm.uiState.value.busy)
    }

    // ---- item 2: the same PC again ----

    @Test
    fun theSameFingerprintIsAReRepairOfThatRowWithAllSevenKindsCarriedAndNoSecondRow() {
        val phone = Phone()
        phone.seed(pc(oldId, newPin, Fingerprint.format(newPin).lowercase().replace(" ", ""))) // the same bytes, another spelling
        pcName = "renamed-host" // a different name does not matter: the pin is the identity
        val vm = phone.pair(phone.form())
        assertEquals("one row", listOf(newId), phone.ids())
        assertEquals(newId, phone.active())
        phone.assertCarried(newId)
        phone.assertNothingOf(oldId)
        assertNull(credentialsFile.get("pc.$oldId"))
        assertNull("no dialog for the same PC", vm.uiState.value.replaceOffer)
    }

    @Test
    fun anExplicitPairAgainReplacesThatRowWhateverTheCertificateAndCarriesEverythingOver() {
        val phone = Phone()
        phone.seed(old) // another pin than the PC that answers: its certificate changed
        phone.pair(phone.form(replacing = oldId))
        assertEquals(listOf(newId), phone.ids())
        phone.assertCarried(newId)
        phone.assertNothingOf(oldId)
    }

    // ---- item 3: the same name with a new certificate ----

    private fun sameNameAsked(phone: Phone): PairViewModel {
        phone.seed(old, serverName = "little-boy")
        pcName = "little-boy"
        return phone.pair(phone.form())
    }

    @Test
    fun theSameNameWithANewCertificateAsksBeforeAnythingIsStored() {
        val phone = Phone()
        val vm = sameNameAsked(phone)
        val offer = vm.uiState.value.replaceOffer
        assertNotNull(offer)
        assertEquals("little-boy", offer!!.name)
        assertEquals("first 8 hex of each pin", Fingerprint.format(otherPin).take(9), offer.onPhone)
        assertEquals(Fingerprint.format(newPin).take(9), offer.thisPc)
        assertFalse("the form is not busy while the dialog waits", vm.uiState.value.busy)
        assertEquals(listOf(oldId), phone.ids())
        assertNull(credentialsFile.get("pc.$newId"))
        phone.assertCarried(oldId)
    }

    @Test
    fun replaceRePairsThatRowWithCarryOver() {
        val phone = Phone()
        val vm = sameNameAsked(phone)
        vm.onReplace()
        assertEquals(listOf(newId), phone.ids())
        phone.assertCarried(newId)
        phone.assertNothingOf(oldId)
        assertNull(vm.uiState.value.replaceOffer)
        assertEquals(true, vm.uiState.value.busy)
    }

    @Test
    fun addAsASeparatePcStoresItBesideTheOldOneWithNothingCarried() {
        val phone = Phone()
        val vm = sameNameAsked(phone)
        vm.onAddSeparately()
        assertEquals(listOf(newId, oldId), phone.ids())
        assertEquals(newId, phone.active())
        phone.assertCarried(oldId)
        assertEquals("", phone.drafts.get(newId, "s1"))
        assertNull(phone.names.of(newId).user)
        assertNull(vm.uiState.value.replaceOffer)
    }

    @Test
    fun cancelInTheDialogStoresNothingAndLeavesTheFormUsable() {
        val phone = Phone()
        val vm = sameNameAsked(phone)
        vm.onReplaceCancelled()
        assertEquals(listOf(oldId), phone.ids())
        assertEquals(oldId, phone.active())
        phone.assertCarried(oldId)
        assertNull(credentialsFile.get("pc.$newId"))
        assertNull(vm.uiState.value.replaceOffer)
        assertFalse(vm.uiState.value.busy)
        assertEquals(PairStep.Entry, vm.uiState.value.step)
        assertEquals("the code is spent", "", vm.uiState.value.code)
        // The form still works: the PC pairs again with a new code.
        pcName = "second-pc"
        phone.pair(vm)
        assertEquals(listOf(newId, oldId), phone.ids())
    }

    @Test
    fun backWhileTheDialogShowsStoresNothing() {
        val phone = Phone()
        val vm = sameNameAsked(phone)
        vm.cancel()
        assertNull(vm.uiState.value.replaceOffer)
        vm.onReplace() // a stale tap on a button of the closed dialog
        vm.onAddSeparately()
        assertEquals(listOf(oldId), phone.ids())
        assertNull(credentialsFile.get("pc.$newId"))
        phone.assertCarried(oldId)
    }

    @Test
    fun aReplyWithNoNameIsNeverAMatchByName() {
        val phone = Phone()
        phone.seed(old, serverName = "little-boy")
        pcName = null
        val vm = phone.pair(phone.form())
        assertNull(vm.uiState.value.replaceOffer)
        assertEquals(listOf(newId, oldId), phone.ids())
    }

    // ---- item 4: order and cancel at each step ----

    @Test
    fun aCancelBetweenTheCopyAndTheSaveLeavesTheOldDataIntactAndTheCopiesAreSweptAtTheNextStart() {
        val phone = Phone()
        phone.seed(old)
        lateinit var vm: PairViewModel
        vm = phone.form(replacing = oldId, savePairing = { paired, replacing, wanted ->
            var asked = 0
            phone.records.replace(replacing!!, paired) { if (++asked > 1) vm.cancel(); wanted() } // Back lands after the copies, before the commit
        })
        phone.pair(vm)
        assertEquals(listOf(oldId), phone.ids())
        phone.assertCarried(oldId)
        // The copies are there until the sweep: durable, under an id with no entry.
        assertEquals("work", settingsFile.get("profile.$newId"))
        assertEquals("half a thought", phone.drafts.get(newId, "s1"))
        assertTrue(pinsFile.map.keys.any { newId in it })
        assertTrue(historyLines().contains(historyLine(newId)))
        sweepAtStart()
        val next = Phone() // the next start reads the swept files
        next.assertNothingOf(newId)
        next.assertCarried(oldId)
        assertEquals(oldId, next.active())
    }

    @Test
    fun aKillAtTheCredentialCommitLeavesTheOldPcAndItsDataIntactAndTheCopiesAreSweptAtTheNextStart() {
        val phone = Phone()
        phone.seed(old)
        phone.file.killed = true // the process dies when the new entry would be written
        val vm = phone.pair(phone.form(replacing = oldId))
        assertEquals("a failed commit is a message, not a busy form", PairMessage.StoreFailed, vm.uiState.value.message)
        assertFalse(vm.uiState.value.busy)
        val restarted = Phone()
        assertEquals(listOf(oldId), restarted.ids())
        assertEquals(oldId, restarted.active())
        assertEquals("the copies wait for the sweep", "half a thought", restarted.drafts.get(newId, "s1"))
        sweepAtStart()
        val next = Phone()
        next.assertNothingOf(newId)
        next.assertCarried(oldId)
    }

    @Test
    fun theCopiesAreWrittenBeforeTheCredentialCommitAndTheOldDataIsDeletedAfterIt() {
        val phone = Phone()
        phone.seed(old)
        val seen = mutableListOf<String>()
        val vm = phone.form(replacing = oldId, savePairing = { paired, replacing, wanted ->
            val result = phone.records.replace(replacing!!, paired) {
                // Asked once before the copy and once inside the commit: at the second ask the copies exist and the old data too.
                seen += "copies=${settingsFile.get("profile.$newId") != null && phone.drafts.get(newId, "s1").isNotEmpty() && pinsFile.map.keys.any { newId in it }} old=${settingsFile.get("profile.$oldId") != null}"
                wanted()
            }
            seen += "after: old=${settingsFile.get("profile.$oldId") != null}"
            result
        })
        phone.pair(vm)
        assertEquals(listOf("copies=false old=true", "copies=true old=true", "after: old=false"), seen)
    }

    // ---- item 5: the save result ----

    @Test
    fun aRefusedCollisionEndsTheFormNotBusyWithAMessage() {
        val phone = Phone()
        // A stored PC has the id the new pairing brings, with another certificate (red-team m2).
        phone.seed(pc(newId, otherPin), serverName = "someone-else")
        pcName = "third-name"
        val vm = phone.pair(phone.form())
        assertFalse(vm.uiState.value.busy)
        assertEquals(PairMessage.Collision, vm.uiState.value.message)
        assertEquals(PairStep.Entry, vm.uiState.value.step)
        assertEquals(listOf(newId), phone.ids())
        assertEquals("the stored entry was not overwritten", Fingerprint.format(otherPin), phone.credentials.pcs.value.single().fingerprint)
    }

    @Test
    fun aSaveThatIsCancelledEndsTheFormNotBusy() {
        val phone = Phone()
        lateinit var vm: PairViewModel
        vm = phone.form(savePairing = { paired, _, wanted ->
            vm.cancel()
            phone.credentials.save(paired, commitIf = wanted)
        })
        phone.pair(vm)
        assertFalse(vm.uiState.value.busy)
        assertEquals(emptyList<String>(), phone.ids())
    }

    // ---- item 6: the cap ----

    private fun fillTo(phone: Phone, count: Int) {
        for (i in 1..count) {
            val id = "dev_cap${i}cap${i}cap$i"
            runBlocking { phone.credentials.save(pc(id, ByteArray(32) { (i + 10).toByte() })) }
        }
        assertEquals(count, phone.ids().size)
    }

    @Test
    fun withEightStoredAPairingThatWouldBeANinthIsRefusedAndTheFormIsNotBusy() {
        val phone = Phone()
        fillTo(phone, MAX_PCS)
        pcName = "ninth"
        val vm = phone.pair(phone.form())
        assertFalse(vm.uiState.value.busy)
        assertEquals(PairMessage.Full, vm.uiState.value.message)
        assertEquals(MAX_PCS, phone.ids().size)
        assertNull(credentialsFile.get("pc.$newId"))
    }

    @Test
    fun withEightStoredARePairOfOneOfThemIsNotRefused() {
        val phone = Phone()
        fillTo(phone, MAX_PCS - 1)
        phone.seed(old)
        assertEquals(MAX_PCS, phone.ids().size)
        phone.pair(phone.form(replacing = oldId))
        assertEquals(MAX_PCS, phone.ids().size)
        assertEquals(newId, phone.active())
        phone.assertCarried(newId)
    }

    @Test
    fun theSeventhAndEighthPcAreStored() {
        val phone = Phone()
        fillTo(phone, MAX_PCS - 1)
        phone.pair(phone.form())
        assertEquals(MAX_PCS, phone.ids().size)
    }

    // ---- item 7: the Keystore page's Pair again ----

    @Test
    fun theKeystorePagePairAgainKeepsTheUnreadablePcsDataAndCarriesItToTheNewPairing() {
        Phone().seed(old)
        val restarted = Phone(unavailable = true)
        assertEquals(CredentialState.Unavailable, restarted.credentials.state.value)
        assertEquals("the pointer still names the PC", oldId, restarted.credentials.pointer.value)
        restarted.pair(restarted.form(replacing = restarted.credentials.pointer.value))
        assertEquals(listOf(newId), restarted.ids())
        restarted.assertCarried(newId)
        restarted.assertNothingOf(oldId)
    }

    @Test
    fun backFromTheKeystorePagePairAgainChangesNothing() {
        Phone().seed(old)
        val restarted = Phone(unavailable = true)
        slow = CompletableDeferred()
        val vm = restarted.pair(restarted.form(replacing = oldId))
        vm.cancel()
        slow!!.complete(Unit)
        assertEquals(listOf(oldId), restarted.ids())
        assertEquals(oldId, restarted.credentials.pointer.value)
        restarted.assertCarried(oldId)
    }

    /** The MP3 start sweep, as the container runs it before anything reads. */
    private fun sweepAtStart() {
        val phone = Phone()
        PcDataMigration(credentialsFile, settingsFile, pinsFile, phone.drafts, phone.log, phone.alerts, phone.homeModes).run()
    }
}
