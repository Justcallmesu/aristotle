package io.github.justcallmesu.aristotle.ui.pair

import io.github.justcallmesu.aristotle.data.AesGcmTokenCipher
import io.github.justcallmesu.aristotle.data.CertificateSource
import io.github.justcallmesu.aristotle.data.ConnectionLog
import io.github.justcallmesu.aristotle.data.CredentialCodec
import io.github.justcallmesu.aristotle.data.CredentialState
import io.github.justcallmesu.aristotle.data.CredentialStore
import io.github.justcallmesu.aristotle.data.DeviceToken
import io.github.justcallmesu.aristotle.data.Fingerprint
import io.github.justcallmesu.aristotle.data.HomeMode
import io.github.justcallmesu.aristotle.data.HomeModes
import io.github.justcallmesu.aristotle.data.KeyValueStore
import io.github.justcallmesu.aristotle.data.MemoryStore
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.PairResult
import io.github.justcallmesu.aristotle.data.PairingApi
import io.github.justcallmesu.aristotle.data.PcCredentials
import io.github.justcallmesu.aristotle.data.PcNames
import io.github.justcallmesu.aristotle.data.PcRecords
import io.github.justcallmesu.aristotle.data.ProbeResult
import io.github.justcallmesu.aristotle.data.ProfileSelection
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.SessionPins
import io.github.justcallmesu.aristotle.data.StoredPairMatcher
import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.data.softwareKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP6b: an explicit re-pair answered by another stored PC is refused (P21), namesakes get no Replace (P22), and the work after
 * a re-pair's commit survives the pair form's scope being cancelled by that commit (MP5 review MINOR 3). Real
 * [PairViewModel], [CredentialStore], [PcRecords] and [StoredPairMatcher] over memory files, as [AddPcTest] builds them.
 */
class Mp6bPairTest {
    private val lan = ServerEndpoint("192.168.1.23", 8760, Network.Lan)
    private val key = softwareKey()
    private var now = 1_000L

    private val credentialsFile = MemoryStore()
    private val settingsFile = MemoryStore()
    private val pinsFile = MemoryStore()
    private val draftsFile = MemoryStore()
    private val historyFile = MemoryStore()

    private val newPin = ByteArray(32) { 1 }
    private val pinA = ByteArray(32) { 2 }
    private val pinB = ByteArray(32) { 3 }
    private val pinC = ByteArray(32) { 4 }
    private val newId = "dev_new000000000"
    private val idA = "dev_aaaa00000000"
    private val idB = "dev_bbbb00000000"
    private var pcName: String? = "little-boy"
    private val pairing = PairingApi { _, _, _, _ -> PairResult.Paired(newId, DeviceToken("new-token"), listOf(lan), pcName) }
    private val probe = CertificateSource { ProbeResult.Certificate(newPin) }

    /** Runs [onCommit] right after the credential commit is written: the route change that clears the pair form's scope. */
    private class CommitHook(private val inner: KeyValueStore) : KeyValueStore by inner {
        var onCommit: (() -> Unit)? = null
        override fun edit(changes: Map<String, String?>, durable: Boolean) {
            inner.edit(changes, durable)
            if (changes.keys.any { it.startsWith("pc.") }) onCommit?.invoke()
        }
    }

