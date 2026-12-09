package io.github.justcallmesu.aristotle.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Block colours (design.md §4, v3): [block] is a Home / Chat block, [onBlock] is what sits on one (field, queued row, meter track). */
@Immutable
class BlockSurfaces internal constructor(val block: Color, val onBlock: Color)

/** Roles only, no hex: dark lifts both one container step so a block still separates from `surface`. */
internal fun blockSurfaces(darkTheme: Boolean, scheme: ColorScheme): BlockSurfaces =
    if (darkTheme) BlockSurfaces(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest)
    else BlockSurfaces(scheme.surfaceContainerLowest, scheme.surfaceContainer)

internal val LocalAristotleSurfaces = staticCompositionLocalOf { blockSurfaces(false, AristotleLightColors) }

/** The [BlockSurfaces] of the theme AristotleTheme set; read like `MaterialTheme.colorScheme`. */
val AristotleSurfaces: BlockSurfaces
    @Composable
    @ReadOnlyComposable
    get() = LocalAristotleSurfaces.current
