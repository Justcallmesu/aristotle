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
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * The shared bottom sheet (W2-Q4 A): a [Block] floating [Spacing.blockGutter] from the screen sides and from the bottom
 * (above the navigation bar), with no grab handle and no divider. Swipe down, a tap anywhere outside the block (scrim,
 * side margins, the strip under it) and Back run the sheet's hide animation, then call [onDismissRequest]; it opens fully
 * expanded (`skipPartiallyExpanded`).
 *
 * The Material sheet itself is transparent and edge to edge, so drag keeps working. It swallows taps on its own surface,
 * so the navigation-bar and keyboard insets are applied here, inside our tap target, not by the sheet. TalkBack closes it
 * through the scrim's "Close sheet" node (M3 1.4.0 gives it a label and an `onClick`), so the block carries no action of
 * its own. [gesturesEnabled] false turns off swipe-to-dismiss; [dismissOnOutsideTap] false keeps the scrim and the
 * margins from dismissing; [secure] sets the window's secure flag (no screenshot or recents preview), and the window is
 * secure whenever the app lock is on ([LocalAppLockOn]), also when it flips while the sheet is open. [content] lays out
 * in a [Column] and may use `weight`. One-line rows inside are 48-56 dp, two-line rows 64 dp (P22); the caller owns their
 * padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    gesturesEnabled: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    secure: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismissRequest)
    val hideThenDismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) dismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetGesturesEnabled = gesturesEnabled,
        shape = RectangleShape,
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        properties = ModalBottomSheetProperties(
            securePolicy = secureFlagPolicy(secure, LocalAppLockOn.current),
            shouldDismissOnBackPress = true,
            shouldDismissOnClickOutside = dismissOnOutsideTap,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(dismissOnOutsideTap) {
                    if (dismissOnOutsideTap) detectTapGestures { hideThenDismiss() }
                }
                .windowInsetsPadding(BottomSheetDefaults.windowInsets),
        ) {
            Block(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.blockGutter, end = Spacing.blockGutter, bottom = Spacing.blockGutter)
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                Column(modifier = Modifier.padding(top = Spacing.xl), content = content)
            }
        }
    }
}
