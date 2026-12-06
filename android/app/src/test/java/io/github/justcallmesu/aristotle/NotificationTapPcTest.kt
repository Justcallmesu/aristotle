package io.github.justcallmesu.aristotle

import io.github.justcallmesu.aristotle.data.stocks.StockOpen
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP4 (Q158, red-team m6): a notification tap carries the PC it was posted for; only the active PC's tap opens what it
 * points at ([io.github.justcallmesu.aristotle.data.NotificationTaps], PcSwitcherTest), another PC's opens Home.
 */
class NotificationTapPcTest {
    @Test
    fun aSessionTapCarriesItsPc() {
        assertEquals(
            OpenChat("s1", "T", true, null, "dev_aaaaaaaaaaaa"),
            OpenSession.read(OpenSession.ACTION, OpenSession.ALIAS, "s1", "T", prompt = true, pc = "dev_aaaaaaaaaaaa"),
        )
        assertEquals("an older build's tap names no PC", OpenChat("s1", "T", true), OpenSession.read(OpenSession.ACTION, OpenSession.ALIAS, "s1", "T", prompt = true))
        assertNull(OpenSession.read(OpenSession.ACTION, OpenSession.ALIAS, "s1", "T", prompt = true, pc = ""))
        assertNull(OpenSession.read(OpenSession.ACTION, OpenSession.ALIAS, "s1", "T", prompt = true, pc = "p".repeat(257)))
    }

    @Test
    fun aStockTapWithABadPcOpensNothing() {
        assertEquals(StockOpen.Brief, OpenStock.read(OpenStock.ACTION, OpenSession.ALIAS, OpenStock.TARGET_BRIEF, null, pc = "dev_aaaaaaaaaaaa"))
        assertNull(OpenStock.read(OpenStock.ACTION, OpenSession.ALIAS, OpenStock.TARGET_BRIEF, null, pc = ""))
        assertNull(OpenStock.read(OpenStock.ACTION, OpenSession.ALIAS, OpenStock.TARGET_BRIEF, null, pc = "p".repeat(257)))
    }

    /** The activity hands every tap, chat and stock, to the container's PC check; the notifier stamps the PC on each. */
    @Test
    fun everyTapGoesThroughThePcCheckAndEveryIntentNamesItsPc() {
        val root = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }.resolve("io/github/justcallmesu/aristotle")
        val activity = root.resolve("MainActivity.kt").readText()
        assertEquals("the chat tap and the stock tap", 2, Regex("""container\.openTap\(""").findAll(activity).count())
        assertTrue(activity.contains("OpenSession.EXTRA_PC"))
        val notifier = root.resolve("background/Notifier.kt").readText()
        assertTrue("every posted tap names the PC", notifier.contains("postedFor()"))
    }
}
