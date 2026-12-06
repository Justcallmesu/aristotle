package io.github.justcallmesu.aristotle.data

import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** MP3: Unpair and a revoke end one PC's drafts and history, not every PC's. */
class PcRecordsPerPcTest {
    private val key = softwareKey()
    private val codec = CredentialCodec(AesGcmTokenCipher { key })
    private val lan = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private fun pc(id: String, fp: String) = PcCredentials(id, id, listOf(lan), fp, DeviceToken("token-$id"))
    private val a = pc("dev_aaaaaaaaaaaa", "7E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA7")
    private val b = pc("dev_bbbbbbbbbbbb", "1E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA1")

    private val credentials = CredentialStore(MemoryStore(), codec, io = Dispatchers.Unconfined)
    private val draftsStore = MemoryStore()
    private val drafts = ChatDrafts(draftsStore)
    private val cleared = mutableListOf<String>()
    private val copied = mutableListOf<Pair<String, String>>()
    private val records = PcRecords(
        credentials,
        ProfileSelection(MemoryStore()),
        SessionPins(MemoryStore()),
        drafts,
        io = Dispatchers.Unconfined,
        clearHistory = { cleared += it },
        copyHistory = { from, to -> copied += from to to },
    )

    @Test
    fun unpairOfThePcInUseKeepsTheOtherPcsDraftsAndClearsOnlyItsHistory() {
        runBlocking {
            credentials.save(a)
            credentials.save(b) // B is active
        }
        drafts.put(a.pcId, "s1", "for A")
        drafts.put(b.pcId, "s1", "for B")
        runBlocking { records.unpair(b.pcId) }
        assertEquals("for A", drafts.get(a.pcId, "s1"))
        assertEquals("", drafts.get(b.pcId, "s1"))
        assertEquals(setOf(b.pcId), cleared.toSet())
    }

    @Test
    fun aRePairCopiesDraftsAndHistoryToTheNewIdThenEndsTheOldOnes() {
        runBlocking { credentials.save(a) }
        drafts.put(a.pcId, "s1", "for A")
        assertEquals(SaveResult.Saved, runBlocking { records.replace(a.pcId, b) })
        assertEquals("for A", drafts.get(b.pcId, "s1"))
        assertEquals("", drafts.get(a.pcId, "s1"))
        assertEquals(listOf(a.pcId to b.pcId), copied)
        assertEquals(listOf(a.pcId), cleared)
    }

    @Test
    fun aRePairThatIsNotWantedKeepsTheOldDraftsAndClearsNothing() {
        runBlocking { credentials.save(a) }
        drafts.put(a.pcId, "s1", "for A")
        assertEquals(SaveResult.Cancelled, runBlocking { records.replace(a.pcId, b) { false } })
        assertEquals("for A", drafts.get(a.pcId, "s1"))
        assertEquals(emptyList<String>(), cleared)
    }

    @Test
    fun aRevokeClearsTheHistoryOfTheRevokedPcAlone() {
        runBlocking {
            credentials.save(a)
            credentials.save(b)
            PcForget(credentials, clearLogs = { cleared += it.orEmpty() }).revoked(a.pcId)
        }
        assertEquals(listOf(a.pcId), cleared)
    }

    @Test
    fun forgettingTheActivePcClearsTheHistoryOfThatPc() {
        runBlocking {
            credentials.save(a)
            credentials.save(b)
            PcForget(credentials, clearLogs = { cleared += it.orEmpty() }).active()
        }
        assertEquals(listOf(b.pcId), cleared)
    }
}
