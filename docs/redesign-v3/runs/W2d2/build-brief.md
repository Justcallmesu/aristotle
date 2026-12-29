# W2d2 — Stock detail onto the wave-2 block look (look only; analysis internals are W2d3)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `66a4c25`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(**W2-Q2a** look only both ways, **W2-Q3** chart inside a block, **W2-Q3a** today's order kept, P1 type slots, P22 row heights),
`docs/design/v3-redesign/wave2-notes.md`, the board `docs/design/v3-redesign/wave2-stocks.py:60-125` (`price_head`, `ranges`,
`type_toggle`, `keynums`, `holding_card`, `news_rel`, `detail_a`, `detail_line`, `detail_unheld`) + `wave2-lib.py`, `wave2-style.css`.
Code: `ui/stocks/StockDetailScreen.kt` (`StockDetailScreen` :114 body :150-197, `PriceHeader`, `ChartSection`, `ProblemLine`, `Readout`,
`TypeToggle`, `KeyNumbers`, `KeyValue`, `HoldingCard`, `NotHeldRow`, `RelatedNews`), `PriceChart.kt` only if the chart box needs it.
**Pattern = Stocks Home as built in W2d** (`StocksHome.kt`: `Block`, `RowGroup`, `SettingRowLayout`, `HoldingsCard`, `NewsCard`,
`QuietRow`) and its test `StocksHomeBlocksUiTest.kt` (block-surface pixel check, row heights). Reuse; no second block/row component.
Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope
Price header + chart + readout + range chips + type toggle + problem line in ONE block (W2-Q3); Today key numbers as a block (two-column
key/value grid); Your holding block (title, values, P/L, Edit); Not-held row as a block row with its Add; loading/not-loaded quiet line on
the 28 dp inset; related news as a block. Section titles become block titles as on Stocks Home. **Out of scope (W2d3):** inside
`AnalysisSection`, `VerdictCard`, `PastCalls` — only place them on the same gutter if needed, do not restyle their insides.

## Invariants (W2-Q2a / W2-Q3a)
Today's section order, the ⋮ menu in the top bar, the pinned "Open in broker" button, every text, value, number format, muted/stale
look, enabled state, click/long-press, crosshair/readout behaviour, chart gestures, content descriptions, headings and snackbar stay. Gain
and loss keep `StockColors` plus arrow/sign. No ViewModel, navigation or data change.

## Known board-vs-code gaps (keep the code, list in the report)
Board order and ⋮ placement differ (W2-Q3a); board draws the broker link as a row (code: pinned button); board range chips/labels and
sample numbers are samples. Anything else the board draws that the code lacks, or the reverse: **stop and report** before building.

## Tests and verify
- New `StockDetailBlocksUiTest.kt`: chart block paints the block surface and holds header + chart + ranges; key numbers block; holding
  block; not-held row height; news block. Each must go RED on a single one-line mutation in a scratch copy of `android/` (refresh it from
  the working tree; never via git): each `Block(`→`Column(`, a row height, a gain/loss colour. Source pins only where the composable needs
  live ViewModel state; scope every pin to its own function. Update existing tests that pin the old look, with the reason.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with the
  process tool; LinkManagerTest/PcSwitcherTest failing: report the text, don't silently rerun.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills,
memory, agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Making a private composable `internal` for a test is fine.

## Report → `docs/redesign-v3/runs/W2d2/build-report.md`
Per section: change with `file:line`, board vs code differences, tests + single-mutation RED list, gate result, deviations.
