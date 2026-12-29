# W2d build report: Stocks Home onto the wave-2 block look

Base HEAD `1e4032c`. Look only: no ViewModel, data or navigation change. Paths are under `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/`.

**First stop (resolved).** I stopped because the board `home_a` lacks things the code has: sparkline, Brief card, Alerts row, Screener candidates and See all/Open, "All news", ticker chips, clickable Holdings. The PM corrected W2-Q2a and accepted my proposal: keep all of them, restyled with `Block` / `RowGroup` / `SettingRowLayout`, and add a chevron to Holdings. Nothing was removed.

## Changes

| Section | Change | Where |
|---|---|---|
| Watchlist | New `WatchlistBlock` (a titled `RowGroup`, "Watchlist · N"). `WatchRow` is a `SettingRowLayout` with the sparkline and a price/change column in `trailing`. Old 64 dp height and inset constants deleted; the layout owns them. Click, long-press actions and the merged TalkBack node unchanged. | `StocksHome.kt:272`, `:295` |
| Loading / empty / no holdings | `RowGroup` with the Holdings title; the loading row shows only when the watchlist is present (see deviations) | `StocksHome.kt:178-200`, `:356` |
| Holdings | `Block` with a heading title, a clickable inner column and a chevron (new). `internal` for the test. | `StocksHome.kt:372` |
| Brief card | `RowGroup` of one `SettingRowLayout` with a chevron | `BriefScreen.kt:78` |
| Alerts row | `RowGroup` of one two-line `SettingRowLayout`, leading bell, trailing chevron | `AlertsScreen.kt:105` |
| Screener | One `Block`: heading "Screener · scanned …", the See all (N)/Open button, then state lines or up to 3 `CandidateRow`s, inset by `Spacing.m` and clipped to the block shape. `StateBlock`, `Note`, `CandidateRow` got optional `gutter` / `inset` / `modifier` params with the old defaults. | `ScreenerParts.kt:216`, `:144`, `:296`, `:305` |
| News | `SectionHeader` gutter is `blockGutter + blockPadding`; the strip uses `blockGutter` padding and `blockGap` spacing; `NewsCard` is a `Block`. "All news" button and ticker chips unchanged. | `StocksHome.kt:421`, `:433`, `:458` |
| List | Each lazy item goes through `BlockItem`, so the list stays lazy with block gaps | `StocksHome.kt:170-211` |

## Board vs code differences (accepted by the PM)
- Sparkline, Brief card, Alerts row, Screener candidates, See all (N)/Open and state messages, "All news", ticker chips: in code, not on the board. Kept and restyled.
- Holdings was clickable with no chevron; the board shows none either. The PM asked for one, so it is added.
- Not matched: board copy ("Prices are not coming in", "Yahoo is blocking") and the board's filled Add / tonal Retry buttons. The code's strings and buttons stay (look only). I did not compare these button by button, so this is unverified, and the PM's accepted list did not mention it. Please confirm.

## Tests
New `ui/stocks/StocksHomeBlocksUiTest.kt` (Robolectric, 9 tests, all green):
- watchlist rows touch, are ≥64 dp, exactly 64 dp at font scale 0.5, inset by the block;
- a row opens its stock;
- the watchlist and Holdings paint the block surface (pixel check in a dialog window);
- Holdings is inset and opens;
- change colour is gain/loss plus an arrow beside the sign;
- the Brief card is a block row that opens;
- the Screener keeps its title and Open button.

A source pin covers the lazy list, News card block, Screener block, Alerts row and Holdings chevron, because those need live ViewModel state. No existing test pinned the old look, so none was changed.

### Single-mutation RED (scratch copy `~/.hermes/profiles/pm/cache/scratch/w2d/android`, never via git)
| Mutation (one line) | Result |
|---|---|
| Watchlist `RowGroup` → `Column` | RED: 2 tests (rows touch/64 dp/inset; block surface) |
| Watch row `twoLine = false` | RED: 2 tests (64 dp at scale 0.5; rows ≥64 dp) |
| Holdings `Block` → `Column` | RED: 1 test (block surface, inset, opens) |
| Gain colour → `onSurfaceVariant` | RED: colour/arrow test |
| Up arrow dropped | RED: colour/arrow test |
| Screener `Block` → `Column` | RED: source pin |
| Holdings chevron swapped for another icon | First run **GREEN**: the pin matched `ic_chevron_right` elsewhere in the file. I scoped the pin to `HoldingsCard`'s body and re-ran this mutation alone: **RED** (source pin). |

Watchlist, Holdings and change colour/arrow REDs are real layout, pixel or semantics tests. Screener, Alerts, News and the chevron are source pins.

