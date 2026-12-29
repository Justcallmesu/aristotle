# W2d3 build report: stock detail AI analysis and past calls on the wave-2 Block look

Base `eb7962b`, no commits. Look only: texts, order, clicks, colours and states unchanged (W2-Q2a, W2-Q3a).
Paths are under `android/app/src/{main,test}/java/io/github/justcallmesu/aristotle/` (the brief says `com/aristotle/app`; that is wrong).

## AI analysis (`ui/stocks/AnalysisSection.kt`)
- `AnalysisBlock` :117 wraps `RowGroup(title = "AI analysis")` in `BlockSlot`. The title is `blockTitle` with heading semantics, the same in every phase (no size jump, cf. W2d2 MINOR-1). The outside `SectionHeader` is gone.
- `AnalysisBody` :123 is one padded free-form row in that block. It replaces `SectionSurface`, which is deleted.
- Idle/Starting `AnalyzeRow` :129, Running `RunningRow` :140, Failed `FailedRow` :167 (live region kept), verdict card `VerdictCard` :225 all sit in their own titled block.
- `ReadProblemRow` :180 is a one-line `SettingRowLayout` with Retry trailing, only while reachable. Loading and not-loaded are one `QuietRow`.
- "Analyze again" is `FilledTonalButton` (was `OutlinedButton`) :291. Idle "Analyze" was already tonal :132.
- Reason dividers are gone; reasons are spaced `Spacing.m` apart. Failure plus older verdict stays two blocks, in today's order, each titled.

## Past calls (`ui/stocks/TrackParts.kt`)
- `PastCalls` :161 is `RowGroup` titled "Past calls · N" in `BlockSlot`. Rows are `SettingRowLayout` (two-line, 64 dp) with the result chip trailing, still capped at 52% of the row width. "Show N more"/"Show less" is the last row in the block. The empty state is a row in the block, titled with 0. `PAST_ROW_MIN`, `ROW_PADDING`, `GroupedRows` and `SectionHeader` are removed.
- `StockDetailScreen.kt` is untouched: the slots are inside the sections.

## Board vs code (all in the brief's known gaps)
- The board's meta line sits under the title; the code keeps it near the end.
- The board's 2×2 levels grid with "Percentages from" as a cell: the code keeps its levels layout and order.
- The board has no past calls on the detail page; kept.
- Board copy and numbers are samples. No other difference found, so no stop-and-report.

## Tests (`StockDetailAnalysisBlocksUiTest.kt`, new, 23 tests, Robolectric compose; drawn-pixel and bounds checks)
Verdict block surface + title heading; idle/running/failed titles over their body at the same size and place; Analyze/Retry callbacks; failure over a verdict = two titled blocks, failure first; loading, not-loaded and read-problem rows (Retry only reachable); live buy gain colour; stale verdict muted and the stale line first; tonal Analyze again (pixel), enabled/disabled; sell loss colour; past calls surface, title, 64 dp rows and chip at the trailing end; Show more inside the block and toggling, Show less; empty state inside the block; null view draws nothing.

Single-mutation RED, in a scratch copy of `android/` (refreshed from the tree, restored after each):

| Mutation (one line) | Failing tests |
|---|---|
| `RowGroup`: `Block(` → `Column(` | verdict block surface; past calls titled block; empty state in block |
| `PastCallRow`: `twoLine = true` → `false` | past call rows are 64 dp |
| `verdictColor`: Up tone → muted colour | live buy verdict gain colour |
| `VerdictCard`: `onClick = it` → `{}` | Analyze again asks again |
| `FilledTonalButton` → `OutlinedButton` | Analyze again is tonal |
| `val muted = staleFrom != null` → `false` | stale verdict muted |
| Show more `onClick = onToggle` → `{}` | Show more toggles |

Not covered by RED: the idle/running/failed body tests were not mutated one by one; they share `AnalysisBlock`, which the `Block(`→`Column(` mutation breaks via the verdict test.

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: exit 0, BUILD SUCCESSFUL in 6m 1s. `VerdictCardTest` and `TrackTextTest` pass; LinkManagerTest and PcSwitcherTest did not fail. A first test-only run had 5 failures in my own new test (wrong pixel offset, 3 chip nodes, setContent twice); fixed in the test, not in the app.

## Deviations / notes
- Slots are applied inside `AnalysisSection` and `PastCalls`, not in `StockDetailScreen.kt`.
- Title left edge in tests: 28 dp (8 slot + 8 group + 12 title), not the 20 dp I first assumed.
- `execute_code` was blocked in this unattended session, so all edits went through `patch`.
- Not verified on a device (no adb, per the brief).

Files: `AnalysisSection.kt`, `TrackParts.kt` (modified); `StockDetailAnalysisBlocksUiTest.kt`, this report (new).

## Fix round (review `review-report.md`, `fix-brief.md`)
1. **MINOR-2, one block (PM decision).** `AnalysisSection.kt`: `FailedRow` became `FailedBody` (a `Column` that carries the polite live region). With a verdict, `VerdictCard` gets `failure = { FailedBody(...) }` and draws it first in its single `AnalysisBody`, then a `Spacing.m` gap, then the verdict (`showCard` decides; without a verdict the failure keeps its own block). One "AI analysis" heading; texts, order and the hidden Analyze again unchanged. The live region now wraps only the failure words, cause and Retry, not the verdict.
2. **MINOR-3, Starting.** New test renders `Starting` and checks the real "Starting…" label, no "Analyze" label, and the button disabled and not clickable. Renamed the idle test (no longer claims the starting case).
3. **MINOR-1, board vs code gaps kept (code unchanged):** verdict container on the board vs the coloured verdict word in code; Analyze filled, full width with an icon on the board vs a tonal button in code; no refresh icon on "Analyze again"; the failed block's tonal Analyze again on the board vs Retry now in code; confidence caption on the board vs a chip in code; running line without a spinner.
4. **NIT-2/3.** `ColumnScope` import in order; `PastCalls` uses `buildList`.
5. **M72.** Tests `the failure is a polite live region…` and `in the merged failure and verdict block the live region is the failure only` assert exactly one `SemanticsProperties.LiveRegion`, equal to `Polite`, whose bounds hold the failure words and not the verdict (and not the title).

RED, one-line mutations in a scratch copy refreshed from the tree, restored after each:

| Mutation | Failing tests |
|---|---|
| `FailedBody`: drop `.semantics { liveRegion = Polite }` (M72) | polite live region test; merged live region test |
| `Failed -> if (!showCard)` → `if (true)` (splits back into two blocks) | one block under one title; merged live region |
| `enabled = reachable && !starting` → `reachable` | starting block says Starting and Analyze is off |

Gate: `./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0, BUILD SUCCESSFUL in 5m 57s (test class has 26 tests, all green). No behaviour, ViewModel or navigation change.

## Fix round 2 (M73)
Test only, no main code change. `past calls is a titled block with the count` now also asserts the title starts 28 dp in (8 dp page slot + 8 dp group + 12 dp title inset), the same check the Analysis tests use.

RED: in the scratch copy refreshed from the tree, `TrackParts.kt:182` `BlockSlot { RowGroup(` → `androidx.compose.foundation.layout.Column { RowGroup(` fails `past calls is a titled block with the count` (26 tests, 1 failed). The mutation was not kept.

Gate: `lintDebug testDebugUnitTest assembleDebug` exit 0, BUILD SUCCESSFUL in 3m 43s.
