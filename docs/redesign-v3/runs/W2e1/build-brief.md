# W2e1 — Alerts + AI track record onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `f3b5414`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(**W2-Q2a** look only, both directions: nothing added or removed; P1 type slots, P22 row heights), `docs/design/v3-redesign/wave2-notes.md`,
the board `docs/design/v3-redesign/wave2-stocks.py` `alerts` :132-139, `alerts_empty` :142-143, `record` :146-157 + `wave2-lib.py`,
`wave2-style.css`.
Code: `ui/stocks/AlertsScreen.kt` (`AlertsScreen` :50-76, `AlertRow` :79-101; `AlertsHomeRow` is W2d's, leave it),
`ui/stocks/TrackRecordScreen.kt` (screen :83-127, `content` :129-153, `ProblemBlock`, `EmptyBlock`, `HowButton`, `PendingNotice`,
`FilterRow`, `VerdictRecordCard`, `ScoringSheet`), package `android/app/src/main/java/io/github/justcallmesu/aristotle/`.
**Pattern = W2d/W2d2/W2d3 as committed**: `StocksHome.kt` (`BlockItem`, `QuietRow`), `StockDetailScreen.kt` (`BlockSlot`,
`HoldingLoading`), `AnalysisSection.kt`, `TrackParts.kt` `PastCalls`, and their tests `StockDetailBlocksUiTest.kt`,
`StockDetailAnalysisBlocksUiTest.kt`. Reuse `Block`/`BlockItem`/`BlockSlot`/`RowGroup`/`SettingRowLayout`/`QuietRow`; no second block or
row component; no outside `SectionHeader` over a block (title inside, same size in every state: loading, failed, empty, content).
Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope
- **Alerts:** rows in one block (board `p8` block, rows padded 12 dp); problem, empty and not-loaded lines as `QuietRow`s in a block.
- **AI track record:** filters, pending notice, no-match, the "Verdicts · N" section (title inside its block, records as rows of that
  block), empty/first/no-history states, problem + Retry, footer + How button: each in blocks on the page slot; the subline stays.
- `ScoringSheet` and the top bar stay as they are.

## Invariants (W2-Q2a)
Every text and its order, number/date formats, plurals, tones and colours of the split bar and averages, enabled states, clicks (alert
row → stock, filter menus and their choices, Clear all, Retry, How, info icon → sheet), merged semantics of alert rows, headings and
TalkBack text stay. No ViewModel, navigation or data change. Existing tests keep passing; a test that pins the old look is updated with
the reason in the report.

## Known board-vs-code gaps (keep the code, list them in the report)
Alerts board: ticker as a bold first line + "New" tag (code: title, time, text, notes; no New tag). Record board: chips "All models /
All triggers / All levels" (code: filter menus, keep them, may restyle as chips only if every option, label and click stays), "Scored
after 17:00…" caption, "By verdict" rows with a rate mark (code: `VerdictRecordCard` with averages and split bar: keep it, inside the
block), a "Past calls · 38" block on this page (code has none: do not add), "How scoring works" as a chevron row (code: button; may become
a row in a block only if label, click and TalkBack role stay a button). Copy and numbers on the board are samples. Anything else that
needs adding or removing anything: **stop and report** before building.

## Tests and verify
- New `AlertsTrackBlocksUiTest.kt` under `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/stocks/`: real UI tests (render
  the composables with plain data; make a private composable `internal` if needed): alert rows inside a block surface on the 8 dp page
  slot with text at 28 dp, empty/not-loaded lines in a block, record section title inside its block and the same size in empty/failed
  states, record cards inside the block, filters and footer on the slot. Each RED on a single one-line mutation in a scratch copy of
  `android/` refreshed from the working tree (each `Block(`/`BlockSlot`→`Column(`, the title moved out, a callback to `{}`). Any source
  pin scoped to one statement.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, waited with the
  process tool; LinkManagerTest/PcSwitcherTest failing: report the text, don't silently rerun.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Scratch for mutations: `~/.hermes/profiles/pm/cache/scratch/w2e1/` (copy
`CHANGELOG.md` and `docs/quotes.json` beside it: the build reads them).

## Report → `docs/redesign-v3/runs/W2e1/build-report.md`
Per screen: change with `file:line`, board vs code differences, tests + single-mutation RED list, gate result, deviations.
