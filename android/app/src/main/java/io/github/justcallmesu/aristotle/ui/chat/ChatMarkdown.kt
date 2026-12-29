package io.github.justcallmesu.aristotle.ui.chat

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownTableBasicText
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownDimens
import com.mikepenz.markdown.model.markdownInlineContent
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.rememberMarkdownState
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

private const val CURSOR_ID = "aristotle.cursor"
private val CURSOR_WIDTH = 8.sp
private val CURSOR_HEIGHT = 17.sp

/**
 * Code blocks and tables use `shapes.small` (design.md §3: code/output blocks, 12 dp Soft). The renderer's own code
 * background takes a Dp, so this mirrors `small`; composables here draw with the shape itself.
 */
private val CODE_CORNER = 12.dp

/** Row lines and the fixed column's edge in a table. */
private val TABLE_LINE = 1.dp

/**
 * Assistant text as Markdown (mikepenz multiplatform-markdown-renderer, Material 3), styled from the theme:
 * chat text 15 / 23, code in Atkinson Hyperlegible Mono, no quote rail (design.md §7). While [streaming], the
 * verdigris block cursor sits at the text end ([StreamCursor]). The previous parse stays on screen while the
 * next chunk parses, so a stream does not flicker. A tapped link opens only when it is a web page ([ChatLinks]).
 */
@Composable
fun ChatMarkdown(text: String, streaming: Boolean, modifier: Modifier = Modifier) {
    val cursorText = remember(text, streaming) { StreamCursor.place(text, streaming) }
    val state = rememberMarkdownState(cursorText.content, retainState = true)
    val description = if (streaming) stringResource(R.string.chat_streaming) else null
    val context = LocalContext.current
    val links = remember(context) { WebLinks(context) }
    // C7: inline code at codeInline (13 sp) on its background, thin-space padded instead of the renderer's spaces.
    val codeSpan = AristotleTextStyles.codeInline.toSpanStyle().copy(background = MaterialTheme.colorScheme.surfaceContainerHigh)
    val cursor = cursorText.place == CursorPlace.Inline
    val annotator = remember(codeSpan, cursor) { chatAnnotator(codeSpan, cursor) }
    Column(modifier = modifier.fillMaxWidth().semantics { description?.let { contentDescription = it } }) {
        CompositionLocalProvider(LocalUriHandler provides links) {
            Markdown(
                markdownState = state,
                colors = chatMarkdownColors(),
                typography = chatMarkdownTypography(),
                modifier = Modifier.fillMaxWidth(),
                padding = chatMarkdownPadding(),
                dimens = markdownDimens(codeBackgroundCornerSize = CODE_CORNER, blockQuoteThickness = 0.dp, tableCornerSize = CODE_CORNER),
                annotator = annotator,
                inlineContent = markdownInlineContent(cursorInline),
                components = chatComponents,
            )
        }
        if (cursorText.place == CursorPlace.Below) StreamingCursor()
    }
}

/** Opens http(s) links in a browser (`ACTION_VIEW`, `BROWSABLE`); any other scheme does nothing. */
private class WebLinks(private val context: Context) : UriHandler {
    override fun openUri(uri: String) {
        val target = ChatLinks.webTarget(uri) ?: return
        val intent = Intent(Intent.ACTION_VIEW, target.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // No browser: the tap does nothing.
        }
    }
}

/** The cursor block: tertiary = live work (design.md §1); it does not blink (§4). */
@Composable
fun StreamingCursor(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val width = with(density) { CURSOR_WIDTH.toDp() }
    val height = with(density) { CURSOR_HEIGHT.toDp() }
    Box(modifier.size(width, height).background(MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraSmall))
}

/** One instance for the process: a new map per recomposition would make every text block rebuild its spans. */
private val cursorInline: Map<String, InlineTextContent> = mapOf(
    CURSOR_ID to InlineTextContent(Placeholder(CURSOR_WIDTH, CURSOR_HEIGHT, PlaceholderVerticalAlign.TextCenter)) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraSmall))
    },
)

/**
 * Code spans as [codeSpan] without the renderer's padding spaces ([InlineCode]); with [cursor], swaps the cursor
 * marker in a text run for the inline cursor. Every other node renders as usual.
 */
private fun chatAnnotator(codeSpan: SpanStyle, cursor: Boolean) = markdownAnnotator { content, child ->
    when {
        child.type == MarkdownElementTypes.CODE_SPAN -> {
            withStyle(codeSpan) { append(InlineCode.padded(child.getTextInNode(content).toString())) }
            true
        }
        cursor && child.type == MarkdownTokenTypes.TEXT -> {
            val run = child.getUnescapedTextInNode(content)
            val at = run.indexOf(StreamCursor.MARK)
            if (at < 0) return@markdownAnnotator false
            append(run.substring(0, at))
            appendInlineContent(CURSOR_ID, "▍")
            append(run.substring(at + 1))
            true
        }
        else -> false
    }
}

