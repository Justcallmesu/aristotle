# W2e4 build report: Holdings and News pages on the block look

Base HEAD 1260fe6. Look only; no ViewModel, navigation, string or data change. No new component: `Block`, `BlockSlot`, `RowGroup`, `SettingRowLayout` and `QuietBlock` are reused.

## Changes

`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/StocksPages.kt`
- Holdings: loading, not-loaded and no-holdings are `QuietBlock` (:129-130). The summary is one `Block` in a `BlockSlot` (`HoldingsSummary` :160, text at 28 dp). "By value" is one `RowGroup` with the title inside and the rows as its rows (`HoldingsByValue` :190). `HoldingRowView` :201 is now a `SettingRowLayout` (two-line, 64 dp min). Its click, Button role and merged description are as before. `GroupedRows`, `SectionHeader`, `QuietLine` and `HOLDING_ROW_HEIGHT` are gone. The FAB, its clearance (`FAB_CLEARANCE`), pull-to-refresh and sheets are untouched.
- News: the chips and the failing-sources line share one block (`NewsFilterBlock` :268, called at :246). The chips keep `selectableGroup`, the RadioButton role, the check icon and `setNewsFilter`. Loading, failed, empty and none-matched are `QuietBlock` (:252, :254). Each day is one lazy item (`day-<date>`, :256) holding `NewsDayBlock` :303, a `RowGroup` titled with the day label. `NewsRow` :314 is a `SettingRowLayout` (two-line, 64 dp min), still a Button that opens the link. Ticker chips still open the stock.
- `HoldingsSummary`, `HoldingsByValue`, `NewsFilterBlock` and `NewsDayBlock` are `internal` so the test can render them.

`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/stocks/StocksPagesBlocksUiTest.kt` (new, 8 tests):
- summary block (28 dp text, order, Today beside P/L)
- "By value" titled block (heading, rows at 28 dp, order, merged description, Button role, tap opens the code)
- row at least 64 dp
- chips block (surface behind them, RadioButton role, selected state, tap, not a stadium)
- failing-sources line in the chips block
- day block (title heading, 28 dp, item tap opens the link, chip tap opens the stock only)
- quiet block at least 56 dp
- source pins, one statement each, for the ViewModel wiring: quiet blocks, summary, rows' `editHolding` and muting, FAB clearance, FAB `addHolding` only when reachable, `setNewsFilter`, failing sources, day item, chip click, `selectableGroup`, row buttons, and no `QuietLine(`, `SectionHeader(`, `HorizontalDivider(` or `GroupedRows(` left.

## Deviations

