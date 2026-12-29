# W2d3 — Stock detail AI analysis + past calls onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `eb7962b`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(**W2-Q2a** look only both ways, **W2-Q3a** order kept, P1 type slots, P22 row heights), `docs/design/v3-redesign/wave2-notes.md`, the board
`docs/design/v3-redesign/wave2-stocks.py` `analysis_card` :85-91, `detail_unheld` :124, `analysis_error` :127-129, the track record
past-call rows :148-156, + `wave2-lib.py`, `wave2-style.css`.
Code: `ui/stocks/AnalysisSection.kt` (`AnalysisSection` :76, `AnalyzeRow`, `RunningRow`, `FailedRow`, `ReadProblemRow`, `VerdictCard` :214,
`Levels`, `LevelColumn`, `Reason`, `SectionSurface` :378), `ui/stocks/TrackParts.kt` (`PastCalls` :162, `PastCallRow`), called from
`StockDetailScreen.kt:157-170`.
**Pattern = W2d2 as built** (`StockDetailScreen.kt`: `BlockSlot`, `RowGroup` titles, `HoldingLoading` with `QuietRow`, `NewsBlock`) and its
test `StockDetailBlocksUiTest.kt`. Reuse `Block`/`BlockItem`/`RowGroup`/`SettingRowLayout`/`QuietRow`; no second block or row component.
Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope
- **AI analysis:** one block per phase with the "AI analysis" block title inside it (as the board), replacing the outside `SectionHeader`
  and `SectionSurface`: idle/starting (hint + Analyze), running (spinner + time + hint), failed (+ Retry), read problem (+ Retry),
  loading/not-loaded quiet line, and the verdict card. When a failure and an older verdict both show, they stay two blocks in today's
  order. Same title size in every phase (no jump, cf. W2d2 MINOR-1). Analyze again becomes tonal as on the board.
- **Past calls:** a titled block ("Past calls · N"), rows on `SettingRowLayout` at 64 dp, result chip trailing, "Show N more"/"Show less"
  in the block; empty state inside the block.
- `StockDetailScreen.kt` only wraps these two in `BlockSlot` if needed. `PastCalls` and `AnalysisSection` have no other callers.

## Invariants (W2-Q2a / W2-Q3a)
Every text, its order inside the verdict card (stale line, verdict + confidence, record line, summary, levels, Why + reasons with
dividers or block spacing, flags, auto line, meta, disclaimer, Analyze again), number formats, verdict tone colours and muted/stale look,
enabled states, clicks (Analyze, Retry, Analyze again, record line → track record, Show more/less), the live region on Failed, the running
timer, headings and TalkBack text stay. No ViewModel, navigation or data change. `VerdictCardTest.kt` and the track tests keep passing
unchanged unless they pin the old look (then update with the reason).

## Known board-vs-code gaps (keep the code, list in the report)
Board puts the meta line ("Data as of … · model · 41 s") under the title and the levels in a 2×2 grid with "Percentages from" as a cell;
the code keeps its order (meta near the end, levels as today's columns + "from" line) — a layout change of the levels grid to 2×2 is
allowed if every value, colour and label stays. Board has no past calls on the detail page (code has them: keep). Board copy and numbers
are samples. Anything else: **stop and report** before building.

## Tests and verify
- New `StockDetailAnalysisBlocksUiTest.kt` (or extend `StockDetailBlocksUiTest.kt`): verdict block paints the block surface and holds the
  title; idle/running/failed blocks have the title inside; past calls block surface, 64 dp rows, Show more inside; verdict colour for a
  live gain/buy tone and muted when stale; Analyze again tonal + enabled/disabled. Each RED on a single one-line mutation in a scratch copy
  of `android/` refreshed from the working tree (each `Block(`→`Column(`, a row height, a tone colour forced muted, the button callback).
  Real UI tests over source pins (these composables take plain data); any pin scoped to one statement.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, waited with the
  process tool; LinkManagerTest/PcSwitcherTest failing: report the text, don't silently rerun.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Making a private composable `internal` for a test is fine.

## Report → `docs/redesign-v3/runs/W2d3/build-report.md`
Per section: change with `file:line`, board vs code differences, tests + single-mutation RED list, gate result, deviations.
