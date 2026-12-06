package io.github.justcallmesu.aristotle.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** MP5 items 2 and 3: what a pairing is next to the stored PCs, decided on parsed pin bytes and the SERVER name (Q153, Q160, MPD4). */
class PairMatcherTest {
    private val lan = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val pinA = ByteArray(32) { it.toByte() }
    private val pinB = ByteArray(32) { (it + 100).toByte() }
    private val stored = mutableListOf<StoredPcInfo>()
    private val settings = MemoryStore()
    private val names = PcNames(settings) { true }
    private val matcher = StoredPairMatcher({ stored }, names)

    private fun info(id: String, fingerprint: String?) = StoredPcInfo(id, fingerprint, listOf(lan), "192.168.1.61:8760")

    @Test
    fun theSamePinInAnyTextFormIsThatPcAgain() {
        stored += info("dev_old", Fingerprint.format(pinA).lowercase().replace(" ", "")) // lower case, no spaces
        assertEquals(PairMatch.SamePc("dev_old"), matcher.match(pinA, "any-name"))
        stored.clear()
        stored += info("dev_old", Fingerprint.format(pinA)) // upper case, grouped
        assertEquals(PairMatch.SamePc("dev_old"), matcher.match(pinA, null))
    }

    @Test
    fun theSamePinWinsOverASameNameRowWithAnotherPin() {
        stored += info("dev_named", Fingerprint.format(pinB))
        stored += info("dev_same_pin", Fingerprint.format(pinA))
        names.recordServer("dev_named", "little-boy")
        assertEquals(PairMatch.SamePc("dev_same_pin"), matcher.match(pinA, "little-boy"))
    }

    @Test
    fun theSameServerNameWithAnotherPinAsks() {
        stored += info("dev_old", Fingerprint.format(pinB))
        names.recordServer("dev_old", "little-boy")
        assertEquals(PairMatch.SameName("dev_old", "little-boy", Fingerprint.format(pinB)), matcher.match(pinA, "little-boy"))
    }

    @Test
    fun aNameWithControlCharactersIsComparedCleaned() {
        stored += info("dev_old", Fingerprint.format(pinB))
        names.recordServer("dev_old", "little-boy")
        assertEquals(PairMatch.SameName("dev_old", "little-boy", Fingerprint.format(pinB)), matcher.match(pinA, "\u202Elittle-boy\u0000 "))
    }

    @Test
    fun theUsersRenameIsNeverComparedOnlyTheServersName() {
        stored += info("dev_old", Fingerprint.format(pinB))
        names.recordServer("dev_old", "little-boy")
        names.rename("dev_old", "Office")
        assertEquals(PairMatch.None, matcher.match(pinA, "Office"))
        assertEquals(PairMatch.SameName("dev_old", "little-boy", Fingerprint.format(pinB)), matcher.match(pinA, "little-boy"))
    }

    @Test
    fun aPcWithNoServerNameOrNoStoredNameIsNew() {
        stored += info("dev_old", Fingerprint.format(pinB))
        assertEquals("no name stored for the row", PairMatch.None, matcher.match(pinA, "little-boy"))
        names.recordServer("dev_old", "little-boy")
        assertEquals("an older server sends no name", PairMatch.None, matcher.match(pinA, null))
        assertEquals("a different name", PairMatch.None, matcher.match(pinA, "other"))
    }

    @Test
    fun twoStoredPcsWithTheOfferedNameAreFlaggedSoNoRowIsReplaced() {
        stored += info("dev_one", Fingerprint.format(pinB))
        stored += info("dev_two", Fingerprint.format(ByteArray(32) { 7 }))
        names.recordServer("dev_one", "desk")
        names.recordServer("dev_two", "desk")
        val match = matcher.match(pinA, "desk") as PairMatch.SameName
        assertEquals(true, match.several)
        assertEquals("desk", match.name)
        // One namesake is not several; a same-pin row still wins over the names.
        stored.removeAt(1)
        assertEquals(false, (matcher.match(pinA, "desk") as PairMatch.SameName).several)
        stored += info("dev_same_pin", Fingerprint.format(pinA))
        assertEquals(PairMatch.SamePc("dev_same_pin"), matcher.match(pinA, "desk"))
    }

    @Test
    fun namesakesAreCountedWithoutRegardToCaseLikeThePcList() {
        // MPF item 6: "Desk" and "desk" are namesakes in the list (host names are case-insensitive), so no row is replaced.
        stored += info("dev_one", Fingerprint.format(pinB))
        stored += info("dev_two", Fingerprint.format(ByteArray(32) { 7 }))
        names.recordServer("dev_one", "Desk")
        names.recordServer("dev_two", "desk")
        val match = matcher.match(pinA, "desk") as PairMatch.SameName
        assertEquals(true, match.several)
        assertEquals("desk", match.name)
        // One row differing only by case is the one namesake.
        stored.removeAt(1)
        assertEquals(false, (matcher.match(pinA, "DESK") as PairMatch.SameName).several)
    }

    @Test
    fun aRowWithNoStoredPinNeverMatchesByPin() {
        stored += info("dev_nopin", null)
        assertEquals(PairMatch.None, matcher.match(pinA, null))
    }

    @Test
    fun theMdnsInstanceNameIsNotTheServerName() {
        // MPD4: the mDNS instance name is cut near 36 runes and falls back to "PC"; the stored server name is `pc.name` as sent.
        stored += info("dev_old", Fingerprint.format(pinB))
        names.recordServer("dev_old", "a-very-long-host-name-that-mdns-cuts-at-about-thirty-six-runes")
        assertEquals(PairMatch.None, matcher.match(pinA, "a-very-long-host-name-that-mdns-cuts-at"))
        assertEquals(PairMatch.None, matcher.match(pinA, "PC"))
    }
}
