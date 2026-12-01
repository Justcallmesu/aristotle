package io.github.justcallmesu.aristotle.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/** How one stop of the link looks (design.md §5 error pages). Colour is never the only signal: every state but [Fine] has an icon or a word. */
enum class TileState { Fine, Failing, Busy, NotReached }

/** One stop on the path: its name, one short status word and its [state]. */
data class PathTile(@StringRes val name: Int, @StringRes val status: Int, val state: TileState)

/** Three stops joined by two links; `cuts[i]` is true when the link between tile i and i + 1 is the one that stops. */
data class LinkPathSpec(val tiles: List<PathTile>, val cuts: List<Boolean>) {
    init {
        require(tiles.size == TILES && cuts.size == TILES - 1) { "a link path has $TILES tiles and ${TILES - 1} links" }
    }

    companion object {
        const val TILES = 3
    }
}

/** Pure rules of the strip. */
object LinkPathRules {
    /** Above this effective text scale the strip becomes three stacked rows (tile text would wrap). */
    const val STACK_ABOVE_FONT_SCALE = 1.15f

    /** The `labelMedium` size before the app's text size (TS1) scales it; the tiles are set in it. */
    const val BASE_LABEL_SP = 12f

    /** What the tile text really grows by: the phone's font scale times the app's own text size factor. */
    fun effectiveScale(systemFontScale: Float, appTextScale: Float): Float = systemFontScale * appTextScale

    fun stacked(effectiveScale: Float): Boolean = effectiveScale > STACK_ABOVE_FONT_SCALE

    /** The icon a tile carries beside its status word, if any. */
    @DrawableRes
    fun icon(state: TileState): Int? = when (state) {
        TileState.Failing -> R.drawable.ic_close
        TileState.Busy -> R.drawable.ic_schedule
        TileState.Fine, TileState.NotReached -> null
    }

    /** The one spoken line of the strip: "Phone: Connected. Server: Answered. Hermes: Not running." */
    fun description(names: List<String>, statuses: List<String>): String =
        names.zip(statuses).joinToString(" ") { (name, status) -> "$name: $status." }
}

/**
 * The link strip above an error page's title: where the link stops. One accessibility node with the full
 * description; stacked rows above [LinkPathRules.STACK_ABOVE_FONT_SCALE] of the effective text scale (phone font scale × the app's text size).
 */
@Composable
fun LinkPath(spec: LinkPathSpec, modifier: Modifier = Modifier) {
    val description = LinkPathRules.description(
        spec.tiles.map { stringResource(it.name) },
        spec.tiles.map { stringResource(it.status) },
    )
    val node = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }
    val appScale = MaterialTheme.typography.labelMedium.fontSize.value / LinkPathRules.BASE_LABEL_SP
    if (LinkPathRules.stacked(LinkPathRules.effectiveScale(LocalDensity.current.fontScale, appScale))) {
        Column(modifier = node) {
            spec.tiles.forEachIndexed { i, tile ->
                if (i > 0) Connector(spec.cuts[i - 1], horizontal = false, Modifier.padding(start = Spacing.xxl).size(width = LINK_WIDTH, height = Spacing.m))
                TileRow(tile)
            }
        }
    } else {
        Row(modifier = node.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            spec.tiles.forEachIndexed { i, tile ->
                if (i > 0) Connector(spec.cuts[i - 1], horizontal = true, Modifier.size(width = Spacing.l, height = LINK_WIDTH))
                TileColumn(tile, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

private val LINK_WIDTH = 2.dp
private val TILE_MIN_HEIGHT = 88.dp

private class TileColors(val container: Color, val content: Color, val border: BorderStroke?)

@Composable
private fun colorsOf(state: TileState): TileColors {
    val scheme = MaterialTheme.colorScheme
    return when (state) {
        TileState.Fine -> TileColors(scheme.surfaceContainerLow, scheme.onSurface, null)
        TileState.Failing -> TileColors(scheme.errorContainer, scheme.onErrorContainer, null)
        TileState.Busy -> TileColors(scheme.surfaceContainerHighest, scheme.onSurface, null)
        TileState.NotReached -> TileColors(Color.Transparent, scheme.onSurfaceVariant, BorderStroke(1.dp, scheme.outline))
    }
}

@Composable
private fun TileColumn(tile: PathTile, modifier: Modifier) {
    val colors = colorsOf(tile.state)
    Surface(shape = MaterialTheme.shapes.medium, color = colors.container, border = colors.border, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .heightIn(min = TILE_MIN_HEIGHT)
                .padding(start = Spacing.m, end = Spacing.s, top = Spacing.m, bottom = Spacing.m),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(tile.name), style = MaterialTheme.typography.labelMedium, color = nameColor(tile.state, colors))
            Status(tile, colors.content, TextAlign.Start)
        }
    }
}

@Composable
private fun TileRow(tile: PathTile) {
    val colors = colorsOf(tile.state)
    Surface(shape = MaterialTheme.shapes.medium, color = colors.container, border = colors.border, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .heightIn(min = Sizes.minTouchTarget)
                .padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                stringResource(tile.name),
                style = MaterialTheme.typography.labelMedium,
                color = nameColor(tile.state, colors),
                modifier = Modifier.weight(1f),
            )
            Status(tile, colors.content, TextAlign.End, Modifier.weight(1f))
        }
    }
}

private val ICON_SIZE = 16.dp

/** The tile name stays on the quieter text colour, except on the failing tile where it keeps that tile's content colour. */
@Composable
private fun nameColor(state: TileState, colors: TileColors): Color =
    if (state == TileState.Failing) colors.content else MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun Status(tile: PathTile, color: Color, align: TextAlign, modifier: Modifier = Modifier) {
    val icon = LinkPathRules.icon(tile.state)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs, if (align == TextAlign.End) Alignment.End else Alignment.Start)) {
        if (icon != null) Icon(painter = painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(ICON_SIZE))
        Text(
            text = stringResource(tile.status),
            style = MaterialTheme.typography.labelMedium.let { if (tile.state == TileState.NotReached) it.copy(fontWeight = FontWeight.Normal) else it.copy(fontWeight = FontWeight.SemiBold) },
            color = color,
            textAlign = align,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

/** The 2 dp `outline` line between two tiles; dashed where the link stops. */
@Composable
private fun Connector(cut: Boolean, horizontal: Boolean, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier) {
        val dash = DASH_ON.toPx()
        val effect = if (cut) PathEffect.dashPathEffect(floatArrayOf(dash, DASH_OFF.toPx())) else null
        val stroke = LINK_WIDTH.toPx()
        if (horizontal) {
            drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), stroke, pathEffect = effect)
        } else {
            drawLine(color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), stroke, pathEffect = effect)
        }
    }
}

private val DASH_ON = 3.dp
private val DASH_OFF = 2.dp
