# W2d fix round (review `runs/W2d/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2d/build-brief.md`. Append a "Fix round" section to `runs/W2d/build-report.md`.

1. **MINOR-1 (must fix, W2-Q2a nothing removed):** the empty watchlist shows the "Watchlist" title again as on HEAD, styled like the
   other block titles (`RowGroup` title).
2. **MINOR-2/3:** empty-watchlist content and the news loading/failed/empty lines sit on the same 28 dp inset as the rest of the page.
3. **MINOR-5 Add button:** the empty-watchlist Add uses the existing `LargePrimaryButton` (board: one filled 48 dp button per page,
   `wave2-notes.md:6`); text, enabled state and callback unchanged. Same for the no-holdings Add only if the board draws it filled;
   otherwise leave it and say so.
4. **MINOR-4 tests:** scope every source pin to its own function (no read-to-end-of-file); the block-gap pin must fail when the list's
   gap is deleted but not depend on the news strip's `spacedBy`; turn the Screener and Alerts pins into real UI tests if their
   composables take plain data; add UI tests for empty watchlist (title + Add present), no holdings, and the loading row.
   RED for each new or changed test with a single one-line mutation in a scratch copy.
5. **NITs (cheap, same files):** `ScreenerParts.kt:151` put `modifier` before `inset` (lint `ModifierParameter`); rename the lowercase
   `watchlist()` test helper (lint `ComposableNaming`); fix the `HoldingsCard` comment so it says what is clickable.

Stop and report if any fix needs a behaviour, ViewModel or navigation change.

6. **PM mutations that SURVIVED (must be killed by a test, run each as a single-line mutation in your scratch copy):**
   - M54 `StocksHome.kt:313` `quote?.let { Sparkline(it.spark, it.prevClose, change.direction, muted) }` → deleted (sparkline gone).
   - M57 `StocksHome.kt:321` `ChangeText(change, muted = muted)` → `ChangeText(change, muted = true)` (a live gain/loss drawn muted,
     losing its `StockColors`). Your earlier "gain colour lost" RED used another mutation; this one passes today.
