# W2c3 build report (fix round for the W2c review)

Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → exit 0, BUILD SUCCESSFUL in 5m 25s. No unrelated timing test failed.

## Production changes
- `SettingsScreen.kt` `SettingRowLayout`: `.semantics(mergeDescendants = true)`, so a row is one TalkBack node (title + body).
- `SettingsScreen.kt` `SettingsList`: hero title padding `Spacing.xl` → `Spacing.m` (still a heading).
- `SettingsConnection.kt` `FingerprintBlock`: label uses `AristotleTextStyles.blockTitle` plus `heading()`.
- `SubPageTopBar.kt`: removed `maxLines = 1` and ellipsis; long titles wrap at large font scale. Doc updated.
- `FloatingDialog.kt`: `DialogBarIcons(overScrim: Boolean)`. `FloatingDialog` passes `true` → light bar icons in both themes (the window is under a 60 % scrim; dark icons were about 2.4:1 in Light). `MessageActions.kt` `SelectTextScreen` passes `false` (opaque surface) and follows the in-app theme.

## Tests
- `SettingsBlocksUiTest` rewritten (7 tests, `@GraphicsMode(NATIVE)`):
  - exact 64 dp / 56 dp using `SettingRowLayout` with a 4 dp spacer, so the minimum height is the only constraint (Robolectric text makes real rows 86 px, which hid M37);
  - `RowGroup` paints the Block colour behind a row (pixel read in a dialog window);
  - row bounds use `positionInRoot`, not the clipped `boundsInRoot`;
  - rows are one merged node; the long Indonesian title has no line limit or ellipsis at font scale 1.5.
- `DialogBarIconsTest`: FloatingDialog on Light now expects light icons. The theme-switch test moved to Select text.

## RED, single mutations (scratch copy `cache/scratch/w2c3_red`, script `w2c3_red.sh`; the real tree is unmutated)
- M37 (`if (twoLine) Sizes.twoLineRowHeight` → `listRowHeight`, one line changed): 4 of 7 `SettingsBlocksUiTest` tests fail, including `P22 two-line row expected:<64.0> but was:<56.0>`.
- M38 (`Block(` → `Box(` in `RowGroup`, one line changed): 1 of 7 fails, `a RowGroup paints the block surface behind its rows` (expected block colour, got 0).
- Unmutated tree: the 7 tests pass.

## Deviations / notes
- `FloatingDialog` bar-icon direction reverses my W2c report ("follows the in-app theme"); it now follows the W2b4 reviewer's suggestion.
- The "at least 64 dp" checks on real Settings rows stay as lower bounds because of the Robolectric font; exactness is asserted by the spacer-based test.
- The title-wrap test checks `layoutInput.maxLines`/`overflow`, not a rendered second line.
- I did not re-run M36; its tests were changed (`DialogBarIconsTest`) and pass in the gate.
- Device checks (W2R) remain the PM's.
