# W2a review report (fresh context, read-only)

Scope: the uncommitted W2a diff on HEAD. That is 8 modified files plus the new `ui/components/FloatingSheet.kt`, `FloatingSheetSourceTest.kt` and `FloatingSheetUiTest.kt`.
I did not run Gradle. Material3 behaviour was read from the cached **material3-android 1.4.0** aar (composeBom `2026.06.01`) with `javap`, because no sources jar is cached.
I ignored the PM's `/*M17*/` mutation marker.

## Verdict: APPROVE-WITH-FINDINGS

- No BLOCKER or MAJOR findings.
- The component does what W2-Q4 option A asks.
- The five files' content, order, callbacks and state match HEAD. Only the sheet wrapper and the look changed.
- The two edited tests are justified and are not weakened.
- Findings 1–3 are MINOR. They need a PM decision or a device check, not a rework.

## Check 1: FloatingSheet behaviour (M3 1.4.0)

| Question | Answer | Evidence |
|---|---|---|
| Does the block sit above the nav bar? | **Yes.** `contentWindowInsets` is not passed, so the default `BottomSheetDefaults.windowInsets` applies. In 1.4.0 that is `WindowInsets.safeDrawing.only(Bottom + Top)`. `ModalBottomSheetContent` applies it with `windowInsetsPadding` around the content. The block's own 8 dp bottom padding is therefore added *above* the nav-bar inset. | javap: `BottomSheetDefaults.getWindowInsets`, `ModalBottomSheetKt$ModalBottomSheet$1`, `windowInsetsPadding` in `ModalBottomSheetContent$7` |
| Does the keyboard push the Model search field up? | **Yes.** `safeDrawing` includes `ime`, so the sheet content is padded by the IME height. The block ends 8 dp above the keyboard. The Model list (`ModelSheet.kt:151`, `weight(1f)`) shrinks, and the search field at the top stays visible. Not device-checked. | same |
| Does a scrim tap on the transparent 8 dp margin dismiss? | **No, the tap is swallowed.** See MINOR-3. | `SurfaceKt$Surface$1` adds `pointerInput` (click-through blocker) to the M3 sheet's own transparent `Surface` |
| Drag, Back, predictive back, nested scroll | **Unchanged.** `draggableAnchors`, `draggable` and `nestedScroll` still sit on the M3 sheet `Surface`, which spans the full sheet width. The inner `Surface` and `Column` sit between the sheet and the list and do not break nested scroll. The predictive-back scale is applied to the whole sheet, so the block scales with it. `skipPartiallyExpanded = true` is kept. Max width is still 640 dp. | `ModalBottomSheetKt` bytecode |
| Is a TalkBack action lost with `dragHandle = null`? | **Yes**, and it existed before. The HEAD default `dragHandle` is `BottomSheetDefaults.DragHandle()`. The dismiss, expand and collapse semantics actions are attached only inside `if (dragHandle != null)`. See MINOR-1. | `ComposableSingletons$ModalBottomSheetKt$lambda$1121996006$1` calls `DragHandle`; `ModalBottomSheetContent$7` takes an `ifnull` branch around `SemanticsPropertiesKt.dismiss/expand/collapse` |

## Check 2: moved sheets vs HEAD

The only change in each sheet is that `ModalBottomSheet(onDismissRequest = X, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = surfaceContainerLow)` became `FloatingSheet(onDismissRequest = X)`, with the same `X` in every case. Each call still creates its own sheet state inside the component, as before.

| Sheet | Deltas beyond the wrapper |
|---|---|
| MessageActionSheet | None apart from the KDoc. |
| ModelSheet | Divider above the reasoning footer removed. Search field moved from `surfaceContainerHighest` to `AristotleSurfaces.onBlock` (`:212`). |
| SwitchSheet | Divider before "Add a PC" removed. The list now has `bottom = Spacing.s`, replacing the divider's padding. The active row moved from `surfaceContainerHighest` to `onBlock` (`:151`). Rows stay 64 dp (P22). |
| ViewSheet, ProfileSheet, RowActionsSheet | Wrapper only. |
| ChoiceSheet | `SheetChoiceGroup` (grouped `surfaceContainerHigh` row surfaces) was replaced by plain rows (`SettingsSheets.kt:52`). The picked row gets `clip(shapes.medium)` and an `onBlock` background (`:64-65`). The radio role, `selectableGroup`, the `onPick(option)` callback and the order are unchanged. |

All the deltas are look-only and are listed in build-report.md. No behaviour, callback or state change was found.

## Check 3: tests

- **ChatRd5cSourceTest:126.** Adding `FloatingSheet` to `windowCall` is required. Without it, the window scan loses `ModelSheet` and `MessageActionSheet` and the "every window is fed into the cover rule" check fails. It still matches `ModalBottomSheet` for PromptSheet (W2b). The test is not weakened.
- **SwitchSheetTest.theSheetFollowsTheSpec.** The dropped asserts (`ModalBottomSheet(`, `surfaceContainerLow`, `surfaceContainerHighest`, `HorizontalDivider(`) are flipped or replaced to match the intended change: `FloatingSheet(onDismissRequest = onDismiss)`, no `ModalBottomSheet(`, no `HorizontalDivider`, and `AristotleSurfaces.onBlock`. Not weakened. The `onBlock` check is file-wide rather than row-specific (NIT-5).
- **FloatingSheetSourceTest.**
  - The "no ModalBottomSheet / sheet state / divider in the five files" check is meaningful.
  - The "only the component plus the W2b files call `ModalBottomSheet(`" scan works on code with strings and comments stripped, and is a good guard against drift.
  - The token test pins names only (`Spacing.blockGutter` appears somewhere). Placement is covered by the UI test.
