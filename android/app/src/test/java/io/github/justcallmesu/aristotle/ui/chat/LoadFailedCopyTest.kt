package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** Which words the chat's load-failed page shows for each cause, and that both languages have them. */
class LoadFailedCopyTest {
    private val busy = ChatLoadProblem.BusyElsewhere("4001 runtime_coordination_required")

    @Test
    fun eachCauseGetsItsOwnTitleAndBody() {
        assertEquals(LoadFailedCopy(R.string.chat_busy_title, R.string.chat_busy_body), LoadFailedCopy.of(busy, "pm"))
        assertEquals(LoadFailedCopy(R.string.chat_notfound_title, R.string.chat_notfound_body), LoadFailedCopy.of(ChatLoadProblem.NotFound("4007"), "pm"))
        assertEquals(LoadFailedCopy(R.string.chat_load_failed_title, R.string.chat_load_failed_body), LoadFailedCopy.of(ChatLoadProblem.Unknown("x"), "pm"))
    }

    @Test
    fun theProfileTextNamesTheProfileWhenKnown() {
        val problem = ChatLoadProblem.ProfileUnavailable("4001 profile_mismatch")
        assertEquals(LoadFailedCopy(R.string.chat_profile_title, R.string.chat_profile_body, "pm"), LoadFailedCopy.of(problem, "pm"))
        assertEquals(R.string.chat_profile_body_unnamed, LoadFailedCopy.of(problem, null).body)
        assertEquals(R.string.chat_profile_body_unnamed, LoadFailedCopy.of(problem, "  ").body)
        assertNull(LoadFailedCopy.of(problem, "").profile)
    }

    private fun strings(locale: String): Map<String, String> {
        val file = listOf(File("src/main/res/$locale/strings.xml"), File("app/src/main/res/$locale/strings.xml")).first { it.exists() }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val nodes = root.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
    }

    private val keys = listOf(
        "chat_busy_title", "chat_busy_body", "chat_busy_retrying", "chat_notfound_title", "chat_notfound_body",
        "chat_profile_title", "chat_profile_body", "chat_profile_body_unnamed",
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
        assertEquals(listOf("%1\$d"), placeholders(en.getValue("chat_busy_retrying")))
        assertEquals(listOf("%1\$s"), placeholders(en.getValue("chat_profile_body")))
    }

    private fun placeholders(text: String): List<String> = Regex("%\\d\\$[sd]").findAll(text).map { it.value }.toList()
}