## Gate
`./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (exit 0, 6m 27s), run after the final edits. LinkManagerTest and PcSwitcherTest did not fail.

## Deviations
- Brief and Alerts items are left out of the list when they would draw nothing (`BriefCard.Unknown`, empty alert feed), so there is no empty block gap. I confirmed the HEAD `BriefHomeCard` returned early for `Unknown`; I did not re-check the empty-feed case against HEAD.
- `holdings == null` (loading) now shows a titled `RowGroup` only when the watchlist is present. Before, a row always showed, with `stocks_not_loaded` when unreachable. I did not verify that the `watch == null` branch covers that text. Please check it.
- Optional params on shared screener parts (`gutter`, `inset`, `modifier`); defaults unchanged, so the full Screener page should look the same.
- `WatchlistBlock` and `HoldingsCard` went from private to `internal` so tests can call them.
- Not run on a device (no adb); the look is checked by Robolectric only.

## Files
Modified: `StocksHome.kt`, `ScreenerParts.kt`, `BriefScreen.kt`, `AlertsScreen.kt`. Created: `StocksHomeBlocksUiTest.kt`. Overwritten: this report. Scratch files live under `~/.hermes/profiles/pm/cache/scratch/` (`w2d/`, `w2d_mutate.py`, `w2d-mutations*.txt`).

## Fix round (review `review-report.md`, brief `fix-brief.md`)

Same uncommitted tree, no ViewModel, data or navigation change. Paths under `…/ui/stocks/`.

| # | Fix | Where |
|---|---|---|
| 1 | Empty watchlist shows the "Watchlist" title again as a block title (`blockTitle`, heading) above the empty text | `StocksHome.kt:333` |
| 2 | Empty-watchlist content sits on the 28 dp inset (block 8 + 8 + 12); news loading/failed/empty lines use `blockGutter + blockPadding` | `StocksHome.kt:333`, `:439-441` |
| 3 | Empty-watchlist Add is the existing `LargePrimaryButton` (text, enabled and callback unchanged). The no-holdings Add stays a row with a plus: the board draws "No holdings yet" as a chevron row, not a filled button. | `StocksHome.kt:349` |
| 4 | Tests rewritten (below). | `StocksHomeBlocksUiTest.kt` |
| 5 | `modifier` now before `inset` in `CandidateRow`; test helper renamed `WatchlistUnderTest`; `HoldingsCard` comment says the body under the title opens Holdings | `ScreenerParts.kt:150`, test, `StocksHome.kt:372` |
| 6 | M54 and M57 killed by a new test (below) | test |

`NoHoldingsRow` and `EmptyWatchlist` are now `internal` for the tests. The unused `FilledTonalButton` and `Spacer` imports are removed.

### Tests (`StocksHomeBlocksUiTest`, now 15, all green)
- New UI tests: empty watchlist (title, text, Add click), Add disabled when unreachable, no holdings (title, click, ≥56 dp), quiet loading row (56 dp), alerts row (block surface pixel, click, inset, ≥64 dp), and "a live watch row draws its sparkline and its change in the gain colour".
- The last one draws the watchlist in a dialog window, asserts the BBCA change text is `StockColors` gain, and counts gain-coloured pixels in the 64 dp slot left of the 112 dp price column.
- The Screener test is now a UI test with a block-surface pixel check; the Screener and Alerts source pins are gone.
- Remaining source pins are each cut to their own function (`NewsCard`, `HoldingsCard`, the `LazyColumn(` call up to its first comment, the two loading branches of `StocksHomeBody`). They stay pins because the list is lazy and needs live ViewModel state. The block-gap pin reads only the `LazyColumn` call, so the news strip's `spacedBy` cannot satisfy it.

### Single-mutation RED (scratch copy `scratch/w2d/android`, script `scratch/w2d_fix_mutate.py`, log `scratch/w2d-fix-mutations.txt`; 18 mutations, all exit 1, none a compile error)
| Mutation (one line) | RED test |
|---|---|
| F1 **M54** sparkline line deleted | live watch row (sparkline pixels) |
| F2 **M57** `ChangeText(change, muted = true)` | live watch row (gain colour) |
| F3 empty watchlist title text `""` | empty watchlist |
| F4 Add `enabled = true` | Add disabled when unreachable |
| F5 no-holdings `title = null` | no holdings |
| F6 `QuietRow` `twoLine = true` | quiet loading row |
| F7 alerts row not clickable | alerts row |
| F8 alerts row `twoLine = false` | alerts row |
| F9 screener `Block` → `Column` | screener (UI, pixel) |
| F10 list `spacedBy(blockGap)` → `Top` | source pin (list gap) |
| F11 loading watchlist `title = null` | source pin (home titles) |
| F12 `NewsCard` `Block` → `Column` | source pin |
| F13 watchlist `RowGroup` → `Column` | 2 tests |
| F14 watch row `twoLine = false` | 2 tests |
| F15 holdings `Block` → `Column` | holdings block |
| F16 gain colour lost | 2 tests (live row, change colour) |
| F17 up arrow lost | change colour/arrow |
| F18 holdings chevron lost | source pin |

F1 and F2 are killed by the same test through different assertions (pixels vs colour). F10–F12, F11 and F18 are source pins; the rest are layout, pixel or semantics tests.

### Gate
`./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (exit 0, 6m 1s), run after the last edit. LinkManagerTest and PcSwitcherTest did not fail.

### Deviations / notes
- I did not re-verify the two open points from my first report (`holdings == null` text when unreachable; empty-feed Alerts vs HEAD); the fix brief did not list them.
- The sparkline pixel test relies on the 64 dp / 12 dp / 112 dp layout; changing `PRICE_COLUMN` or the gap needs the test constants updated.
- The stale scratch copy `scratch/w2d-android` still exists (`rm -rf` is blocked in unattended turns).

## Fix round 2 (PM mutation M60)

Test-only; no main code changed. `the empty watchlist keeps its title, its text and a working Add button` now draws `EmptyWatchlist` in a dialog window and asserts the block-surface pixel (same check as the watchlist, holdings, screener and alerts tests), before its title/text/Add-click assertions.

- **Single-mutation RED** (scratch copy refreshed from the working tree, `scratch/w2d_fix_mutate.py G1`, log `scratch/w2d-fix-mutations-G1.txt`): `StocksHome.kt` `EmptyWatchlist` `Block(modifier = Modifier.fillMaxWidth()) {` → `Column(modifier = Modifier.fillMaxWidth()) {` → exit 1, no compile error, failed: the empty-watchlist test.
- **Gate:** `./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (exit 0, 3m 57s). LinkManagerTest and PcSwitcherTest did not fail.
- Changed file: `StocksHomeBlocksUiTest.kt`.
