package io.github.justcallmesu.aristotle.data

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * MP4 (red-team M4, second half): the automatic LAN search follows the active PC. A switch cancels a search still
 * running for the PC left, and the new PC gets ONE search of its own on the same Wi-Fi when its link is offline there.
 * (A find for the PC left that lands after the switch is dropped by [LinkManager.useFound], LinkManagerTest MP2b.)
 */
class LanAutoFindSwitchTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val home = WifiLink(7, "192.168.1.37", 24)
    private val pcA = pc("dev_aaaaaaaaaaaa", "192.168.1.61")
    private val pcB = pc("dev_bbbbbbbbbbbb", "192.168.1.77")
    private val searches = AtomicInteger()
    private val cancelled = AtomicInteger()

    private val wifi = MutableStateFlow<WifiLink?>(home)
    private val active = MutableStateFlow<String?>(pcA.pcId)
    private val link = MutableStateFlow<LinkState>(offline(pcA.pcId))

    @After
    fun stop() = scope.cancel()

    private fun pc(id: String, host: String) = PcCredentials(id, id, listOf(ServerEndpoint(host, 8760, Network.Lan)), "ff", DeviceToken("t-$id"))

    private fun offline(pcId: String) = LinkState.Offline(pcId, 0, OfflineCause.Unreachable, "", null, 1, 5_000)

    /** Each search runs until cancelled (a long NSD window), so a switch in the middle is seen. */
    private fun start() {
        val finder = PcFinder(
            browser = {
                flow {
                    searches.incrementAndGet()
                    try {
                        awaitCancellation()
                    } finally {
                        cancelled.incrementAndGet()
                    }
                }
            },
            multicast = object : MulticastGuard {
                override fun acquire() = Unit
                override fun release() = Unit
            },
            health = { _, _, _ -> false },
            ports = { _, _, _ -> false },
            onFound = { _, _ -> },
            timings = FinderTimings(autoWindowMillis = 60_000),
        )
        val routes = WifiRoutes { wifi.value?.let { WifiAccess.Bound(WifiRoute(it, DirectSocketFactory(), okhttp3.Dns.SYSTEM)) } ?: WifiAccess.Unavailable }
        val paired = { if (active.value == pcB.pcId) pcB else pcA }
        LanAutoFind(scope, wifi, routes, link, paired, finder, settleMillis = 200, activePc = active).start()
    }

    private fun waitUntil(what: () -> Boolean) = runBlocking { withTimeout(5_000) { while (!what()) delay(5) } }

    private fun settle() = runBlocking { delay(400) }

    @Test
    fun theFirstPcAtStartIsOneSearchNotASwitch() {
        start()
        waitUntil { searches.get() == 1 }
        settle()
        assertEquals(1, searches.get())
        assertEquals(0, cancelled.get())
    }

    @Test
    fun aSwitchCancelsTheOldPcsSearchAndTheNewPcGetsOneOfItsOwn() {
        start()
        waitUntil { searches.get() == 1 }
        // Switched to B; B's link is offline on this Wi-Fi too.
        active.value = pcB.pcId
        link.value = offline(pcB.pcId)
        waitUntil { cancelled.get() == 1 }
        waitUntil { searches.get() == 2 }
        settle()
        assertEquals("one search for B, none more", 2, searches.get())
    }

    @Test
    fun theLinkMovingFirstThenTheSwitchStillGivesOneSearch() {
        start()
        waitUntil { searches.get() == 1 }
        link.value = offline(pcB.pcId) // the link already serves B; the credentials change lands after
        settle()
        active.value = pcB.pcId
        waitUntil { cancelled.get() == 1 }
        waitUntil { searches.get() == 2 }
        settle()
        assertEquals(2, searches.get())
    }

    @Test
    fun aSwitchToAPcWhoseLinkWorksOnThisLanSearchesNothing() {
        start()
        waitUntil { searches.get() == 1 }
        link.value = LinkState.Online(pcB.pcId, ServerEndpoint("192.168.1.77", 8760, Network.Lan), 2)
        active.value = pcB.pcId
        waitUntil { cancelled.get() == 1 }
        settle()
        assertEquals(1, searches.get())
    }

    @Test
    fun noWifiNoSearchAfterASwitch() {
        wifi.value = null
        start()
        active.value = pcB.pcId
        link.value = offline(pcB.pcId)
        settle()
        assertEquals(0, searches.get())
    }

    @Test
    fun theSamePcComingBackAfterTheKeystorePageIsNoSwitch() {
        start()
        waitUntil { searches.get() == 1 }
        active.value = null // Unavailable for a moment
        settle()
        active.value = pcA.pcId
        settle()
        assertEquals(1, searches.get())
        assertEquals("A's search runs on", 0, cancelled.get())
    }
}
