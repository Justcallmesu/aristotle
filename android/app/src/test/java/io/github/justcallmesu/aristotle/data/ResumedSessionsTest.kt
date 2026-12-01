package io.github.justcallmesu.aristotle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumedSessionsTest {
    @Test
    fun aSessionIsClaimedOncePerSocket() {
        val resumed = ResumedSessions()
        assertTrue(resumed.claim(1, "a"))
        assertFalse(resumed.claim(1, "a"))
        assertTrue(resumed.release(1, "a"))
        assertTrue(resumed.claim(1, "a"))
    }

    @Test
    fun aNewSocketStartsEmptyAndAnOlderOneCanNoLongerClaim() {
        val resumed = ResumedSessions()
        resumed.claim(1, "a")
        assertTrue(resumed.claim(2, "a"))
        assertEquals(setOf("a"), resumed.snapshot(2))
        assertFalse(resumed.claim(1, "b"))
        assertFalse(resumed.release(1, "a"))
        assertEquals(setOf("a"), resumed.snapshot(2))
    }

    @Test
    fun overlappingChatScreensAreCounted() {
        val resumed = ResumedSessions()
        resumed.openChat("a")
        resumed.openChat("a")
        resumed.closeChat("a")
        assertTrue(resumed.chatOpen("a"))
        resumed.closeChat("a")
        assertFalse(resumed.chatOpen("a"))
        resumed.closeChat("a")
        assertFalse(resumed.chatOpen("a"))
    }

    @Test
    fun theSameSessionIdInTwoProfilesIsTwoSubscriptions() {
        val resumed = ResumedSessions()
        assertTrue(resumed.claim(1, "a"))
        assertTrue(resumed.claim(1, "a", profile = "pm"))
        assertFalse(resumed.claim(1, "a", profile = "pm"))
        assertEquals(setOf("a"), resumed.snapshot(1)) // the watcher's launch-profile view
        assertTrue(resumed.release(1, "a", profile = "pm"))
        assertFalse(resumed.release(1, "a", profile = "pm"))
        assertEquals(setOf("a"), resumed.snapshot(1))
    }

    @Test
    fun aRequestBelongsToAProfileOnlyWhenNoOtherProfileHasThatSessionIdOnTheSocket() {
        val resumed = ResumedSessions()
        assertFalse(resumed.requestFor(1, "a")) // not attached here: Hermes would not send it to this socket for us
        resumed.claim(1, "a")
        assertTrue(resumed.requestFor(1, "a"))
        assertFalse(resumed.requestFor(1, "a", profile = "pm"))
        resumed.claim(1, "a", profile = "pm")
        assertFalse(resumed.requestFor(1, "a"))
        assertFalse(resumed.requestFor(1, "a", profile = "pm"))
        resumed.release(1, "a")
        assertTrue(resumed.requestFor(1, "a", profile = "pm"))
        assertFalse(resumed.requestFor(2, "a", profile = "pm")) // a newer socket starts empty
    }

    // T14: leaving a profile forgets its sessions except open chats, and hands back their subscription ids.
    @Test
    fun leavingAProfileKeepsOpenChatsAndReturnsSubscriptionIds() {
        val resumed = ResumedSessions()
        resumed.claim(1, "a")
        resumed.subscribed(1, "a", null, "sub-a")
        resumed.claim(1, "b")
        resumed.claim(1, "c")
        resumed.openChat("c")
        resumed.claim(1, "a", profile = "pm")
        resumed.subscribed(1, "zzz", null, "never-claimed")
        assertEquals(setOf("a" to "sub-a", "b" to null), resumed.leave(1, null).toSet())
        assertEquals(setOf("c"), resumed.snapshot(1))
        assertEquals(setOf("a"), resumed.snapshot(1, "pm"))
        assertTrue(resumed.requestFor(1, "a", profile = "pm")) // the launch profile's "a" is gone from this socket
        assertEquals(emptyList<Pair<String, String?>>(), resumed.leave(0, "pm")) // an older socket changes nothing
    }

    // AE2c: a claim is no subscription; only a resume answer with a subscription id is, on that socket only.
    @Test
    fun aClaimedSessionIsSubscribedOnlyOnceHermesGaveItsSubscriptionId() {
        val resumed = ResumedSessions()
        resumed.claim(1, "a")
        assertFalse(resumed.isSubscribed(1, "a"))
        resumed.subscribed(1, "a", null, "")
        assertFalse(resumed.isSubscribed(1, "a")) // an older Hermes without an id
        resumed.subscribed(1, "a", null, "sub-a")
        assertTrue(resumed.isSubscribed(1, "a"))
        assertFalse(resumed.isSubscribed(1, "a", profile = "pm"))
        assertFalse(resumed.isSubscribed(2, "a"))
        resumed.release(1, "a")
        assertFalse(resumed.isSubscribed(1, "a"))
    }

    @Test
    fun chatsAreCountedPerProfile() {
        val resumed = ResumedSessions()
        resumed.openChat("a", profile = "pm")
        assertTrue(resumed.chatOpen("a", profile = "pm"))
        assertFalse(resumed.chatOpen("a"))
        resumed.closeChat("a")
        assertTrue(resumed.chatOpen("a", profile = "pm"))
    }
}
