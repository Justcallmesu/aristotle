package io.github.justcallmesu.aristotle.data

import io.github.justcallmesu.aristotle.data.stocks.AlertPolicy
import io.github.justcallmesu.aristotle.data.stocks.AlertTarget
import io.github.justcallmesu.aristotle.data.update.UpdateTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * MP2b (red-team B1): a PC's credentials are only ever paired with an address of that same PC's link state. After a
 * switch A -> B the link may still say A for a moment; every target is then null instead of B's token on A's address.
 */
class LinkPcIdentityTest {
    private val lanA = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val pcA = PcCredentials("pcA", "devA", listOf(lanA), "ff", DeviceToken("ta"))
    private val pcB = PcCredentials("pcB", "devB", listOf(ServerEndpoint("192.168.1.77", 8760, Network.Lan)), "ee", DeviceToken("tb"))
    private val onlineA = LinkState.Online("pcA", lanA, 1)
    private val downA = LinkState.HermesDown("pcA", "close 4503", lanA)
    private val updatedA = LinkState.HermesUpdated("pcA", "close 4505", lanA)

    @Test
    fun everyPcStateNamesItsPcAndThePcLessOnesNone() {
        val offline = LinkState.Offline("pcA", 0, OfflineCause.Unreachable, "", lanA, 1, null)
        for (state in listOf(onlineA, offline, downA, updatedA, LinkState.Revoked("pcA"))) assertEquals("$state", "pcA", state.pcId)
        for (state in listOf(LinkState.Idle, LinkState.Connecting, LinkState.Stopped)) assertNull("$state", state.pcId)
    }

    @Test
    fun anotherPcsStateReadsAsConnectingAndGivesNoAddress() {
        for (state in listOf(onlineA, downA, updatedA, LinkState.Revoked("pcA"))) {
            assertEquals("$state", LinkState.Connecting, state.forPc("pcB"))
            assertNull("$state", state.serverEndpointFor("pcB"))
            assertSame("$state", state, state.forPc("pcA"))
            assertEquals("$state", state.serverEndpoint, state.serverEndpointFor("pcA"))
        }
        assertEquals(lanA, onlineA.serverEndpointFor("pcA"))
        assertEquals(onlineA, onlineA.onlineFor("pcA"))
        assertNull(onlineA.onlineFor("pcB"))
        for (state in listOf(LinkState.Idle, LinkState.Connecting, LinkState.Stopped)) assertSame(state, state.forPc("pcB"))
    }

    @Test
    fun theUpdaterNeverAsksAnotherPcsAddressWithThisPcsToken() {
        assertNull(UpdateTarget.of(CredentialState.Paired(pcB), onlineA))
        assertNull(UpdateTarget.of(CredentialState.Paired(pcB), downA))
        assertEquals(UpdateTarget(pcA, lanA), UpdateTarget.of(CredentialState.Paired(pcA), onlineA))
        assertEquals(UpdateTarget(pcA, lanA), UpdateTarget.of(CredentialState.Paired(pcA), updatedA))
    }

    @Test
    fun theAlertsLongPollNeverGoesToAnotherPcsAddress() {
        assertNull(AlertPolicy.target(CredentialState.Paired(pcB), onlineA, visible = true, keep = true))
        assertNull(AlertPolicy.target(CredentialState.Paired(pcB), downA, visible = true, keep = true))
        assertEquals(AlertTarget(pcA, lanA), AlertPolicy.target(CredentialState.Paired(pcA), onlineA, visible = true, keep = true))
    }
}
