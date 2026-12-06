package io.github.justcallmesu.aristotle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP4 (red-team m5, MPD5, Q164, MP2b review MINOR 4): the background service and its ongoing notification read the link
 * as the ACTIVE PC's. Another PC's dead end stops nothing; a revoke that moves to another stored PC keeps the service;
 * the notification names the active PC (its name, else its address) and never another PC's state.
 */
class BackgroundPerPcTest {
    private val lanA = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val lanB = ServerEndpoint("192.168.1.77", 8760, Network.Lan)
    private val a = PcCredentials("pcA", "pcA", listOf(lanA), "ff", DeviceToken("ta"))
    private val b = PcCredentials("pcB", "pcB", listOf(lanB), "ee", DeviceToken("tb"))
    private val onB = CredentialState.Paired(b)
    private val onA = CredentialState.Paired(a)

    private fun info(pc: PcCredentials) = StoredPcInfo(pc.pcId, fingerprint = null, addresses = pc.addresses, displayAddress = null)

    @Test
    fun aDeadEndOfAPcNoLongerActiveStopsNothing() {
        assertTrue(BackgroundPolicy.keepRunning(onB, LinkState.Revoked(a.pcId), keepConnected = true, stoppedByUser = false))
        assertTrue(BackgroundPolicy.keepRunning(onB, LinkState.HermesUpdated(a.pcId, "close 4505", lanA), keepConnected = true, stoppedByUser = false))
        // The active PC's own dead ends stop it, as before.
        assertFalse(BackgroundPolicy.keepRunning(onB, LinkState.HermesUpdated(b.pcId, "close 4505", lanB), keepConnected = true, stoppedByUser = false))
        assertFalse(BackgroundPolicy.keepRunning(onB, LinkState.Revoked(b.pcId), keepConnected = true, stoppedByUser = false))
    }

    @Test
    fun aRevokeOfTheActivePcWithAnotherStoredKeepsTheService() {
        val stored = listOf(info(a), info(b))
        val another = BackgroundPolicy.anotherPcStored(onA, stored)
        assertTrue(another)
        assertTrue(BackgroundPolicy.keepRunning(onA, LinkState.Revoked(a.pcId), true, false, anotherPcStored = another))
        // One PC: the revoke ends the pairing and the service, as before.
        val alone = BackgroundPolicy.anotherPcStored(onA, listOf(info(a)))
        assertFalse(alone)
        assertFalse(BackgroundPolicy.keepRunning(onA, LinkState.Revoked(a.pcId), true, false, anotherPcStored = alone))
        // The switch to B lands: B's link connects and the service goes on.
        assertTrue(BackgroundPolicy.keepRunning(onB, LinkState.Connecting, true, false, BackgroundPolicy.anotherPcStored(onB, listOf(info(b)))))
        // The user's Stop and the switch still win.
        assertFalse(BackgroundPolicy.keepRunning(onA, LinkState.Revoked(a.pcId), true, true, anotherPcStored = true))
        assertFalse(BackgroundPolicy.keepRunning(onA, LinkState.Revoked(a.pcId), false, false, anotherPcStored = true))
    }

    @Test
    fun theOngoingNotificationNamesTheActivePc() {
        val online = LinkState.Online(b.pcId, lanB, 3)
        assertEquals(ConnectionNotice.Connected("little-boy", Network.Lan), ConnectionNotice.of(online, "192.168.1.77", b.pcId, "little-boy"))
        assertEquals(ConnectionNotice.Reconnecting("little-boy"), ConnectionNotice.of(LinkState.Connecting, "192.168.1.77", b.pcId, "little-boy"))
        assertEquals(ConnectionNotice.HermesDown("little-boy"), ConnectionNotice.of(LinkState.HermesDown(b.pcId, "x", lanB), "192.168.1.77", b.pcId, "little-boy"))
        // No name sent by the PC: its address, as before.
        assertEquals(ConnectionNotice.Connected("192.168.1.77", Network.Lan), ConnectionNotice.of(online, "192.168.1.77", b.pcId, null))
        assertEquals(ConnectionNotice.Reconnecting("192.168.1.77"), ConnectionNotice.of(LinkState.Connecting, "192.168.1.77", b.pcId, null))
    }

    @Test
    fun anotherPcsStateReadsAsReconnectingToTheActiveOne() {
        // Right after A -> B the link may still be A's: never "Connected to A", nor A's dead end.
        assertEquals(ConnectionNotice.Reconnecting("big-boy"), ConnectionNotice.of(LinkState.Online(a.pcId, lanA, 1), "192.168.1.77", b.pcId, "big-boy"))
        assertEquals(ConnectionNotice.Reconnecting("big-boy"), ConnectionNotice.of(LinkState.Revoked(a.pcId), "192.168.1.77", b.pcId, "big-boy"))
        assertEquals(ConnectionNotice.Reconnecting("big-boy"), ConnectionNotice.of(LinkState.HermesDown(a.pcId, "x", lanA), "192.168.1.77", b.pcId, "big-boy"))
        assertNull(ConnectionNotice.of(LinkState.Revoked(b.pcId), "192.168.1.77", b.pcId, "big-boy"))
    }
}
