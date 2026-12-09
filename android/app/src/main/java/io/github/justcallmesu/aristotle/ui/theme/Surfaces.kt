package io.github.justcallmesu.aristotle.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** Block colours (design.md §4, v3): [block] is a Home / Chat block, [onBlock] is what sits on one (field, queued row, meter track). */
@Immutable
class BlockSurfaces internal constructor(val block: Color, val onBlock: Color)

/** Roles only, no hex. Dark `surfaceContainerLowest` is darker than `surface`, so the dark block starts at High. */
internal fun blockSurfaces(darkTheme: Boolean, scheme: ColorScheme): BlockSurfaces =
    if (darkTheme) BlockSurfaces(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest)
    else BlockSurfaces(scheme.surfaceContainerLowest, scheme.surfaceContainer)

/** The [BlockSurfaces] for the dark flag and colour scheme in force; read like `MaterialTheme.colorScheme`. */
val AristotleSurfaces: BlockSurfaces
    @Composable
    @ReadOnlyComposable
    get() = blockSurfaces(LocalDarkTheme.current, MaterialTheme.colorScheme)