    private inner class Phone {
        val file = CommitHook(credentialsFile)
        private val cipher = AesGcmTokenCipher(encryptKey = { key }, decryptKey = { key })
        val credentials = CredentialStore(file, CredentialCodec(cipher), io = Dispatchers.Unconfined, clock = { now++ })
        val names = PcNames(settingsFile) { id -> credentials.pcs.value.any { it.pcId == id } }
        val homeModes = HomeModes(settingsFile)
        val selection = ProfileSelection(settingsFile)
        val pins = SessionPins(pinsFile)
        val drafts = ChatDrafts(draftsFile)
        val log = ConnectionLog(historyFile, CoroutineScope(SupervisorJob()), clock = { 1_000_000L }, io = Dispatchers.Unconfined)

        /** The app's scope for what follows the commit: a scope of its own, never the form's. */
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val records = PcRecords(
            credentials, selection, pins, drafts,
            io = Dispatchers.Unconfined,
            clearHistory = { log.clear(it) },
            copyHistory = { from, to -> log.copy(from, to) },
            names = names,
            homeModes = homeModes,
            settings = settingsFile,
            tail = appScope,
        )

        init {
            runBlocking { credentials.load() }
        }

        fun form(scope: CoroutineScope, replacing: String? = null): PairViewModel = PairViewModel(
            credentials, pairing, probe, "POCO X5 Pro 5G", scope,
            savePairing = { paired, old, wanted ->
                if (old == null) credentials.save(paired, commitIf = wanted) else records.replace(old, paired, wanted)
            },
            replacing = replacing,
            matcher = StoredPairMatcher({ credentials.pcs.value }, names),
            recordName = names::recordServer,
            labelOf = { id -> names.of(id).server ?: id },
        )

        fun pair(vm: PairViewModel): PairViewModel {
            vm.onAddressChange("192.168.1.23")
            vm.onCodeChange("k7q2m9xd")
            vm.onContinue()
            vm.onFingerprintMatches()
            return vm
        }

        fun seed(pc: PcCredentials, serverName: String) {
            runBlocking { credentials.save(pc) }
            names.recordServer(pc.pcId, serverName)
            settingsFile.put("profile.${pc.pcId}", "work")
            homeModes.set(pc.pcId, HomeMode.Stocks)
            drafts.put(pc.pcId, "s1", "draft of ${pc.pcId}")
            historyFile.put("entries", (historyFile.get("entries")?.plus("\n") ?: "") + historyLine(pc.pcId))
        }

        fun ids(): List<String> = credentials.pcs.value.map { it.pcId }
        fun active(): String? = (credentials.state.value as? CredentialState.Paired)?.credentials?.pcId
        fun hasData(id: String): Boolean = settingsFile.get("profile.$id") != null || drafts.get(id, "s1").isNotEmpty() || historyLines().contains(historyLine(id))
    }

    private fun historyLine(pc: String) = "{\"at\":999000,\"kind\":\"CantScan\",\"pc\":\"$pc\"}"
    private fun historyLines(): List<String> = historyFile.get("entries").orEmpty().lines().filter { it.isNotEmpty() }
    private fun pc(id: String, pin: ByteArray) =
        PcCredentials(pcId = id, deviceId = id, addresses = listOf(lan), fingerprint = Fingerprint.format(pin), token = DeviceToken("token-$id"), lastGood = lan)

    private fun live() = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    // ---- P21 ----

    @Test
    fun anExplicitPairAgainOfAAnsweredByAnotherStoredPcIsRefusedAndNothingChanges() {
        val phone = Phone()
        phone.seed(pc(idA, pinA), "desk-a")
        phone.seed(pc(idB, newPin), "desk-b") // B is the PC that answers: its pin is the one the probe returns
        val before = credentialsFile.map.toMap()
        val vm = phone.pair(phone.form(live(), replacing = idA))
        assertEquals(PairMessage.WrongPc(thisName = "desk-b", expectedName = "desk-a"), vm.uiState.value.message)
        assertFalse("not busy: the form is usable", vm.uiState.value.busy)
        assertEquals("both rows stay, no third", setOf(idA, idB), phone.ids().toSet())
        assertEquals("nothing was written to the credentials", before, credentialsFile.map.toMap())
        assertTrue("A's data intact", phone.hasData(idA))
        assertTrue("B's data intact", phone.hasData(idB))
        assertEquals("A's draft stays on A", "draft of $idA", phone.drafts.get(idA, "s1"))
        assertEquals("", phone.drafts.get(newId, "s1"))
        assertNull(phone.names.of(newId).server)
        assertEquals("MPF item 13: the spent code is cleared, a retry starts with an empty field", "", vm.uiState.value.code)
    }

