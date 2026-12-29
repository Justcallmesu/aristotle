package io.github.justcallmesu.aristotle.ui.chat

import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.data.chat.ChatItem
import io.github.justcallmesu.aristotle.data.chat.NoticeKind
import io.github.justcallmesu.aristotle.data.chat.ToolStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** TU4: the display-only tool summary, chat rhythm, status line, tables and inline code (ChatText.kt). */
class ChatLayoutTextTest {
    // The 19-live-chat capture's summaries (TU1 C1).
    private val scratch = "/home/justcallmesu/.hermes/profiles/pm/cache/scratch"

    @Test
    fun theHomeDirectoryReadsTilde() {
        assertEquals("~/project", ToolSummary.home("/home/justcallmesu/project"))
        assertEquals("~/x ~", ToolSummary.home("/Users/ana/x /root"))
        assertEquals("cat ~/.bashrc ~/notes", ToolSummary.home("cat \$HOME/.bashrc \${HOME}/notes"))
        // Not a home directory: a path that merely contains "home".
        assertEquals("/srv/home/x /rooted", ToolSummary.home("/srv/home/x /rooted"))
    }

    @Test
    fun aLongPathKeepsItsFileNameFirst() {
        assertEquals("safe.sh · ~/…/scratch", ToolSummary.display("write_file", "$scratch/safe.sh"))
        assertEquals("11-settings.png · ~/…/ui", ToolSummary.display("vision_analyze", "$scratch/ui/11-settings.png"))
        // Short enough to show whole (the mockup's read_file card).
        assertEquals("server/internal/relay/relay.go", ToolSummary.display("read_file", "server/internal/relay/relay.go"))
    }

    @Test
    fun pathsInsideACommandHideTheirMiddle() {
        assertEquals(
            "S=~/…/scratch/safe.sh bash \$S tap 806 165 13-cron 3",
            ToolSummary.display("terminal", "S=$scratch/safe.sh bash \$S tap 806 165 13-cron 3"),
        )
        assertEquals(
            "r='~/project/personal/Aristotle' p=r+'/docs/v1-tickets/tickets.md'",
            ToolSummary.display("execute_code", "r='/home/justcallmesu/project/personal/Aristotle' p=r+'/docs/v1-tickets/tickets.md'"),
        )
        assertEquals("ls /usr/…/site-packages/x.py", ToolSummary.display("terminal", "ls /usr/lib/python3/dist/site-packages/x.py"))
    }

    @Test
    fun shellAssignmentsInFrontOfTheCommandGo() {
        val command = "A=~/Android/Sdk/platform-tools/adb; P=io.github.justcallmesu.aristotle; \$A shell cmd statusbar collapse"
        assertEquals("\$A shell cmd statusbar collapse", ToolSummary.display("terminal", command))
        assertEquals("make test", ToolSummary.dropAssignments("export CI=1 && make test"))
        // Nothing but assignments: kept.
        assertEquals("A=1; B=2;", ToolSummary.dropAssignments("A=1; B=2;"))
        // Not a shell tool: assignments are code and stay.
        assertEquals("x=1; print(x)", ToolSummary.display("execute_code", "x=1; print(x)"))
    }

    @Test
    fun urlsAndShortPathsStay() {
        assertEquals("https://example.com/a/b/c/d/e", ToolSummary.display("web_extract", "https://example.com/a/b/c/d/e"))
        assertEquals("cd server && go test ./...", ToolSummary.display("terminal", "cd server && go test ./..."))
        assertEquals("a/b/c/d", ToolSummary.collapse("a/b/c/d"))
        assertEquals("a/…/d/e/", ToolSummary.collapse("a/b/c/d/e/"))
        assertEquals("", ToolSummary.display("terminal", ""))
    }

    @Test
    fun theGapAboveARowDependsOnTheRowBefore() {
        assertEquals(RowGap.None, ChatRhythm.gap(null, RowKind.User))
        assertEquals(RowGap.Work, ChatRhythm.gap(RowKind.Work, RowKind.Work))
        assertEquals(RowGap.Message, ChatRhythm.gap(RowKind.Message, RowKind.Work))
        assertEquals(RowGap.Message, ChatRhythm.gap(RowKind.Work, RowKind.Message))
        assertEquals(RowGap.Message, ChatRhythm.gap(RowKind.User, RowKind.Message))
        assertEquals(RowGap.Turn, ChatRhythm.gap(RowKind.Message, RowKind.User))
        assertEquals(RowGap.Turn, ChatRhythm.gap(RowKind.Work, RowKind.User))
        assertEquals(RowGap.Message, ChatRhythm.gap(RowKind.User, RowKind.User))
    }

    @Test
    fun rowKinds() {
        assertEquals(RowKind.User, ChatRhythm.kindOf(ChatItem.User("u", "hi")))
        assertEquals(RowKind.Message, ChatRhythm.kindOf(ChatItem.Assistant("a", "hi")))
        assertEquals(RowKind.Work, ChatRhythm.kindOf(ChatItem.Reasoning("r", "")))
        assertEquals(RowKind.Work, ChatRhythm.kindOf(ChatItem.Notice("n", NoticeKind.Info, "")))
        assertEquals(RowKind.Work, ChatRhythm.kindOf(ChatItem.Card("c", process = true, title = "t", text = "")))
        val tool = ChatItem.Tool("t", "t", "terminal", "", ToolStatus.Done)
        assertEquals(RowKind.Work, ChatRhythm.kindOf(TranscriptRow.Folded(listOf(tool, tool.copy(key = "t2"), tool.copy(key = "t3")))))
    }

