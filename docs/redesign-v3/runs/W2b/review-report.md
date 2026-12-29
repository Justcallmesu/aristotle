# W2b review report (fresh context, read-only)

Scope: the uncommitted W2b diff on HEAD `cbd92b8` (`tickets.md` ignored), checked against `W2b/build-brief.md`,
`W2b/build-report.md`, `W2a2/review-report.md`, spec W2-Q4 / P22, `docs/spec.md` Q51 and `docs/v2-stocks/spec.md` Q91.
I did not run Gradle and saw no `/*M24*/` or `/*M25*/` markers in `FloatingSheet.kt`. Material3 behaviour comes from
`javap` on the cached **material3-android 1.4.0** aar. Contrast was computed with WCAG 2.x relative luminance
(`~/.hermes/profiles/pm/cache/scratch/w2brev/contrast.py`). I ran nothing on a device.

## Verdict: CHANGES-REQUIRED

- **Security behaviour is intact.** The sudo/secret sheet keeps its old window behaviour, and I found no path where the
  margin tap or `hideThenDismiss` can dismiss or answer it. There is no BLOCKER.
- **MAJOR-1 (Q91):** the holding preview's gain/loss/flat text drops to 5.11-5.12:1 in light theme. That breaks a user
  decision and undoes the deliberate fix HEAD had for this exact case.
- **MAJOR-2:** the Q51 / no-outside-dismiss guards now depend on parameters whose defaults fail open, and no test checks
  them.
- Both fixes are small. Everything else is MINOR or NIT.

## Check 1: security of `PromptSheet` (HEAD vs now)

| Property | HEAD (`git show HEAD:…/PromptSheet.kt`) | Now | Same? |
|---|---|---|---|
| Secure flag when `secret` | `securePolicy = if (secret) SecureOn else Inherit` | `secure = secret` (`PromptSheet.kt:108`) → `FloatingSheet.kt:67`, the same expression | yes |
| `SecureWhileShown()` (activity window) | in `SecretBody` | unchanged (`PromptSheet.kt:341`) | yes |
| Swipe dismiss | `sheetGesturesEnabled = false` | `gesturesEnabled = false` → `sheetGesturesEnabled` | yes |
| Scrim tap | `shouldDismissOnClickOutside = false` | `dismissOnOutsideTap = false` → same property. In M3 1.4.0, `Scrim(color, animateToDismiss, visible = targetValue != Hidden, dismissEnabled = shouldDismissOnClickOutside)` adds the tap detector and the "Close sheet" `onClick` only when `dismissEnabled` (`ModalBottomSheetKt.Scrim` bc 300-621, `ModalBottomSheet$4` bc 611-639). | yes |
| New margin tap | n/a | `pointerInput(false) { if (false) … }` installs no detector, so `hideThenDismiss` is unreachable. A margin tap hits the Box and the M3 sheet `Surface` (its ancestor), so it never reaches the scrim (a sibling). | no new path |
| Back | `shouldDismissOnBackPress = true` → `onDismissRequest` (lower to chip / close withdrawn) | same. Back runs `launch{hide}.invokeOnCompletion{ onDismissRequest() }` (`ModalBottomSheetKt` lambda `$11$10`). | yes |
| Answering | only from the body's buttons | unchanged; `hideThenDismiss` only calls `onDismissRequest`, the same lambda as before | yes |
| Logs / semantics of the secret | platform `EditText`, no logging | unchanged; `Block` is a plain `Surface` with no merging. The dismiss semantics action was removed, nothing added. | yes |

**One stricter difference (FYI).** At HEAD the default drag handle was present. In 1.4.0 its `clickable` is *not* gated by
`sheetGesturesEnabled`: when the sheet is Expanded, a click calls `animateToDismiss` (`ModalBottomSheetContent$7$2$1`
lambda `$1$0`; WhenMappings Expanded → 1). So a tap on the handle (or a TalkBack double-tap on "Drag handle") lowered the
sheet. With `dragHandle = null` that path is gone, and Back is now the only way to lower it, for TalkBack users too. This is
acceptable and arguably better, but it is a behaviour change the build report does not mention.

