# W2b4 review: sheets, dialogs and Select text secure while the app lock is on, plus the W2b2 review fixes

Reviewer: fresh context, read-only. I did not run Gradle. Base: HEAD `82d9965` plus the uncommitted W2b4 diff (11 files, +265/−57, and 3 new files). Line numbers come from the clean source; the PM's `/*M3x*/` mutation markers are ignored. I read the library bytecode with `javap` from `~/.gradle/caches` (compose-ui `ui-android` 1.11.4, material3-android 1.4.0); the output is in `~/.hermes/profiles/pm/cache/scratch/w2b4rev/`.

## Verdict: **APPROVE-WITH-FINDINGS**

There are no blockers and no majors. The security part is correct and well tested, and the live toggle is confirmed in the bytecode. The W2b2 MINOR-1/2/3 fixes and NIT-1 are done. Before W2R sign-off, MINOR-1 needs a device check: the bar icons over a dialog are now probably controlled by the dialog window.

## Findings

### MINOR-1: an edge-to-edge FloatingDialog probably now sets the status/nav bar icon colour, which may not follow the app theme
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingDialog.kt:67` (`decorFitsSystemWindows = false`) and `:72` (`fillMaxSize`)

- **HEAD.** With `decorFitsSystemWindows = true`, `DialogLayout.updateProperties` sizes the window MATCH_PARENT × WRAP_CONTENT. The dialog never covered the status bar, so the activity window (`MainActivity.followTheme`, `MainActivity.kt:72-79`) kept control of the bar icons.
- **Now.** The `fillMaxSize` root measures taller than the spec. `DialogLayout.internalOnMeasure` (bytecode offsets 341-397) then adds `FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS` and calls `window.setLayout(-1, -1)`. The `DialogWrapper` init adds `FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_INSET_DECOR` (65792) and `fitInsetsTypes = 0`. So the dialog is a full-screen window over both bars, and Android will most likely take the bar appearance from it.
- **Nothing in compose-ui sets that appearance.** `DialogWrapper`, `DialogLayout` and `AndroidDialog_androidKt` have no `InsetsController` or `Appearance` calls (0 hits). The appearance therefore comes from the window theme:
  - The theme is `FloatingDialogWindowTheme` over the activity's `dialogTheme`. It inherits `windowLightStatusBar` / `windowLightNavigationBar = true` from `Theme.Aristotle` (`res/values/themes.xml`), or false from `values-night`.
  - So the icons follow the **system** night mode, not the in-app `ThemeChoice`.
- **Likely symptoms:**
  - Forced Dark theme on a light-mode system: dark icons over the dimmed ink app, close to unreadable.
  - Light theme: dark icons over parchment dimmed about 60%, which is low contrast.
- **Material handles this itself.** material3 1.4.0's `ModalBottomSheetDialogWrapper` sets `WindowInsetsControllerCompat.setAppearanceLightStatusBars` / `NavigationBars` explicitly (MBSW bytecode offsets 319-370) for the same kind of full-screen window.
- **Also check on the device:** no opaque `statusBarColor = @color/window_background` strip appears, given the newly added `FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS`. Floating windows normally skip the decor colour views, so I expect none.
- **Why MINOR:** it is cosmetic, it only lasts while a dialog is open, and it is inferred from platform rules rather than seen. The brief asks for legibility in both themes, and the builder flagged it for W2R.
- **Ask:** check on the device in Light, Dark, and with a forced theme different from the system mode.
- **Fix if confirmed:**
  - In a `SideEffect` inside the dialog content, take `(LocalView.current.parent as DialogWindowProvider).window`.
  - Set `isAppearanceLightStatusBars` / `isAppearanceLightNavigationBars` to `false`, i.e. light icons over the scrim, the same as the platform gives a dimming dialog.
  - Add a Robolectric check of the decor's appearance.

### MINOR-2: the provider pin doesn't check what its name says ("above AristotleApp")
`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/components/FloatingDialogSourceTest.kt:42-49`

- The test only checks two things: that `MainActivity.kt` contains the text `CompositionLocalProvider(LocalAppLockOn provides appLock)`, and that no other file provides the value.
- If a refactor moved `AristotleApp(...)` out of that block, or emptied the block, every test would stay green. All UI tests provide the local themselves, and nothing tests `MainActivity`'s wiring.
- The behaviour of the whole feature depends on this single point, and the source pin is its only guard.
- **Fix:** match `CompositionLocalProvider\(LocalAppLockOn provides appLock\)\s*\{\s*AristotleApp\(`, or check that `AristotleApp(` comes after the provider text and before its closing brace.

### NIT-1: the new imports split the `androidx.compose.ui.window` group
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/MessageActions.kt:52-53`

The `io.github…LocalAppLockOn` / `secureFlagPolicy` imports sit between `…window.Dialog` (`:51`) and `…window.DialogProperties` (`:54`). Move them down to the other `io.github.justcallmesu.aristotle.*` imports. Lint passes, so this is cosmetic.

### NIT-2: "the block rises above the keyboard inset" doesn't tell old from new code, but its name says it does
`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/components/FloatingDialogUiTest.kt:248-261`

The builder admits it stayed green in RED. The real guard for MINOR-3 is the window-mode test at `:239-246` (FLAG_LAYOUT_IN_SCREEN and adjust mode ≠ 0) together with the source pin, and that is enough. Rename this test or add a KDoc line marking it a smoke check, so nobody later reads it as proof that the keyboard handling works.

### NIT-3: `staticCompositionLocalOf` is acceptable, but say why
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/AppLockSecure.kt:7`

- When the value flips, the provider's whole content (`AristotleApp`) recomposes once. Toggles happen only from Settings, and recomposition keeps state, so the cost is negligible.
- The reads happen in the parent composition (inside the `DialogProperties(...)` built in `FloatingDialog`, `FloatingSheet` and `SelectTextScreen`), not inside the dialog's subcomposition. So the new properties reach the `SideEffect` with either kind of local. `compositionLocalOf` would invalidate only those 3 readers.
- Either choice is correct. One KDoc clause ("rarely changes; a flip recomposes the app once") would stop the next reader re-asking.

### NIT-4: KDoc line length
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingDialog.kt:44` is 150 characters. The neighbouring lines wrap at about 120.

## Check items

### 1. Security
- **Lock on → every sheet, dialog and Select-text window is secure on every API level.** Verified.
  - `FloatingDialog.kt:65`, `FloatingSheet.kt:67` and `MessageActions.kt:285` all go through `secureFlagPolicy(…, LocalAppLockOn.current)`.
  - `SecureOn` is applied unconditionally: `shouldApplySecureFlag(SecureOn, _) = true`, and the flag is set with `Window.setFlags`, with no API-level gate.
- **Live flip while open.** Verified in the bytecode, in both directions:
  - **Compose `Dialog`:** `AndroidDialog_androidKt$Dialog$2$1` (a `SideEffect`, `Dialog` offset 908) → `DialogWrapper.updateParameters` → `setSecurePolicy` → `setFlags(secure ? 0x2000 : ~0x2000, 0x2000)`.
  - **M3 sheet:** `ModalBottomSheet` `SideEffect` → `ModalBottomSheetDialogWrapper.updateParameters-9LQNqLg` → `setSecurePolicy` → `setFlags`.
  - **Recomposition trigger:** `DialogProperties` / `ModalBottomSheetProperties` are compared by value, so a new policy causes a recomposition, and the `SideEffect` runs on every recomposition anyway.
  - **Tests:** the toggle tests cover the dialog, the sheet and Select text.
- **Secret prompt with the lock off (Q51).** `secureFlagPolicy(true, false) = SecureOn` (`PromptSheet.kt:108` passes `secure = secret`). Pinned by `FloatingSheetUiTest` "a secure sheet stays secure with the app lock off" and `PromptSheetWindowTest`. The PM's M33 targets it.
- **Lock off = HEAD.** `secureFlagPolicy(false, false) = Inherit`:
  - HEAD `FloatingDialog` and `SelectTextScreen` used the default policy, which is `Inherit`.
  - HEAD `FloatingSheet` used `if (secure) SecureOn else Inherit`, which is the same expression.
  - No change. (The edge-to-edge FloatingDialog change is independent of the lock and intended: W2b2 MINOR-3.)
- **Windows outside the provider.** There are none.
  - `MainActivity.kt:63-67`: `AristotleTheme { CompositionLocalProvider(LocalAppLockOn provides appLock) { AristotleApp(…) } }`. `AristotleTheme` creates no window.
  - `LockScreen` (`AristotleApp.kt:126`) is a screen, not a window.
  - `CrashReportDialog` (`AristotleApp.kt:131`) is composed inside `AristotleApp`, so it is in scope, and it is never shown while locked.
  - `setContent` is called only once in the app. The only `Dialog(` is `MessageActions.kt:287`, and the only `ModalBottomSheet(` is `FloatingSheet.kt:58`.
- **Popups (FYI, out of scope by the PM's decision).** There are 9 `DropdownMenu(` call sites (StockDetail, TrackRecord, Screener, Terminal, HistoryViewRows, HomeBar, CronForm, AttachmentViews, …), all using the default `PopupProperties` (`Inherit`):
  - A menu opened from inside a sheet inherits the sheet window's flag, so it is secure while the lock is on.
  - A menu on the main screen follows the activity window. That matches the spec ("the main screen keeps today's behaviour").
  - The remaining gap: on Android 10–12, `onPause` secures only the activity window, and `Inherit` is evaluated when the popup is shown or updated. A menu still open when the app leaves is therefore not secure in the recents snapshot.
  - Menus show only action labels. Leave this on the suggestions list.
- **`staticCompositionLocalOf`.** Acceptable; see NIT-3.
- **First frame.** `collectAsStateWithLifecycle` on the `StateFlow` starts from `.value`, so a dialog shown on the first frame already has the right policy.

### 2. FloatingDialog is full screen and edge to edge
- **Scrim and dim are unchanged.**
  - Old: `decorFitsSystemWindows = true` selected `R.style.DialogWindowTheme`.
  - New: `false` selects `FloatingDialogWindowTheme`, which adds `backgroundDimEnabled = true`. The base dialog theme already had dim on, and the dim amount comes from the same dialog theme.
  - The dim is drawn by the window manager behind the window, whatever the window's size.
- **Gutter and above/below taps dismiss only when `dismissOnClickOutside`.** Verified:
  - The root (`FloatingDialog.kt:70-77`) is `fillMaxSize` and runs `detectTapGestures { dismiss() }` only when the flag is true. It is keyed on the flag, so the detector restarts if the flag changes.
  - The pointer input comes before `windowInsetsPadding`, so taps in the bar and inset zones dismiss too.
  - Taps outside the AndroidComposeView child, for example on a wide screen where `BasicAlertDialog`'s `sizeIn(max = 560dp)` narrows the content, still go to `DialogWrapper.onTouchEvent` → `!isInsideContent` → dismiss only when `dismissOnClickOutside`. The content is centred by `DialogLayout.internalOnLayout`.
- **Taps on the block never dismiss.** The `Block`'s own `detectTapGestures {}` (`:80`) consumes the down. The root detector waits for an unconsumed first down, so it never fires. Buttons and fields consume their own events. Covered by "a tap on empty space inside the block does not dismiss".
- **Back is unchanged.** It is still `dismissOnBackPress` through `DialogProperties`. The Back tests are unchanged and still pass; the new Crash Back test is green.
- **TalkBack.** The root adds only pointer input and no semantics, so there is no stray focus target. The content is still under `BasicAlertDialog`'s `paneTitle` node. Dismissal is the system Back, the same as at HEAD.
- **Status/nav bar icons.** See MINOR-1 (device check).
- **Keyboard / Rename field.** Reasoned from the bytecode; it holds:
  - `DialogWrapper.updateParameters` (offsets 62-92) sets the soft input mode to 16 (ADJUST_RESIZE) when the SDK is below 31 and to 48 (ADJUST_NOTHING) from 31. Under `decorFitsSystemWindows = true` it set 0.
  - The init calls `WindowCompat.setDecorFitsSystemWindows(window, false)` and, from API 30, `fitInsetsTypes/Sides = 0`.
  - So the window is never resized or panned. The IME arrives as a window inset that Compose's `WindowInsets.ime` sees on API 29 (through the compat legacy insets) and on 30+.
  - `WindowInsets.safeDrawing` includes the IME, so the root shrinks to the space above the keyboard and the block re-centres there. The text slot is `weight(1f, fill = false).verticalScroll`, so a tall body scrolls instead of pushing the field under the keyboard.
  - This is the same pattern Compose and M3 use for their own edge-to-edge windows. Confirm on the device on Android 10–12 as part of W2R.
- **The KDoc's adjust-mode claim** (`:41-43`) matches the bytecode exactly.

### 3. Tests
- **`SelectTextWindowTest`:** lock on, lock off, and a flip while open, all on the real `ComponentDialog` window flags. It guards M35.
- **`CrashDialogDismissTest`:**
  - It renders the real `CrashReportDialog` with no provider, so the lock is off.
  - It taps outside the window, in the side gutter at mid-height, and in the top inset. It guards against `dismissOnClickOutside = true` being set on the crash dialog, and against the root detector ignoring the flag.
  - The Back test confirms Crash still dismisses on Back.
  - This closes W2b2 MINOR-2.
- **Toggle tests:** dialog, sheet and Select text each go on → off on one open window. They guard the live re-apply.
- **Source pins:**
  - The only raw `Dialog(` is in `SelectTextScreen` and it passes the policy (`:32-39`).
  - The only `ModalBottomSheet` is `FloatingSheet` and it passes the policy (`:52-56`).
  - There is a single provider file (`:42-49`), but see MINOR-2.
  - `imePadding()` is now banned, `decorFitsSystemWindows = false` + `safeDrawing` is required, and the lock policy is required (`:76-78`).
  - `callers()` strips comments and strings, and its look-behind correctly excludes `FloatingDialog(`.
- **Pins weakened?** No.
  - The only changed old asserts are `FloatingDialogSourceTest`'s `imePadding()` (replaced by a stricter pin, which is correct because `imePadding` was the bug) and `FloatingSheetSourceTest:108` (rewritten to the new expression, the same strength).
  - No other test lines were removed. The diff only adds to `FloatingDialogUiTest` and `FloatingSheetUiTest`.
- **Small gaps** (not filed): there is no direct truth-table test of `secureFlagPolicy`, and "lock off → not secure" would also pass with `SecureOff`. The two policies differ only when the host window is secure (Android 10–12 after `onPause`). The PM's M32–M35 cover the important mutants.
- **Weak test:** see NIT-2.

### 4. NIT-1 and scope
- NIT-1 is done: `PairScreen.kt` drops the unused `DialogButton` import, its only change.
- `FloatingSheet.kt` drops its now-unused `SecureFlagPolicy` import. That is part of this change, not an unrelated one.
- There are no unrelated code changes. `tickets.md` and `build-brief.md` are the PM's files and were not reviewed.

## Not verified
- Anything on a device: bar icons (MINOR-1), the dim's appearance, the keyboard on Android 10–12, and TalkBack. My reasoning comes from the bytecode and platform behaviour; no build was run.
- The PM's gate and mutation results (M32–M35); the PM was running them during this review.