- **FloatingSheetUiTest.**
  - The left and right insets are exact (±1 px) and discriminate.
  - The bottom check is an upper bound only (`:96`), with a nav-bar inset of 0.
  - The scrim and Back tests also pass with a plain `ModalBottomSheet`. The build-report says so; they are regression guards only.
  - No test covers a nav-bar inset > 0, the IME, drag-to-dismiss or TalkBack actions. These are acceptable gaps for a Robolectric suite, but they need a device check.

## Check 4: look vs board option A

- Radius `BlockShape` = 28 dp ✓.
- Inset `Spacing.blockGutter` = 8 dp on the sides and bottom ✓. The UI test asserts 8 dp.
- Colour `AristotleSurfaces.block` ✓, no raw colours ✓, no dividers in the five files ✓.
- Top padding `Spacing.xl` = 20 dp, equal to the board's `.sheet.flt` 20 px ✓.
- No handle ✓.
- Selected-row colours differ from the board (MINOR-2).

## Findings

### MINOR-1: `dragHandle = null` removes the sheet's TalkBack dismiss, expand and collapse actions
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/FloatingSheet.kt:40`

- **What changed.** At HEAD every moved sheet had the default `BottomSheetDefaults.DragHandle`. In 1.4.0 that handle is where the sheet's `dismiss`, `expand` and `collapse` semantics actions and the "Drag handle" description live. With `null`, all of them are gone. This is verified in the bytecode.
- **What is left.** TalkBack users can still close the sheet two ways:
  - the scrim's "Close sheet" node, which is clickable and traversed last;
  - Back.
- **Why it matters.** Dismissing now takes a swipe past every row, or Back. Expand and collapse add nothing with `skipPartiallyExpanded`.
- **Context.** No handle is the board's explicit option A, so this is a trade-off, not a bug.
- **Fix options:**
  - add a `dismiss` custom action to the block, e.g. `Modifier.semantics { dismiss { onDismissRequest(); true } }` on the inner `Surface`; or
  - record the trade-off as a PM decision.
- **Also:** the KDoc (`:21-22`) should mention it.

### MINOR-2: three different "selected row" treatments where the board draws one
- `ui/pcs/SwitchSheet.kt:151`: `onBlock`
- `ui/settings/SettingsSheets.kt:65`: `onBlock`
- `ui/chat/ModelSheet.kt:323`: `secondaryContainer`
- Profile rows in `ui/sessions/SessionSheets.kt`: no fill

`wave2-sheets.py` draws the Theme choice, Switch PC, Model and Hermes profile picked rows all as `.rw.sel`, which is `--secondary-container` / `on-secondary-container` (`wave2-style.css`). The code uses tokens, so there is no raw colour, but the brief asks for colours per the board. The four sheets now disagree with each other, and `onBlock` (dark `surfaceContainerHighest`, light `surfaceContainer`) is a much weaker selected cue than the board's.

The PM should pick one treatment, probably `secondaryContainer` to match the board and ModelSheet, and apply it in W2a or note it for W2b.

### MINOR-3: taps on the transparent margins look like scrim taps but do not dismiss
`ui/components/FloatingSheet.kt:35-43`

- **Cause.** The M3 sheet `Surface` is still full width. It is now transparent (`containerColor = Color.Transparent`, `:39`). A non-clickable M3 `Surface` installs a `pointerInput` click-through blocker (`SurfaceKt$Surface$1`), so the scrim never receives taps in:
  - the 8 dp side gutters;
  - the strip below the block (8 dp plus the nav-bar inset).
- **Why it matters.** Those areas show the scrim colour, so they read as scrim, and the KDoc (`:21`) promises that a scrim tap closes the sheet.
- **Impact.** Small target area; a swipe from there still drags the sheet.
- **Next step.** Check on a device. Either accept it and adjust the KDoc, or let gutter taps call `onDismissRequest`.

### NIT-1: stale KDoc
`ui/pcs/SwitchSheet.kt:141` still says "the active one on `surfaceContainerHighest`". The code (`:151`) uses `AristotleSurfaces.onBlock`.

### NIT-2: stale KDoc in a W2b file
`ui/chat/PromptSheet.kt:308-309`: the `SheetChoiceGroup` KDoc still names the "Settings pickers" as a user and says "the sheet itself is `surfaceContainerLow`". Neither is true any more. It is a W2b file, so fix it there.

### NIT-3: full-height Model sheet does not match the board's height cap
`ui/chat/ModelSheet.kt:151` uses `weight(1f)`, so the Model sheet fills the maximum height. The block then runs from just under the status-bar inset to 8 dp above the nav bar, with no top gap. The board caps the floating sheet at `max-height: 84%`. This behaved the same at HEAD, so it is not a regression; it is a device-look item.

### NIT-4: sheets not yet restyled to the board
- `ui/sessions/SessionSheets.kt:117`: the view sheet still uses M3 `FilterChip` (board `.chip` on `--raised-2`).
- Profile and row-action rows are untouched.

The build-report admits this. Track it for the device look or W2b.

### NIT-5: test precision
- `SwitchSheetTest`: `contains("AristotleSurfaces.onBlock")` passes for any use in the file, not only the active row.
- `FloatingSheetUiTest.kt:96`: the bottom check is `<=` only.

Neither is a correctness problem.

### NIT-6: FloatingSheet re-implements `Block`
`ui/components/FloatingSheet.kt:42-45` repeats `Surface(shape = BlockShape, color = AristotleSurfaces.block)` from `ui/components/Block.kt`. Reusing `Block` would keep one definition of "a block".

## Not verified
- No device, IME, nav-bar inset > 0, landscape or TalkBack run.
- No screenshots.
- No Gradle run (the build report's gate is BUILD SUCCESSFUL).

Behavioural claims above come from the 1.4.0 bytecode, not from execution.
