package io.github.justcallmesu.aristotle.ui.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** RD3b: Send and Stop on the shared square button, and the model line's spoken description (P14, P16). */
class ComposerButtonsAndModelLineTest {
    private fun main(path: String): String = File("src/main/$path").readText()

    private fun function(text: String, name: String): String {
        val start = Regex("""fun $name\(""").find(text)?.range?.first ?: error("$name not found")
        return text.substring(start, text.indexOf("\n}\n", start))
    }

    private val composer = main("java/io/github/justcallmesu/aristotle/ui/chat/Composer.kt")

    @Test
    fun sendIsAPrimarySquareThatKeepsItsLabelsAndEnabledRule() {
        val send = function(composer, "SendButton")
        assertTrue(send.contains("SquareIconButton("))
        assertTrue(send.contains("tone = SquareTone.Primary"))
        assertTrue(send.contains("label = stringResource(if (command) R.string.composer_run else R.string.composer_send)"))
        assertTrue(send.contains("enabled = enabled,"))
        assertTrue(send.contains("onClick = onClick,"))
    }

    @Test
    fun stopIsAnErrorContainerSquareThatKeepsItsLabelAndEnabledRule() {
        val stop = function(composer, "StopButton")
        assertTrue(stop.contains("SquareIconButton("))
        assertTrue(stop.contains("tone = SquareTone.Error"))
        assertTrue(stop.contains("label = stringResource(R.string.composer_stop)"))
        assertTrue(stop.contains("enabled = enabled"))
        assertTrue(stop.contains("onClick = onClick"))
    }

    @Test
    fun theComposerNoLongerDrawsItsOwnFilledIconButtons() {
        assertFalse(composer.contains("FilledIconButton"))
        assertFalse(composer.contains("SquareIconButtonShape"))
        assertTrue("Send and Stop are still wired to their actions", composer.contains("onClick = actions::send") && composer.contains("onClick = actions::stop"))
        assertTrue(composer.contains("StopButton(enabled = busy && !state.stopping, onClick = actions::stop)"))
    }

    @Test
    fun theModelLineReadsProfileModelAndEffortWhenItHasThemAll() {
        val line = function(main("java/io/github/justcallmesu/aristotle/ui/chat/ChatScreen.kt"), "ModelLine")
        assertTrue(line.contains("if (profile != null && effort != null)"))
        assertTrue(line.contains("stringResource(R.string.chat_model_line_description, profile, modelName, effort)"))
        assertTrue("otherwise today's shorter description", line.contains("stringResource(R.string.composer_model_chip, model)"))
    }

    private fun strings(dir: String): String = main("res/$dir/strings.xml")

    @Test
    fun theModelLineStringTakesProfileModelAndEffortInBothLanguages() {
        for (dir in listOf("values", "values-in")) {
            val value = Regex("""<string name="chat_model_line_description">(.*)</string>""").find(strings(dir))?.groupValues?.get(1) ?: error("missing in $dir")
            assertEquals("$dir placeholders", listOf("%1\$s", "%2\$s", "%3\$s"), Regex("%\\d\\\$s").findAll(value).map { it.value }.toList())
        }
    }

    @Test
    fun theUnusedWaitingAndNeedsAnswerStringsAreGone() {
        for (dir in listOf("values", "values-in")) {
            for (name in listOf("composer_waiting_chip", "chat_needs_answer")) assertFalse("$name in $dir", strings(dir).contains("name=\"$name\""))
        }
        val sources = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        assertFalse(sources.contains("R.string.composer_waiting_chip"))
        assertFalse(sources.contains("R.string.chat_needs_answer"))
    }
}
