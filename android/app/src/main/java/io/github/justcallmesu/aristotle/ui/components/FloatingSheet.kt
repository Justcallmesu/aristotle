package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * The shared bottom sheet (W2-Q4 A): a [Block] floating [Spacing.blockGutter] from the screen sides and from the bottom
 * (above the navigation bar), with no grab handle and no divider. Swipe down, a tap anywhere outside the block (scrim,
 * side margins, the strip under it) and Back call [onDismissRequest]; it opens fully expanded (`skipPartiallyExpanded`).
 *
 * The Material sheet itself is transparent and edge to edge, so drag keeps working. It swallows taps on its own surface,
 * so the navigation-bar and keyboard insets are applied here, inside our tap target, not by the sheet. Without a handle
 * the sheet loses TalkBack's dismiss action, so the block carries one. [content] lays out in a [Column] and may use
 * `weight`. Rows inside are 48-56 dp; the caller owns their padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dismissLabel = stringResource(R.string.sheet_dismiss)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(onDismissRequest) { detectTapGestures { onDismissRequest() } }
                .windowInsetsPadding(BottomSheetDefaults.windowInsets),
        ) {
            Block(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.blockGutter, end = Spacing.blockGutter, bottom = Spacing.blockGutter)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .semantics { dismiss(dismissLabel) { onDismissRequest(); true } },
            ) {
                Column(modifier = Modifier.padding(top = Spacing.xl), content = content)
            }
        }
    }
}
