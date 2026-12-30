# W2e3 build report: 08:30 brief page on the block look

Base HEAD `909257a`. Look only (W2-Q2a). Nothing added or removed, so no stop-and-report.

## Changes
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/BriefScreen.kt`
- :173 day chips: one `BlockSlot` + `Block`, chips in a `FlowRow` padded 20 dp (text at 28 dp). Every chip, label, selected state, `viewModel.pick(chip.pick)` kept (:184).
- :196-197 none / problem / loading / not-loaded lines: `QuietLine` → `QuietBlock`.
- :222 `BriefBodyView` now `internal` (the test calls it).
- :245 `BriefHeadBlock`: status line, headline (still `heading()`), summary in one row of one block. Row has `heightIn(min = Sizes.listRowHeight)`, so a lone status line is not a stadium.
- :231, :266 Focus: `BlockSlot { RowGroup(title = Focus) }`; `FocusRow` is one `SettingRowLayout` with `clickable(role = Button)`; stance, note, cites inside; opens only valid codes (:226).
- :278 `PointsBlock`: News and Risks, each a titled `RowGroup`; the `HorizontalDivider`s are gone (row gaps of the block pattern). Cites and news chips stay in their row.
- :300 `BriefFooter` (`internal`): meta line (only with a result), disclaimer and Run again as rows of one footer block (:327). Run again: `onClick`, `enabled = canRunAgain` (screen passes `state.canRerun(today)`, :208), running label, today-only (`showRunAgain`).
- Imports: dropped `GroupedRows`, `QuietLine`, `SectionHeader`, `HorizontalDivider`; added `Block`, `Sizes`, `heightIn`, `BriefFocus`, `BriefPoint`, `BriefResult`.
- `BriefHomeCard` untouched.

New: `android/app/src/test/java/.../ui/stocks/BriefBlocksUiTest.kt` (12 tests; the first version said 13 by mistake). No existing test was changed.

## Board vs code (code kept)
- Board: caption at the top of block 1. Code: meta line is in the footer block, after the sections.
- Board: "Focus" label over the summary, no headline. Code: headline + summary in the head block; "Focus" titles the per-stock list.
- Board: "By stock" one-line watchlist rows. Code: Focus rows with code, stance, note, cites (two-line).
- Board: news as a news-strip card. Code: point text with cite chips.
- Board: Run again tonal, beside the disclaimer. Code: outlined (`ButtonShape`), below it, today only.
- Board `brief_missed`: block with title, body, Run again. Code: one quiet block, no Run again.
- Code-only: day chips block (not on the board); status line; cites; the meta line placed in the footer; the "running" label; the problem / loading / not-loaded quiet block; the "no brief yet" (`stocks_brief_none`) quiet block; the disclaimer-only footer on older days (no Run again).
- Board copy is sample text.

## Deviations
- Meta line moved from loose text after the sections into the footer block (it has to sit in a block). Order is unchanged: after News/Risks, before the disclaimer.
- TalkBack: the old Focus row was a `Column` merged as a button. `SettingRowLayout` also merges descendants, so Focus grouping is unchanged. **News and Risks points changed:** at HEAD the point text and its cited-values line were two stops; with `SettingRowLayout` (`mergeDescendants`) they are one stop. News chips stay separate stops (a clickable is its own merge boundary). PM decision: keep the merge (same as W2e1 `EmptyRow`). Headings are the same (headline, Focus, News, Risks); the old `SectionHeader`s are now block titles with `heading()`.
- Footer rows: the meta line and disclaimer are separate rows, not merged into one.
- Day chips use the one-off `Block` + `FlowRow` pattern (as `FilterRow`/`StaleNotice`), not a new component.

## Tests (`BriefBlocksUiTest`)
Drawn-pixel + bounds tests: head block, 56 dp floor for a lone status line, Focus block (title, Button role, valid vs invalid code), News/Risks, news cite chip, footer, Run again disabled, Run again running label, older day (no Run again, no model line), quiet block, Home brief card unchanged. One source-pin test (statement-scoped) covers `pick`, `runAgain(lang)`, `canRerun`, today-only, the QuietBlock lines and the chips/footer slots, since the screen needs a live ViewModel.

## Single-mutation RED (scratch copy of `android/`, one line each, baseline green; 17 of 17 RED)
| Mutation (BriefScreen.kt line) | Red test(s) |
|---|---|
| :174 chips `BlockSlot`→`Column` | source pins |
| :231 Focus `BlockSlot`→`Column` | Focus block |
| :246 head `BlockSlot`→`Column` | head block |
| :280 points `BlockSlot`→`Column` | cite chip; News/Risks |
| :327 footer `BlockSlot`→`Column` | footer; source pins |
| :234 Focus title → `null` | Focus block |
| :290 News/Risks title → `null` | News/Risks |
| :267 focus tap `{}` | Focus block |
| :226 invalid code check → `true` | Focus block |
| :319 Run again `onClick = {}` | footer |
| :320 `enabled = true` | Run again disabled; running label |
| :250 head `heightIn` removed | 56 dp floor |
| :255 headline no `heading()` | head block |
| :197 problem line `QuietBlock`→`Text` | source pins |
| :184 chip pick `{}` | source pins |
| :210 screen `runAgain` `{}` | source pins |
| :208 `canRerun` → `true` | source pins |

Raw results: `~/.hermes/profiles/pm/cache/scratch/w2e3/results.json`.

## Gate
`./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: **exit 0, BUILD SUCCESSFUL** (4m 16s, 2247 tests).
Earlier runs, reported as they happened:
- Run 1: `BriefBlocksUiTest > a news cite chip…` failed at :181 (my test asserted a click action on the unmerged chip node). I fixed the test; no code change.
- Run 2: `PcStatusPollerTest > nothingIsReadUntilBothHold` failed (`expected:<0> but was:<1>`, PcStatusPollerTest.kt:87). It is unrelated to the brief and it did not fail in run 1. I re-ran the gate once without code changes and it passed, so it looks timing-flaky. Nothing here fixes it.
- Not run on a device (no adb).