/** C5: 12 dp between blocks, 4 around a list, 2 between its items, 16 indent; C9: code scrolls with a 16 dp end inset. */
@Composable
private fun chatMarkdownPadding() = markdownPadding(
    block = Spacing.m,
    list = Spacing.xs,
    listItemTop = Spacing.xxs,
    listItemBottom = Spacing.xxs,
    listIndent = Spacing.l,
    codeBlock = PaddingValues(start = Spacing.m, end = Spacing.l, top = Spacing.s, bottom = Spacing.s),
)

/** One instance for the process, like [cursorInline]. */
private val chatComponents = markdownComponents(
    table = { model -> ChatTable(model) },
    codeFence = { model -> CodeWithCopy(model) { MarkdownCodeFence(model.content, model.node, model.typography.code) } },
    codeBlock = { model -> CodeWithCopy(model) { MarkdownCodeBlock(model.content, model.node, model.typography.code) } },
)

/**
 * Q80a: a code block with a Copy icon at its top-right (48 dp touch). Copies the code only ([CodeBlocks.extract]): no fences, no language tag.
 */
@Composable
private fun CodeWithCopy(model: MarkdownComponentModel, block: @Composable () -> Unit) {
    val context = LocalContext.current
    val host = LocalMessageActions.current
    val code = remember(model.content, model.node) { CodeBlocks.extract(model.content.substring(model.node.startOffset, model.node.endOffset)) }
    val toast = stringResource(R.string.msg_copied)
    val label = stringResource(R.string.code_copy)
    Box(modifier = Modifier.fillMaxWidth()) {
        block()
        IconButton(
            onClick = { copyWithFeedback(context, code, host, toast) },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_content_copy),
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Sizes.chipIcon),
            )
        }
    }
}

/**
 * Q-TB1 A: every table is a grid ([TableGrid]); a table without header cells shows its source in a mono block. The
 * GFM parser always gives a table a header with a cell, so the mono block is a guard for other parse trees.
 */
@Composable
internal fun ChatTable(model: MarkdownComponentModel) {
    val node = model.node
    val rows = remember(node) { tableRows(node) }
    val columns = rows.firstOrNull()?.size ?: 0
    if (columns == 0) {
        MonoBlock(model.content.substring(node.startOffset, node.endOffset).trimEnd())
        return
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        TableGrid(model.content, rows, columns, model.typography.table, available = constraints.maxWidth)
    }
}

/** The header's cells, then each body row's; empty when the table has no header cells. */
private fun tableRows(table: ASTNode): List<List<ASTNode>> {
    val rows = table.children.filter { it.type == GFMElementTypes.HEADER || it.type == GFMElementTypes.ROW }
    if (rows.firstOrNull()?.type != GFMElementTypes.HEADER) return emptyList()
    val cells = rows.map { row -> row.children.filter { it.type == GFMTokenTypes.CELL } }
    return if (cells.first().isEmpty()) emptyList() else cells
}

/**
 * One layout for all cells, so a row is as tall as its tallest cell in the fixed and the scrolling part alike. Columns
 * come from each cell's one-line width ([ChatTables.columns]). When the table scrolls, the first column is placed at
 * the scroll offset (drawn above the cells passing under it) with a hairline edge; in RTL everything mirrors, so the
 * fixed column stays at the start edge.
 */
@Composable
private fun TableGrid(content: String, rows: List<List<ASTNode>>, columns: Int, style: TextStyle, available: Int) {
    val scroll = rememberScrollState()
    // maxValue is Int.MAX_VALUE until the first measure. A table that fits gets no drag, overscroll or scroll action.
    val scrolls = remember(scroll) { derivedStateOf { scroll.maxValue in 1 until Int.MAX_VALUE } }
    val edge = remember(scrolls) { { scrolls.value } }
    val colors = MaterialTheme.colorScheme
    val header = style.copy(fontWeight = FontWeight.W600)
    Layout(
        content = {
            rows.forEachIndexed { row, cells ->
                for (column in 0 until columns) {
                    val cellStyle = if (row == 0) header else style
                    TableCell(content, cells.getOrNull(column), cellStyle, row, column, columns, edge.takeIf { column == 0 })
                }
            }
        },
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(colors.surfaceContainerLow)
            .horizontalScroll(scroll, enabled = scrolls.value)
            .semantics {
                isTraversalGroup = true
                collectionInfo = CollectionInfo(rowCount = rows.size, columnCount = columns)
            },
    ) { cells, _ ->
        val natural = IntArray(columns)
        cells.forEachIndexed { i, cell -> natural[i % columns] = maxOf(natural[i % columns], cell.maxIntrinsicWidth(Constraints.Infinity)) }
        val table = ChatTables.columns(natural.toList(), available, ChatTables.CELL_MIN.roundToPx(), ChatTables.CELL_MAX.roundToPx())
        val widths = table.widths
        // Every constraint is one row tall: Constraints cannot hold a whole long table's height.
        val heights = List(rows.size) { row -> (0 until columns).maxOf { cells[row * columns + it].minIntrinsicHeight(widths[it]) } }
        val placeables = cells.mapIndexed { i, cell -> cell.measure(Constraints.fixed(widths[i % columns], heights[i / columns])) }
        layout(widths.sum(), heights.sum()) {
            val shift = if (table.scrolls) scroll.value else 0
            var y = 0
            heights.forEachIndexed { row, rowHeight ->
                var x = 0
                widths.forEachIndexed { column, width ->
                    val placeable = placeables[row * columns + column]
                    if (column == 0) placeable.placeRelative(shift, y, zIndex = 1f) else placeable.placeRelative(x, y)
                    x += width
                }
                y += rowHeight
            }
        }
    }
}

