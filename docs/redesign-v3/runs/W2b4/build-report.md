# W2b4 build report

Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL, exit 0** (2121 tests). The first full run had one failure, `FloatingSheetSourceTest > the component maps its three guards onto the Material sheet`: it pinned the old `if (secure) ...` text. I updated that pin and re-ran the whole gate.

## Changes

- **One source for "lock on"**: new `ui/components/AppLockSecure.kt:7` `LocalAppLockOn` (default false), and `:10` `secureFlagPolicy(secure, lockOn)` = `SecureOn` if `secure || lockOn`, else `Inherit`. Provided once at `MainActivity.kt:64` from the already-collected `appLock`. `onPause`, recents and `SecureWhileShown` are untouched.
- **Sheet**: `FloatingSheet.kt:67` uses `secureFlagPolicy(secure, LocalAppLockOn.current)`. The KDoc is updated at `:38`. No caller changed.
- **Dialog**: `FloatingDialog.kt:65` uses the same policy. No caller changed.
- **SelectTextScreen** (PM option 1): `MessageActions.kt:285` uses the same policy, with `LocalAppLockOn.current`.
- **Live toggle**: compose's `DialogWrapper.updateParameters` re-applies `setSecurePolicy` on each recomposition (read from the bytecode). The Robolectric toggle tests below show a flip while open reaches the window for the sheet, the dialog and `SelectTextScreen`, so I did not hit the stop condition.
- **MINOR-1** (gutter tap): `FloatingDialog.kt:70-77` makes the content root fill the window, and `detectTapGestures { dismiss() }` (when `dismissOnClickOutside`) runs on it. The block swallows its own taps. The 20 dp gutter is padding inside that root, so a gutter tap dismisses.
- **MINOR-2** (crash dialog dismiss pin): new `ui/CrashDialogDismissTest.kt`. It checks that taps outside and in the gutter keep the real `CrashReportDialog` open, and that Back dismisses it.
- **MINOR-3** (keyboard):
  - Finding, from the bytecode and not on a device: with the default decor, Compose sets soft-input mode 0 and `imePadding()` got no inset, so the KDoc claim was untrue.
  - Fix at `FloatingDialog.kt:67,76`: `decorFitsSystemWindows = false` plus `windowInsetsPadding(WindowInsets.safeDrawing)`, replacing `imePadding()`. Compose then sets ADJUST_RESIZE (below 12) or ADJUST_NOTHING (12+) and delivers the IME inset.
  - KDoc rewritten at `:41-45`. The source-test pin now requires `decorFitsSystemWindows = false` and `safeDrawing`, and bans `imePadding()`.
  - Device check goes to W2R.
- **NIT-1**: unused `DialogButton` import removed from `PairScreen.kt`.

## Tests (all green in the gate)

- `FloatingDialogUiTest` (+7): the gutter tap dismisses and respects `dismissOnClickOutside=false`; a tap inside the block does not dismiss; lock on → FLAG_SECURE, off → not, and a toggle while open follows; the soft-input mode is an adjust mode, not 0; the block rises above a 300 dp IME inset.
- `FloatingSheetUiTest` (+4): lock on → secure, off → not, a toggle while open follows, and `secure=true` stays secure with the lock off.
- `ui/chat/SelectTextWindowTest` (new, 3): lock on, lock off, toggle while open.
- `CrashDialogDismissTest` (new, 2).
- `FloatingDialogSourceTest` (+3, one pin rewritten):
  - The only raw `Dialog(` is `SelectTextScreen` in `ui/chat/MessageActions.kt`, and it passes the lock policy.
  - The only `ModalBottomSheet` is `FloatingSheet`, and it passes the policy.
  - `LocalAppLockOn provides` appears only in `MainActivity.kt`.
  - The `imePadding` pin is replaced by the pins above.
- `FloatingSheetSourceTest`: one pin updated to the new policy text.
- Existing `PromptSheetWindowTest` (secret prompts) and `ChatRd5cSourceTest` stay green.

## RED evidence

Scratch copy `~/.hermes/profiles/pm/cache/scratch/w2b4_red/android` (plus `CHANGELOG.md` and `docs/quotes.json` beside it, needed by the build). No git was used. Logs: `w2b4_red/red1.log`, `red2.log`.

Run 1 reverted the lock read in the sheet, dialog and `SelectTextScreen` (`lockOn = false`). It also reverted the gutter dismiss, removed `dismissOnClickOutside = false` in `CrashDialog.kt`, provided `false` in `MainActivity`, and added a raw `Dialog(` in a new file. Result: 12 failed of 46:
- `CrashDialogDismissTest > a tap outside or in the gutter does not dismiss the crash dialog`
- `SelectTextWindowTest`: lock on, and toggle
- `FloatingDialogSourceTest`: provider, raw `Dialog`, sheet policy, and the component/keyboard pin
- `FloatingDialogUiTest`: toggle, gutter tap, lock on
- `FloatingSheetUiTest`: toggle, lock on

Run 2 restored the Dialog's `decorFitsSystemWindows = true` with `imePadding()`. `FloatingDialogUiTest > the dialog window is edge to edge with an adjust mode, not mode 0` failed, as did the three still-reverted tests.

## Deviations

- **`the block rises above the keyboard inset` is not a discriminating test.** It stayed green in the MINOR-3 RED run: Robolectric dispatching an IME inset to the decor does not reproduce the real decor swallowing it. The adjust-mode test and the source pin carry MINOR-3. The real keyboard behaviour needs the W2R device check.
- **Dialog structure change**: `FloatingDialog` is now full screen and edge to edge, with the block centred inside it, to fix MINOR-1 and MINOR-3. The visual result should be the same, but the W2R pass should confirm it on a device.
- **`SelectTextScreen`** is in scope per the PM (option 1). DropdownMenu popups are out of scope (action labels only).
- The working tree also shows `build-brief.md` and `tickets.md` modified. Those are the PM's, not mine.
