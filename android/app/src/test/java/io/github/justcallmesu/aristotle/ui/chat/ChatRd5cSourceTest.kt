package io.github.justcallmesu.aristotle.ui.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RD5c: the chat screen feeds the re-arm rule what moves the approval (P17), keeps the dock's memory across a rotation
 * (RD45b MINOR-1), and every window `ui/chat` opens is fed into the cover rule (RD45b MINOR-2). The rules themselves
 * are tested in [ChatDockRd5cTest].
 */
class ChatRd5cSourceTest {
    private val dir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("io/github/justcallmesu/aristotle/ui/chat")

    private fun source(name: String): String = dir.resolve(name).readText()

    /** The text of top-level `fun [name](` up to its closing brace at column 0. */
    private fun function(file: String, name: String): String {
        val text = source(file)
        val start = Regex("""fun $name\(""").find(text)?.range?.first ?: error("$name not in $file")
        val end = text.indexOf("\n}\n", start)
        return text.substring(start, if (end < 0) text.length else end)
    }

    private val screen get() = function("ChatScreen.kt", "ChatContentView")

    private fun assertContains(text: String, vararg parts: String) {
        for (part in parts) assertTrue("missing: $part", text.contains(part))
    }

    @Test
    fun theDockStepGetsTheLayoutTheScreenDraws() {
        val view = screen
        assertContains(
            view,
            "val host = ChatDock.host(subagentPage = child != null)",
            "val keyboard = keyboardUp()",
            "val stackActions = background?.takeIf { dock.stack }",
            "host = host,",
            "keyboard = keyboard,",
            "stack = stackActions != null,",
            "liveLine = dock.liveLine != LiveLine.None,",
            "subagents = subagentRows.size,",
            "subagentsOpen = subagentsOpen,",
            "processes = state.background.processes.size,",
            "processesOpen = processesOpen,",
            "covered = covered, layout = layout)",
        )
        val layout = view.substringAfter("val layout = ChatDock.layout(", "").substringBefore("\n    )")
        assertEquals("one argument per input", 8, layout.lines().count { it.contains(" = ") })
        // The stack draws exactly what the layout was built from.
        val stack = view.substringAfter("stackActions?.let { backgroundActions ->", "").substringBefore("modifier = docked")
        assertContains(
            stack,
            "StatusStack(",
            "keyboard = keyboard,",
            "subagentsOpen = subagentsOpen,",
            "processesOpen = processesOpen,",
            "onToggleSubagents = { subagentsOpen = !subagentsOpen },",
            "onToggleProcesses = { processesOpen = !processesOpen },",
        )
    }

    @Test
    fun theStackFoldsLiveInTheScreenAndFollowTheSameRule() {
        assertContains(
            screen,
            "var subagentsOpen by rememberSaveable(chat.sessionId) { mutableStateOf(true) }",
            "var processesOpen by rememberSaveable(chat.sessionId) { mutableStateOf(true) }",
        )
        val stack = function("StatusStack.kt", "StatusStack")
        assertFalse("the stack keeps no fold of its own", stack.contains("rememberSaveable"))
        assertFalse("one keyboard reading, the screen's", stack.contains("WindowInsets.ime"))
        assertContains(
            stack,
            "val subagentRowsShown = ChatDock.rowsShown(subagentsOpen, keyboard)",
            "val processRowsShown = ChatDock.rowsShown(processesOpen, keyboard)",
            "Fold(subagentRowsShown)",
            "Fold(processRowsShown)",
            "BackgroundLogic.stackLayout(keyboard, constraints.maxHeight)",
        )
        assertTrue(source("ChatDock.kt").contains("rowsShown(open, keyboard) -> 1 + rows"))
    }

    @Test
    fun theKeyboardIsReadOncePerChangeNotEveryFrame() {
        val keyboard = function("ChatScreen.kt", "keyboardUp")
        assertContains(keyboard, "remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }")
        assertFalse("no direct inset read in the chat screen", screen.contains("getBottom("))
    }

    @Test
    fun theDockMemoryIsSavedAcrossARotation() {
        assertContains(screen, "var dockMemory by rememberSaveable(stateSaver = dockMemorySaver) { mutableStateOf(DockMemory()) }")
        assertContains(screen, "LaunchedEffect(dockStep) {", "dockMemory = dockStep.memory")
    }

    /** A window the chat opens: the composable that builds it, the line that shows it, and its cover-rule argument. */
    private data class Window(val file: String, val function: String, val shownBy: String, val feed: String)

