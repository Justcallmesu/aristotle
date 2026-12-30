# W2e3 review: 08:30 brief page on the block look (look only)

Reviewer: fresh context, read-only. Base HEAD `909257a`, diff = `BriefScreen.kt` (+121/−68) and new `BriefBlocksUiTest.kt`
(`tickets.md` ignored). Gradle not run; I compared HEAD source with the working tree, read the build brief and report, the
mutation `results.json` and the build's test XML (`BriefBlocksUiTest` tests="12" failures="0").

## Verdict: APPROVE-WITH-FINDINGS

No behaviour regression found. Every HEAD branch, text, order, heading, click and enabled rule is still there. Spacing
follows the W2d–W2e2 pattern. The findings are one TalkBack grouping change the report leaves out, one unguarded `Block`,
and some report and test-hygiene points. None of them blocks the merge.

## 1. Behaviour vs HEAD: all kept
- Body branches `BriefScreen.kt:195-199`: the latest-missing → `stocks_brief_none` line, the problem / loading / not-loaded
  line and `BriefBodyView` are the same expressions as at HEAD. Only `QuietLine` → `QuietBlock` changed.
- `BriefBodyView:222-241`: the status line shows when a status exists, with or without a result. Headline (`titleLarge`,
  `heading()`) and summary (only if non-empty) follow. The early return on `result == null` is kept. Status null and result
  null still draw nothing. Focus, News and Risks are still skipped when empty (`PointsBlock` :279), in the same order. The
  focus open check `StockCodes.valid` (:226) and `clickable(role = Button) { openFocus(focus.code) }` (:267) are kept.
  `CitesView` and `NewsCiteChip` (link opening, `enabled = link != null`) are untouched.
- Meta line: `BriefFooter:301` evaluates `dayClock` only when `brief.result != null`. That matches HEAD, where the line sat
  after the early return. Same string, `model?.ifEmpty{null} ?: missing`, tabular `bodySmall`, `onSurfaceVariant`. The order
  is unchanged: meta, disclaimer, Run again.
- Run again: still today only (`showRunAgain = brief.date == today.toString()` :207), `enabled = state.canRerun(today)`
  (:208 → :320), running label `brief.running || state.rerunning` (:209 → :323), click → `viewModel.runAgain(lang)` (:210),
  `OutlinedButton` + `ButtonShape`.
- Day chips :180-188: the same `FilterChip` with the same label, `selected`, `pick(chip.pick)` and shape.
- Top bar :166-170, snackbar :154-160 and :216, and LazyColumn `contentPadding(bottom = xxl)` :171: unchanged.
- `BriefHomeCard` :78-97 and `briefCardLine`: byte-identical to HEAD.
- `SettingRowLayout` is already used on Stocks pages (`BriefHomeCard`, `AlertsScreen.AlertRow`, `StocksHome.QuietRow`). It
  sets no text style or colour; every `Text` keeps its HEAD style and colour. The block surface (`surfaceContainerLowest` /
  `High`) resolves to `onSurface` content colour, the same as the HEAD page surface and the `GroupedRows` surface. What it
  does add: min heights of 64 dp (focus, points) and 56 dp (meta, disclaimer), a `shapes.medium` clip, and
  `mergeDescendants` (see MINOR-1).

## 2. Spacing: OK
- Text inset: slot gutter 8 + `RowGroup` 8 + row 12 = 28 dp for row text, block titles (8+8+12), the head block (:250,
  m = 12), the Run again edge (:322) and the chip block (8 + `blockPadding` 20, same as Screener `FilterRow`).
- One `BlockSlot` per block, each giving one 6 dp gap. `QuietBlock` carries its own slot and is not wrapped again;
  `BriefBodyView` is not wrapped. Nothing is double-slotted.
- No pills:
  - head block: `heightIn(56)` before the padding, so the block is ≥ 72 dp;
  - `QuietBlock`: 72 dp;
  - footer rows: ≥ 56 dp each;
  - chip block: 8 + 48 dp (chip touch target) + 8 = 64 dp.

## 3. Tests: they guard what they claim (one gap)
- 17/17 single-line mutations go RED (`scratch/w2e3/results.json`, baseline rc 0).
- Source pins (`BriefBlocksUiTest.kt:248-257`) are scoped to one line each. The `substringAfter` fallback still goes RED when
  the start text is missing, so the pins are sound. :258 checks the whole file for a distinctive line (NIT-3).
- `internal` is needed exactly for `BriefBodyView` (:222) and `BriefFooter` (:300); both are rendered by tests.
- Gap: MINOR-2.

