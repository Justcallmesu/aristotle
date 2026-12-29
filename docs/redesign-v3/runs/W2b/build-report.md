# W2b build report

Base HEAD cbd92b8. No commits. `tickets.md` untouched (its uncommitted PM edit is not mine).

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL (13m 23s), exit 0. Log: `.hermes/profiles/pm/cache/scratch/gate.log`.

## Part 1: FloatingSheet (`ui/components/FloatingSheet.kt`)
| Finding | Change | Test |
|---|---|---|
| MINOR-1 margin tap skipped the hide animation | Hoisted `rememberModalBottomSheetState`; margin tap calls `hideThenDismiss()` (`sheetState.hide()`, then `onDismissRequest` once, via `rememberUpdatedState`). | `FloatingSheetUiTest` "a tap in the side margin runs the hide animation first, then asks to dismiss once" (clock paused: 0 dismissals, then 1). Source pin "every dismissal path hides the sheet first…". |
| MINOR-2 `dismiss` semantics action | Removed the block's `semantics { dismiss }` and the `sheet_dismiss` string (en + id). The M3 1.4.0 scrim already has the "Close sheet" label and `onClick` (read from the class files). | UI test "the block has no dismiss action of its own, the scrim's Close sheet node closes it"; source pin (no `semantics`). |
| MINOR-3 insets | `windowInsetsPadding(BottomSheetDefaults.windowInsets)` once on the outer Box; `contentWindowInsets` zeroed. Robolectric has zero insets, so this is pinned in source. | `FloatingSheetSourceTest` "the moved window insets are applied exactly once". |
| NIT-2 | `ModelSheet.kt` label and check tint use `selectedRowContent`. | Source test widened: no `onSecondaryContainer` in the picker sheets (SessionSheets excluded, it has its own use). |
| NIT-3 | One-line KDoc on row heights (48-56 / 64 dp, P22). | none |
| NIT-4 | `SwitchSheetTest` now asserts `SwitchRow` and the radio marker exist before `between(...)`. | itself |
| NIT-1 | Moot: the string is gone. | none |

New parameters, defaults keep old callers unchanged: `gesturesEnabled = true`, `dismissOnOutsideTap = true` (scrim and margins), `secure = false` (window secure flag).

## Part 2: moves (look only)
- `StocksSheets.kt`: code search, watchlist actions, holding form → `FloatingSheet`. `GroupedRows` dropped in the actions sheet (plain Column in 8 dp padding, no dividers, same rows and callbacks). Search field and `PreviewBlock` now use `AristotleSurfaces.onBlock`.
- `TrackRecordScreen.kt` `ScoringSheet`, `ScreenerSettingsScreen.kt` `UniverseSheetView` → `FloatingSheet`. `TrackSublineFitTest` anchors intact.
- `PromptSheet.kt` → `FloatingSheet(gesturesEnabled = false, dismissOnOutsideTap = false, secure = secret)`. No logic change was needed, so no stop condition fired.
- Removed `imePadding()` from all four (stock x2, scoring, universe) and unused `ExperimentalMaterial3Api` imports and `@OptIn`.
- Board check: the sheet contents were compared with `wave2-sheets.py` (`search_sheet`, `watch_sheet`, `holding_sheet`, `score_sheet`). I found no content difference.

### PromptSheet.kt: every changed line (container/look only)
- Imports removed: `ExperimentalMaterial3Api`, `ModalBottomSheet`, `ModalBottomSheetProperties`, `rememberModalBottomSheetState`, `SecureFlagPolicy`. Added: `AristotleSurfaces`, `FloatingSheet`.
- `@OptIn(ExperimentalMaterial3Api::class)` on `PromptSheet` removed.
- `ModalBottomSheet(` → `FloatingSheet(`; `sheetState`, `sheetGesturesEnabled = false`, `properties = ModalBottomSheetProperties(...)`, `containerColor` replaced by `gesturesEnabled = false`, `dismissOnOutsideTap = false`, `secure = secret` (the Q51 comment kept). Same flags: Back allowed, outside tap off, secure when secret.
- `SheetChoiceGroup`: KDoc, and row colour `surfaceContainerHigh` → `AristotleSurfaces.onBlock`.
- `SecretBody`: comment, and field container colour `surfaceContainerHigh` → `AristotleSurfaces.onBlock`.
- Untouched: prompt logic, timeouts, answer sending, masking, `ApprovalDock.kt`, `ChatDock.kt`. `onDismissRequest` lambda unchanged.

## Source test
`FloatingSheetSourceTest`: W2b allow-list removed; now only `FloatingSheet.kt` may call `ModalBottomSheet(`. Added: the four W2b files use `FloatingSheet(` and have no `Divider` or `imePadding`.
`FloatingSheetUiTest`: the old direct-`Dismiss`-action test replaced (reason: MINOR-2 removed the action); the margin test now checks animation-first.

## RED (scratch copy `.hermes/profiles/pm/cache/scratch/red/`, old sources from `git show HEAD:`, never via checkout)
`testDebugUnitTest --tests *FloatingSheetUiTest *FloatingSheetSourceTest *SwitchSheetTest`: 27 tests, 6 failed:
- SourceTest: no file except the component calls ModalBottomSheet; every dismissal path hides first; every picker sheet marks its selected row (NIT-2); the W2b sheets go through FloatingSheet.
- UiTest: the margin tap hides first; the block has no dismiss action.
The insets-once pin was not in the failed list. The old component had no `windowInsetsPadding`, so I did not confirm it failed against the old source.
Note: after RED I changed the secure parameter shape and one pin string (`semantics`); the gate run covers the final tests, all green.

## IME check (not run on a device, no adb)
Argued from the code. `FloatingSheet` applies `BottomSheetDefaults.windowInsets` (includes IME) as padding on the full-width Box that wraps the block, and zeroes the Material sheet's own `contentWindowInsets`. So the keyboard lifts the block and its text fields (code search, holding form, scoring, universe) above the IME. The per-sheet `imePadding()` was removed, so the inset is not applied twice. Source pin: exactly one `windowInsetsPadding(BottomSheetDefaults.windowInsets)`. Robolectric has no insets, so no automated keyboard test. **Needs a manual look on a device.**

## Deviations / notes
- Light `onBlock` is `surfaceContainer`, so the holding preview's gain/loss contrast is 5.12/5.11:1, under Q91's 5.4 but over AA 4.5. I changed the KDoc to say this. Check whether Q91's 5.4 must hold.
- `SheetChoiceGroup` is still used only by the prompt sheet; its colour change is outside the brief's literal list but is W2a NIT-2 and look-only.
- Environment: the Gradle scratch copy needed `CHANGELOG.md` and `docs/quotes.json` next to `android/`.

## Files changed
Main: `FloatingSheet.kt`, `ModelSheet.kt`, `PromptSheet.kt`, `StocksSheets.kt`, `TrackRecordScreen.kt`, `ScreenerSettingsScreen.kt`, `values/strings.xml`, `values-in/strings.xml`. Tests: `FloatingSheetSourceTest.kt`, `FloatingSheetUiTest.kt`, `SwitchSheetTest.kt`.