    private val windows = listOf(
        Window("ModelSheet.kt", "ModelSheet", "if (state.model.open) ModelSheet(", "modelSheet = state.model.open,"),
        Window("ModelSheet.kt", "ModelConfirmDialog", "state.model.confirm?.let { ModelConfirmDialog(", "modelConfirm = state.model.confirm != null,"),
        Window("MessageActions.kt", "MessageActionSheet", "MessageActionSheet(target, steerAllowed, onDismiss = { sheetFor = null })", "messageSheet = sheetFor != null,"),
        Window("MessageActions.kt", "SelectTextScreen", "selecting?.let { SelectTextScreen(", "selectText = selecting != null,"),
        Window("StatusStack.kt", "StopProcessDialog", "state.background.confirm?.let { StopProcessDialog(", "stopDialog = background != null && state.background.confirm != null,"),
        Window("PromptSheet.kt", "PromptSheet", "PromptSheet(prompt, state.sheet, context, actions", "promptSheet = sheetShows,"),
        Window("AttachmentViews.kt", "AttachButton", "onAttachMenu = { attachMenu = it }", "attachMenu = attachMenu,"),
    )

    /**
     * Full-screen pages the chat draws, and why each is safe for the dock: the select-text screen is a dialog (a
     * window above), the subagent page carries the dock over it (its host, P17), the error page replaces the
     * transcript before the chat loads, when no dock is drawn.
     */
    private val pages = mapOf(
        "SelectTextScreen" to "selectText = selecting != null,",
        "SubagentPage" to "val host = ChatDock.host(subagentPage = child != null)",
        "ErrorPage" to "feed.problem != null -> LoadFailed(",
    )

    // FloatingSheet and FloatingDialog are the windows the chat's sheets and dialogs share (W2a, W2b2); they reach the window through them, so they count as window calls here.
    private val windowCall = Regex("""(?<!\w)(ModalBottomSheet|FloatingSheet|FloatingDialog|BasicAlertDialog|AlertDialog|DatePickerDialog|TimePickerDialog|Dialog|ExposedDropdownMenu|DropdownMenu|Popup)\s*[({]""")
    private val pageCall = Regex("""(?<![\w.])(?<!fun )([A-Z]\w*(?:Page|Screen))\s*[({]""")
    private val functionStart = Regex("""fun\s+(?:[\w.<>]+\.)?(\w+)\s*\(""")

    /** The file's code without strings and comments, so a name in a KDoc or a MIME type string does not count. */
    private fun code(file: File): String = file.readText()
        .replace(Regex(""""(?:\\.|[^"\\\n])*""""), "\"\"")
        .replace(Regex("""/\*[\s\S]*?\*/"""), "")
        .replace(Regex("""//[^\n]*"""), "")

    private fun chatFiles(): List<File> = dir.listFiles().orEmpty().filter { it.extension == "kt" }.sortedBy { it.name }

    @Test
    fun everyWindowUiChatOpensIsCountedAndFedIntoTheCoverRule() {
        val found = chatFiles().flatMap { file ->
            val text = code(file)
            windowCall.findAll(text).map { call ->
                val enclosing = functionStart.findAll(text.substring(0, call.range.first)).lastOrNull()?.groupValues?.get(1)
                "${file.name}:$enclosing"
            }.toList()
        }
        val known = windows.map { "${it.file}:${it.function}" }
        assertEquals("a window was added or removed in ui/chat: feed it into ChatDock.covered and list it here", known.sorted(), found.sorted())
        val params = source("ChatDock.kt").substringAfter("fun covered(").substringBefore("): Boolean")
        assertEquals("one cover argument per window", windows.size, Regex(""": Boolean,""").findAll(params).count())
        val view = screen
        val call = view.substringAfter("val covered = ChatDock.covered(", "").substringBefore("\n    )")
        assertEquals("the screen feeds every argument", windows.size, call.lines().count { it.contains(" = ") })
        for (window in windows) {
            assertTrue("${window.function} is not fed: ${window.feed}", call.contains(window.feed))
            assertTrue("${window.function} is not shown by its own state: ${window.shownBy}", view.contains(window.shownBy))
        }
    }

    @Test
    fun everyFullScreenPageTheChatDrawsIsAccountedFor() {
        val found = chatFiles().flatMap { file -> pageCall.findAll(code(file)).map { it.groupValues[1] }.toList() }.toSet()
        assertEquals("a full-screen page was added or removed in ui/chat: decide how it affects the dock", pages.keys, found)
        val view = screen
        for ((page, pin) in pages) assertTrue("$page: missing $pin", view.contains(pin))
    }
}
