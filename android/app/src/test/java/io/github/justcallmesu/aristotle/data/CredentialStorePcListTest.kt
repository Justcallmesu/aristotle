package io.github.justcallmesu.aristotle.data

import java.security.KeyStoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** MP2: the credential store holds a PC list; list, activate, remove, last used. */
class CredentialStorePcListTest {
    private val key = softwareKey()
    private var decryptFailure: Exception? = null
    private val codec = CredentialCodec(AesGcmTokenCipher({ key }, { decryptFailure?.let { throw it }; key }))
    private var clockNow = 1_000L

    private val lan = ServerEndpoint("192.168.1.23", 8760, Network.Lan)
    private val lan2 = ServerEndpoint("192.168.1.45", 8760, Network.Lan)
    private val tailnet = ServerEndpoint("100.101.102.103", 8760, Network.Tailscale)
    private val fpA = "7E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA7"
    private val fpB = "1111 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA7"

    private fun pc(id: String, fingerprint: String = fpA, vararg addresses: ServerEndpoint = arrayOf(lan, tailnet)) = PcCredentials(
        pcId = id,
        deviceId = id,
        addresses = addresses.toList(),
        fingerprint = fingerprint,
        token = DeviceToken("token-$id"),
        typed = addresses.first(),
    )

    private val a = pc("dev_aaaaaaaaaaaa")
    private val b = pc("dev_bbbbbbbbbbbb", fpB, lan2)
    private val c = pc("dev_cccccccccccc")

    private fun store(storage: KeyValueStore, codec: CredentialCodec = this.codec) =
        CredentialStore(storage, codec, io = Dispatchers.Unconfined, clock = { clockNow })

    private fun tick() {
        clockNow += 1_000
    }

    /** Counts how each write reaches the file: [edits] are single commits, [singles] are separate put/remove commits. */
    private class RecordingStore(private val inner: MemoryStore = MemoryStore()) : KeyValueStore {
        val edits = mutableListOf<Map<String, String?>>()
        var singles = 0
        val map get() = inner.map
        override fun get(key: String) = inner.get(key)
        override fun keys() = inner.keys()
        override fun put(key: String, value: String) {
            singles++
            inner.put(key, value)
        }
        override fun remove(key: String) {
            singles++
            inner.remove(key)
        }
        override fun edit(changes: Map<String, String?>, durable: Boolean) {
            edits += changes
            inner.edit(changes, durable)
        }
    }

    @Test
    fun pcsListsTwoSavedPcsFromClearTextWithoutTheKeystore() = runBlocking {
        decryptFailure = KeyStoreException("decrypt must not be called")
        val store = store(MemoryStore())
        store.save(a)
        tick()
        store.save(b)
        val listed = store.pcs.value
        assertEquals(listOf(b.pcId, a.pcId), listed.map { it.pcId }) // most recently used first
        assertEquals(listOf(fpB, fpA), listed.map { it.fingerprint })
        assertEquals(listOf(lan2.baseUrl, lan.baseUrl), listed.map { it.displayAddress })
        assertEquals(listOf(listOf(lan2), listOf(lan, tailnet)), listed.map { it.addresses })
        assertEquals(listOf(2_000L, 1_000L), listed.map { it.lastUsedAt })
    }

