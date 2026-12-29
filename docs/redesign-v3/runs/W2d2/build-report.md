# W2d2 build report: Stock detail on the wave-2 block look

Base HEAD `66a4c25`. Look only; no ViewModel, navigation or data change. Nothing committed.

## Changes (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/`)

| Section | Change | Where |
|---|---|---|
| Page rhythm | New private `BlockSlot` = Stocks Home's `BlockItem` (8 dp gutter) + 6 dp gap below. `BlockItem` in `StocksHome.kt` went `private` → `internal` for it (reuse, no second component). | `StockDetailScreen.kt:271`, `StocksHome.kt:210` |
| Chart block (W2-Q3) | One `Block` (20 dp padding) holds price head, readout, chart, range chips, type toggle, problem line. Chips fill the width (weight 1, centred label); the toggle moved to its own row under them (board `type_toggle`). Old 16 dp side paddings inside removed. Chart/readout/crosshair code untouched. | `:156`, `ChartBlock :277`, `PriceHeader :298`, `ChartSection :320` |
| Today key numbers | `RowGroup` titled "Today" (old separate section title and `surfaceContainerLow` card gone), two-column key/value grid kept. `KeyNumbers` now `internal`. | `:157`, `:545` |
| Your holding | `RowGroup` titled "Your holding": lots · avg, stop/target line, Value + Today, then P/L after fees with **Edit** (now a tonal button on the P/L row, as on the board). Same texts, same `ChangeText` gain/loss colours + arrow/sign. | `:174`, `HoldingCard :593` |
| Not held | Block row with title; "You don't hold X" + Add holding. Row is **64 dp**, not 56 (see deviations). Add stays disabled when unreachable. | `:175`, `NotHeldRow :632` |
| Loading / not loaded | Title + quiet line moved onto the 28 dp inset (`TEXT_INSET` = blockGutter + blockPadding). Same for the news-failed line. | `:177-178`, `:658-659`, `:701` |
| Related news | One `Block`: heading title "News about X" + All, up to 5 two-line rows (64 dp, no dividers), same click → link. | `RelatedNews :655`, `NewsBlock :668` |
| Not touched | Section order, ⋮ in top bar, pinned Open in broker, `AnalysisSection`, `VerdictCard`, `PastCalls` insides. | |

## Board vs code (kept as the code; per brief)
- Order: board = chart, holding, analysis, numbers, news; code keeps price+chart, Today, analysis, past calls, holding, news (W2-Q3a, awaiting your confirmation).
- ⋮: board draws it in the price head; code keeps it in the top bar.
- Broker link: board draws a row; code keeps the pinned button.
- Range chips / sample numbers on the board are samples (code: 1D 5D 1M 6M 1Y from `ChartRange`).
- Holding: board shows Stop / Target as grid cells always; code shows them as one line only when set (kept; same texts). This is not on the brief's list; I judged it a sample/look difference, not something the code lacks.
- Analysis/past calls are still on their old gutter (W2d3): they sit between two block groups.

## Tests
New `android/app/src/test/.../ui/stocks/StockDetailBlocksUiTest.kt` (10 tests):
chart block surface + contains toggle and chips inset 20 dp + price; a chip still picks its range; Today block surface/title/two columns; holding block surface/title/values/stop+target/Edit click; gain colour; loss colour; not-held title/Add click/inset; not-held row height vs a 64 dp reference at font scale 0.5 and Add disabled; news block surface/heading/All/2-line rows ≥ 64 dp touching; source pins (scoped to the `StockDetailScreen` body and `BlockSlot`, since the screen needs a live ViewModel) for the slots and the 28 dp inset.

Updated: `StocksHomeBlocksUiTest.kt` source pin `substringBefore("private fun BlockItem")` → `"fun BlockItem"` because `BlockItem` became `internal`. No other existing test pinned the old look.

### Single-mutation RED (scratch copy `~/.hermes/profiles/pm/cache/scratch/w2d2/`, refreshed with `cp` from the working tree)
| Mutation (one line) | Failing test |
|---|---|
| `ChartBlock` `Block(` → `Column(` | chart block paints surface… |
| `KeyNumbers` `chunked(2)` → `chunked(1)` | key numbers titled block with two columns |
| `RowGroup` (SettingsScreen) `Block(` → `Column(` | holding block paints surface; key numbers |
| `ChangeText` gain colour → loss | holding profit is gain colour |
| `ChangeText` loss colour → gain | holding loss is loss colour |
| `NewsBlock` `Block(` → `Column(` | news block paints surface… |
| `NotHeldRow` `enabled = enabled` → `true` | not-held 64 dp / Add disabled |
| `NotHeldRow` `title = …` → `null` | not-held titled row; 64 dp row |
| `NotHeldRow` `twoLine = true` → `false` | **stays GREEN** (see below) |

