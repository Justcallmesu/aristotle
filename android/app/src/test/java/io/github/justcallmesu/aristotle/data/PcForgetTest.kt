package io.github.justcallmesu.aristotle.data

import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP2b (red-team B1): a revoke removes exactly the PC whose session was refused, whichever PC is active by the time the
 * forget runs. Real [CredentialStore] (software key) and, for the race, a real [LinkManager] over scripted sockets.
 */
class PcForgetTest {
    private val key = softwareKey()
    private val codec = CredentialCodec(AesGcmTokenCipher { key })
    private val lanA = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val lanB = ServerEndpoint("192.168.1.77", 8760, Network.Lan)
    private val pcA = PcCredentials(
        pcId = "dev_aaaaaaaaaaaa",
        deviceId = "dev_aaaaaaaaaaaa",
        addresses = listOf(lanA),
        fingerprint = "7E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA7",
        token = DeviceToken("token-a"),
    )
    private val pcB = PcCredentials(
        pcId = "dev_bbbbbbbbbbbb",
        deviceId = "dev_bbbbbbbbbbbb",
        addresses = listOf(lanB),
        fingerprint = "1E54 D87B 19C0 A4F2 5B3E 0D96 C1A8 72FE 3E09 B6D4 8A15 F0C3 62D9 4E7A BCA7 EAA1",
        token = DeviceToken("token-b"),
    )
    private var now = 1_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun stop() = scope.cancel()

    private fun store(storage: KeyValueStore = MemoryStore()) =
        CredentialStore(storage, codec, io = Dispatchers.Unconfined, clock = { now++ })

    /** B saved first, then A: both stored, A active (and the more recently used). */
    private fun twoPcs(): CredentialStore = store().also {
        runBlocking {
            it.load()
            it.save(pcB)
            it.save(pcA)
        }
        assertEquals(CredentialState.Paired(pcA), it.state.value)
    }

    private fun CredentialStore.ids(): List<String> = pcs.value.map { it.pcId }.sorted()

    @Test
    fun aRevokeHandledAfterTheUserSwitchedRemovesTheRevokedPcNotTheActiveOne() {
        val credentials = twoPcs()
        val switched = AtomicBoolean(false)
        // The switch lands inside the forget's window: after Revoked(A) was published, before A's entry goes.
        val forget = PcForget(credentials, clearLogs = { if (switched.compareAndSet(false, true)) credentials.activate(pcB.pcId) })
        val link = LinkManager(scope, credentials.state, RefusingA(), StillNetwork(), memory = LinkMemory { _, _, _, _ -> })
        link.start()
        scope.launch { PcForget.revokes(link.state).collect { forget.revoked(it) } }

        runBlocking {
            withTimeout(5_000) { credentials.pcs.first { list -> list.none { it.pcId == pcA.pcId } } }
            val online = withTimeout(5_000) { link.state.first { it is LinkState.Online } } as LinkState.Online
            assertEquals("the link runs on B", pcB.pcId, online.pcId)
        }
        assertTrue("the switch happened inside the forget", switched.get())
        assertEquals("A removed, B kept", listOf(pcB.pcId), credentials.ids())
        assertEquals("B still active", CredentialState.Paired(pcB), credentials.state.value)
    }

    @Test
    fun aRevokeHandledAfterTheSwitchRemovesOnlyTheRevokedPc() = runBlocking {
        val credentials = twoPcs()
        assertEquals(ActivateResult.Activated, credentials.activate(pcB.pcId))
        PcForget(credentials, clearLogs = {}).revoked(pcA.pcId)
        assertEquals(listOf(pcB.pcId), credentials.ids())
        assertEquals(CredentialState.Paired(pcB), credentials.state.value)
    }

    @Test
    fun aRevokeHandledBeforeTheSwitchLeavesTheOtherPcToSwitchTo() = runBlocking {
        val credentials = twoPcs()
        PcForget(credentials, clearLogs = {}).revoked(pcA.pcId)
        assertEquals(listOf(pcB.pcId), credentials.ids())
        assertEquals(ActivateResult.Activated, credentials.activate(pcB.pcId))
        assertEquals(CredentialState.Paired(pcB), credentials.state.value)
    }

    @Test
    fun withOnePcARevokeEndsAsTheActiveForgetDoesUnpairedAndNothingStored() = runBlocking {
        val revokedStorage = MemoryStore()
        val revoked = store(revokedStorage).also { it.load(); it.save(pcA) }
        val cleared = mutableListOf<String>()
        PcForget(revoked, clearLogs = { cleared += "logs" }).revoked(pcA.pcId)

        val pairAgainStorage = MemoryStore()
        val pairAgain = store(pairAgainStorage).also { it.load(); it.save(pcA) }
        PcForget(pairAgain, clearLogs = {}).active()

        assertEquals(CredentialState.Unpaired, revoked.state.value)
        assertEquals(emptyMap<String, String>(), revokedStorage.map)
        assertEquals(pairAgain.state.value, revoked.state.value)
        assertEquals(pairAgainStorage.map, revokedStorage.map)
        assertEquals("the history and debug log are cleared, as before", listOf("logs"), cleared)
    }

    @Test
    fun theRevokesAreTheRevokedStatesOwnPcs() = runBlocking {
        val states: Flow<LinkState> = flowOf(
            LinkState.Online(pcA.pcId, lanA, 1),
            LinkState.Revoked(pcA.pcId),
            LinkState.Connecting,
            LinkState.Online(pcB.pcId, lanB, 2),
            LinkState.Revoked(pcB.pcId),
            LinkState.Idle,
        )
        assertEquals(listOf(pcA.pcId, pcB.pcId), PcForget.revokes(states).toList())
    }

    /** A's server refuses the token (HTTP 401 on the upgrade); B's answers with `gateway.ready`. */
    private inner class RefusingA : LinkDialer {
        override fun openRelay(pc: PcCredentials, endpoint: ServerEndpoint): RelayChannel =
            if (pc.pcId == pcA.pcId) Scripted(RelayEvent.Failed(401, ConnectionProblem.Unreachable)) else Scripted(RelayEvent.Opened, READY)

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
        val READY = RelayEvent.Text("""{"jsonrpc":"2.0","method":"event","params":{"type":"gateway.ready","session_id":"","payload":{}}}""")
    }
}
