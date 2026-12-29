# W2c4 build report

Base `5ec0694`, nothing committed. Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (6m 36s, no test failures, so no LinkManagerTest/PcSwitcherTest flakes to report).

## Fixes

**MINOR-1, fee field notch.** `StocksSettings.kt:113-` `FeeField` now uses a filled `TextField` (label inside, transparent container and indicators) inside the new shared `ui/components/FieldFrame.kt`: `FieldShape` on `onBlock`, 2 dp ring `primary` when focused, `error` when invalid. The helper replaces the inline `Surface` + private `FOCUS_RING` in `StocksSheets.kt:141`, so there is one copy of the pattern. The supporting text moved to a `Text` below the frame (an in-field `supportingText` would sit in the fill); validation, keyboard, text, `MAX_FEE_CHARS` and the enabled/saving state are unchanged. Unused imports removed.
- Test: `SettingsPagesBlocksUiTest."fee fields are filled with no notch under the label"`. It draws `FeesBlock` and reads the pixels 4 dp below each field's top edge (the label's notch row in an outlined field), between the corners. All must equal `onBlock`. Observable: **drawn-bitmap pixel check**.
- RED (scratch copy, one change each, both fail at `SettingsPagesBlocksUiTest.kt:141`): (a) `FieldFrame` fill `onBlock` → `Transparent`; (b) whole `StocksSettings.kt` restored from HEAD (outlined field). (b) is a file swap rather than one line; (a) is the one-line mutation.

**MINOR-2, battery guide.** `BatteryGuideScreen.kt:83` one `Block` with `Spacing.s` padding, `spacedBy(Spacing.blockGap)`. `StepRow` (`:123`) is now `Surface(MaterialTheme.shapes.medium, onBlock)` with `Spacing.l` padding. `shapes.medium` is 16 dp, equal to the board's `--r-inner` (no separate theme constant exists). Badges, "I've done this" checkboxes and intents are untouched.
- Test: `...battery guide steps are inset items of one block...` — text sits on `onBlock`, and the strip between the first and second step at the block's left padding is block colour (page colour with separate blocks); the 2 checkboxes remain.
- RED: remove the outer `Block(` (→ `Column(`, one line) → fails at `SettingsPagesBlocksUiTest.kt:160`. (First draft of the test passed this mutation because the gap row measured the wrong node; fixed and re-proven.)

**MINOR-3, history row inset.** `ConnectionHistoryScreen.kt:85` `ListItem(modifier = Modifier.padding(horizontal = Spacing.xs), …)`: icon starts 28 dp from the screen edge (8 gutter + 4 + the ListItem's own 16), the same as other block rows. Icon, time line, single semantic node and the lazy list are unchanged.
- Test: the existing history test now asserts the text starts at 28+24+16 = 68 dp (unmerged tree).
- RED: delete the `modifier = Modifier.padding(horizontal = Spacing.xs),` line → fails at `SettingsPagesBlocksUiTest.kt:184` (text 4 dp further left).

**MINOR-4, section guard.** `PcSettingsUiTest.kt:58` asserts `section.length < connection.substringAfter("internal fun ConnectionSection").length`, so a missing end marker (slice runs to end of file) fails instead of passing the order check vacuously.
- RED: moved the `FingerprintBlock(pin)` line below `FindPcBlock` (scratch copy) → fails at `PcSettingsUiTest.kt:57`. Marker-rename mutation (`title = (stringResource(...))`) → guard fails at `:58`; the same mutation passed before the guard.

## Deviations / notes
- New file `ui/components/FieldFrame.kt` (shared helper, as the brief allowed).
- Test edits: `SettingsPagesBlocksUiTest.kt` gained `onBlock` colour capture, a `capture()` helper split from `colourBesideText`, and a `Spacing` import; the old battery test was replaced by the stricter one.
- Mutations ran in `~/.hermes/profiles/pm/cache/scratch/w2c4/mut` (copy of `android/` plus CHANGELOG.md and docs/quotes.json, which the build reads from outside `android/`). Logs in that folder.
- No new dependencies, no behaviour change.

## Fix round (review `runs/W2c4/review-report.md`)

Gate: `lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (6m 8s). All changes uncommitted. Tests are in `SettingsPagesBlocksUiTest.kt`.

**MINOR-1, TalkBack.** `StocksSettings.kt` `FeeField` is now a `BasicTextField` with `TextFieldDefaults.DecorationBox`. `FieldFrame` is the `container`, and the help/range text is `supportingText`, so it sits below the fill and inside the field's merged node, as on HEAD. `BasicTextField` does not add M3's generic "Invalid input", so the field sets `semantics { if (bad) error(help) }` itself: the field's own error is now the range text. Text and cursor colours, label, `%` suffix, keyboard, `take(MAX_FEE_CHARS)` and `rememberSaveable(fees)` are as before.
- Test `an invalid fee is read with its field and draws the error ring`: types `6` (the cap is 5 %, so `5` would be valid), then asserts `SemanticsProperties.Error` on the `hasSetTextAction` node equals the range text and that the node's text list holds it.
- RED (one line, `.semantics { if (bad) error(help) },` → `.semantics { },`): fails at `:173`. The pre-fix tree was not re-run: its field carried only M3's generic "Invalid input" error (per the review), so this assertion would fail there too.

**MINOR-2, ring tests.**
- Same test, then reads the pixel 1 dp inside the frame's left edge, 28 dp down (the 56 dp field area; the node now includes the help text): buy = `colorScheme.error`, untouched sell = `onBlock`.
- `a focused fee field draws the primary ring`: `requestFocus()` on the sell field, expects `primary` (no ring before). It covers the ring shared with the stock search field.
- RED: **M49** `error -> BorderStroke(FIELD_RING, colors.error)` → `error -> null` fails at `:175`. Deleting the whole error line fails at `:175`. Deleting the `focused -> …primary` line fails at `:185`. `error = flagged` → `error = false` on the container also fails at `:175`.

**NIT-1.** `flagged = bad && enabled` drives the frame, `isError` and the text colours; the range text and the semantic error still follow `bad`. The `colors` passed to `DecorationBox` give the supporting text its disabled/error colour as in M3 on HEAD. No test (a disabled field cannot take an invalid value in a Robolectric test without the PC state).

**NIT-2.** Test renamed `the top band of a fee field is filled under the label`. Extracted `showFees()`, `rangeText()`, `frameEdge()`; added `error`/`primary` colour captures.

Deviations: `@OptIn(ExperimentalMaterial3Api::class)` on `FeeField` for `DecorationBox`. Mutation logs: `scratch/w2c4/summary3.txt`.
