# W2e3 — 08:30 brief page onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `909257a`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(**W2-Q2a** look only, both directions: nothing added or removed), `docs/design/v3-redesign/wave2-notes.md`, the board
`docs/design/v3-redesign/wave2-stocks.py` `brief` :175-182, `brief_missed` :185-186 + `wave2-lib.py`, `wave2-style.css`.
Code (package `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/`): `BriefScreen.kt` screen :141-212 (day chips
:170-184, body :185-191, footer :192-206), `BriefBodyView` :215-261, `PointsSection` :265-275, `CitesView` :280, `NewsCiteChip` :300.
**Pattern = W2d–W2e2 as committed**: `StockDetailScreen.kt` (`BlockSlot`), `TrackParts.kt` `PastCalls`, `TrackRecordScreen.kt`,
`AlertsScreen.kt` (`QuietBlock`), `ScreenerScreen.kt` (`CandidatesBlock`, state blocks, `StaleNotice`), tests
`ScreenerBlocksUiTest.kt`, `AlertsTrackBlocksUiTest.kt`. Reuse `Block`/`BlockItem`/`BlockSlot`/`RowGroup`/`QuietRow`/`QuietBlock`; no
second block or row component; titles inside blocks, same size in every state; text at 28 dp; nothing double-slotted; **no pills**
(design.md "no pills": a 28 dp-corner block shorter than 56 dp becomes a stadium — give one-line blocks vertical padding, as W2e2 did).
Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope
- **Brief page only.** Head block: status line, headline (still a heading), summary. "Focus" a titled block with the focus rows inside
  (each row still one clickable Button that opens a valid code; stance, note, cites). "News" and "Risks" each a titled block with the
  points as rows (dividers become row gaps of the block pattern); cites and news chips stay inside their row. The "written … · model"
  line, the disclaimer and Run again: in blocks on the slot (one footer block is fine). Empty / loading / not-loaded / problem lines:
  `QuietBlock`. Day chips may sit in a block at the top only if every chip, label, selected state and click stays.
- Top bar (title, subline, back), snackbar, Run again enabled state, its "running" label and its today-only rule keep their behaviour.
- **Do not change the Stocks Home brief card** (`BriefHomeCard` :78, W2d, guarded by `StocksHomeBlocksUiTest.kt`).

## Invariants (W2-Q2a)
Every text and order (status line, headline, summary, focus code/stance/note, cites text, news chip text and link opening, points,
meta line, disclaimer, Run again / running labels), headings, row merged/clickable semantics and Button role, focus open only for a real
IDX code, chip select → `viewModel.pick`, Run again → `viewModel.runAgain(lang)` and `enabled = state.canRerun(today)`. No ViewModel,
navigation, string or data change. Existing tests keep passing (`BriefDayChipsTest`, `BriefStatusTest`, `BriefPickTest`,
`StocksHomeBlocksUiTest`, `Tba2ViewModelsTest`); a test that pins the old look is updated with the reason in the report.

## Known board-vs-code gaps (keep the code, list them in the report)
Board: "Written 08:31 · model" caption at the top of the first block (code: meta line after the sections); a "Focus" label over the
summary and no separate headline (code: headline heading + summary, and "Focus" titles the per-stock list); "By stock" rows as one-line
watchlist rows (code: code + stance + note + cites); News as a news-strip card per item (code: point text + cite chips); Run again tonal
and beside the disclaimer (code: outlined, below it, today only); the missed state as a block with title, body and Run again (code: one
quiet line, no Run again); no day chips on the board. Copy is a sample. Anything that needs adding or removing anything: **stop and
report** before building.

## Tests and verify
- New `BriefBlocksUiTest.kt` under `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/stocks/`: real UI tests (render
  `BriefBodyView` and the footer/body parts with plain data; make private composables `internal` only where a test renders them):
  head, Focus, News, Risks and footer each inside a block surface on the 8 dp slot with the title inside and text at 28 dp; headline
  still a heading; focus row tap opens a valid code and not an invalid one; Run again calls its callback and is disabled when it should
  be; quiet lines in a block that is not a stadium; a one-line block height ≥ 56 dp; the Home brief card unchanged. Screen-level wiring
  that needs the ViewModel (chips → `pick`, Run again → `runAgain(lang)`, `canRerun`): source pins scoped to one statement.
  Each RED on a single one-line mutation in a scratch copy of `android/` refreshed from the working tree (each `Block(`/`BlockSlot` →
  `Column(`, a title moved out, a callback to `{}`, padding removed).
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, waited with
  the process tool and never left running when you finish; LinkManagerTest/PcSwitcherTest failing: report the text, don't silently rerun.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Scratch: `~/.hermes/profiles/pm/cache/scratch/w2e3/` (copy `CHANGELOG.md`
and `docs/quotes.json` beside it: the build reads them). If a long script is killed by the harness, resume from its results file.

## Report → `docs/redesign-v3/runs/W2e3/build-report.md`
Change with `file:line`, board vs code differences (complete, including code-only elements), deviations (including any TalkBack grouping
change), tests + single-mutation RED list, gate result.
