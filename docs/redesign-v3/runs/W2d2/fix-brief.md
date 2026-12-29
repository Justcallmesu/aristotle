# W2d2 fix round (review `runs/W2d2/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2d2/build-brief.md`. Append a "Fix round" section to `runs/W2d2/build-report.md`.

1. **MINOR-1 (must fix):** holdings loading / not-loaded and news-failed states (`StockDetailScreen.kt:176-179`, `:657-660`) use the same
   block title as their loaded states, following Stocks Home (`StocksHome.kt:177-180`, `:193-196`: `RowGroup` + `QuietRow`). Texts unchanged.
2. **MINOR-2 (must fix):** the tests must go RED on each of these single-line mutations (scratch copy, refreshed from the working tree):
   loading `QuietLine` without `TEXT_INSET` (`:178`); `BlockSlot` without `BlockItem` (`:272`); news block outside `BlockSlot` (`:664`);
   news-failed line without its inset (`:659`, or its replacement after item 1). Prefer real UI tests over source pins; any pin left is
   scoped to its own statement, not to the function.
3. **NIT-1:** not-held Add uses `FilledTonalButton` like Edit (board draws both tonal); text, enabled state and callback unchanged.
4. **NIT-2/3/4:** drop the no-op `twoLine = true` and default `leading = null` on the not-held row; restore the 2 dp gap between news
   source/time and headline as on HEAD; in the test rename `price` to what it holds, remove the check that cannot fail, import instead of
   fully qualified names.
5. **PM mutation that SURVIVED (must be killed by a test):** M64 `StockDetailScreen.kt:305` in the price head
   `ChangeText(StockChanges.quote(it), muted = muted, ...` → `muted = true` (a live day change drawn grey, losing `StockColors`); every
   test stays green. Kill it with a UI test on the chart block's price head (gain colour with live data), as done for M57 on Stocks Home.

Stop and report if any fix needs a behaviour, ViewModel or navigation change.
