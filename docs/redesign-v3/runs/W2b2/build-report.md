# W2b2 build report

Base `b946625`. No commits. `tickets.md` and `spec.md` carry the PM's edits and were not touched by this run.

## Gate

`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **exit 0** (BUILD SUCCESSFUL, 2101 tests).
It took three runs. Runs 1 and 2 each failed on a real-time test that has nothing to do with dialogs, and a different one each time:
`LinkManagerTest.aCandidateThatFailsBeforeTheSupersedeArrives…` (run 1) and `PcSwitcherTest … revoke of the active PC…` (run 2, `TimeoutCancellationException`). Neither is in a file this run touched. Run 1 also failed `Mp6cSweepTest.theUnpairAndRenameDialogTextsScroll`; that one is mine, fixed below. I did not change anything for the two timing tests. They need a look from the PM if they recur.

## 1. Shared dialog

`ui/components/FloatingDialog.kt`: `FloatingDialog(...)` and `DialogButton(...)`, built on Material3 `BasicAlertDialog`. The window, scrim and Back / outside-tap handling are Material's.
- Block: `Block` (`BlockShape` 28 dp, `AristotleSurfaces.block`), 20 dp from the screen sides, centred by the window. Padding is 24 top, 20 sides, 12 bottom.
- Title is `headlineSmall` (display font 24/32) with 8 dp below it. Body is `bodyMedium` in `onSurfaceVariant` and scrolls when it is taller than the window. Buttons are right-aligned, 8 dp apart, in a `FlowRow`.
- `DialogButton` is a text button in `primary`, or in `error` with `destructive = true`. It is never filled or outlined.
- `dismissOnBackPress` and `dismissOnClickOutside` pass through, so each dialog keeps its own rule. The Crash dialog uses `dismissOnClickOutside = false`.
- `imePadding()` is on the block.

Call sites (12 calls in 11 files; the brief said 11, `PcDialogs.kt` holds two):

| Dialog | Now at |
|---|---|
| RenamePcDialog | `ui/pcs/PcDialogs.kt:55` |
| UnpairPcDialog | `ui/pcs/PcDialogs.kt:103` |
| Remove holding | `ui/stocks/StocksSheets.kt:82` |
| Reset universe | `ui/stocks/ScreenerSettingsScreen.kt:389` |
| Session rename | `ui/sessions/SessionSheets.kt:271` |
| Replace PC | `ui/pair/PairScreen.kt:128` |
| Delete address | `ui/settings/SettingsConnection.kt:115` |
| Notification permission | `ui/settings/NotificationPermissionPrompt.kt:33` |
| Crash report | `ui/CrashDialog.kt:35` |
| Cron delete | `ui/cron/CronScreen.kt:314` |
| Model confirm | `ui/chat/ModelSheet.kt:369` |
| Stop process | `ui/chat/StatusStack.kt:325` |

Texts, callbacks, `enabled` rules, the arm timers and validation are unchanged. The unused imports (`AlertDialog`, `Button`, `TextButton`, `ButtonShape`, `verticalScroll` …) were removed.
Look changes the brief mandates: the filled confirm buttons in Rename ×2, Crash Send, Model confirm and Stop process are now text buttons in `primary` or `error`. The outlined error confirms (Unpair, Delete address, Cron delete) are now text buttons in `error`. The Stocks remove button is now `destructive = true`.

## 2. Source test

`FloatingDialogSourceTest` (4 tests):
- Only `FloatingDialog.kt` calls `BasicAlertDialog(`, and nothing calls `AlertDialog(`.
- The 11 files and 12 calls go through `FloatingDialog(`.
- The component is a `Block` with `imePadding()`, `usePlatformDefaultWidth = false`, `error` for the destructive button, and no raw colours.
- No caller keeps its own dialog shape or draws its confirm in `error` itself.

## 3. UI test

`FloatingDialogUiTest` (Robolectric, NATIVE graphics, 8 tests):
- The block's left and right inset is 20 dp.
- Radius and colour: the decor view is drawn to a bitmap. The centre and straight edge are the block colour, the corner pixel is not, and the pixel one radius (28 dp) along the top edge is.
- The destructive button's text colour is `error` and Cancel's is `primary` (`TextLayoutResult` style colour).
- A tap on a button reaches its callback.
- Back dismisses. With `dismissOnBackPress = false` it does not.
- An outside tap dismisses. With `dismissOnClickOutside = false` it does not.

Not covered: vertical centring. The Robolectric dialog window wraps its content, so the test cannot see the screen height. This is left to Material's window.

## 4. W2b3 MINOR-1 (`PromptSheetWindowTest`, tests only, `PromptSheet.kt` unchanged)

- `the activity window is secure while a sudo prompt shows and clear once it is withdrawn`: it uses the real activity window and sets `withdrawn` afterwards.
- `a clarify prompt that becomes a secret prompt makes the sheet window secure`: it runs with no activity, so only the sheet's own policy can set the flag. The sheet stays open while the prompt changes.
Both passed on the first run; no bug found.

## 5. RED evidence

Scratch copy of `android/` (made with `cp -r`, no git) under `~/.hermes/profiles/pm/cache/scratch/red2/`. Five edits were made together:
- Margin `Spacing.xl` → `Spacing.s`.
- Destructive colour → `primary`.
- `Block` → a magenta rectangle `Surface`.
- Back and outside dismissal forced off.
- In `PromptSheet.kt`: the `SecureWhileShown()` call removed and `secure = secret` → `false`.
- An `AlertDialog(` call added to `ScreenerSettingsScreen.kt`.

Run: `testDebugUnitTest --tests "*FloatingDialog*" --tests "*PromptSheetWindowTest"` → 17 tests, **10 failed**:
- `FloatingDialogSourceTest`: `no file except the component calls AlertDialog or BasicAlertDialog`; `the component is a Block from tokens…`
- `FloatingDialogUiTest`: `the block sits 20 dp in from both sides`; `the block is the 28 dp raised surface`; `the destructive button is error and Cancel is primary`; `Back asks to dismiss`; `a tap outside asks to dismiss`
- `PromptSheetWindowTest`: `the activity window is secure while a sudo prompt shows…`; `a clarify prompt that becomes a secret prompt…`; and the existing `a sudo prompt's window is secure`

The same tests pass in the real tree. The two "does not dismiss" tests and the "Cancel is primary" check pass under both, as expected.

## IME check for Rename

`imePadding()` is on the block, and Compose's dialog window uses adjustResize, so the centred block sits above the keyboard. The body scrolls (`weight(1f, fill = false)`), so a short window shrinks the text instead of pushing the field off screen. **Not verified on a device**: there is no adb, and Robolectric does not simulate the keyboard. No test covers it.

## Existing tests updated (old dialog source pinned)

- `PcSettingsUiTest`: the Unpair buttons are now `DialogButton`, and the Replace dialog uses `FloatingDialog` and no longer sets `extraLarge`.
- `Mp6cSweepTest.theUnpairAndRenameDialogTextsScroll`: scrolling now lives in the component, so the test checks that.
- `ChatRd5cSourceTest`: `FloatingDialog` added to the window-call regex.
- `Mp6bUiSourceTest`, `ChatRd5dSourceTest` and `TouchTargetTest` pass unchanged.

## Deviations and notes

- **Replace dialog** (`PairScreen.kt`): the board has no Replace dialog. Its three actions stay in `confirmButton` as a right-aligned `Column` with the old buttons (Replace filled, Add as separate PC tonal, Cancel text). The component needed no special case, but this dialog still has filled and tonal buttons, and `Mp6bUiSourceTest` pins them. Say if the PM wants it flattened to text buttons.
- **Crash dialog**: composed inside `AristotleTheme` (`MainActivity` → `AristotleApp`, line 131), so the stop condition did not apply.
- **Call count**: 12 calls in 11 files, not 11 calls.
- Brief line numbers were a few lines off (`StocksSheets` 83→81, `ScreenerSettings` 396→388, `ModelSheet` 372→369 at base).
- Vertical centring and the keyboard are not tested (see above).

## Files

New: `ui/components/FloatingDialog.kt`, `FloatingDialogSourceTest.kt`, `FloatingDialogUiTest.kt`.
Edited, main: the 11 call-site files in the table above.
Edited, tests: `PromptSheetWindowTest`, `PcSettingsUiTest`, `Mp6cSweepTest`, `ChatRd5cSourceTest`.
