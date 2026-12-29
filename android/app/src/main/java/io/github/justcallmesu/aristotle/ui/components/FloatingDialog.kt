package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.LocalDarkTheme
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * The shared dialog (W2-Q4): a [Block] [Spacing.xl] in from the screen sides, vertically centred, with the title in the
 * display font (24/32), the body in `onSurfaceVariant` and the buttons right-aligned, 8 dp apart. The window, scrim and
 * Back handling are Material's `BasicAlertDialog`; [dismissOnBackPress] and [dismissOnClickOutside] keep each dialog's
 * own rule. [text] scrolls when it is taller than the window. The window is full screen and edge to edge
 * (`decorFitsSystemWindows = false`), so Compose sets the adjust mode (`ADJUST_RESIZE` below Android 12, `ADJUST_NOTHING`
 * from 12) and delivers the keyboard inset; `safeDrawing` keeps the block above the keyboard and clear of the bars. With
 * the platform's default decor Compose sets mode 0 and the decor handles the insets, so `imePadding()` got no inset there
 * (checked in the bytecode, not on a device). An outside tap is a tap anywhere on the window outside the block, the side gutters included. The window
 * is secure while the app lock is on ([LocalAppLockOn]). Buttons: [DialogButton].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FloatingDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
) {
    val dismiss by rememberUpdatedState(onDismissRequest)
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside,
            securePolicy = secureFlagPolicy(secure = false, lockOn = LocalAppLockOn.current),
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        DialogBarIcons(overScrim = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(dismissOnClickOutside) {
                    if (dismissOnClickOutside) detectTapGestures { dismiss() }
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Spacing.xl),
            contentAlignment = Alignment.Center,
        ) {
            Block(modifier = Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { } }.then(modifier)) {
                Column(modifier = Modifier.padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.xxl, bottom = Spacing.m)) {
                    if (title != null) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                            ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                                Column(modifier = Modifier.padding(bottom = Spacing.s)) { title() }
                            }
                        }
                    }
                    if (text != null) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { text() }
                            }
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.m),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}

/**
 * A dialog window is edge to edge, so the platform draws its bar icons from the system night mode. [overScrim]: the
 * window is dimmed (60 %), so the bars sit over a darkened app and take light icons in both themes (dark icons would
 * be about 2.4:1 in Light). Otherwise the window is opaque and the icons follow the in-app theme: dark on Light.
 */
@Composable
internal fun DialogBarIcons(overScrim: Boolean) {
    val view = LocalView.current
    val light = !overScrim && !LocalDarkTheme.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = light
        controller.isAppearanceLightNavigationBars = light
    }
}

/** A dialog's text button: `primary`, or `error` for the destructive action (never filled). */
@Composable
fun DialogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        ),
        content = content,
    )
}