Row-height mutation did not go RED: the 48 dp Add target alone makes the row 64 dp, so `twoLine` does not change it. The height test is still a real guard against a taller/shorter row via the reference, but I could not make a one-line height mutation fail on its own. The "gain/loss colour" mutations were done in `StockParts.kt` (shared with Stocks Home).

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL (exit 0)**, 6m 26s. No LinkManagerTest / PcSwitcherTest failure.

## Deviations
- Not-held row is 64 dp, not 56: with the 48 dp touch target on the Add button, `SettingRowLayout`'s 8 dp vertical padding yields 64. I kept the target size (a11y) over the board's 56.
- Edit moved from the lots line to the P/L row (board layout); still the same action, label and enabled state.
- Type toggle moved to its own row below the chips (it used to sit right of them) — needed for equal-width chips.
- Added `internal` to `ChartBlock`, `KeyNumbers`, `HoldingCard`, `NotHeldRow`, `NewsBlock` and `BlockItem` for tests (allowed by the brief).
- No device/adb check, so no screenshot comparison; layout confirmed only by Robolectric tests.
- Scratch helper files live under `~/.hermes/profiles/pm/cache/scratch/` (not in the repo).

## Files
Modified: `StockDetailScreen.kt`, `StocksHome.kt` (one keyword), `StocksHomeBlocksUiTest.kt` (one pin). Created: `StockDetailBlocksUiTest.kt`, this report.

## Fix round (review `review-report.md`)

No ViewModel, navigation or data change.

| Item | Change |
|---|---|
| 1 MINOR-1 | Holdings loading / not loaded is `BlockSlot { HoldingLoading(reachable) }` = `RowGroup` + `QuietRow` with the loaded title (`StockDetailScreen.kt:174`, `HoldingLoading`). News failed is `BlockSlot { RowGroup(QuietRow(news_failed), title news_about) }` (`RelatedNews`, :661). Texts unchanged. `TEXT_INSET` and the `SectionHeader` / `QuietLine` imports are gone. `BlockSlot`, `HoldingLoading`, `RelatedNews` are `internal` for tests. |
| 2 MINOR-2 | Real UI tests replace the pins: a slot's left edge is 8 dp (kills `BlockItem` dropped); news list text at 28 dp (news outside `BlockSlot`); failed-news title and line at 28 dp (failed branch outside `BlockSlot`); holding loading text at 28 dp. Remaining source pin has one `contains` per statement, plus `else -> BlockSlot { HoldingLoading(` for the loading call site (the screen needs a live ViewModel). |
| 3 NIT-1 | Not-held Add is a `FilledTonalButton`; text, enabled state, callback unchanged. |
| 4 NIT-2/3/4 | Dropped `twoLine = true` (now `false`, the row kind) and `leading = null`. News headline has `padding(top = Spacing.xxs)` again. Test: `price` → `toggle`; the can't-fail Add-left check replaced by the "You don't hold" text starting at 20 dp; imports instead of fully qualified names. |
| 5 M64 | `ChartBlock` UI test: live price-head day change is `StockColors.loss` (`ChartUnderTest()`); a muted one is not (`muted = true`). |

Tests: 17 in `StockDetailBlocksUiTest` (was 10).

### Single-mutation RED (scratch copy, refreshed with `cp` from the working tree)
| Mutation | Failing test(s) |
|---|---|
| M64 `:300` `ChangeText(... muted = muted` → `muted = true` | live day change in the price head is the loss colour |
| `:267` `BlockSlot` `{ BlockItem(content) }` → `{ content() }` | slot gutter 8 dp; news list 28 dp; failed news 28 dp; holdings loading 28 dp |
| `:671` `BlockSlot { NewsBlock(` → `Column { NewsBlock(` | related news with a list is a slot |
| `:661` failed-news `BlockSlot {` → `Column {` | failed news keeps the loaded title in a slot |
| `:174` `else -> BlockSlot { HoldingLoading(` → `Column {` | the source pin (holdings loading is a slot) |
| `:154` `BlockSlot { ChartBlock(` → `Column {` | the source pin (chart is a slot) |

The reviewer's first mutation (loading `QuietLine` without `TEXT_INSET`) no longer exists as a line; its replacement is the `:174` slot mutation and the 28 dp holdings-loading test.

### Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL (exit 0)**. No LinkManagerTest / PcSwitcherTest failure.

### Files (fix round)
Modified: `StockDetailScreen.kt`, `StockDetailBlocksUiTest.kt`, this report.