    @Test
    fun pcsFollowsRememberAndRemoveAndLoad() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        assertEquals(emptyList<StoredPcInfo>(), store.pcs.value)
        store.save(a)
        store.remember(a.pcId, listOf(tailnet), tailnet, null)
        assertEquals(listOf(tailnet, lan), store.pcs.value.single().addresses) // the remembered address now leads
        store.remove(a.pcId)
        assertEquals(emptyList<StoredPcInfo>(), store.pcs.value)
        store.save(a)
        val reloaded = store(storage)
        reloaded.load()
        assertEquals(listOf(a.pcId), reloaded.pcs.value.map { it.pcId })
    }

    @Test
    fun activateSwitchesTheActivePcAndStampsLastUsed() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        tick()
        store.save(b)
        tick()
        assertEquals(ActivateResult.Activated, store.activate(a.pcId))
        assertEquals(CredentialState.Paired(a), store.state.value)
        assertEquals(a.pcId, storage.map["active_pc"])
        assertEquals("3000", storage.map["used.${a.pcId}"])
        assertEquals(a.pcId, store.pcs.value.first().pcId)
        val reloaded = store(storage)
        reloaded.load()
        assertEquals(CredentialState.Paired(a), reloaded.state.value)
    }

    @Test
    fun activateWhileTheKeystoreIsUnavailableChangesNothing() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        store.save(b)
        val before = storage.map.toMap()
        decryptFailure = KeyStoreException("busy")
        assertEquals(ActivateResult.Unavailable, store.activate(a.pcId))
        assertEquals(before, storage.map)
        assertEquals(CredentialState.Paired(b), store.state.value)
    }

    @Test
    fun activateAnUnreadableEntryRemovesOnlyThatEntry() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        store.save(b)
        storage.map["pc.${a.pcId}"] = "{not json"
        assertEquals(ActivateResult.Unreadable, store.activate(a.pcId))
        assertEquals(setOf("pc.${b.pcId}", "used.${b.pcId}", "active_pc"), storage.map.keys)
        assertEquals(b.pcId, storage.map["active_pc"])
        assertEquals(CredentialState.Paired(b), store.state.value)
        assertEquals(listOf(b.pcId), store.pcs.value.map { it.pcId })
    }

    @Test
    fun activateAnUnknownPcIsMissing() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        val before = storage.map.toMap()
        assertEquals(ActivateResult.Missing, store.activate("dev_nope"))
        assertEquals(before, storage.map)
        assertEquals(CredentialState.Paired(a), store.state.value)
    }

    @Test
    fun removingAnInactivePcKeepsThePointer() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        store.save(b)
        store.remove(a.pcId)
        assertEquals(b.pcId, storage.map["active_pc"])
        assertEquals(setOf("pc.${b.pcId}", "used.${b.pcId}", "active_pc"), storage.map.keys)
        assertEquals(CredentialState.Paired(b), store.state.value)
        assertEquals(listOf(b.pcId), store.pcs.value.map { it.pcId })
    }

    @Test
    fun removingTheActivePcMovesToTheMostRecentlyUsedRemaining() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        tick()
        store.save(c)
        tick()
        store.save(b)
        tick()
        store.activate(a.pcId)
        tick()
        store.activate(c.pcId)
        tick()
        store.activate(b.pcId)
        // recency: b (newest), c, a
        store.remove(b.pcId)
        assertEquals(c.pcId, storage.map["active_pc"])
        assertEquals(CredentialState.Paired(c), store.state.value)
        assertFalse(storage.map.containsKey("pc.${b.pcId}"))
        assertFalse(storage.map.containsKey("used.${b.pcId}"))
        assertEquals(setOf(c.pcId, a.pcId), store.pcs.value.map { it.pcId }.toSet())
    }

    @Test
    fun removingTheLastPcLeavesUnpairedAndNoPointer() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        store.remove(a.pcId)
        assertEquals(CredentialState.Unpaired, store.state.value)
        assertEquals(emptyMap<String, String>(), storage.map)
        assertEquals(emptyList<StoredPcInfo>(), store.pcs.value)
    }

    @Test
    fun anEmptyPointerWithEntriesLoadsTheMostRecentlyUsed() = runBlocking {
        val storage = MemoryStore()
        val writer = store(storage)
        writer.save(a)
        tick()
        writer.save(b)
        storage.map.remove("active_pc")
        storage.map["used.${a.pcId}"] = "9000"
        val reader = store(storage)
        reader.load()
        assertEquals(CredentialState.Paired(a), reader.state.value)
        assertEquals(a.pcId, storage.map["active_pc"])
    }

    @Test
    fun anEmptyPointerWithoutUsedKeysLoadsTheFirstByPcId() = runBlocking {
        val storage = MemoryStore()
        val writer = store(storage)
        writer.save(b)
        writer.save(a)
        storage.map.remove("active_pc")
        storage.map.remove("used.${a.pcId}")
        storage.map.remove("used.${b.pcId}")
        val reader = store(storage)
        reader.load()
        assertEquals(CredentialState.Paired(a), reader.state.value)
        assertEquals(a.pcId, storage.map["active_pc"])
    }

    @Test
    fun saveRefusesAnIdCollisionWithADifferentFingerprint() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        val before = storage.map.toMap()
        val state = store.state.value
        assertEquals(SaveResult.Refused(SaveRefusal.Collision), store.save(a.copy(fingerprint = fpB, token = DeviceToken("other"))))
        assertEquals(before, storage.map)
        assertEquals(state, store.state.value)
        // The same fingerprint overwrites, as today.
        val renewed = a.copy(token = DeviceToken("renewed"))
        assertEquals(SaveResult.Saved, store.save(renewed))
        assertEquals(CredentialState.Paired(renewed), store.state.value)
        // A re-pair that names the entry it replaces is not refused.
        assertEquals(SaveResult.Saved, store.save(a.copy(fingerprint = fpB), replacing = a.pcId))
    }

    @Test
    fun aRePairWhoseNewIdMatchesAThirdPcWithAnotherPinIsRefused() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        store.save(b)
        store.save(c)
        val before = storage.map.toMap()
        val state = store.state.value
        val clash = a.copy(pcId = c.pcId, fingerprint = fpB, token = DeviceToken("other"))
        assertEquals(SaveResult.Refused(SaveRefusal.Collision), store.save(clash, replacing = a.pcId))
        assertEquals(before, storage.map)
        assertEquals(state, store.state.value)
        // The same pin as the third PC is not a collision: it overwrites that entry and removes the replaced one.
        assertEquals(SaveResult.Saved, store.save(a.copy(pcId = c.pcId, token = DeviceToken("again")), replacing = a.pcId))
        assertFalse(storage.map.containsKey("pc.${a.pcId}"))
    }

    @Test
    fun removingTheActivePcWhenTheNextKeystoreIsUnavailablePointsAtItAndLoadRetries() = runBlocking {
        val storage = MemoryStore()
        val store = store(storage)
        store.save(a)
        tick()
        store.save(b)
        decryptFailure = KeyStoreException("busy")
        store.remove(b.pcId)
        assertEquals(CredentialState.Unavailable, store.state.value)
        assertEquals(a.pcId, storage.map["active_pc"])
        assertEquals(setOf("pc.${a.pcId}", "used.${a.pcId}", "active_pc"), storage.map.keys)
        decryptFailure = null
        val reader = store(storage)
        reader.load()
        assertEquals(CredentialState.Paired(a), reader.state.value)
        store.load()
        assertEquals(CredentialState.Paired(a), store.state.value)
    }

    @Test
    fun loadWithAMissingPointerEntryFallsBackToTheMostRecentlyUsedInOneCommit() = runBlocking {
        val storage = RecordingStore()
        val writer = store(storage)
        writer.save(a)
        tick()
        writer.save(b)
        tick()
        writer.save(c)
        storage.map.remove("pc.${c.pcId}") // the pointer still names c
        storage.map["used.${c.pcId}"] = "9999"
        val reader = store(storage)
        val edits = storage.edits.size
        reader.load()
        assertEquals(CredentialState.Paired(b), reader.state.value)
        assertEquals(edits + 1, storage.edits.size)
        assertEquals(0, storage.singles)
        assertEquals(b.pcId, storage.map["active_pc"])
        assertFalse(storage.map.containsKey("used.${c.pcId}"))
        assertEquals(listOf(b.pcId, a.pcId), reader.pcs.value.map { it.pcId })
    }

    @Test
    fun loadWithAnUnreadablePointerEntryRemovesItAndFallsBackInOneCommit() = runBlocking {
        val storage = RecordingStore()
        val writer = store(storage)
        writer.save(a)
        tick()
        writer.save(b)
        storage.map["pc.${b.pcId}"] = "{not json" // b is the pointer
        val reader = store(storage)
        val edits = storage.edits.size
        val wiped = reader.load()
        assertTrue(wiped)
        assertEquals(CredentialState.Paired(a), reader.state.value)
        assertEquals(edits + 1, storage.edits.size)
        assertEquals(0, storage.singles)
        assertEquals(setOf("pc.${a.pcId}", "used.${a.pcId}", "active_pc"), storage.map.keys)
        assertEquals(a.pcId, storage.map["active_pc"])
    }

    @Test
    fun deadEntriesMetWhileLoadingAndRemovingAreRemoved() = runBlocking {
        // load: the pointer is empty, the newest entry is dead, the next reads.
        val storage = MemoryStore()
        val writer = store(storage)
        writer.save(a)
        tick()
        writer.save(c)
        tick()
        writer.save(b)
        storage.map.remove("active_pc")
        storage.map["pc.${b.pcId}"] = "{not json"
        val reader = store(storage)
        assertTrue(reader.load())
        assertEquals(CredentialState.Paired(c), reader.state.value)
        assertFalse(storage.map.containsKey("pc.${b.pcId}"))
        assertFalse(storage.map.containsKey("used.${b.pcId}"))
        // remove: the active one goes, the next by recency is dead, the one after reads.
        storage.map["pc.${a.pcId}"] = "{not json"
        storage.map["used.${a.pcId}"] = "50000" // a is newer than c
        clockNow = 100_000
        writer.save(b)
        reader.activate(b.pcId)
        reader.remove(b.pcId)
        assertEquals(CredentialState.Paired(c), reader.state.value)
        assertEquals(setOf("pc.${c.pcId}", "used.${c.pcId}", "active_pc"), storage.map.keys)
    }

    @Test
    fun forgetAddressRefreshesPcs() = runBlocking {
        val store = store(MemoryStore())
        store.save(a)
        assertEquals(listOf(lan, tailnet), store.pcs.value.single().addresses)
        assertTrue(store.forgetAddress(a.pcId, tailnet))
        assertEquals(listOf(lan), store.pcs.value.single().addresses)
    }

    @Test
    fun eachOperationEndsInOneCommit() = runBlocking {
        val storage = RecordingStore()
        val store = store(storage)
        var edits = 0
        fun oneCommit(what: String) {
            assertEquals("$what: one commit", edits + 1, storage.edits.size)
            assertEquals("$what: no separate put/remove", 0, storage.singles)
            edits = storage.edits.size
        }
        store.save(a)
        oneCommit("save a")
        store.save(b)
        oneCommit("save b")
        store.activate(a.pcId)
        oneCommit("activate")
        store.remove(a.pcId)
        oneCommit("remove active")
        store.save(a, replacing = b.pcId)
        oneCommit("save replacing")
        storage.map["pc.${b.pcId}"] = "{bad"
        store.save(b.copy(), commitIf = { true }) // b is unreadable and has no usable pin: it is overwritten
        oneCommit("save over an unreadable entry")
        store.remove(b.pcId)
        oneCommit("remove inactive")
        // Entry, used key and pointer travel together.
        store.save(c)
        assertEquals(setOf("pc.${c.pcId}", "used.${c.pcId}", "active_pc"), storage.edits.last().keys)
    }
}
