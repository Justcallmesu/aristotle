# W2d3 review: Stock detail AI analysis and past calls on the wave-2 block look

Fresh-context review of the uncommitted diff on `eb7962b` (`AnalysisSection.kt`, `TrackParts.kt`, new
`StockDetailAnalysisBlocksUiTest.kt`). I compared it against `git show HEAD:` of both files, the build brief and report, spec
W2-Q2a/W2-Q3a, the board (`wave2-stocks.py:85-91,124-129,148-156`, `wave2-lib.py`, `wave2-style.css`) and the W2d2 pattern
(`BlockSlot`, `RowGroup`, `HoldingLoading`, `NewsBlock`). I did not run Gradle; for the gate I rely on the build report (exit 0).
Paths below are under `android/app/src/{main,test}/java/io/github/justcallmesu/aristotle/`.

## Verdict: **APPROVE-WITH-FINDINGS**

No behaviour regression and no BLOCKER or MAJOR finding. The findings are about what was reported (unlisted board gaps), one
TalkBack point for the PM to decide, and test names that claim more than the tests check.

## 1. Behaviour (vs HEAD): kept
- **Unknown:** a read problem shows its text, with Retry (`conn_retry_now`, calls `onReadAgain`) only when `reachable`
  (`AnalysisSection.kt:89,180-195`). Before, this was a `Row` with a `TextButton`. Now it is a one-line `SettingRowLayout` with the
  same button trailing; the condition and label are the same. Without a read problem: loading if reachable, otherwise not loaded
  (`:90`). The `QuietRow` style (bodyMedium, onSurfaceVariant) is the same as the old `QuietLine`.
- **Idle / Starting:** same hint, a tonal Analyze, `enabled = reachable && !starting`, and the "Starting…" label (`:129-136`).
- **Running:** the `produceState` timer, spinner, tertiary `liveStatus` tabular text and hint are unchanged (`:140-163`).
- **Failed:** error-colour title, problem text, Retry `enabled = reachable`. The polite live region is still on the body, and the
  title is still outside it, as the `SectionHeader` was (`:167-177`). A result still shows under Failed, with no Analyze again
  (`:99,107`). The old `Spacer(s)` was replaced by the block gap.
- **Done:** only produced when `result != null` (`data/stocks/Analysis.kt:299`), so "Done without result" never draws an empty
  titled block.
- **Verdict card:** order is unchanged: stale line, word + confidence chip, record line (muted when `!enabled`, opens the record),
  summary, levels, Why + reasons, flags, auto line, meta, disclaimer, Analyze again. `verdictColor`, the muted/stale colours,
  number formats and strings are unchanged. Analyze again went `OutlinedButton` → `FilledTonalButton` with the same `enabled` and
  `onClick` (`:290-294`). Nothing was lost with the reason dividers: they were decorative `outlineVariant` lines. Spacing between
  reasons went from 8+1+8 dp to 12 dp (`:337`), which the build brief allows ("dividers or block spacing").
- **Past calls:** a null view returns before `BlockSlot`, so nothing and no gap is drawn. The empty-state texts are kept. Collapse,
  "Show N more"/"Show less" and `onToggle` are unchanged. The chip is still muted and capped at 52 %. The `pastMeta` "· daily"
  marker is untouched (`TrackParts.kt:161-198`).
- **Headings:** both block titles are `heading()` through `RowGroup` (`ui/settings/SettingsScreen.kt:448`), as `SectionHeader` was.

## 2. Spacing: correct
Every analysis block, the past calls block and their neighbours (`KeyNumbers`, holding) are each in one `BlockSlot`, so each sits
one `blockGap` apart: no double gap and no missing gap. `RowGroup` never gets an empty row list here, because past calls with
`total > 0` always have shown rows (`data/stocks/TrackRecord.kt:250`). Nothing is drawn for null past calls or for Done without a
result. Putting `BlockSlot` inside the sections, not in `StockDetailScreen.kt`, follows the `RelatedNews` precedent.

## 3. Look vs board (W2-Q2a): matches
- Titles are inside the blocks, in one `blockTitle` style in every phase, at 8 + 8 + 12 = 28 dp. Body text, `QuietRow` and past
  rows also start at 28 dp, which matches the board's `blk` padding of 20 plus the 8 dp screen gutter.
