# W2e1 build report: Alerts + AI track record on the wave-2 block look

Base `f3b5414`. Look only (W2-Q2a): no text, order, format, tone, enabled state, click or TalkBack text changed. No ViewModel, navigation or data change. No "stop and report" case came up: every board gap is on the brief's known list. Nothing is committed.

Reused only `BlockSlot`, `Block`, `RowGroup`, `SettingRowLayout`, `QuietRow`. No new block or row component. `AlertsHomeRow`, `ScoringSheet` and the top bar are untouched. The `TrackSubline` pins in `TrackSublineFitTest` still hold.

## Alerts (`ui/stocks/AlertsScreen.kt`)
- :63 the rows are one `BlockSlot { AlertsBlock }` (8 dp slot, 6 dp below).
- :77-79 `AlertsBlock` is a `RowGroup` of `AlertRow`s.
- :82-101 `AlertRow` is a `SettingRowLayout(twoLine = true)`, so it is a merged, clickable `Role.Button` that opens the stock. Its text sits at 28 dp and the row height is at least 64 dp. Title, time, text and notes are the same widgets in the same order.
- :71-74 new `QuietBlock(text)` is a `BlockSlot` + `RowGroup` + `QuietRow`. The problem line (:59), the empty line and the not-loaded line (:61) use it. It replaces the bare `QuietLine`.
- Removed: `GroupedRows` and `QuietLine` imports, the old padded `Column`.

## AI track record (`ui/stocks/TrackRecordScreen.kt`)
- Loading line, :106: `QuietBlock`.
- :162 `ProblemBlock`: `QuietRow` plus Retry as two rows of one block.
- :174-185 `EmptyBlock` (no history / first record) as one row in a block. The How button follows it in its own block (`HowBlock`, :227).
- :187 `NoMatchBlock`: the empty text plus Clear all, in a block.
- :200 `VerdictsBlock`: "Verdicts · N" is the `RowGroup` title, inside the block, with heading semantics. Each `VerdictRecordCard` is a row of the block (inset 16 dp, text at 28 dp; its averages and split bar are unchanged). The outside `SectionHeader` is gone. The block title keeps the same style as other blocks.
- :211 `FooterBlock`: the footer note and the How button are two rows of one block. How is still a `TextButton`, so it is still a button for TalkBack, and still opens the sheet.
- :238 `PendingNotice`: a block row with the 14 dp clock and the same plural text. It was a tonal `Surface`.
- :257 `FilterRow`: the same `LazyRow` of Clear + the three filter menus, inside `Block` on a slot (content padding 20 dp). Menus, options, labels and clicks are the same. It now takes callbacks instead of the ViewModel, for testing.
- Removed: `GroupedRows`, `QuietLine` and `SectionHeader` imports.

## Board vs code, kept as code
- Alerts: no bold ticker line and no "New" tag. The code has no New state.
- Record: filters stay as the existing menus (chips already), not the board's "All models / All triggers / All levels" text.
- Record: no "Scored after 17:00…" caption (code has the pending notice and subline). No "By verdict" rate marks: the code's verdict cards keep averages and split bar. No "Past calls · 38" block on this page (not added). How scoring works stays a button (a button row, not a chevron row).
- Board copy and numbers are samples.

## Tests: `ui/stocks/AlertsTrackBlocksUiTest.kt` (14 tests, green)
Real Compose rendering via Robolectric. Block surface checked by drawn pixel, text left edge at 28 dp, roles, clicks, selected state, heading, title size equal to a Stocks `RowGroup` title. One source-pin test checks single statements in the two screens (they need a live ViewModel).

