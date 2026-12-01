package io.github.justcallmesu.aristotle.ui.components

import io.github.justcallmesu.aristotle.R
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** The pure rules behind the link strip, the retry line and the shared error page, and their strings in both languages. */
class ErrorPageTest {
    @Test
    fun theStripStacksOnlyAboveEffectiveScale1_15() {
        assertFalse(LinkPathRules.stacked(1.0f))
        assertFalse(LinkPathRules.stacked(1.15f))
        assertTrue(LinkPathRules.stacked(1.16f))
        assertTrue(LinkPathRules.stacked(1.3f))
    }

    /** (system font scale, app text size factor, stacked): the review's cases, where the system scale alone said wide. */
    @Test
    fun theStripStacksOnThePhoneFontScaleTimesTheAppTextSize() {
        val cases = listOf(
            Triple(1.0f, 1.0f, false), // Default on a default phone
            Triple(1.0f, 1.15f, false), // app Large alone is exactly the threshold
            Triple(1.0f, 0.9f, false), // app Small
            Triple(1.1f, 1.15f, true), // 1.27: the review's case
            Triple(1.1f, 1.0f, false),
            Triple(1.2f, 1.0f, true),
            Triple(1.2f, 0.9f, false), // 1.08: Small pulls a big phone scale back under
            Triple(1.3f, 0.9f, true),
            Triple(1.15f, 1.15f, true),
        )
        for ((system, app, stacked) in cases) {
            assertEquals("system $system × app $app", stacked, LinkPathRules.stacked(LinkPathRules.effectiveScale(system, app)))
        }
        assertEquals(1.265f, LinkPathRules.effectiveScale(1.1f, 1.15f), 0.0001f)
    }

    @Test
    fun aTileCarriesAnIconOnlyWhenItFailsOrWaits() {
        assertNull(LinkPathRules.icon(TileState.Fine))
        assertNull(LinkPathRules.icon(TileState.NotReached))
        assertEquals(R.drawable.ic_close, LinkPathRules.icon(TileState.Failing))
        assertEquals(R.drawable.ic_schedule, LinkPathRules.icon(TileState.Busy))
    }

    @Test
    fun theStripIsOneSpokenLine() {
        assertEquals(
            "Phone: Connected. Server: Answered. Hermes: Not running.",
            LinkPathRules.description(listOf("Phone", "Server", "Hermes"), listOf("Connected", "Answered", "Not running")),
        )
    }

    @Test
    fun aStripNeedsThreeTilesAndTwoLinks() {
        val tile = PathTile(R.string.link_phone, R.string.link_ok_connected, TileState.Fine)
        assertEquals(3, LinkPathSpec(List(3) { tile }, listOf(false, true)).tiles.size)
        assertTrue(runCatching { LinkPathSpec(List(2) { tile }, listOf(false)) }.isFailure)
        assertTrue(runCatching { LinkPathSpec(List(3) { tile }, listOf(false)) }.isFailure)
    }

    @Test
    fun theCueLineIsTheCountdownTheStaticLineOrNothing() {
        assertNull(RetryCues.line(RetryCue.None))
        assertEquals(CueLine(R.string.conn_retry_in, 12), RetryCues.line(RetryCue.Countdown(12, 15)))
        assertEquals(CueLine(R.string.conn_retry_every, 10), RetryCues.line(RetryCue.Every(10)))
    }

    @Test
    fun theBarIsDeterminateAndStaysInRange() {
        assertEquals(0f, RetryCues.progress(15, 15), 0f)
        assertEquals(0.2f, RetryCues.progress(12, 15), 0.0001f)
        assertEquals(1f, RetryCues.progress(0, 15), 0f)
        assertEquals(1f, RetryCues.progress(-3, 15), 0f)
        assertEquals(0f, RetryCues.progress(20, 15), 0f)
        assertEquals(0f, RetryCues.progress(5, 0), 0f)
    }

