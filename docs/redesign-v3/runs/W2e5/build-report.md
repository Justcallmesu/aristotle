# W2e5 build report — Screener settings page onto the block look (look only)

Base `49583c6`. No commit. No stop-and-report condition was hit.

## Change
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/ScreenerSettingsScreen.kt`
- :100 offline notice → `SettingsOfflineNotice` (:374): `BlockSlot { Block { Row } }` as `StaleNotice` (18 dp cloud icon, words, Retry; polite live region on the words only). Still above the list, still fixed.
- :101 `SettingsEdits` (:131) carries the four ViewModel callbacks (`setSetupOn`, `setGap`, `editField`, `stepField`) so the parts render without a ViewModel.
- :104 draft missing / problem / not loaded → `QuietBlock`. :108-:112 items: `SetupsBlock` (:140, `SetupRow` :150), `LiquidityBlock` (:198), `ScanBlock` (:216), `UniverseBlock` (:334). Each wraps itself in `BlockSlot` + `RowGroup(title, rows)`. Section headers (`SectionHeader`), `GroupedRows`, the local `Card`/`CardNote`, `UniverseCard`, `OfflineNotice`, `CARD_BOTTOM` are gone.
- Setup row = `SettingRowLayout` (title, description, Switch trailing); its fields sit under it only while on. `FieldRow` (:236) is the row for liquidity, scan and the file-error note.
- `NumberStepper` (:261) takes `SettingsEdits` instead of the ViewModel; the field itself is unchanged.
- Universe: count, source, Edit list in one `SettingRowLayout`; the `errorContainer` banner is a row inside the block; the file-error note is a `FieldRow`; universe null → `QuietBlock(text, title)` (title kept above the quiet line, as before).
- Bottom Defaults/Save bar, top bar, snackbar, BackHandler/leave, `UniverseSheetView` and below: untouched.

`AlertsScreen.kt:72` — `QuietBlock(text, title: String? = null)`: optional title passed to the existing `RowGroup` (no second component). Existing callers unchanged.

New test: `android/app/src/test/.../ui/stocks/ScreenerSettingsBlocksUiTest.kt` (22 tests). No existing test needed an update: the only other tests that mention the file (`FloatingDialogSourceTest`, `FloatingSheetSourceTest`) check the sheet/dialog code, which is untouched.

## Deviations (all look-only)
- Text styles: setup title `titleSmall` → `bodyLarge`, description `bodySmall` → `bodyMedium` (the `SettingRow` styles). Section titles `titleSmall`-header → `blockTitle` inside the block (22/28 Literata).
- Heights: setup rows are `SettingRowLayout` two-line (min 64 dp). Stepper rows have 8 dp vertical padding inside the block, no longer 12/14 dp card padding.
- Text left edge is 28 dp (8 gutter + 20) for titles, setup text, steppers, notes, count/source. The expired banner box starts at 28 dp, its words at 28 + 12 + 20 + 12 dp.
- Ripple/press: setup rows are not clickable (the Switch alone toggles, as before), so no row ripple is added. `SettingRowLayout` clips to `medium` corners.
- TalkBack grouping: `SettingRowLayout` merges the title and description of each setup into one stop; the Switch stays its own node with the title as contentDescription (a merging child is not folded into its parent). Universe count and source are one stop; Edit list its own button. Offline: the live region is the words only (was the whole banner, including Retry). The old stepper structure is unchanged.
- Offline notice: surface `surfaceContainerHighest` → block colour, words `bodyMedium` as before; icon 20 → 18 dp (as `StaleNotice`).
- Universe loading/not loaded: was the header + `QuietLine`; now the title inside a quiet block.
- No pills: the quiet, offline and notice blocks are > 56 dp in the tests (offline height depends on the string wrapping to more than one line at the test width; the 28 dp-start test pins its padding).

## Tests (new class, 22 tests)
Sections are blocks on the 8 dp slot with heading titles and text at 28 dp (pixel behind the text is the block colour); Switch toggles via the callback, keeps title description/state/enabled, fields appear only when on; stepper −/+/typing callbacks, end-of-range disabling, read-only disabling, error text, Rp/bn suffix; Gap chips keep the other side; liquidity note with/without "under"; scan unknown note; Edit list click, disabled offline; expired banner inside the block above the count; file-error note; quiet blocks not stadiums; offline notice: one live region on the words, Retry clicks; source pins (one statement each) for the item wiring, offline retry, ViewModel callbacks, Defaults/Save enabled, Saving label, discard on Back, `settingsVisible`.

## Single-mutation RED (scratch copy of `android/` refreshed from the tree each run; results in `scratch/w2e5/results.txt`)
| id | one-line mutation | RED test |
|---|---|---|
| M1 | `if (draft.isOn(key))` → `if (true)` | setups block; switch/fields-only-when-on |
| M2 | Switch `onCheckedChange` → `{ }` | switch reports change |
| M3 | `+` button steps `-1` | stepper callbacks |
| M4 | live region removed from offline words | offline notice |
| M5 | Edit list `enabled = reachable` → `true` | Edit list off while unreachable |
| M6 | `if (universe.expired)` → `if (false)` | expired banner |
| M7b | up chip `edits.gap(it, it)` | gap chip keeps other side (first M7 survived: the test's start state masked it; test changed, then RED) |
| M7c | down chip `edits.gap(it, it)` | gap chip keeps other side |
| M8 | quiet universe block without title | unloaded/loading universe |
| M9 | `FieldRow` horizontal padding 0 | liquidity, scan, scan unknown, universe (28 dp) |
| M10 | scan block `BlockSlot` → `run` | scan tests |
| M11 | Save `enabled` drops `canSave` | source pins |
| M12b | offline start padding `blockPadding` → `m` | offline notice (28+18+12 dp) |
| M13 | plain liquidity note gets " 0" | plain note |
M12 (offline vertical padding 0) survived: the offline block stays above 56 dp without that padding, so the height test does not pin it.

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL (5m 10s), exit 0. `PcStatusPollerTest` did not flake. One Gradle at a time; none left running. Nothing committed; scratch in `~/.hermes/profiles/pm/cache/scratch/w2e5/`.

## Fix round (review `review-report.md`, fix-brief.md)

Main code: three NIT edits only. `ScreenerSettingsScreen.kt:101` `SettingsEdits` wrapped in `remember(viewModel)` (NIT-3; the source pin still matches since it uses `contains`); `NumberStepper` back to `private` (NIT-1). NIT-2 is test-side: the test is now named "a stepper at its end cannot go further". NIT-4 not touched.

Test changes in `ScreenerSettingsBlocksUiTest.kt` (22 → 25 tests):
- MINOR-1: `the offline notice on a wide screen is one line and still taller than 56 dp` (`requiredWidth(840.dp)`, words < 30 px high, block − 6 dp slot gap > 56 dp).
- MINOR-2: the expired-banner test also checks the block colour 10 dp in from the slot's left edge, level with the banner.
- MINOR-3: `a setup row is one stop for title and description, its switch its own node` and `the universe count and source are one stop, Edit list its own clickable node`.

Single-mutation RED (scratch copy refreshed from the tree; `scratch/w2e5/results.txt` F0–F3):
| id | one-line mutation | result |
|---|---|---|
| F0 | no-op (baseline) | GREEN, all 25 pass |
| F1 | offline Row `top/bottom = Spacing.s` → `0.dp` (old M12) | RED: wide-screen test only |
| F2 | `UniverseBlock` last line renders the expired banner in a plain `Column` above `BlockSlot` (outside the block) | RED: expired-banner test (I did not run it against the old assertions to show only the new pixel check catches it) |
| F3 | `SettingRowLayout` `mergeDescendants = true` → `false` (`SettingsScreen.kt`) | RED: both TalkBack tests |

## Gate (fix round)
First run: 2287 tests, 1 failed: `PcSwitcherTest > a revoke of the active PC forgets it alone and moves to the other with the banner` (`TimeoutCancellationException` at `Timeout.kt:188`), a timing failure in code this round does not touch; not `PcStatusPollerTest`. Rerun once: `lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL (2m 12s), exit 0. No Gradle left running; nothing committed.