    @Test
    fun anExplicitPairAgainAnsweredByItsOwnPinIsStillARePairOfThatRow() {
        val phone = Phone()
        phone.seed(pc(idA, newPin), "desk-a")
        phone.seed(pc(idB, pinB), "desk-b")
        val vm = phone.pair(phone.form(live(), replacing = idA))
        assertNull(vm.uiState.value.message)
        assertEquals(setOf(newId, idB), phone.ids().toSet())
        assertEquals("A's draft moved to the new id", "draft of $idA", phone.drafts.get(newId, "s1"))
        assertFalse(phone.hasData(idA))
        assertTrue("B untouched", phone.hasData(idB))
    }

    @Test
    fun anExplicitPairAgainAnsweredByAnUnknownCertificateIsStillARePairOfThatRow() {
        val phone = Phone()
        phone.seed(pc(idA, pinA), "desk-a")
        phone.seed(pc(idB, pinB), "desk-b")
        val vm = phone.pair(phone.form(live(), replacing = idA)) // the PC that answers has newPin: stored by neither
        assertNull(vm.uiState.value.message)
        assertEquals(setOf(newId, idB), phone.ids().toSet())
        assertEquals("draft of $idA", phone.drafts.get(newId, "s1"))
    }

    // ---- P22 ----

    private fun twoDesks(phone: Phone) {
        phone.seed(pc(idA, pinA), "desk")
        phone.seed(pc(idB, pinB), "desk")
        pcName = "desk"
    }

    @Test
    fun withTwoNamesakesTheOfferHasNoReplaceAndReplaceStoresNothing() {
        val phone = Phone()
        twoDesks(phone)
        val vm = phone.pair(phone.form(live()))
        val offer = vm.uiState.value.replaceOffer
        assertNotNull(offer)
        assertTrue("several namesakes: Replace is not offered", offer!!.several)
        assertEquals("desk", offer.name)
        vm.onReplace() // even a stale tap does nothing
        assertEquals(setOf(idA, idB), phone.ids().toSet())
        assertNotNull("the dialog is still open", vm.uiState.value.replaceOffer)
        assertTrue(phone.hasData(idA) && phone.hasData(idB))
    }

    @Test
    fun withTwoNamesakesAddAsASeparatePcKeepsBoth() {
        val phone = Phone()
        twoDesks(phone)
        val vm = phone.pair(phone.form(live()))
        vm.onAddSeparately()
        assertEquals(setOf(idA, idB, newId), phone.ids().toSet())
        assertEquals(newId, phone.active())
        assertTrue(phone.hasData(idA) && phone.hasData(idB))
    }

    @Test
    fun withOneNamesakeReplaceIsStillOffered() {
        val phone = Phone()
        phone.seed(pc(idA, pinA), "desk")
        pcName = "desk"
        val vm = phone.pair(phone.form(live()))
        assertFalse(vm.uiState.value.replaceOffer!!.several)
        vm.onReplace()
        assertEquals(setOf(newId), phone.ids().toSet())
    }

    // ---- MINOR 3 ----

    @Test
    fun theCleanupAfterARePairCommitSurvivesTheFormsScopeBeingCancelledByTheCommit() {
        val phone = Phone()
        phone.seed(pc(idA, pinA), "desk-a")
        val formScope = live()
        phone.file.onCommit = { formScope.cancel() } // the commit makes the new PC active: the route changes, the form's scope goes
        pcName = "desk-new"
        phone.pair(phone.form(formScope, replacing = idA))
        assertEquals(newId, phone.active())
        assertEquals("the old row is gone", listOf(newId), phone.ids())
        assertFalse("the old PC's settings, draft and history were deleted", phone.hasData(idA))
        assertEquals("the carried draft is on the new id", "draft of $idA", phone.drafts.get(newId, "s1"))
        assertEquals("the PC's name was recorded", "desk-new", phone.names.of(newId).server)
    }

    @Test
    fun theNameOfAPlainAddedPcIsRecordedEvenWhenTheCommitClearsTheFormsScope() {
        val phone = Phone()
        phone.seed(pc(idA, pinA), "desk-a")
        val formScope = live()
        phone.file.onCommit = { formScope.cancel() }
        pcName = "desk-new"
        phone.pair(phone.form(formScope))
        assertEquals(newId, phone.active())
        assertEquals("desk-new", phone.names.of(newId).server)
        assertTrue("the other PC is untouched", phone.hasData(idA))
    }
}