**Is the secure flag guarded by a test?** No (MAJOR-2). Nothing under `src/test` mentions `SecureOn`, `secure = secret`,
`dismissOnOutsideTap` or `gesturesEnabled`. HEAD had no test either.

**PromptSheet diff is container/look-only:** confirmed. The changes are imports, `@OptIn`, the
`ModalBottomSheet(...)` → `FloatingSheet(...)` call (`:103-109`), the `SheetChoiceGroup` KDoc and its colour (`:299-309`),
and the `SecretBody` comment and field colour (`:352-353`). The `onDismissRequest` lambda is byte-identical, and nothing
in `ApprovalDock.kt` or `ChatDock.kt` changed.

## Check 2: `FloatingSheet.kt`

- **Double dismiss.** Each path either calls `onDismissRequest` once or is cancelled harmlessly. All hides go through the
  `SheetState`'s `MutatorMutex`, so a newer hide cancels the older one. On cancellation, M3's internal
  `AnchoredDraggableState.anchoredDrag` updates `currentValue` only if the offset is within 0.5 px of an anchor (bc
  774-829), so the cancelled job still sees `isVisible == true` and does not dismiss.
  - Margin tap, then scrim tap: the scrim's hide cancels the margin's; only the scrim's completion dismisses.
  - Margin tap, then Back: same. Back's completion calls `onDismissRequest` unconditionally, once.
  - Back, then margin tap: the margin hide cancels Back's job. Back's unconditional completion fires once. The sheet then
    leaves composition, the scope is cancelled, and the margin job sees `isVisible == true`.
  - The residual double-call windows are: a cancel within 0.5 px of Hidden, or a Back/tap inside the single frame between
    "hidden" and the caller dropping the sheet. Both are frame-sized and the same as M3's own scrim path. Every caller's
    `close*` is idempotent. FYI only.
- **The `isVisible` check when the hide is cancelled (drag, new hide, caller removes the sheet):** no dismiss. This is
  correct and matches M3's `animateToDismiss`.
- **A caller that hides the sheet itself:** none can. `SheetState` is private to `FloatingSheet`, and callers close it by
  leaving composition. `hideThenDismiss` captured by `pointerInput(dismissOnOutsideTap)` reads `dismiss` through
  `rememberUpdatedState`, so a stale lambda cannot call an old callback.
- **Removing the `dismiss` action is justified by 1.4.0.** The scrim carries `contentDescription = close_sheet` and an
  `onClick` that calls `animateToDismiss`, but only when `shouldDismissOnClickOutside`. For default sheets that is the
  TalkBack path, and Back is the other one. `FloatingSheetUiTest.kt:81` performs the scrim click and checks the dismissal.
  For the prompt sheet there is no scrim node, so Back is the only TalkBack path; see the FYI above.
