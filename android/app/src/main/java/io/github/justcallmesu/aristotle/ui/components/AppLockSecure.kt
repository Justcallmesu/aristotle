package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.window.SecureFlagPolicy

/** Whether the app lock is on. Provided once above the app (MainActivity); every sheet and dialog window reads it. */
val LocalAppLockOn = staticCompositionLocalOf { false }

/** `SecureOn` for a window that asks for it or while the app lock is on; otherwise `Inherit` (copy the host window's flag). */
fun secureFlagPolicy(secure: Boolean, lockOn: Boolean): SecureFlagPolicy =
    if (secure || lockOn) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