/**
 * Header cells sit on a `surfaceContainerHighest` band and are announced as headings; body rows after the first get
 * a hairline above. The first column paints its own fill, so cells scrolling under it stay hidden, and draws the
 * fixed edge while [edge] says the table scrolls. Each cell with text is one TalkBack node carrying its row and
 * column; TalkBack reads the table row by row whatever the scroll position.
 */
@Composable
private fun TableCell(content: String, cell: ASTNode?, style: TextStyle, row: Int, column: Int, columns: Int, edge: (() -> Boolean)?) {
    val colors = MaterialTheme.colorScheme
    val isHeader = row == 0
    val blank = cell == null || cell.getTextInNode(content).isBlank()
    val fill = when {
        isHeader -> colors.surfaceContainerHighest
        column == 0 -> colors.surfaceContainerLow
        else -> Color.Transparent
    }
    val line = colors.outlineVariant
    Box(
        modifier = Modifier
            .background(fill)
            .then(
                if (row > 1) {
                    Modifier.drawBehind {
                        val stroke = TABLE_LINE.toPx()
                        drawLine(line, Offset(0f, stroke / 2), Offset(size.width, stroke / 2), stroke)
                    }
                } else {
                    Modifier
                },
            )
            .then(if (edge != null) Modifier.fixedColumn(edge, line) else Modifier)
            .semantics(mergeDescendants = !blank) {
                if (isHeader && !blank) heading()
                collectionItemInfo = CollectionItemInfo(rowIndex = row, rowSpan = 1, columnIndex = column, columnSpan = 1)
                isTraversalGroup = true
                traversalIndex = (row * columns + column).toFloat()
            }
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
    ) {
        if (cell != null) MarkdownTableBasicText(content = content, cell = cell, style = style, maxLines = Int.MAX_VALUE, overflow = TextOverflow.Clip)
    }
}

/**
 * A fixed-column cell: draws the column's end edge while [edge] holds, and takes every pointer hit inside it so a tap
 * never reaches a link scrolled underneath. It consumes nothing, so links in the cell itself still open.
 */
private fun Modifier.fixedColumn(edge: () -> Boolean, line: Color): Modifier = this
    .drawWithContent {
        drawContent()
        if (edge()) {
            val stroke = TABLE_LINE.toPx()
            val x = if (layoutDirection == LayoutDirection.Ltr) size.width - stroke / 2 else stroke / 2
            drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
        }
    }
    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }

/** Mono source on the code background, scrolling sideways with a 16 dp end inset (C9; no fade, §7). */
@Composable
private fun MonoBlock(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.s)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.small),
    ) {
        Text(
            text = text,
            style = AristotleTextStyles.codeInline,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(start = Spacing.m, end = Spacing.l, top = Spacing.s, bottom = Spacing.s),
        )
    }
}

@Composable
private fun chatMarkdownColors() = markdownColor(
    text = MaterialTheme.colorScheme.onSurface,
    codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
    inlineCodeBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
    dividerColor = MaterialTheme.colorScheme.outlineVariant,
    tableBackground = MaterialTheme.colorScheme.surfaceContainerLow,
)

@Composable
private fun chatMarkdownTypography() = with(MaterialTheme.typography) {
    val text = AristotleTextStyles.chatText
    markdownTypography(
        h1 = titleLarge,
        h2 = titleLarge,
        h3 = titleMedium,
        h4 = titleSmall,
        h5 = titleSmall,
        h6 = titleSmall,
        text = text,
        code = AristotleTextStyles.codeInline,
        inlineCode = AristotleTextStyles.codeInline,
        quote = text.copy(fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant),
        paragraph = text,
        ordered = text,
        bullet = text,
        list = text,
        // Links stay ink: underline and weight, no accent colour (design.md §1 role rules).
        textLink = TextLinkStyles(style = SpanStyle(fontWeight = FontWeight.W600, textDecoration = TextDecoration.Underline)),
        table = text,
    )
}