- Show more starts 12 dp inside the block (8 + 4), the same as the board's `p8` + `brow` 4 px.
- Analyze again is tonal. The known gaps (meta position, levels grid, past calls on the detail page) are kept, as the brief says.

## Findings

**MINOR-1: board-vs-code gaps are not listed, although the build report says there are none.** `build-report.md:22` says "No other
difference found". The board shows all of these and the code does not:
- the verdict as a 40 dp `StockColors` container (`.verd.buy`, `wave2-style.css:149-150`; `wave2-notes.md:16` says "Verdict is a
  word plus a StockColors container") — the code draws a large coloured word;
- Analyze as a filled, big, full-width button with an `auto_awesome` icon (`wave2-stocks.py:124`) — the code has a tonal,
  normal-size button with no icon;
- a `refresh` icon on Analyze again (`:91,128`);
- tonal "Analyze again" on the failed block (`:128`) — the code has a "Retry now" text button;
- confidence as a caption (`:87`) — the code has a chip;
- the running line as a caption with no spinner (`:129`).

The code is right to keep all of these (W2-Q2a, and the brief's tone and label invariants). But W2-Q2a says board extras are
"offered to the user as options", so they need to be listed: add them to the build report's gap list or to `docs/suggestions.md`.
Under the build brief ("Anything else: stop and report") they should have been reported, not silently passed.

**MINOR-2: "AI analysis" is now read as a heading twice when a failure and an older verdict show together.**
`AnalysisSection.kt:95` (`FailedRow`) and `:100` (`VerdictCard`) each go through `AnalysisBlock` (`:118`), so TalkBack heading
navigation lands on two identical headings. HEAD had one `SectionHeader`. The build brief asks for two blocks and the test pins
"each with the title" (`StockDetailAnalysisBlocksUiTest.kt:216`), so this follows the brief. It still changes the review brief's
"headings and TalkBack" invariant. PM: accept it (consistent with one title per block), or make the second block's title not a
heading.

**MINOR-3: some test names claim more than the tests check.**
- `StockDetailAnalysisBlocksUiTest.kt:190`, "…and the starting one is off": nothing renders `AnalysisPhase.Starting`. Neither the
  disabled Analyze nor the "Starting…" label is guarded. Add the Starting assertions or rename the test.
- `:281`, "…and is off when it is not": this test only covers the reachable path. The disabled case is in `:289`. Rename it (NIT).
- FYI: as the build report says, the idle/running/failed body tests were not each mutated on their own. They do fail on the shared
  `Block(`→`Column(` mutation and on title count or position.

**NIT-1: TalkBack grouping changed (the text did not).** `SettingRowLayout` merges descendants. Each past-call row
(`TrackParts.kt:190`) is now one focus stop (verdict, meta, chip) instead of three, the empty state (`:166`) is one instead of two,
and the read-problem text is merged into its row (the Retry button stays its own node). This is an improvement and matches every
other block row. Noted because the brief says TalkBack stays.

**NIT-2:** `import androidx.compose.foundation.layout.ColumnScope` is out of alphabetical order (`AnalysisSection.kt:8`).

**NIT-3:** `TrackParts.kt:163-180` builds rows in a `mutableListOf`. `buildList { … }` would be tidier. Optional.

**FYI:** `ButtonDefaults` at `AnalysisSection.kt:15` was already unused at HEAD; this change did not cause it.

## Tests and dead code
- The new test file has 23 tests. They are real Robolectric UI tests, checking drawn pixels, bounds, semantics and clicks. The test
  names are accurate except MINOR-3. The 64 dp row test, the tonal pixel test and the stale-muted test each fail on the
  single-line mutation the report lists.
- `VerdictCardTest.kt` is unchanged (`git status`), and its banned-source check still applies to `AnalysisSection.kt`.
- No dead code is left: `SectionSurface`, the `HorizontalDivider`/`Spacer`/`height`/`OutlinedButton`/`QuietLine`/`SectionHeader`
  imports, `GroupedRows`, `Column` (TrackParts), `PAST_ROW_MIN` and `ROW_PADDING` are all removed. `QuietLine`, `SectionHeader` and
  `GroupedRows` are still used elsewhere, so they stay.
- No unrelated changes. The diff touches only the two files plus the new test; `tickets.md` is ignored as briefed.
