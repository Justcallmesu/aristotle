package io.github.justcallmesu.aristotle.ui.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RD5d (P19): every answer button of the approval dock goes through the still rule, and the position it reads is the
 * block's own. The rule itself is tested in [ApprovalStillTest].
 */
class ChatRd5dSourceTest {
    private val dir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("io/github/justcallmesu/aristotle/ui/chat")

    private fun source(name: String): String = dir.resolve(name).readText()

    /** The text of top-level `fun [name](` up to its closing brace at column 0. */
    private fun function(text: String, name: String): String {
        val start = Regex("""fun $name\(""").find(text)?.range?.first ?: error("$name not found")
        val end = text.indexOf("\n}\n", start)
        return text.substring(start, if (end < 0) text.length else end)
    }

    /** Code without strings and comments. */
    private fun code(text: String): String = text
        .replace(Regex(""""(?:\\.|[^"\\\n])*""""), "\"\"")
        .replace(Regex("""/\*[\s\S]*?\*/"""), "")
        .replace(Regex("""//[^\n]*"""), "")

    private fun assertContains(text: String, vararg parts: String) {
        for (part in parts) assertTrue("missing: $part", text.contains(part))
    }

    private val buttonCall = Regex("""(?<![\w.])(Button|OutlinedButton|TextButton|ElevatedButton|FilledTonalButton|IconButton|FilledIconButton|OutlinedIconButton)\s*\(""")
    private val functionStart = Regex("""fun\s+(\w+)\s*\(""")

    /** Each button call in [text] as "function:Button" with its own arguments (up to the next button or the function's end). */
    private fun buttons(text: String): List<Pair<String, String>> {
        val calls = buttonCall.findAll(text).toList()
        return calls.mapIndexed { i, call ->
            val enclosing = functionStart.findAll(text.substring(0, call.range.first)).last().groupValues[1]
            val end = minOf(calls.getOrNull(i + 1)?.range?.first ?: text.length, text.indexOf("\n}\n", call.range.first).let { if (it < 0) text.length else it })
            "$enclosing:${call.groupValues[1]}" to text.substring(call.range.first, end)
        }
    }

    @Test
    fun everyAnswerButtonOfTheDockGoesThroughTheStillRule() {
        val dock = buttons(code(source("ApprovalDock.kt")))
        assertEquals(
            "a button was added to or removed from the approval dock: give it the still rule and count it here",
            listOf("DenyAllowRow:OutlinedButton", "DenyAllowRow:Button", "LaterChoices:TextButton", "LaterChoices:TextButton"),
            dock.map { it.first },
        )
        for ((name, call) in dock) {
            assertTrue("$name: enabled must follow buttons.off", call.contains("enabled = !buttons.off,"))
            assertTrue("$name: its tap must go through the guarded actions", Regex("""onClick = \{ actions\.choose\(key, ApprovalChoice\.\w+\) \}""").containsMatchIn(call))
        }
        val confirm = buttons(function(code(source("PromptSheet.kt")), "AlwaysConfirm"))
        assertEquals(listOf("AlwaysConfirm:TextButton", "AlwaysConfirm:Button"), confirm.map { it.first })
        for ((name, call) in confirm) {
            assertTrue("$name: enabled must follow busy", call.contains("enabled = !busy,"))
            assertTrue("$name: its tap must go through the guarded actions", call.contains("onClick = actions::cancelAlways") || call.contains("onClick = { actions.confirmAlways(key) }"))
        }
        val content = function(source("ApprovalDock.kt"), "ApprovalContent")
        assertContains(
            content,
            "if (buttons.main.isNotEmpty()) DenyAllowRow(prompt.key, buttons, actions)",
            "if (buttons.confirming) AlwaysConfirm(prompt.key, buttons.off, actions)",
            "if (buttons.later.isNotEmpty()) LaterChoices(prompt.key, buttons, actions)",
        )
        assertFalse("no tap path around the buttons", Regex("""clickable|selectable|toggleable|pointerInput""").containsMatchIn(code(source("ApprovalDock.kt"))))
    }

    @Test
    fun theButtonsGetTheStillRuleInTheirLookAndAtTapTime() {
        val dock = function(source("ApprovalDock.kt"), "ApprovalDock")
        assertContains(
            dock,
            "val still = ApprovalStill.accepts(movedAt, checkedAt)",
            "val guarded = remember(actions, clock) { ApprovalStill.Guard(actions) { ApprovalStill.accepts(placed?.at, clock()) } }",
            "ApprovalContent(prompt, ChatDock.buttons(prompt, sheet, answerable, still), guarded)",
        )
        assertEquals("one ApprovalContent, the guarded one", 1, Regex("""ApprovalContent\(""").findAll(code(source("ApprovalDock.kt"))).count() - 1)
        assertContains(source("ChatDock.kt"), "val off = promptBusy(sheet, prompt.key) || !promptArmed(sheet, prompt.key, answerable) || !still")
    }

    @Test
    fun theBlockItselfIsMeasuredInTheWindow() {
        val text = code(source("ApprovalDock.kt"))
        assertEquals("one position reading", 1, Regex("""onGloballyPositioned\s*[({]""").findAll(text).count())
        val dock = function(text, "ApprovalDock")
        val block = dock.substringAfter("Block(", "").substringBefore(") {\n        Column(")
        assertContains(
            block,
            "modifier = modifier.fillMaxWidth().onGloballyPositioned {",
            "placed = ApprovalStill.place(placed, it.boundsInWindow().roundToIntRect(), clock())",
        )
    }

    @Test
    fun theButtonsTurnOnByOneTickAfterTheLastMove() {
        val dock = function(source("ApprovalDock.kt"), "ApprovalDock")
        assertContains(
            dock,
            "var placed by remember { mutableStateOf<ApprovalStill.Placed?>(null) }",
            "val movedAt = placed?.at",
            "LaunchedEffect(movedAt) {",
            "movedAt ?: return@LaunchedEffect",
            "var now = clock()",
            "while (!ApprovalStill.accepts(movedAt, now)) {",
            "delay(movedAt + PromptSheetLogic.ARM_MS - now)",
            "now = clock()",
            "checkedAt = now",
        )
        assertFalse("no loop while the block is still", dock.contains("while (true)") || dock.contains("withFrameNanos"))
        assertContains(source("ApprovalDock.kt"), "if (before != null && before.bounds == bounds) before else Placed(bounds, now)")
    }
}
