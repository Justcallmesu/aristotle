package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem
import io.github.justcallmesu.aristotle.ui.components.ErrorAction
import io.github.justcallmesu.aristotle.ui.components.RetryCue
import io.github.justcallmesu.aristotle.ui.components.TileState
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** Which words, action, link strip and retry line the chat's load-failed page shows for each cause, and that both languages have them. */
class LoadFailedCopyTest {
    private val busy = ChatLoadProblem.BusyElsewhere("4001 runtime_coordination_required")
    private val notFound = ChatLoadProblem.NotFound("4007")
    private val profile = ChatLoadProblem.ProfileUnavailable("4001 profile_mismatch")
    private val unknown = ChatLoadProblem.Unknown("x")

    private fun rows(problem: ChatLoadProblem) = LoadFailedCopy.of(problem, "pm").path.tiles.map { Triple(it.name, it.status, it.state) }

    private fun cuts(problem: ChatLoadProblem) = LoadFailedCopy.of(problem, "pm").path.cuts

    @Test
    fun eachCauseGetsItsOwnTitleBodyAndAction() {
        for ((problem, expected) in listOf(
            busy to Triple(R.string.chat_busy_title, R.string.chat_busy_body, ErrorAction.RetryNow),
            notFound to Triple(R.string.chat_notfound_title, R.string.chat_notfound_body, ErrorAction.BackToChats),
            unknown to Triple(R.string.chat_load_failed_title, R.string.chat_load_failed_body, ErrorAction.Retry),
        )) {
            val copy = LoadFailedCopy.of(problem, "pm")
            assertEquals("$problem", expected, Triple(copy.title, copy.body, copy.action))
            assertNull(copy.profile)
        }
    }

    @Test
    fun theStripNamesPhoneHermesChatAndWhereTheLinkStopsForEveryCause() {
        val phone = Triple(R.string.link_phone, R.string.link_ok_connected, TileState.Fine)
        val answered = Triple(R.string.link_hermes, R.string.link_ok_answered, TileState.Fine)
        assertEquals(listOf(phone, answered, Triple(R.string.link_chat, R.string.link_busy, TileState.Busy)), rows(busy))
        assertEquals(listOf(false, true), cuts(busy))
        assertEquals(listOf(phone, answered, Triple(R.string.link_chat, R.string.link_not_found, TileState.Failing)), rows(notFound))
        assertEquals(listOf(false, false), cuts(notFound))
        assertEquals(
            listOf(phone, Triple(R.string.link_hermes, R.string.link_profile_not_served, TileState.Failing), Triple(R.string.link_chat, R.string.link_not_reached, TileState.NotReached)),
            rows(profile),
        )
        assertEquals(listOf(false, true), cuts(profile))
        assertEquals(listOf(phone, answered, Triple(R.string.link_chat, R.string.link_not_loaded, TileState.Failing)), rows(unknown))
        assertEquals(listOf(false, false), cuts(unknown))
    }

    @Test
    fun theProfileTextNamesTheProfileWhenKnown() {
        val named = LoadFailedCopy.of(profile, "pm")
        assertEquals(Triple(R.string.chat_profile_title, R.string.chat_profile_body, ErrorAction.Retry), Triple(named.title, named.body, named.action))
        assertEquals("pm", named.profile)
        assertEquals(R.string.chat_profile_body_unnamed, LoadFailedCopy.of(profile, null).body)
        assertEquals(R.string.chat_profile_body_unnamed, LoadFailedCopy.of(profile, "  ").body)
        assertNull(LoadFailedCopy.of(profile, "").profile)
    }

    @Test
    fun onlyABusyChatShowsACountdownAndItsIntervalIsTheRetryInterval() {
        assertEquals(15, LoadFailedCopy.BUSY_SECONDS)
        assertEquals(RetryCue.Countdown(12, 15), LoadFailedCopy.cueOf(busy, 12))
        assertEquals(RetryCue.None, LoadFailedCopy.cueOf(busy, null))
        for (problem in listOf(notFound, profile, unknown)) assertEquals("$problem", RetryCue.None, LoadFailedCopy.cueOf(problem, 12))
    }

    private fun strings(locale: String): Map<String, String> {
        val file = listOf(File("src/main/res/$locale/strings.xml"), File("app/src/main/res/$locale/strings.xml")).first { it.exists() }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val nodes = root.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
    }

    private val keys = listOf(
        "chat_busy_title", "chat_busy_body", "chat_notfound_title", "chat_notfound_body", "chat_load_failed_title",
        "chat_load_failed_body", "chat_profile_title", "chat_profile_body", "chat_profile_body_unnamed", "chat_back_to_chats",
    )

    @Test
    fun everyCauseHasItsStringsInEnglishAndIndonesian() {
        for (locale in listOf("values", "values-in")) {
            val text = strings(locale)
            for (key in keys) assertTrue("$locale is missing $key", !text[key].isNullOrBlank())
        }
    }

    @Test
    fun placeholdersMatchAcrossLanguagesAndNoCopyShouts() {
        val en = strings("values")
        val id = strings("values-in")
        for (key in keys) {
            assertEquals(key, placeholders(en.getValue(key)), placeholders(id.getValue(key)))
            for (text in listOf(en.getValue(key), id.getValue(key))) assertFalse("$key has an exclamation mark", '!' in text)
        }
        assertEquals(listOf("%1\$s"), placeholders(en.getValue("chat_profile_body")))
        // P2: the chat pages say "your PC", never a PC name, so only the profile text has a placeholder.
        for (key in keys - "chat_profile_body") assertEquals(key, emptyList<String>(), placeholders(en.getValue(key)))
    }

    private fun placeholders(text: String): List<String> = Regex("%\\d\\$[sd]").findAll(text).map { it.value }.toList()
}
