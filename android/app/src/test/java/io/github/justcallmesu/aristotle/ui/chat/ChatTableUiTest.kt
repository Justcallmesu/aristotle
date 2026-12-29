package io.github.justcallmesu.aristotle.ui.chat

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.m3.markdownTypography
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.CompositeASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Q-TB1 A on a 320 dp transcript: a 5-column table is a grid whose first column stays put while the others scroll. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChatTableUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private lateinit var context: Context

    private fun show(markdown: String = TABLE, direction: LayoutDirection = LayoutDirection.Ltr, waitFor: String = HEAD_FIRST, tall: Boolean = false) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            context = LocalContext.current
            AristotleTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    // A tall table sits in a vertical scroll like the transcript, so nothing above it bounds its height.
                    val column = if (tall) Modifier.verticalScroll(rememberScrollState()) else Modifier
                    Box(Modifier.width(320.dp).then(column)) { ChatMarkdown(markdown, streaming = false) }
                }
            }
        }
        // The renderer parses off the main thread. With the clock held, the frame its result asks for runs here, not on the
        // parser's thread (CalledFromWrongThreadException otherwise).
        rule.waitUntil(60_000) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodes(hasText(waitFor, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun `a five-column table is a grid, its first column fixed while the rest scroll, rows aligned`() {
        show()
        rule.onAllNodes(hasText("|", substring = true)).assertCountEquals(0)

        val headFirst = cell(HEAD_FIRST)
        val bodyFirst = cell(LONG_FIRST)
        val later = cell(HEAD_LATER)
        val before = listOf(headFirst, bodyFirst, later).map { it.left }

        scrollBy(150f)

        assertEquals("the header's first cell stays", before[0], cell(HEAD_FIRST).left, 0.5f)
        assertEquals("the body's first cell stays", before[1], cell(LONG_FIRST).left, 0.5f)
        assertNotEquals("a later column moves", before[2], cell(HEAD_LATER).left, 0.5f)
    }

    @Test
    fun `rows keep one height across the fixed and scrolling parts and nothing is cut`() {
        show()
        assertRowsAlignedAndWhole()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `at font scale 1_3 rows stay aligned and nothing is cut`() {
        show()
        assertRowsAlignedAndWhole()
    }

    // TB1b MAJOR-1: Constraints cannot hold more than 262,142 px; no child may be measured with the whole table height.
    @Test
    @Config(qualifiers = "xxhdpi", fontScale = 2f)
    fun `a table taller than the largest Constraints composes without throwing`() {
        val rows = (1..TALL_ROWS).joinToString("\n") { "| r$it | v |" }
        show("| Row | Value |\n|---|---|\n$rows", waitFor = "r$TALL_ROWS", tall = true)
        assertTrue("the table is past the limit", grid().size.height > MAX_CONSTRAINT)
        assertEquals(1, rule.onAllNodes(hasText("r$TALL_ROWS", substring = true)).fetchSemanticsNodes().size)
    }

    // TB1b MAJOR-2: Notes is wider than the room beside the fixed column in TB1; it must fit there whole at some scroll.
    @Test
    fun `the widest scrolling column fits on screen whole beside the fixed column`() {
        show()
        scrollBy(10_000f)
        val viewport = grid().bounds()
        val fixed = cell(HEAD_FIRST)
        val notes = cell("Notes")
        assertTrue("Notes starts after the fixed column: $notes vs $fixed", notes.left >= fixed.right - 0.5f)
        assertTrue("Notes ends inside the table: $notes vs $viewport", notes.right <= viewport.right + 0.5f)
    }

    // TB1b MINOR-1: in RTL the grid mirrors and the first column stays at the start (right) edge.
    @Test
    fun `in RTL the first column stays at the start edge while the rest scroll`() {
        show(direction = LayoutDirection.Rtl)
        val viewport = grid().bounds()
        assertEquals("the first column starts at the right", viewport.right, cell(HEAD_FIRST).right, 0.5f)
        assertTrue("the second column is left of the first", cell("Status").right <= cell(HEAD_FIRST).left + 0.5f)
        val before = listOf(cell(HEAD_FIRST).left, cell(LONG_FIRST).left, cell(HEAD_LATER).left)

        // A positive x scrolls toward the end, which is leftward in RTL; take whichever sign moves the table.
        scrollBy(-150f)
        if (cell(HEAD_LATER).left == before[2]) scrollBy(150f)

        assertNotEquals("a later column moves", before[2], cell(HEAD_LATER).left, 0.5f)
        assertEquals("the header's first cell stays", before[0], cell(HEAD_FIRST).left, 0.5f)
        assertEquals("the body's first cell stays", before[1], cell(LONG_FIRST).left, 0.5f)
        assertEquals("still at the right edge", viewport.right, cell(HEAD_FIRST).right, 0.5f)
    }

    // TB1b MINOR-2: a tap on the fixed column never opens a link scrolled under it; its own links still open.
    @Test
    fun `a tap on the fixed column does not reach a link under it, and the fixed column's own link opens`() {
        show(LINK_TABLE)
        tapCentre(textBounds(HIDDEN_LINK))
        assertEquals("the link opens while it is in view", HIDDEN_URL, nextOpened())

        scrollBy(cell(HEAD_LINK).width)
        val hidden = textBounds(HIDDEN_LINK)
        assertTrue("the link now lies under the fixed column", cell(FIXED_PLAIN).contains(hidden))
        tapCentre(hidden)
        assertNull("the tap stays on the fixed column", nextOpened())

        tapCentre(textBounds(FIXED_LINK))
        assertEquals("a link in the fixed column opens", FIXED_URL, nextOpened())
    }

    // TB1b MINOR-4: every cell with text is one node carrying its row and column, header cells with text are headings,
    // and TalkBack reads row by row.
    @Test
    fun `each cell is one TalkBack node with its row and column, read row by row`() {
        show(SPARSE_TABLE)
        val expected = listOf(
            "Task" to (0 to 0), "Due" to (0 to 2),
            "Docs" to (1 to 0), "Done" to (1 to 1), "Monday" to (1 to 2),
            "Ship" to (2 to 0), "Open" to (2 to 1), "Friday" to (2 to 2),
        )
        for ((text, at) in expected) {
            val node = rule.onNodeWithText(text, substring = true).fetchSemanticsNode()
            val info = node.config.getOrNull(SemanticsProperties.CollectionItemInfo)
            assertEquals("$text: row, column on the focused node", at, info?.rowIndex to info?.columnIndex)
            assertEquals("$text heading", at.first == 0, node.config.getOrNull(SemanticsProperties.Heading) != null)
        }
        val blankHeader = items().single { it.info.rowIndex == 0 && it.info.columnIndex == 1 }
        assertNull("an empty header cell is not a heading", blankHeader.node.config.getOrNull(SemanticsProperties.Heading))

        val order = items().sortedBy { it.node.config.getOrNull(SemanticsProperties.TraversalIndex) }.map { it.info.rowIndex to it.info.columnIndex }
        val rowByRow = (0 until 3).flatMap { row -> (0 until 3).map { row to it } }
        assertEquals(rowByRow, order)
    }

    // TB1b MINOR-5: a short row gets empty cells, a long row's extra cells are dropped, rows stay one height.
    @Test
    fun `ragged rows fill to the header's columns`() {
        show("| A | B | C |\n|---|---|---|\n| one |\n| x | y | z | extra |", waitFor = "one")
        rule.onAllNodes(hasText("extra", substring = true)).assertCountEquals(0)
        val short = items().filter { it.info.rowIndex == 1 }
        assertEquals(listOf(0, 1, 2), short.map { it.info.columnIndex }.sorted())
        assertEquals(1, short.map { it.node.size.height }.distinct().size)
        assertEquals(cell("z").top, cell("x").top, 0.5f)
        assertEquals(cell("one").bottom, cell("x").top, 0.5f)
    }

    // TB1b MINOR-5 / MINOR-3: a table that fits fills the width exactly and has no scroll.
    @Test
    fun `a fitting table fills the width and does not scroll`() {
        show("| Left | Right |\n|---|---|\n| one | two |", waitFor = "Left")
        val viewport = grid().bounds()
        assertEquals(viewport.left, cell("Left").left, 0.5f)
        assertEquals(cell("Left").right, cell("Right").left, 0.5f)
        assertEquals(viewport.right, cell("Right").right, 0.5f)
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy)).assertCountEquals(0)
    }

    // TB1b MINOR-5: the GFM parser always gives a table header cells, so a tree without a header is built here.
    @Test
    fun `a table without header cells shows its source in a mono block`() {
        val content = "| a | b |\n|---|---|\n| c | d |"
        val parsed = MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(content)
        val table = parsed.children.single { it.type == GFMElementTypes.TABLE }
        val headless: ASTNode = CompositeASTNode(GFMElementTypes.TABLE, table.children.filter { it.type == GFMElementTypes.ROW })
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                Box(Modifier.width(320.dp)) { ChatTable(MarkdownComponentModel(content, headless, markdownTypography())) }
            }
        }
        rule.onNodeWithText("| c | d |").fetchSemanticsNode()
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionInfo)).assertCountEquals(0)
    }

    private fun assertRowsAlignedAndWhole() {
        val first = cell(LONG_FIRST)
        val neighbour = cell(SHORT_SAME_ROW)
        assertEquals("same top", first.top, neighbour.top, 0.5f)
        assertEquals("same height", first.height, neighbour.height, 0.5f)
        assertTrue("the long first cell wraps", layout(LONG_FIRST).lineCount > 1)
        assertTrue("its row is taller than a one-line row", first.height > cell(SHORT_ROW).height)

        for (text in ALL_CELLS) {
            val result = layout(text)
            assertFalse("$text overflows", result.hasVisualOverflow)
            assertFalse("$text is ellipsized", (0 until result.lineCount).any { result.isLineEllipsized(it) })
            assertTrue("$text lies inside its cell", cell(text).contains(textBounds(text)))
        }
    }

    private fun scrollBy(x: Float) {
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy)).performSemanticsAction(SemanticsActions.ScrollBy) { it(x, 0f) }
        rule.waitForIdle()
    }

    private fun tapCentre(bounds: Rect) {
        rule.onRoot().performTouchInput { click(bounds.center) }
        rule.waitForIdle()
    }

    private fun nextOpened(): String? = shadowOf(context as Activity).nextStartedActivity?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString

    private fun grid(): SemanticsNode = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionInfo)).fetchSemanticsNode()

    private class Item(val node: SemanticsNode, val info: CollectionItemInfo)

    private fun items(): List<Item> = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionItemInfo)).fetchSemanticsNodes()
        .map { Item(it, it.config[SemanticsProperties.CollectionItemInfo]) }

    /** The cell box: each cell with text merges into one node. Cell text keeps a trailing space. */
    private fun cell(text: String): Rect = rule.onNodeWithText(text, substring = true).bounds()

    private fun textBounds(text: String): Rect = rule.onNodeWithText(text, substring = true, useUnmergedTree = true).bounds()

    // Unclipped: a cell past the viewport's edge keeps its real bounds.
    private fun SemanticsNodeInteraction.bounds(): Rect = fetchSemanticsNode().bounds()

    private fun SemanticsNode.bounds(): Rect = Rect(positionInRoot, size.toSize())

    private fun Rect.contains(other: Rect): Boolean =
        other.left >= left - 0.5f && other.top >= top - 0.5f && other.right <= right + 0.5f && other.bottom <= bottom + 0.5f

    private fun layout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText(text, substring = true, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    private companion object {
        const val MAX_CONSTRAINT = 262_142
        const val TALL_ROWS = 2_500
        const val HEAD_FIRST = "Task"
        const val HEAD_LATER = "Owner"
        const val LONG_FIRST = "Move the release build onto the new signing key before the store review"
        const val SHORT_SAME_ROW = "Blocked"
        const val SHORT_ROW = "Docs"
        // Wider than the 192 dp left beside the fixed column on 320 dp: TB1 gave it the full 240.
        const val LONG_NOTE = "Waiting on the keystore from the release team before the store review can start"
        val ALL_CELLS = listOf(HEAD_FIRST, "Status", "Due", "Owner", "Notes", LONG_FIRST, SHORT_SAME_ROW, SHORT_ROW, "Done", "Ana")
        val TABLE = """
            | Task | Status | Due | Owner | Notes |
            |---|---|---|---|---|
            | $LONG_FIRST | $SHORT_SAME_ROW | Friday | Budi | $LONG_NOTE |
            | $SHORT_ROW | Done | Monday | Ana | Published |
        """.trimIndent()

        const val HEAD_LINK = "Link"
        const val FIXED_PLAIN = "Release the signed build"
        const val HIDDEN_LINK = "notes"
        const val HIDDEN_URL = "https://example.com/hidden"
        const val FIXED_LINK = "guide"
        const val FIXED_URL = "https://example.com/fixed"
        val LINK_TABLE = """
            | Task | Link | Status | Due | Owner | Notes |
            |---|---|---|---|---|---|
            | $FIXED_PLAIN | [$HIDDEN_LINK]($HIDDEN_URL) | Blocked | Friday | Budi | Waiting on the keystore |
            | [$FIXED_LINK]($FIXED_URL) | none | Done | Monday | Ana | Published |
        """.trimIndent()

        val SPARSE_TABLE = """
            | Task |  | Due |
            |---|---|---|
            | Docs | Done | Monday |
            | Ship | Open | Friday |
        """.trimIndent()
    }
}