    @Test
    fun onlyACountdownDrawsTheBarAndReducedMotionDropsIt() {
        assertTrue(RetryCues.showsBar(RetryCue.Countdown(5, 15), reducedMotion = false))
        assertFalse(RetryCues.showsBar(RetryCue.Countdown(5, 15), reducedMotion = true))
        assertFalse(RetryCues.showsBar(RetryCue.Every(10), reducedMotion = false))
        assertFalse(RetryCues.showsBar(RetryCue.None, reducedMotion = false))
    }

    @Test
    fun everyActionHasItsLabelAndOnlyCheckAgainIsTonal() {
        assertEquals(
            listOf(R.string.conn_retry_now, R.string.conn_retry, R.string.conn_check_again, R.string.conn_pair_again, R.string.chat_back_to_chats),
            ErrorAction.entries.map { it.label },
        )
        assertEquals(listOf(ErrorAction.CheckAgain), ErrorAction.entries.filter { it.tonal })
    }

    private fun strings(locale: String): Map<String, String> {
        val file = listOf(File("src/main/res/$locale/strings.xml"), File("app/src/main/res/$locale/strings.xml")).first { it.exists() }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val nodes = root.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
    }

    /** Key to its placeholders; the `%1$s` of a session-list body is the PC's address, the chat pages have none (P2). */
    private val keys = mapOf(
        "link_phone" to "", "link_server" to "", "link_hermes" to "", "link_chat" to "", "link_ok_connected" to "", "link_ok_answered" to "",
        "link_refused" to "", "link_not_running" to "", "link_stopped" to "", "link_updated" to "", "link_cert_changed" to "",
        "link_not_reached" to "", "link_list_failed" to "", "link_busy" to "", "link_not_found" to "", "link_not_loaded" to "",
        "link_profile_not_served" to "", "conn_retry_now" to "", "conn_check_again" to "", "conn_pair_again" to "", "conn_retry" to "",
        "conn_retry_in" to "%1\$d", "conn_retry_every" to "%1\$d", "conn_retry_soon" to "",
        "conn_4503_title" to "", "conn_4503_body" to "%1\$s", "conn_4505_title" to "", "conn_4505_body" to "%1\$s",
        "conn_cert_title" to "", "conn_cert_body" to "%1\$s", "conn_list_title" to "", "conn_list_body" to "%1\$s",
    )

    @Test
    fun everyErrorPageKeyExistsInBothLanguagesWithTheSamePlaceholders() {
        val en = strings("values")
        val id = strings("values-in")
        for ((key, placeholder) in keys) {
            for (text in listOf(en[key], id[key])) assertFalse("$key is missing or blank", text.isNullOrBlank())
            val expected = if (placeholder.isEmpty()) emptyList() else listOf(placeholder)
            assertEquals("$key (en)", expected, placeholders(en.getValue(key)))
            assertEquals("$key (id)", expected, placeholders(id.getValue(key)))
        }
    }

    @Test
    fun theOldKeysThePagesNoLongerUseAreGone() {
        for (locale in listOf("values", "values-in")) {
            val text = strings(locale)
            for (key in listOf("conn_details", "chat_busy_retrying")) assertNull("$locale still has $key", text[key])
        }
    }

    @Test
    fun theErrorPagesCallTheThingAChatInBothLanguages() {
        val words = Regex("conversation|session|percakapan|obrolan|sesi", RegexOption.IGNORE_CASE)
        val pageKeys = keys.keys.filter { it.startsWith("conn_") || it.startsWith("link_") } +
            listOf("chat_busy_title", "chat_busy_body", "chat_notfound_title", "chat_notfound_body", "chat_load_failed_title", "chat_load_failed_body", "chat_profile_title", "chat_profile_body", "chat_profile_body_unnamed", "chat_back_to_chats")
        for (locale in listOf("values", "values-in")) {
            val text = strings(locale)
            for (key in pageKeys) {
                val value = text.getValue(key)
                assertNotNull(value)
                assertFalse("$locale $key says another word for chat: $value", words.containsMatchIn(value))
                assertFalse("$locale $key has an exclamation mark", '!' in value)
            }
        }
    }

    private fun placeholders(text: String): List<String> = Regex("%\\d\\$[sd]").findAll(text).map { it.value }.toList()
}
