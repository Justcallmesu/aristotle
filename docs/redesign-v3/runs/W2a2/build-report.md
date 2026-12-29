# W2a2 build report

Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL, exit 0** (6m 5s, 2054+ unit tests). The first run failed once on `SwitchSheetTest.theSheetFollowsTheSpec:98`: it pinned the old title `Text(...)` call text, which item 3 changed. I updated the pin and re-ran. Nothing committed; no adb; no git checkout/restore/stash/reset.

Base = HEAD + the uncommitted W2a diff. `android/app/src/main/java/io/github/justcallmesu/aristotle/` is abbreviated to `…/` below.

## 1. MINOR-3: taps outside the block dismiss
- `…/ui/components/FloatingSheet.kt:51-57`: the sheet content is a `Box` with `detectTapGestures { onDismissRequest() }`. It covers the side margins and the strip under the block.
- The block takes `pointerInput { detectTapGestures { } }` (`:62`) so taps on its empty space are consumed and do not reach the Box. Rows, lists and scrolling are untouched: children see events first, and this detector consumes only the tap's down and up.
- No ripple, no semantics, not focusable.
- **The strip under the block now includes the nav-bar inset.** The Material sheet swallows taps on its own surface, so the sheet is built with `contentWindowInsets = { WindowInsets(0,0,0,0) }`. The same `BottomSheetDefaults.windowInsets` is applied by the Box (`:56`), after the tap handler. The insets are the same ones as before (safeDrawing top+bottom, IME included).
- **Stop condition: not hit.**
  - Drag-to-dismiss: the tap detector consumes nothing but a completed tap. Moves are left to the sheet's `draggable`, which still sits on the Material surface above it.
  - Nested scroll: child scrollers run before the Box and are unchanged.
  - I did not check either on a device.
- Tests, `FloatingSheetUiTest`:
  - `a tap in the side margin asks to dismiss` (1 call).
  - `a tap in the strip below the block asks to dismiss` (1 call).
  - `a tap on empty space inside the block does not dismiss` (0 calls, row still shown).
- RED: see the table below.

## 2. MINOR-1: TalkBack dismiss
- `FloatingSheet.kt:62-63`: `semantics { dismiss(dismissLabel) { onDismissRequest(); true } }` on the block.
- No existing generic string fit (`prompt_close` and `msg_select_close` belong to other screens). I added `sheet_dismiss`, EN "Close sheet" and ID "Tutup lembar", in `values/strings.xml:1606` and `values-in/strings.xml:1574`, at the end of each file next to the other late additions.
- KDoc updated (`:25-36`) with the dismiss action and the margin taps.
- Test: `TalkBack gets a dismiss action on the block` asserts a node with `SemanticsActions.Dismiss` exists, invokes it, and expects 1 `onDismissRequest`.

## 3. MINOR-2: one selected-row look
- New `…/ui/components/SelectedRow.kt`:
  - `Modifier.selectedRow(selected)` is `clip(shapes.medium)` plus a `secondaryContainer` background.
  - `selectedRowContent(selected, normal)` is `onSecondaryContainer` when selected.
- Used in:
  - `ui/pcs/SwitchSheet.kt:148` (was `onBlock`). Title and line take the content colour (`:159-163`).
  - `ui/settings/SettingsSheets.kt:62` (was `onBlock`).
  - `ui/chat/ModelSheet.kt:322` (already `secondaryContainer`; the inline code is now the helper).
  - `ui/sessions/SessionSheets.kt` `ProfileRow` (was no fill). Name and display name take the content colour.
- Test: `FloatingSheetSourceTest.every picker sheet marks its selected row with the one shared look`. The helper uses `secondaryContainer` and `onSecondaryContainer`, and none of the four files paints its own selected fill.

## 4. NIT-4: session sheets look (content and callbacks unchanged)
- `SessionSheets.kt` `ChipGroup`:
  - `FilterChipDefaults.filterChipColors`: container `AristotleSurfaces.onBlock` (board `--raised-2`), selected `secondaryContainer` / `onSecondaryContainer`.
  - `border = null`, label `SemiBold`.
