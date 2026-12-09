package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.BlockShape

/** A Home / Chat block (design.md §5): [BlockShape] on `AristotleSurfaces.block`. The caller sets padding inside it. */
@Composable
fun Block(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier = modifier, shape = BlockShape, color = AristotleSurfaces.block, content = content)
}