Single-mutation RED, each in a scratch copy `~/.hermes/profiles/pm/cache/scratch/w2e1/android` refreshed from the working tree (`CHANGELOG.md` and `docs/quotes.json` copied beside it). Baseline of the copy: green. All 25 below went RED, with the named test:
- Alerts: `QuietBlock` BlockSlot→Column (not-loaded test); rows `BlockSlot`→`Column` (source pin); alert row click→`{}` (merged button test).
- Record `BlockSlot`→`Column`: ProblemBlock, EmptyBlock, NoMatchBlock, VerdictsBlock, FooterBlock, HowBlock, PendingNotice, FilterRow (each its own test).
- FilterRow `Block`→`Column` (filters test).
- Verdicts title line removed (two tests: title size and title-in-block); title moved above the block (title-in-block).
- Callbacks →`{}`: Retry, no-match Clear, footer How, HowBlock How, Clear chip, model pick, trigger pick, confidence pick (each in its own behaviour test).
- Screen source pins: loading line made a bare `Text`; section item without `VerdictsBlock`; footer How→`{}`; Retry→`{}`; filters Clear→`{}`.

Two mutations first did not count and were fixed: a `SectionHeader` re-insert only failed to compile (replaced by "section item without VerdictsBlock"), and "filters Clear not wired" survived (pin widened to check `onClear = viewModel::clearFilters`; re-run RED). The final test file was re-run on the baseline after that edit (green).

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: exit 0, no failed tests (log `~/.hermes/profiles/pm/cache/scratch/w2e1-gate.log`). LinkManagerTest and PcSwitcherTest did not fail.

## Deviations
- `FilterRow`, `ProblemBlock`, `EmptyBlock`, `PendingNotice` and the new block helpers are `internal` (were private) so the tests can render them. `FilterRow` takes callbacks instead of the ViewModel.
- Existing tests that pin the old look: none needed changing.
- Mutation harness is a script outside the repo: `~/.hermes/profiles/pm/cache/scratch/w2e1-mutate.py`, results in `w2e1-mutations.json` and `w2e1-mutations2.json`.
- Untested visually on a device (no adb, per the brief).

## Fix round (review `review-report.md`)
No main-code change; only the test file and this report.

1. **MINOR-1 (must fix), test only.** The screen needs a live ViewModel, so the wiring is pinned as source, each pin scoped to one statement, in `AlertsTrackBlocksUiTest` (`the screens put each state in a block slot…`):
   - the whole `FilterRow(view, onClear = viewModel::clearFilters, onModel = viewModel::setModel, onTrigger = viewModel::setTrigger, onConfidence = viewModel::setConfidence)` line (`TrackRecordScreen.kt:131`);
   - the `HowBlock(onClick = { viewModel.showSheet(true) })` line after the no-history body (:112) and after the first-record body (:118);
   - Failed's `onRetry = viewModel::retry` (:108).
   The component tests already cover the callbacks inside `FilterRow`, `HowBlock` and `ProblemBlock`.
   Single-mutation RED (scratch copy refreshed from the working tree; baseline green), all killed by that pin test: `onModel`/`onTrigger` swapped; `onModel = viewModel::setTrigger`; `onConfidence = viewModel::setTrigger`; `onModel = {}`; `onTrigger = {}`; `onConfidence = {}`; `onClear = {}`; NoHistory `HowBlock(onClick = {})`; OnlyPending `HowBlock(onClick = {})`; Failed `onRetry = {}`. Results: `w2e1-mutations3.json`.
2. **MINOR-2, board vs code, more gaps (code kept):**
   - Board `alerts_empty` (`wave2-stocks.py:142-143`): large title "No alerts yet." plus a body line. The code has one muted `QuietRow` with the title text only and no body. A body would be new text.
   - Board `record`: "38 verdicts scored" is the top bar's sub. The code keeps it as `TrackSubline` in the body (brief: the top bar stays).
   - Code-only, not on the board: footer note, pending block, no-match, problem and empty states, info icon.
3. **NIT-1, deviation:** `EmptyRow` (empty, first-record, no-history and no-match title + body) now sits in `SettingRowLayout`, which merges descendants, so it is one TalkBack stop instead of two. The text is the same. The pending and footer rows merge too, but each is one text. The empty-states test now asserts it (a node holding both title and body); killed by changing `EmptyRow` to a `Column` (it also failed the no-match test).
4. **NIT-2:** the never-failing "By verdict · 0 absent" assertion is replaced by that one-stop assertion. **NIT-5:** line reference fixed above (:106).
5. **Gate:** `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0, no failures (log `w2e1-gate2.log`). Not done (not in the brief): NIT-3 (`QuietBlock` file) and NIT-4 (unused imports).

