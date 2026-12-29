# W2d review report: Stocks Home onto the wave-2 block look

Reviewer: fresh context, read-only. Base HEAD `1e4032c`. I read the uncommitted diff of `StocksHome.kt`, `ScreenerParts.kt`, `BriefScreen.kt` and `AlertsScreen.kt` against `git show HEAD:`, plus the new `StocksHomeBlocksUiTest.kt`, the build brief (with the corrected gap section), the build report, spec W2-Q2/W2-Q2a, the board (`wave2-stocks.py`, `wave2-lib.py`, `wave2-style.css`, `wave2-notes.md`), the Settings parts (`RowGroup`, `SettingRowLayout`, `Block`, `Spacing`) and `StockContrastTest`. I did not run Gradle. Lint figures come from the builder's `app/build/reports/lint-results-debug.txt` (0 errors). Paths are under `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/` unless a path is given.

## Verdict: **APPROVE-WITH-FINDINGS**

No blocker and no major finding. Behaviour matches HEAD in every branch I traced, with one exception: the empty-watchlist state drops its "Watchlist" title, and the build report does not mention it. The Screener page is unchanged. Change colour still comes from `StockColors` and still has an arrow and a sign. The new block surface is already one of the surfaces `StockContrastTest` checks. The 5 MINOR findings are look and test-quality issues.

## Findings

### MINOR-1: the empty watchlist loses its "Watchlist" title (text removed, not reported)
`StocksHome.kt:175-182`, `:334-351`. In HEAD, the `watch-header` item always drew `SectionHeader("Watchlist")` (a heading), even above the empty state. Now the `watch.isEmpty()` branch draws only `EmptyWatchlist`, so the "Watchlist" text is gone. This happens in no other branch: loading keeps a "Watchlist" `RowGroup` title, and the no-holdings branch keeps its "Holdings" title (`:366`). The board's `home_empty` has no title here either, but W2-Q2a works both ways ("keep every element the code has"), and the build report says "Nothing was removed". TalkBack still finds one heading, but it now reads "Your watchlist is empty" instead of "Watchlist". **Fix:** give the empty block the "Watchlist" block title (as `RowGroup` draws it) above the empty text, or have the PM accept the drop explicitly and list it in the report.