- **Insets.** In 1.4.0 the dialog root is `Box(fillMaxSize().imePadding())` (`ModalBottomSheet$4` bc 45-57), so **M3
  itself lifts the whole sheet above the IME**. `imePadding` consumes the IME inset. The Box's
  `windowInsetsPadding(BottomSheetDefaults.windowInsets)` is `safeDrawing.only(Top + Bottom)`, so it effectively adds only
  the nav-bar inset (and the top inset, which the sheet `Surface`'s `consumeWindowInsets` already consumes). It is applied
  once, and `contentWindowInsets` is zeroed.
  - The removed per-sheet `imePadding()` calls were already zero (consumed by the root), so removing them changes nothing.
  - Code search, the holding form, the universe list and the prompt field still sit above the keyboard. The build report's
    reasoning ("the Box's IME inset lifts the block") credits the wrong modifier, but the conclusion holds. No device
    check was done.

## Check 3: moved sheets vs HEAD

The content order, texts, callbacks (`closeSearch`, `pickForHolding`, `addToWatchlist`, `closeWatchActions`,
`moveInWatchlist`, `removeFromWatchlist`, `closeHoldingSheet`, `closeUniverse`, `onClose`), validation (`HoldingInput.*`,
`valid`) and keyboard options/actions are identical. The diff touches only containers, `imePadding`, colours and the
`GroupedRows` → plain `Column` swap.

- `GroupedRows` gave `contentColor = onSurface`. The `Block` `Surface` now gives `contentColorFor(surfaceContainerLowest /
  High)`, which is also `onSurface`.
- `WatchActionsSheet` used to allow a partially expanded state and is now `skipPartiallyExpanded`. For a 3-row sheet there
  is no visible difference.
- `ModelSheet.kt:332,339` (NIT-2): `if (locked) onSurfaceVariant else selectedRowContent(current, onSurface)` and
  `selectedRowContent(true)` are equivalent to the old `when`.

## Check 4: Q91 contrast (StockColors text on `block` / `onBlock`)

The only StockColors text in the diff that sits on `block`/`onBlock` is `ChangeText` for P/L after fees in `PreviewBlock`
(`StocksSheets.kt:403`, inset at `:396`). It can show gain, loss or flat (P/L = 0). No other moved sheet renders
StockColors: code search, watch actions, scoring and universe have none.

| Theme | Background | gain | loss | flat | Q91 ≥ 5.4 |
|---|---|---|---|---|---|
| Light | **`onBlock` = `surfaceContainer` #EBE1CD (now)** | **5.12** | **5.11** | **5.12** | **fail** |
| Light | `surfaceContainerLowest` #FFFBF3 (HEAD preview = light `block`) | 6.44 | 6.42 | 6.44 | pass |
| Light | `surfaceContainerLow` #F0E7D5 (HEAD sheet) | 5.41 | 5.40 | 5.41 | pass |
| Dark | **`onBlock` = `surfaceContainerHighest` #38312A (now)** | **7.31** | **6.95** | **7.66** | pass |
| Dark | `block` = `surfaceContainerHigh` #2D2721 | 8.43 | 8.01 | 8.83 | pass |
| Dark | `surfaceContainerLowest` #110E0B (HEAD preview) | 10.99 | 10.45 | 11.52 | pass |

The builder's 5.12/5.11 figures are correct. Flat (5.12) was not mentioned.

## Check 5: tests

- **Margin test (`FloatingSheetUiTest`): discriminating.** With the clock paused, the old direct call would give 1
  dismissal at once. The build report shows it RED.
- **"No dismiss action" test:** pins the removal. The "closes it" half is covered by `:81`.
- **"No file except the component calls `ModalBottomSheet(`" and "W2b files use `FloatingSheet`, no `Divider`/`imePadding`":**
  both were RED on HEAD, so they are real guards.
- **Insets-once pin (`FloatingSheetSourceTest.kt:60-65`): it does not and cannot fail without "the fix", because there was
  no code fix.** HEAD already had the single `windowInsetsPadding(BottomSheetDefaults.windowInsets)`
  (`HEAD:FloatingSheet.kt:56`) and the zeroed `contentWindowInsets` (`:50`).
  - It is a regression pin: it fails if the padding is deleted or the zeroing is removed. That is what W2a2 MINOR-3
    asked for.
  - The build report's statement that "the old component had no `windowInsetsPadding`" is wrong.
  - The assertion text "so they are not applied twice" overstates the risk: Compose insets padding is consumption-aware,
    and the real failure would be insets applied *outside* the tap Box.
- **Not tested:** any non-default `FloatingSheet` parameter (MAJOR-2).

## Findings

### MAJOR-1: the holding preview breaks Q91 in light theme (5.11-5.12:1 < 5.4:1)
`ui/stocks/StocksSheets.kt:396` (colour), `:403` (`ChangeText`), KDoc `:389-392`

- **Why it matters.** Q91 (`docs/v2-stocks/spec.md:22`, `docs/design.md:512`) is a user decision: "≥ 5.4:1 both themes".
  HEAD's KDoc shows `surfaceContainer` was rejected for this reason ("`surfaceContainer` gave 5.12 / 5.11 light"). The
  change reverts that fix and rewrites the KDoc to call the violation acceptable.
- **AA is not the bar.** Passing WCAG AA 4.5 does not satisfy Q91.
- **The mockup does not override it.** The board's `w-blk inset` asks for an `onBlock` fill, but the spec wins over the
  mockup.
- **Fix (pick one):**
  - Keep the preview on the block colour and mark the inset with a 1 dp `outlineVariant` border instead of a fill:
    `color = AristotleSurfaces.block, border = BorderStroke(1.dp, outlineVariant)`. That gives light 6.44 / 6.42 / 6.44
    and dark 8.43 / 8.01 / 8.83.
  - Or drop the inset fill altogether.
  - Or have the PM get the user to amend Q91. Do not silently accept it.
- **Also:** add a contrast unit test for StockColors against `block` and `onBlock` in both themes. There is none today.

### MAJOR-2: the Q51 secure flag and the no-outside-dismiss guard are untested, behind fail-open defaults
`ui/components/FloatingSheet.kt:47-49,67-69,75-77`; `ui/chat/PromptSheet.kt:103-109`

- **The risk.** The guards used to be literals in the prompt sheet's own `ModalBottomSheetProperties`. They now pass
  through three new parameters whose defaults are the insecure values: `secure = false`, `dismissOnOutsideTap = true`,
  `gesturesEnabled = true`.
- **What slips through today.** Each of these regressions passes every test:
  - dropping one argument in `PromptSheet`;
  - changing the `securePolicy` mapping;
  - wiring the margin detector unconditionally.
  Any of them would allow screenshots of a password (Q51) or a stray tap that drops a waiting sudo prompt.
- **Fix:**
  - In `FloatingSheetUiTest`, add a test with `dismissOnOutsideTap = false, gesturesEnabled = false`. Tap the margin and
    above the sheet, assert `dismissed == 0`, and assert there is no "Close sheet" node.
  - Add a test with `secure = true` that asserts `FLAG_SECURE` on the dialog window. `ModalBottomSheetDialogWrapper` is a
    `ComponentDialog`, so `ShadowDialog.getLatestDialog().window!!.attributes.flags` works under Robolectric.
  - Add a source pin that `PromptSheet` passes `gesturesEnabled = false`, `dismissOnOutsideTap = false`,
    `secure = secret`.

### MINOR-1: the build report misstates the insets RED and the IME mechanism
`docs/redesign-v3/runs/W2b/build-report.md:44,48`

- "The old component had no `windowInsetsPadding`" is false (`HEAD:FloatingSheet.kt:56`). The pin is a regression guard,
  not a RED fix.
- The IME is lifted by M3's root `imePadding()`, not by the Box's `BottomSheetDefaults.windowInsets` (whose IME part is
  consumed).
- Correct both so the next reviewer or device tester checks the right thing. A device check with the keyboard is still owed
  for the holding form and the code search.

### MINOR-2: the prompt sheet lost the drag-handle tap-to-lower path without saying so
`ui/components/FloatingSheet.kt` (`dragHandle = null`) as used by `PromptSheet.kt:103`

- At HEAD a tap or TalkBack double-tap on the handle lowered the prompt to the waiting chip (the handle's `clickable` is
  ungated in 1.4.0).
- Now only Back does. This is fine for security, but record it in the report and the device-QA list, especially for
  TalkBack users.

### NIT-1: the inset-count pin's message and scope
`FloatingSheetSourceTest.kt:64`: "so they are not applied twice" overstates the risk. It does not catch an added
`navigationBarsPadding()` / `safeDrawingPadding()` in the component.

### NIT-2: the source pin is too broad
`FloatingSheetSourceTest.kt:73`: `assertFalse(text.contains("semantics"))` forbids any future legitimate semantics in the
component, e.g. `paneTitle`. Match `dismiss(` instead.

### NIT-3: row ripples are no longer clipped
`StocksSheets.kt:115,236`: removing `GroupedRows` removed the `Surface` that clipped the ripple of `HoldingPickRow`
(`:192`) and the watch-action `ListItem`s. They now ripple as hard rectangles inside the rounded block. The session
`ActionRow` was given a clipped ripple in W2a2. Consider `clip(MaterialTheme.shapes.medium)` on the rows, to match.

### NIT-4: import order
`PromptSheet.kt:70`: the `FloatingSheet` import sits among the `ui.theme` imports, out of order.

## Not verified
- No Gradle run (the build report says the gate passed), no device, IME, TalkBack, predictive back, landscape or
  screenshot check.
- The behaviour claims come from bytecode and source reading.
