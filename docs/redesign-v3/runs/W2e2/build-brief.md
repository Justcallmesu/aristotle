# W2e2 — Screener page onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `5f8d5ee`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(**W2-Q2a** look only, both directions: nothing added or removed), `docs/design/v3-redesign/wave2-notes.md`, the board
`docs/design/v3-redesign/wave2-stocks.py` `screener` :160-168, `screener_none` :171-172, notes :218 ("Screener results are
watchlist-style rows") + `wave2-lib.py`, `wave2-style.css`.
Code (package `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/`): `ScreenerScreen.kt` (screen :88-132, `PageBody`
:135-183, `SectionHeaderLine`, `SettingsButton`, `Footer` :229, `StaleNotice` :309, `OfflineLine` :348, `ModeChoice` :372, `FilterRow`
:388); `ScreenerParts.kt` (`CandidateRow` :144, `CandidateList` :207, `StateBlock` :296, `Note` :305).
**Pattern = W2d–W2e1 as committed**: `StocksHome.kt` (`BlockItem`, `QuietRow`), `StockDetailScreen.kt` (`BlockSlot`), `TrackParts.kt`
`PastCalls`, `TrackRecordScreen.kt`, `AlertsScreen.kt` (`QuietBlock`), tests `AlertsTrackBlocksUiTest.kt`,
`StockDetailAnalysisBlocksUiTest.kt`. Reuse `Block`/`BlockItem`/`BlockSlot`/`RowGroup`/`QuietRow`/`QuietBlock`; no second block or row
component; titles inside blocks, same size in every state. Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope
- **Screener page only.** "Candidates · N" and "Bearish flags · N" each a titled block with the rows inside (rows at 28 dp text);
  the bearish note, the footer (scan note + settings link), state blocks (building / no scan yet / nothing matched / nothing for this
  filter) with their Settings buttons, loading / not-loaded lines, partial-scan note: each in blocks on the page slot. Mode choice +
  filter chips may share one block at the top (board :164) only if every option, label, selected state and click stays.
- `StaleNotice`, `OfflineLine`, the top bar (subline, settings icon, scan menu), pull-to-refresh and snackbars keep their behaviour;
  they may sit on the slot/block look.
- **Do not change the Stocks Home screener** (`ScreenerHomeSection`, W2d, guarded by `StocksHomeBlocksUiTest.kt:224`). `CandidateRow`,
  `StateBlock` and `Note` are shared with it: change them only through parameters whose defaults keep Home exactly as it is, or wrap at
  the page call site. `ScreenerSettingsScreen.kt` is W2e4: do not touch.

## Invariants (W2-Q2a)
Every text and order (including `noneBody`, `pageSubline`, `whyLine`, footer, plurals), row content (code, name, price, change, labels,
+N, watchlist/held marks, score; flags without score), muted/stale colours, row merged TalkBack description and Button role, row click →
stock, mode/filter choices and callbacks, Settings buttons, Retry, Scan now, headings. No ViewModel, navigation or data change. Existing
tests keep passing (`StaleNoticeSourceTest`, `ScreenerViewModelTest`, `StocksHomeBlocksUiTest`); a test that pins the old look is
updated with the reason in the report.

## Known board-vs-code gaps (keep the code, list them in the report)
Board: a "3 setups / LQ45 + IDX80 · 82 stocks" header inside the chip block; watchlist-style rows with a sparkline and one setup line
(code: two-line candidate rows with label boxes, marks, score; no sparkline data on screener rows); a full-width tonal "Scan now" with
"Only while the market is open. Next scan in 12 min." at the bottom (code: scan in the top-bar menu + footer note); no bearish-flags
section; "Nothing matched" with an inline Scan now (code: Settings button). Copy and numbers are samples. Anything that needs adding or
removing anything: **stop and report** before building.

## Tests and verify
- New `ScreenerBlocksUiTest.kt` under `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/stocks/`: real UI tests (render
  `PageBody` / the parts with plain data; make private composables `internal` if needed): candidates and flags blocks with the title
  inside, rows inside the block surface on the 8 dp slot with text at 28 dp, state blocks + Settings button inside a block, footer and
  bearish note on the slot, a row tap calls `onOpenStock` with the code, Settings button calls `onOpenSettings`, the Home section
  unchanged. For screen-level wiring that needs the ViewModel (mode, filter, retry, scan, refresh), source pins scoped to one statement.
  Each RED on a single one-line mutation in a scratch copy of `android/` refreshed from the working tree (each `Block(`/`BlockSlot` →
  `Column(`, title moved out, a callback to `{}`, two callbacks swapped).
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, waited with
  the process tool; LinkManagerTest/PcSwitcherTest failing: report the text, don't silently rerun.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Scratch: `~/.hermes/profiles/pm/cache/scratch/w2e2/` (copy `CHANGELOG.md`
and `docs/quotes.json` beside it: the build reads them).

## Report → `docs/redesign-v3/runs/W2e2/build-report.md`
Change with `file:line`, board vs code differences (complete), deviations (including any TalkBack grouping change), tests + single-
mutation RED list, gate result.
