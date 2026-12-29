# W2a build report

Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL, exit 0** (final run, 9m 28s). Nothing committed; no adb.

## Component
`ui/components/FloatingSheet.kt`:
```kotlin
@Composable fun FloatingSheet(onDismissRequest: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
```
Wraps `ModalBottomSheet(skipPartiallyExpanded = true, dragHandle = null, containerColor = Transparent, shape = RectangleShape)`. Inside it draws a `Surface(BlockShape /*28 dp*/, AristotleSurfaces.block)` with `Spacing.blockGutter` (8 dp) on both sides and the bottom. The Material sheet stays edge to edge, so its nav-bar/IME insets and drag-to-dismiss are untouched. No dividers, no handle, no raw colours. Dismiss (scrim, swipe, Back) is unchanged.

## Moved sheets (all `FloatingSheet(` calls)
- Theme / ChoiceSheet: `ui/settings/SettingsSheets.kt:42`
- Switch PC: `ui/pcs/SwitchSheet.kt:83` (`HorizontalDivider` removed)
- Model: `ui/chat/ModelSheet.kt:121` (`HorizontalDivider` removed)
- Sessions: `ui/sessions/SessionSheets.kt:84` (view), `:134` (profile), `:207` (row actions)
- Message actions: `ui/chat/MessageActions.kt:252`

## Tests
- New `ui/components/FloatingSheetUiTest.kt` (Robolectric Compose): content shows and goes; scrim tap dismisses; Back dismisses; block is 8 dp from left, right and bottom.
- New `ui/components/FloatingSheetSourceTest.kt`: the five files have no `ModalBottomSheet`/divider and use `FloatingSheet(`; across all of `main`, only `FloatingSheet.kt` plus the four W2b files call `ModalBottomSheet(`; the component has `dragHandle = null`, `BlockShape`, `AristotleSurfaces.block`, `Spacing.blockGutter`, no raw colour.
- Updated `SwitchSheetTest.kt` (theSheetFollowsTheSpec): it pinned `ModalBottomSheet(`, `containerColor = surfaceContainerLow`, `HorizontalDivider(` and `surfaceContainerHighest`. Those are the old sheet; it now pins `FloatingSheet(...)`, no divider, `AristotleSurfaces.onBlock`.
- Updated `ChatRd5cSourceTest.kt`: added `FloatingSheet` to the `windowCall` regex so the window-counting rule still sees the chat's two sheets as windows. `windows` list and `ChatDock` untouched.

## RED evidence
Scratch copy `~/.hermes/profiles/pm/cache/scratch/w2a-red/android` (script `scratch/red.sh`; log `w2a-red/red.log`). The five files were restored from `git show HEAD:` (read only) and `FloatingSheet` was stubbed as a plain `ModalBottomSheet`. The new and updated tests ran, 19 tests, 4 failed:
- `FloatingSheetSourceTest > none of the five sheet files calls ModalBottomSheet…` FAILED
- `FloatingSheetSourceTest > the component is a 28 dp block 8 dp in…` FAILED
- `FloatingSheetUiTest > the block floats 8 dp in from both sides and from the bottom` FAILED
- `SwitchSheetTest > theSheetFollowsTheSpec` FAILED

The tree itself passes them all (gate above). The later "only the component calls ModalBottomSheet" scan test was tightened after this RED run and was not re-run in RED; it passes in the tree.

## IME / insets
No stop condition hit. Rename is an `AlertDialog` (`RenameDialog`), not a sheet, so it was not moved. The Model sheet's search field is inside the Material sheet, which keeps the IME insets. Only Robolectric checked this: the 8 dp bottom inset is verified with no nav bar (inset 0). The nav-bar and keyboard behaviour on a real device is not verified, and I did not run adb.

## Deviations / notes
- Switch PC rows stay 64 dp: `SwitchSheetTest` pins `ROW_MIN_HEIGHT = 64`, and changing it is a behaviour/layout change beyond "look only". The brief says 48–56 dp, so this needs a decision.
- Row backgrounds: the active/selected row and the Model search field use `AristotleSurfaces.onBlock` instead of `surfaceContainerHigh/Highest`, since the sheet colour changed. `ChoiceSheet` no longer uses `SheetChoiceGroup` (in the off-limits `PromptSheet.kt`); it builds its own rows. Profile/row-action/view sheet rows were not restyled, so row colours there still need a look on a device.
- Block top padding is `Spacing.xl`; the board uses 20 dp, but the exact value was not compared pixel by pixel. No screenshots taken.
- The first gate run failed on my unresolved test import, fixed. The RED run needed `CHANGELOG.md` and `docs/quotes.json` copied into the scratch root.