## 4. Board vs code, TalkBack, hygiene
- The board list in the report covers caption placement, Focus vs "By stock", one-line rows, the news strip, tonal Run
  again, `brief_missed`, day chips, status line, cites and the running label. It does not list the problem / loading /
  not-loaded / none quiet lines (MINOR-3).
- No unused imports in either file. I checked each import by hand. `HorizontalDivider`, `SectionHeader`, `QuietLine` and
  `GroupedRows` were removed and are still used elsewhere, so nothing becomes dead.
- No duplicate helper: `Block`, `BlockSlot`, `RowGroup`, `SettingRowLayout` and `QuietBlock` are reused. The one-off
  `Block` + `FlowRow` matches `StaleNotice` / `FilterRow`.
- No unrelated changes.

## 5. `PcStatusPollerTest > nothingIsReadUntilBothHold`
Nothing in this diff can touch it. The diff is one UI file in `ui/stocks` plus a Robolectric UI test, with no shared state
with `data/PcStatusPoller`. The test itself is timing-bound: `visible = false` and `link = Online` are set back to back,
separated by `delay(100)` "settle" windows (`PcStatusPollerTest.kt:79-88`). A collector that sees the stale `visible = true`
together with the new `Online` does one read, which gives `expected:<0> but was:<1>`. This is a pre-existing flake and is
worth its own suggestion entry.

## Findings

**MINOR-1. TalkBack grouping change on News and Risks rows is not listed.**
- `BriefScreen.kt:284`: `PointsBlock` rows are now `SettingRowLayout`, which applies `semantics(mergeDescendants = true)`
  (`SettingsScreen.kt:472`).
- At HEAD, `PointsSection` used a plain `Column`, so the point text and its cite-values line were two TalkBack stops. Now
  they are one. The news chips stay separate stops, because a clickable is its own merge boundary.
- This is probably an improvement, but it is a deviation under W2-Q2a. `build-report.md:31` says "Grouping is unchanged"
  and talks only about the Focus row.
- Fix: list it in the report, or keep the old split if it should not change.

**MINOR-2. The chip block's surface is unguarded.**
- `BriefScreen.kt:175`: changing `Block(modifier = …)` → `Column(…)` turns nothing RED. The pin `BriefBlocksUiTest.kt:250`
  only checks that `BlockSlot {` follows `item(key = "days")`.
- The brief asked for each `Block(` / `BlockSlot` → `Column(` mutation, and this one was not run (`results.json` has only
  :174).
- Fix: add a pin on the statement after `BlockSlot {` in the days item that checks `Block(`, or a drawn-pixel test of the
  chip block.

**MINOR-3. The board list misses some code-only elements.**
- `build-report.md:26`: the code-only list should also name:
  - the problem / loading / not-loaded quiet block;
  - the "no brief yet" (`stocks_brief_none`) quiet block;
  - the disclaimer-only footer on older days (no Run again).
- The board draws only `brief` and `brief_missed`.

**NIT-1. The report says 13 tests; there are 12.**
`build-report.md:17` (and the review brief) say 13. The file has 12 `@Test` methods, and the build XML says `tests="12"`. The
coverage asked for in the build brief is all present.

**NIT-2. One-line points get 64 dp rows.**
- `BriefScreen.kt:284`: `SettingRowLayout(twoLine = true)` gives every point a 64 dp minimum, even a one-line risk with no
  cites. HEAD rows were text + 16 dp, so a brief with several news and risk points scrolls noticeably further.
- `twoLine = cites.isNotEmpty()` (56 dp otherwise) would be closer to `QuietRow`. Look only; optional.

**NIT-3. The footer is tall, and the footer pin is not statement-scoped.**
- `BriefScreen.kt:306` and `:312`: the meta line and disclaimer (`bodySmall`) each sit in a 56 dp row. With Run again the
  footer is about 184 dp for two captions and a button. That is acceptable under the row pattern, but heavier than the
  board's one "disclaimer + button" row.
- `BriefBlocksUiTest.kt:258`: this pin searches the whole file, not one statement. It is distinctive enough, but it differs
  from the other pins.

**NIT-4. Test hygiene.**
- `BriefBlocksUiTest.kt:177` uses the fully qualified `io.github…AnalysisNews` instead of an import. The main file just
  removed the same style for `BriefPoint`.
- `:184` "the chip is still one tap target" is close to a tautology: `hasText` already implies the `Text` property.
- `:235-243` (Home card) checks only click and bounds. That is fine, because `BriefHomeCard` is byte-identical and
  `StocksHomeBlocksUiTest` guards its look; FYI.
