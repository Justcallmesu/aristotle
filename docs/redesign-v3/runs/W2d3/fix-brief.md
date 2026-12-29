# W2d3 fix round (review `runs/W2d3/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2d3/build-brief.md`. Append a "Fix round" section to `runs/W2d3/build-report.md`.

1. **MINOR-2 (must fix, PM decision):** when a failure and an older verdict show together, draw them in ONE "AI analysis" block (failure
   body first, then the verdict body, as on HEAD where one `SectionHeader` sat over both), so TalkBack hears the heading once. Texts,
   order, the live region on the failure and the hidden Analyze again stay. A UI test asserts exactly one "AI analysis" heading in that
   state and goes RED on a single-line mutation that splits it back into two blocks.
2. **MINOR-3 (must fix):** a UI test renders the Starting phase: label "Starting…" (the real string) and Analyze disabled; RED when the
   `!starting` part of the enabled condition is removed. Fix the misleading test names at `StockDetailAnalysisBlocksUiTest.kt:190`, `:281`.
3. **MINOR-1:** list the board-vs-code gaps the review names (verdict container vs coloured word, Analyze filled/full-width/icon, refresh
   icon on Analyze again, failed block's tonal Analyze again vs Retry now, confidence caption vs chip, running line without spinner) in
   the build report's board-vs-code section. Keep the code.
4. **NIT-2/3:** `ColumnScope` import order; `buildList` instead of `mutableListOf` in `TrackParts.kt:163`.
5. **PM mutation that SURVIVED (must be killed by a test):** M72 `AnalysisSection.kt:168` in `FailedRow`
   `AnalysisBody(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })` → `AnalysisBody(modifier = Modifier)` (the
   failure is no longer announced by TalkBack); every test stays green. Add a UI test asserting the failed body's node has
   `LiveRegion == Polite` (`SemanticsProperties.LiveRegion`), also in the merged failure + older verdict block from item 1.

Stop and report if any fix needs a behaviour, ViewModel or navigation change.