- Profile rows: item 3.
- Row-action rows (`ActionRow`): inset 12 dp from the block with 12 dp inside, `shapes.medium` clip for the ripple. The icon stays on the 24 dp line, as in the profile rows.
- Deviation: I did not raise the chip height to the board's 36 dp. `TouchTargetTest` and Q67 pin 32 dp chips with a 48 dp touch area.
- Not compared pixel by pixel, no screenshots.

## 5. NIT-6, NIT-1, NIT-5
- **NIT-6:** `FloatingSheet` now draws `Block(...)` (`FloatingSheet.kt:58`), with no own `Surface`, `BlockShape` or block colour. `Block.kt` is unchanged. `FloatingSheetSourceTest.the component is a Block 8 dp in…` asserts `Block(` is used and `BlockShape` / `AristotleSurfaces.block` are absent.
- **NIT-1:** the stale `SwitchSheet.kt` KDoc (`:140`) now describes the selected row. The `ChoiceSheet` KDoc was also stale and is fixed.
- **NIT-5:**
  - `SwitchSheetTest.theSheetFollowsTheSpec` takes the text of `SwitchRow` (from `private fun SwitchRow` to its `RadioButton`). It asserts `.selectedRow(selected)` is in it and no `.background(`. The old file-wide `contains("AristotleSurfaces.onBlock")` is gone.
  - `FloatingSheetUiTest` asserts the bottom edge with `assertEquals(screenHeightPx - gutter, bounds.bottom, 1f)`. The old check was `<=`.

## RED evidence
Scratch copy: `~/.hermes/profiles/pm/cache/scratch/w2a2-red/android`. Scripts: `scratch/w2a2-red-setup.sh`, `scratch/w2a2-red-run.sh`. Log: `scratch/w2a2-red/red.log`.

Mutations:
- `FloatingSheet.kt` is the W2a version (own `Surface`, no margin Box, no dismiss action) with the bottom gutter set to 16 dp.
- `SwitchSheet.kt` has the `.selectedRow(selected)` line removed.

Run: `testDebugUnitTest --tests *FloatingSheetUiTest *FloatingSheetSourceTest *SwitchSheetTest`. Result: 24 tests, 7 failed.

| Item | Test | RED |
|---|---|---|
| 1 | `a tap in the side margin asks to dismiss` | FAILED |
| 1 | `a tap in the strip below the block asks to dismiss` | FAILED |
| 1 | `a tap on empty space inside the block does not dismiss` | passes (control; it must pass in both states) |
| 2 | `TalkBack gets a dismiss action on the block` | FAILED |
| 3 | `every picker sheet marks its selected row…` | FAILED |
| 5/6 | `FloatingSheetSourceTest.the component is a Block…` | FAILED |
| 5 | `FloatingSheetUiTest.the block floats 8 dp…` (exact bottom; 16 dp bottom gutter, which the old `<=` check would have passed) | FAILED |
| 5 | `SwitchSheetTest.theSheetFollowsTheSpec` (row has no selected look) | FAILED |

The old file-wide `onBlock` pin was not re-run against a mutation where `onBlock` appears only outside the row. It is replaced by a scan of the `SwitchRow` text, which the missing-`selectedRow` mutation fails.

## Files
- New: `ui/components/SelectedRow.kt`.
- Modified main: `FloatingSheet.kt`, `SwitchSheet.kt`, `SettingsSheets.kt`, `ModelSheet.kt`, `SessionSheets.kt`, `values/strings.xml`, `values-in/strings.xml`.
- Modified tests: `FloatingSheetUiTest.kt`, `FloatingSheetSourceTest.kt`, `SwitchSheetTest.kt`.

## Deviations and open points
- Insets moved from the Material sheet into `FloatingSheet` (item 1). Needed so the nav-bar strip under the block also dismisses. Robolectric runs with a nav-bar inset of 0, so the nav-bar and IME behaviour is still not checked. It needs a device look, plus drag-to-dismiss and nested scroll from the stop condition.
- Chip height stays 32 dp (above).
- `SwitchSheetTest:98` pin changed because the title `Text` gained `color = selectedRowContent(selected)`. This is not a weakening.
- NIT-2 (`PromptSheet.kt`) and NIT-3 (full-height Model sheet) are not touched, as the brief says.