### MINOR-2: the empty-watchlist text sits 20 dp from the screen edge instead of 28 dp
`StocksHome.kt:336`: `Column(modifier = Modifier.padding(Spacing.m))` puts the text 12 dp inside the block, which is 20 dp from the screen edge. Every other W2d block and the market line put text at 28 dp (`blockGutter + blockPadding`): watch rows, Brief, Alerts, the Screener title, candidates and states, Holdings, the News header. The Settings text blocks (Licences, What's new, Stocks settings) use `padding(Spacing.blockPadding)`. The board's `home_empty` text is even further in (`.w-blk` 20 px + `.empty` 8 px). **Fix:** `padding(Spacing.blockPadding)`, or reuse `RowGroup`'s title and row insets.

### MINOR-3: the News state lines are 16 dp from the edge, but the News header is now at 28 dp
`StocksHome.kt:436-438`: `QuietLine(...)` keeps its default `listGutter` (16 dp) for news loading, news failed and no news. `NewsHeader` moved to 28 dp (`:423`). In HEAD both were at 16 dp, so this change adds a 12 dp misalignment directly under the header. **Fix:** `QuietLine(text, gutter = Spacing.blockGutter + Spacing.blockPadding)`.

### MINOR-4: two source pins are weaker than they claim, and two "need live state" pins could be real tests
`app/src/test/.../ui/stocks/StocksHomeBlocksUiTest.kt:217-226`.
- `:224` "the list keeps the block gap and stays lazy" checks `home.contains("Arrangement.spacedBy(Spacing.blockGap)")`. That string also appears in the news `LazyRow` (`StocksHome.kt:446`), so deleting the `LazyColumn`'s `verticalArrangement` (`:165`) leaves the pin green. **Fix:** scope it to `StocksHomeList`, e.g. `substringAfter("private fun StocksHomeList").substringBefore("\n}\n")`, and match `verticalArrangement = Arrangement.spacedBy(Spacing.blockGap)`.
- `:218` and `:220` read from `substringAfter("fun …")` to the end of the file, with no `substringBefore`. This is the same unscoped pattern that let the chevron mutation pass on the first run.
- The report says Screener and Alerts need live ViewModel state. They do not. `ScreenerHomeSection(ScreenerState, …)` and `AlertsHomeRow(AlertFeed, …)` take plain data, and `:210` already renders `ScreenerHomeSection`. A `blockPixelBehind("screener") { ScreenerHomeSection(…) }` test, plus a `List` state with candidates that checks the 28 dp inset, would replace the Screener `Block` pin with a real test. Only `StocksHomeList` (it needs `StocksViewModel`) and the private `NewsCard` justify pins.
- No test covers the empty-watchlist, no-holdings or loading branches. Those are where MINOR-1 and MINOR-2 are.

### MINOR-5 (the builder's open question): the Add button is a real look mismatch; Retry and the error copy are board-only
- **Add a stock** (`StocksHome.kt:344`): the board draws `btn("Add a stock", "filled", "add", big=True)`, and `wave2-notes.md:6` says "one filled 48 dp button per page". The code keeps a 40 dp `FilledTonalButton`. Changing it would change only the look: `components/LargePrimaryButton` takes `text`, `icon` and `enabled`, so text, icon, enabled-when-reachable and the click target all stay the same. Since W2d is the look ticket, either switch to it or record it as an accepted deviation. Leaving it unlisted is not right.
- **Error state, Retry and copy** (`home_error`): the board's "Prices are not coming in / Yahoo is blocking your PC…" block with a tonal Retry is not code that was left unstyled. None of that copy is in `strings.xml` (the closest is `stocks_error_blocked`, "…trying again in %1$d min", which retries automatically). The code shows the problem in the market caption (`StocksHome.kt:249`) and draws Retry now only when the link is offline (`:240`). Under W2-Q2a this is a board-only control and copy: keep the code and list the gap as an option for the user. This is not a defect in W2d.

### NIT-1: new lint warning `ModifierParameter`
`ScreenerParts.kt:150-151`: `inset` comes before `modifier` in `CandidateRow`, which triggers "Modifier parameter should be the first optional parameter" (present in the builder's lint report). Swapping the two parameters is safe, because every caller passes them by name or not at all.

### NIT-2: new lint warning `ComposableNaming` in the test
`StocksHomeBlocksUiTest.kt:104`: a lowercase `@Composable private fun watchlist()`. Rename it to `Watchlist()`.

### NIT-3: Holdings hand-rolls `RowGroup`'s title, and its KDoc overstates the click area
`StocksHome.kt:378-384` repeats `RowGroup`'s `Block` → `Column(padding s)` → `blockTitle` text with `m/xs` padding and `heading()`, line for line. `RowGroup(rows = listOf { /* clickable column */ }, title = stringResource(R.string.stocks_holdings))` gives the same output with one fewer copy. The KDoc at `:370` says "The whole block opens Holdings", but the title strip is not clickable.

### NIT-4: an empty "hold" item still takes a gap, and the build report's description of HEAD is wrong
`StocksHome.kt:190-202`: when `holdings == null && watch == null`, `BlockItem` emits an empty `Column` that still takes the 6 dp `spacedBy` gap. That item is left in, although the Brief and Alerts items are now skipped for exactly this reason (`:172`). In this branch HEAD drew only a lone "Holdings" header with nothing under it. Dropping that header is harmless, arguably better. The build report's deviation says "Before, a row always showed, with `stocks_not_loaded` when unreachable", which is not what HEAD did (`holdings == null -> if (watch != null) QuietLine(stocks_loading)`).

### NIT-5: a shared Screener part depends on a Home-file helper
`ScreenerParts.kt:236-237` calls `QuietRow`, which is defined in `StocksHome.kt:217`. It is a generic block-row helper. It would fit better next to `StateBlock`/`Note` in `ScreenerParts.kt`, or next to `SettingRowLayout`.

### NIT-6: small gaps against the board, all fine to accept
The watch row has 16 dp between the text and the trailing part (from `SettingRowLayout`'s `spacedBy(Spacing.l)`), where the board uses 12 throughout. The price column is 112 dp (board 84). The news card padding is 20/12 (board 16). The News label is at 28 dp (board about 20 dp); the code's 28 dp matches its rows.

## Checked and fine

- **Branches against HEAD.** Watchlist null shows "Watchlist" with Loading, or Not loaded when unreachable. The list title is "Watchlist · N". Long-press on rows opens actions, and the `onLongClick(label = stocks_watch_actions)` action and the merged `contentDescription` are unchanged. With semantics collapsed on one layout node, there is still one TalkBack node per row. Holdings null-with-watch shows Loading; empty shows the "No holdings yet" row with `enabled = reachable` and `+`; a list shows the card with the same description, value, P/L and Today, muted when offline or stale. Brief: `BriefCard.Unknown` drew nothing in HEAD (early `return`), so skipping the item matches. Alerts: an empty feed drew nothing in HEAD (`firstOrNull() ?: return`), so skipping matches. Screener kinds show the same text and the same See all (N)/Open button with its `contentDescription`, and the title is still a heading. News states, "All news", ticker chips and card clicks are unchanged. Lazy keys: `watch-header` and `hold-header` are gone, and `brief`/`alerts` now come and go. All harmless.
- **TalkBack improvement.** In HEAD, the Brief card and the Alerts row nested a merged text `Column` inside a clickable `Row`, which gave TalkBack two focus stops. They now have one node each, as in W2c3.
- **Screener page.** The new defaults are `gutter = listGutter`, `inset = Spacing.l` and `modifier = Modifier`, and they appear in the same place in the modifier chain. `ScreenerScreen.kt` calls `StateBlock`/`Note` with the text positional and `modifier =` by name, and `CandidateList` is unchanged. The page renders the same.
- **28 dp insets.** Watch, Brief and Alerts rows, the Screener title, candidates, states and `QuietRow`, the Holdings title and body, the market line, the News header and the first news card's text all sit at 8 + 8 + 12 = 28 dp, or 8 + 20 = 28 dp. The exceptions are MINOR-2 and MINOR-3.
- **Colour.** Gain and loss come from `ChangeText`, which uses `StockColors` and draws an arrow and a sign. `AristotleSurfaces.block` is already in `StockContrastTest`'s surface list, both themes.
- **Visibility changes.** `private` → `internal` on `WatchlistBlock`/`HoldingsCard` (for tests) is fine. The only changes are the four UI files, the test and the PM's spec row. No unused imports, and none of the removed constants (`WATCH_ROW_*`) is still referenced.
- **Tests.** The watch-row, Holdings, colour/arrow and Brief tests are real layout, pixel or semantics tests. The light block (`#FFFBF3`) is not white, so the pixel check can tell the block from the dialog background. The builder's single-mutation REDs back this up.
