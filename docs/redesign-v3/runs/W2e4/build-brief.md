# W2e4 — Holdings and News pages onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `1260fe6`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(**W2-Q2a** look only, both directions: nothing added or removed), `docs/design/v3-redesign/wave2-notes.md`. These pages are **not drawn**
on the board: apply the same block-and-rows pattern as the drawn stocks pages (board `wave2-stocks.py` `hold_block` :20, `news_strip` :32
for reference only; do not copy board content).
Code (package `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/`): `StocksPages.kt` — `HoldingsScreen` :99-161
(quiet lines :130-131, summary :133, "By value" header :134, rows :135-140 via `GroupedRows`, FAB :146-156), `HoldingsSummary` :164,
`HoldingRowView` :190, `NewsScreen` :228-286 (filter chips :240-255, failing-sources line :256-266, quiet lines :271-274, day
sections :275-280), `NewsRow` :290 (divider :291). `StocksTopBar` :72 stays as is.
**Pattern = W2d–W2e3 as committed**: `StocksHome.kt` (`BlockItem`, `QuietRow`, holdings block), `StockDetailScreen.kt` `BlockSlot`,
`AlertsScreen.kt` `QuietBlock`, `ScreenerScreen.kt` (choice block, `CandidatesBlock`), `BriefScreen.kt` (`PointsBlock`, footer),
`settings/SettingsScreen.kt` `RowGroup`/`SettingRowLayout`; tests `BriefBlocksUiTest.kt`, `ScreenerBlocksUiTest.kt`. Reuse
`Block`/`BlockSlot`/`RowGroup`/`QuietBlock`; no second block or row component; titles inside blocks, one size in every state; text at
28 dp; nothing double-slotted; **no pills** (a 28 dp-corner block shorter than 56 dp is a stadium: give one-line blocks vertical padding
or use `QuietBlock`). Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope
- **Holdings:** summary (value, P/L after fees, today, fee rule) as one block; "By value" a titled block with the holding rows inside
  (row pattern of the block, dividers/`GroupedRows` gone); loading / not loaded / no holdings → `QuietBlock`. FAB, pull-to-refresh,
  snackbar, sheets unchanged; the list keeps its bottom clearance for the FAB.
- **News:** filter chips in one block at the top (every chip, label, check icon, selected state, RadioButton role, `selectableGroup`,
  click); the failing-sources line in that block or its own block on the 28 dp line; each day a titled block (day label inside) with that
  day's items as rows (dividers gone); loading / failed / empty / none-matched → `QuietBlock`. One lazy item per day is fine; keep stable
  keys.
- **Not in scope:** Stocks settings and Fees (done in W2c2), Screener settings (W2e5), Stocks Home holdings block (W2d, guarded by
  `StocksHomeBlocksUiTest.kt`).

## Invariants (W2-Q2a)
Every text and order (summary labels/values/colours incl. muted when offline or stale, fee rule, row code, lots/avg, label line, value,
change; news meta, headline as the feed wrote it, ticker chips with quote and muted state, day labels, sources subline, failing-sources
text, quiet texts), headings, row merged description (`stocks_holding_description` + spoken labels) and Button role, row click → open
stock, news item click → open link, chip → open stock, filter → `setNewsFilter`, refresh → `viewModel.refresh`, FAB → `addHolding` only
when reachable, `holdingsVisible`/`newsVisible` effects. No ViewModel, navigation, string or data change. Existing tests keep passing; a
test that pins the old look is updated with the reason in the report.

## Tests and verify
- New `StocksPagesBlocksUiTest.kt` under `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/stocks/`: real UI tests (render
  the page parts with plain data; make private composables `internal` only where a test renders them): summary block, "By value" block
  with title inside and rows at 28 dp, row tap opens the code, merged description kept; news chips block (selected + role), day block
  with the day label inside, item tap opens the link, ticker chip opens the stock; quiet blocks not stadiums (height ≥ 56 dp). Screen
  wiring that needs the ViewModel: source pins scoped to one statement. Each RED on a single one-line mutation in a scratch copy of
  `android/` refreshed from the working tree (keep a results file so a killed run can resume).
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, waited with the
  process tool, never left running when you finish. `PcStatusPollerTest` is a known flake (S43): report the text and rerun once.

## Stop and report if
Something must be added or removed, a new shared component seems needed, or a behaviour above cannot be kept.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Scratch: `~/.hermes/profiles/pm/cache/scratch/w2e4/` (copy `CHANGELOG.md`
and `docs/quotes.json` beside it: the build reads them).

## Report → `docs/redesign-v3/runs/W2e4/build-report.md`
Change with `file:line`, deviations (including any TalkBack grouping change), tests + single-mutation RED list, gate result.