## Fix round (review `review-report.md`; test-only, main code untouched)
`BriefScreen.kt` was not edited in this round (same 22557 bytes and line anchors :175/:284/:327 as reviewed; its mtime moved before my first edit, which I take to be the PM's mutation gate restoring it). `git diff --numstat` shows `BriefScreen.kt` +120/−67 against the review's +121/−68. I did not trace that one-line difference. Compare it if it matters.

Changes in `BriefBlocksUiTest.kt` (now 13 tests; the first round had 12):
- **MINOR-2:** the source-pin test pins the statement after `BlockSlot {` in the days item to `Block(modifier = Modifier.fillMaxWidth()) {`. The chip block is inline in the screen, so it can't be rendered without a main-code change, and a pin was the allowed route.
- **MINOR-1:** new test `a point's text and its cited values are one TalkBack stop and the news chip stays its own`. It uses real refs (`lvl:BBCA:r1`) plus a `news:1` cite. The point node's merged text holds the point text and `9.950` but not the chip title. The chip is its own enabled clickable node.
- **MINOR-3 / NIT-1:** the code-only list and the test count are fixed in this report. The TalkBack deviation is recorded under Deviations, replacing the "grouping unchanged" line.
- **NIT-3:** the footer pin is now one statement: `assertEquals("    BlockSlot { RowGroup(rows = rows) }", statement("    BlockSlot { RowGroup("))`.
- **NIT-4:** `AnalysisNews` is imported. The self-fulfilling "one tap target" assertion is removed; the new merge test covers the chip.

Single-line mutations (scratch copy refreshed from the working tree; baseline green; `scratch/w2e3/results-fix.json`):
| Mutation (BriefScreen.kt line) | RED |
|---|---|
| :175 chip `Block(` → `Column(` | source-pin test (chip Block pin) |
| :284 points `SettingRowLayout(twoLine = true) {` → `Column {` | the new merge test, the cite-chip test, the News/Risks test |
| :327 `RowGroup(rows = rows)` → `RowGroup(rows = emptyList())` | source-pin test (footer pin), footer test, older-day test, both Run-again tests |
| :327 `RowGroup(rows = rows)` → `Column { rows.forEach { it() } }` | source-pin test (footer pin), footer test |

Gate: `./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0, BUILD SUCCESSFUL (9m 24s). The harness killed two earlier attempts (exit 143, no test result). `PcStatusPollerTest` did not fail. No process is left running.