- TalkBack grouping: the old holding row merged descendants itself. `SettingRowLayout` merges descendants, and the row's `contentDescription` is set on the modifier passed in, so the spoken text is the same. The test checks the description and the Button role.
- News row TalkBack grouping: closed as equivalent (the review traced it: the old row's `clickable` already merged its children, the ticker chip is an `AssistChip` and stays its own clickable node). A render test now pins it (Fix round).
- Heading style: "By value" and the day labels were a `SectionHeader` (labelMedium, onSurfaceVariant, 16 dp gutter, heading on a merged Row). They are now the `RowGroup` title (`AristotleTextStyles.blockTitle`, heading on the Text). The text spoken as a heading is the same.
- Ripples on rows are clipped to `shapes.medium`.
- Holding row padding went from 16/12 to 12/8, with a `Spacing.l` gap before the value column.
- The summary text inset went from 16 dp to 28 dp.
- Row height: holding rows keep 64 dp. News rows are at least 64 dp, previously content height.
- The failing-sources line is inside the chips block, not its own block.
- The scratch copy of the build needed `CHANGELOG.md` and `docs/quotes.json` beside it (copied).

## Tests and single-mutation RED

Each mutation is one line, applied to a scratch copy refreshed from the working tree. Results are in `~/.hermes/profiles/pm/cache/scratch/w2e4-results.jsonl`. All are RED:

| Mutation | Tests that went RED |
|---|---|
| summary padding `blockPadding` to `s` | summary block |
| By value title removed | By value block |
| holding row click emptied | By value block, source pins |
| holding row description removed | By value block, 64 dp row, source pins |
| chip role RadioButton to Checkbox | chips block |
| chip `onClick` emptied | chips block, source pins |
| `selectableGroup` removed | source pins |
| failing-line condition inverted | failing-sources line |
| day title removed | day block |
| news item click emptied | day block |
| ticker chip click emptied | day block |
| `SettingRowLayout` min height removed | quiet block, source pins |
| `FAB_CLEARANCE` replaced | source pins |
| `setNewsFilter` replaced by a no-op | source pins |
| no-holdings `QuietBlock` replaced by `Text` | source pins |
| rows muted flag dropped | source pins |
| FAB `addHolding` emptied | source pins |
| none-matched `QuietBlock` replaced by `Text` | source pins |

The `quiet-height` mutation first failed to compile (`0.dp` was unresolved in `SettingsScreen.kt`). It was changed to `Spacing.xs` and rerun, and went RED on the quiet block test and the source pins. In a later rerun with one mutation it went RED on the quiet block test only.

## Gate

`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0 on the final tree. No `PcStatusPollerTest` flake appeared. The main code did not change after the green gate. Log: `~/.hermes/profiles/pm/cache/scratch/w2e4-gate.log`.

Nothing was committed. No process is left running.

## Fix round

Test-only, plus the KDoc at `StocksPages.kt:93-94` (comment only: "in one line" is now "in one block; rows by value in a second block"). No other main-code change.

Changes in `StocksPagesBlocksUiTest.kt` (now 15 tests):
- MINOR-1: the By value test renders BBCA with `SetupLabel.Ara` and asserts the exact merged `ContentDescription` list: `[stocks_holding_description(...) + ". " + screener_say_ara]`. TLKM, with no label, must be exactly the description. The old message that claimed lots is gone.
- MINOR-2: new test for one news row. The merged clickable node's `Text` is exactly `[newsMeta, headline]`. The ticker chip is a different clickable node.
- MINOR-3: new render tests replace the pins. `selectableGroup`: an ancestor of the chips has `SemanticsProperties.SelectableGroup`. Check icon: a chip is wider when selected than the same chip unselected, checked for two chips by switching the selection. Muted colour, read through `GetTextLayoutResult`, which works in Robolectric: holding value fresh vs stale row, every row offline, and the summary value fresh, one stale, and offline.
- NIT-1: the test is renamed "a holding row is at least 64 dp and sits inside the block gutter". The no-divider claim stays on the file-wide `HorizontalDivider(` pin.
- NIT-2: the four pins that repeated render tests are dropped (chip `onClick`, `selectableGroup`, news row button, holding row button). The remaining pins need the live ViewModel.
- NIT-3: Deviations above now list the heading style, ripple clip, holding row padding and summary inset. The news-row TalkBack item is closed.

Single-mutation RED (scratch copy, results in `~/.hermes/profiles/pm/cache/scratch/w2e4-fix-results.jsonl`):

| Mutation | RED test |
|---|---|
| spoken-label suffix dropped | By value |
| child with its own `contentDescription` in the row | By value |
| news meta replaced with `item.source` | news row node |
| ticker chip not composed | news row node, day block |
| `selectableGroup()` removed | selectable group |
| check icon condition inverted | check icon width |
| holding muted `offline \|\| row.stale` → `offline` | stale row colour |
| → `row.stale` | offline row colour |
| summary muted → `offline` only | summary colour |
| → stale only | summary colour |
| `RowGroup` padding `s` → `xs` | By value, day block, quiet block, 64 dp and gutter test |

One mutation stayed GREEN: setting the row minimum height from `twoLineRowHeight` to `listRowHeight`. The holding row's content is already at least 64 dp in this test, so the "at least 64 dp" assertion is not guarded by that mutation. The gutter assertion in the same test is guarded (last row). I left the assertion in place and did not add a font-scale test.

Gate: `lintDebug testDebugUnitTest assembleDebug` exit 0 on the final tree, with no `PcStatusPollerTest` failure. Log: `~/.hermes/profiles/pm/cache/scratch/w2e4-fix-gate.log`. No process is left running, nothing was committed.