    @Test
    fun theStatusLineHasOneKindOfSeparator() {
        assertEquals(StatusText("Running · step 8 · pm · opus · Medium", 16), StatusText.of("Running · step 8", listOf("pm", "opus", "Medium")))
        assertEquals(StatusText("pm · opus", 0), StatusText.of(null, listOf("pm", null, "opus", " ")))
        assertEquals(StatusText("", 0), StatusText.of(null, listOf(null)))
        assertEquals(StatusText("Done", 4), StatusText.of("Done", emptyList()))
    }

    // Q-TB1 A replaces the equal-share widths and the 4+ column mono block (TU1 C6): columns follow their content.
    @Test
    fun tableColumnsAreTheirWidestCellWithinBounds() {
        assertEquals(64.dp, ChatTables.CELL_MIN)
        assertEquals(240.dp, ChatTables.CELL_MAX)
        // A one-word column grows to the minimum, a long one stops at the maximum (and wraps); both fit, so the
        // room goes to the wrapping column first, then evenly.
        assertEquals(TableColumns(listOf(64, 240), scrolls = false), ChatTables.columns(listOf(20, 900), 304, 64, 240))
        assertEquals(TableColumns(listOf(87, 403), scrolls = false), ChatTables.columns(listOf(20, 380), 490, 64, 240))
        assertEquals(TableColumns(listOf(150, 150), scrolls = false), ChatTables.columns(listOf(100, 100), 300, 64, 240))
    }

    @Test
    fun aTableTooWideScrollsWithItsFirstColumnFixed() {
        // Five columns on a phone: the first column keeps at most 40 % of the width, the rest scroll at their own
        // widths but never wider than the 216 left beside the fixed column.
        val wide = ChatTables.columns(listOf(400, 120, 300, 30, 200), 360, 64, 240)
        assertEquals(TableColumns(listOf(144, 120, 216, 64, 200), scrolls = true), wide)
        // A first column under the cap keeps its width.
        assertEquals(listOf(100, 240, 240), ChatTables.columns(listOf(100, 240, 240), 360, 64, 240).widths)
        // Capping the first column alone makes it fit: no scroll, it wraps instead.
        assertEquals(TableColumns(listOf(200, 100), scrolls = false), ChatTables.columns(listOf(300, 100), 300, 64, 240))
    }

    // TB1 review MAJOR-2: a scrolling column wider than the room beside the fixed one could never be read whole.
    @Test
    fun everyScrollingColumnFitsBesideTheFixedColumn() {
        // The UI fixture on 320: Notes (natural past 240) gets 320 - 128 = 192 instead of 240.
        assertEquals(TableColumns(listOf(128, 101, 100, 89, 192), scrolls = true), ChatTables.columns(listOf(400, 101, 100, 89, 300), 320, 64, 240))
        // The review's phones: 197 beside the fixed column on 328, 228 on 380.
        assertEquals(TableColumns(listOf(131, 197, 197), scrolls = true), ChatTables.columns(listOf(400, 240, 240), 328, 64, 240))
        assertEquals(TableColumns(listOf(152, 228, 228), scrolls = true), ChatTables.columns(listOf(400, 240, 240), 380, 64, 240))
        // Two columns then always fit: the second wraps beside the capped first.
        assertEquals(TableColumns(listOf(144, 216), scrolls = false), ChatTables.columns(listOf(400, 300), 360, 64, 240))
        for (available in listOf(280, 320, 328, 360, 380, 412)) {
            val table = ChatTables.columns(listOf(500, 90, 700, 64, 260, 400), available, 64, 240)
            assertTrue(table.scrolls)
            assertTrue("$available: ${table.widths}", table.widths.drop(1).all { it <= available - table.widths[0] })
        }
    }

    @Test
    fun aSingleColumnWrapsAtTheWidthAndNeverScrolls() {
        assertEquals(TableColumns(listOf(300), scrolls = false), ChatTables.columns(listOf(2_000), 300, 64, 240))
        assertEquals(TableColumns(emptyList(), scrolls = false), ChatTables.columns(emptyList(), 300, 64, 240))
    }

    @Test
    fun aFittingTableFillsTheWidthExactly() {
        val table = ChatTables.columns(listOf(70, 80, 90), 301, 64, 240)
        assertFalse(table.scrolls)
        assertEquals(301, table.widths.sum())
        assertTrue(table.widths.zip(listOf(70, 80, 90)).all { (width, natural) -> width >= natural })
    }

    @Test
    fun inlineCodeLosesItsFencesNotItsText() {
        assertEquals("docs.tar.gz", InlineCode.text("`docs.tar.gz`"))
        assertEquals("a ` b", InlineCode.text("`` a ` b ``"))
        assertEquals("  ", InlineCode.text("`  `"))
        assertEquals("one two", InlineCode.text("`one\ntwo`"))
        assertEquals("\u2009x\u2009", InlineCode.padded("`x`"))
        assertEquals("plain", InlineCode.text("plain"))
    }
}
