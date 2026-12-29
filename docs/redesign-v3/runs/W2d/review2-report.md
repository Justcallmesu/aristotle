# W2d re-review (fix round): Stocks Home onto the wave-2 block look

Reviewer: fresh context, read-only. Base HEAD `1e4032c`. I read the first review, the fix brief, the "Fix round" section of the build report, spec row W2-Q2a, the whole uncommitted diff of `StocksHome.kt`, `ScreenerParts.kt`, `BriefScreen.kt` and `AlertsScreen.kt` against `git show HEAD:`, the new `StocksHomeBlocksUiTest.kt`, `LargePrimaryButton`, `RowGroup`/`SettingRowLayout`, `ChangeText`/`Sparkline`, the board's `home_empty` and `.empty` CSS, and the builder's mutation script and log (`scratch/w2d_fix_mutate.py`, `scratch/w2d-fix-mutations.txt`). I did not run Gradle. Paths are under `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/` unless a path is given.

## Verdict: **APPROVE-WITH-FINDINGS**

Every fix-brief item is closed. Nothing behaves differently from HEAD except the TalkBack heading noted in NIT-1, and the Screener page renders the same. M54 and M57 are killed by a real pixel and colour test. The script shows each mutation targeted its own function (an `after` anchor), so the 18 REDs are believable. What remains is one look/semantics nit, two fail-open delimiters in the source pin, and carry-overs the brief did not cover.

## Fix-brief items

| # | Item | Status |
|---|---|---|
| 1 | Empty-watchlist title back | **Closed.** `StocksHome.kt:336-340` draws `R.string.stocks_watchlist` ("Watchlist") as a `heading()` in `blockTitle` with `RowGroup`'s exact padding (`m`/`xs` inside `padding(s)`). On HEAD the same string was a heading (`SectionHeader`, also `heading()`). The text matches HEAD and the style is the block title. |
| 2 | 28 dp insets | **Closed.** Empty content: 8 (BlockItem) + 8 + 12 = 28 dp (`:335`, `:341`). The news loading, failed and empty lines pass `gutter = blockGutter + blockPadding` (`:437-441`). |
| 3 | `LargePrimaryButton` | **Closed.** `:349` keeps the text (`stocks_add_stock`), the icon (`ic_add`, still `contentDescription = null`), `enabled = enabled` (`state.reachable` at the call site `:181`) and `onClick = onAdd` (`viewModel::openWatchSearch`). TalkBack is unchanged: a Material `Button` merges to one Role.Button node labelled "Add a stock", disabled when unreachable, exactly as the `FilledTonalButton` did. Only the look changes: full width, 48 dp, primary fill, 24 dp icon (was 18 dp). The no-holdings Add stays a row. This is correct, because the board's `home_empty` draws Holdings as `rw(... CHEV)`, a row and not a filled button. |
| 4 | Tests | **Closed** (see the Tests section). Screener and Alerts are now real UI tests. Empty watchlist, Add disabled, no holdings and the quiet loading row are covered. Pins are cut by function. |
| 5 | NITs | **Closed.** `CandidateRow(…, onOpen, modifier, inset)` (`ScreenerParts.kt:144-152`). The test helper is `WatchlistUnderTest`. The `HoldingsCard` KDoc (`:371`) now says "the body under the title opens Holdings", which is accurate. |
| 6 | M54 / M57 | **Closed.** Test `a live watch row draws its sparkline and its change in the gain colour` (`StocksHomeBlocksUiTest.kt:277-292`). Log F1/F2: exit 1, no compile error. |

## Behaviour against HEAD (point 2)

- **StocksHome.kt.** The fix round touched only `EmptyWatchlist`, the `NewsStrip` gutters, a KDoc, `internal` visibility and imports. The branches I traced in the first round still hold: loading/not-loaded watchlist, the list with "Watchlist · N", long-press actions and the merged description, holdings loading/empty/card, Brief `Unknown` and the empty alert feed skipped (HEAD drew nothing in both), Screener, and the news states and strip. The removed imports (`FilledTonalButton`, `Spacer`, `Surface`, `height`, `Sizes`, `GroupedRows`) are unused. Every remaining import is used.
- **ScreenerParts.kt, shared with ScreenerScreen.kt.** `CandidateRow` has two callers. `CandidateList` (`:208`, five positional args, used by the Screener page `ScreenerScreen.kt:173` and onward) and `ScreenerHomeSection` (`:252`, all named) both compile unchanged by the reorder. The defaults `modifier = Modifier`, `inset = Spacing.l`, and `gutter = listGutter` on `StateBlock`/`Note` reproduce HEAD's chain exactly (`modifier.fillMaxWidth()…padding(horizontal = inset …)`). `ScreenerScreen.kt` calls `StateBlock`/`Note` with positional text and `modifier =` by name (`:149-168`, `:113`, `:178`, `:235`). The page is identical. The dropped `QuietLine`/`SectionHeader` imports are not used in `ScreenerParts.kt`. `ScreenerScreen.kt` qualifies `SectionHeader` itself (`:190`).
- **BriefScreen.kt / AlertsScreen.kt.** No change in the fix round. As in review 1, the text, the click and the one merged node per row are as on HEAD. `Surface`, `Row`, `Alignment`, `fillMaxWidth` and `semantics` are still used elsewhere in those files.

## Tests (point 3)

- **Sparkline pixel count (M54).** The geometry is right. `ChangeText` is end-aligned in the fixed 112 dp column, so `change.right − 112 dp` is the column's left edge. `Spacing.m` = 12 dp is the trailing `Row`'s gap, and `SPARK_WIDTH` = 64 dp. The scan covers only the BBCA row's height, so no other gain-coloured element falls in the box: the change text is inside the price column and the name is `onSurfaceVariant`. The dashed baseline is `outline`, not gain. A 1.5 dp stroke over about 60 dp gives far more than 5 lit pixels, so the threshold is loose but cannot pass when the sparkline is gone (0 px). A muted sparkline is drawn in `outline`, which also gives 0 px, so a `muted = true` sparkline mutation would be killed too. The test **fails closed**: if the layout changes, it goes red rather than silently green. The build report admits it is coupled to `PRICE_COLUMN`, the 12 dp gap and the 64 dp width. I see no further brittleness beyond that and the usual dialog-bitmap approach that the other pixel tests in the file share.
- **Gain colour (M57).** `colourOf(up.text)` reads the `TextLayoutResult` style colour of the BBCA change inside a real `WatchlistBlock` with `offline = false`. `ChangeText` passes `color = changeColor(direction, muted)`, which is merged into that style, so `muted = true` gives `onSurfaceVariant`, not `AristotleStockColors.gain`. This closes the gap that let M57 survive: the older colour test rendered `ChangeText` directly, not through `WatchRow`.
- **Empty watchlist / Add.** Exact-match `onNodeWithText("Watchlist")` does not match "Your watchlist is empty". The click and `assertIsNotEnabled` go through `hasClickAction() and hasText(...)`. A disabled `clickable` keeps its OnClick action, so the matcher still resolves. F3 and F4 are RED.
- **No holdings, quiet row, alerts, Screener.** These are real layout and semantics checks, plus a block-surface pixel check for Alerts and Screener. The quiet-row test asserts exactly 56 dp at font scale 1. It is safe, because the content (about 36 dp) is below the 56 dp minimum.
- **Pins.** NewsCard and the HoldingsCard chevron use `slice()` up to `\n}\n`. The loading titles are bounded by in-branch anchors. See NIT-2 for the one fail-open delimiter.

## Findings

### NIT-1: the empty watchlist now has two stacked 22 sp headings
`StocksHome.kt:342`. "Your watchlist is empty" is `blockTitle` **and** `heading()`. On HEAD it was `titleMedium` with no heading, so TalkBack's heading navigation gains a second stop ("Watchlist", then "Your watchlist is empty"). On screen, two display-font titles of the same size sit directly on top of each other. This came from round 1 and was not created by this fix, but restoring the "Watchlist" title is what made the pair visible. The board draws the empty text as an `h4` (24 px display), so the heading has board support. It is harmless, but it does change TalkBack and the hierarchy reads oddly. **Optional fix:** drop `heading()` from `:342` (TalkBack then matches HEAD) and use a smaller style (`titleMedium` as on HEAD, or `titleLarge`) so the block title stays the only title. Otherwise the PM can accept it.

### NIT-2: two pin delimiters fail open
`StocksHomeBlocksUiTest.kt:298`: `home.substringAfter("LazyColumn(").substringBefore("TBA2")`. If someone rewords or deletes the `// TBA2:` comment, `substringBefore` returns the rest of the file. The news `LazyRow`'s `Arrangement.spacedBy(Spacing.blockGap)` (`StocksHome.kt:449`) then satisfies the pin even with the list gap deleted. That is exactly the case the fix brief wanted excluded. It holds today. **Fix:** assert `home.contains("verticalArrangement = Arrangement.spacedBy(Spacing.blockGap)")`. That string is unique, because the `LazyRow` uses `horizontalArrangement`. `:299` has the same weakness (`substringBefore("private fun BlockItem")`), but the inner `watch == null ->` / `holdings == null ->` anchors still bound it, so the risk is low.

### NIT-3 (coverage, not required by the brief): Screener candidates on Home have no UI test
The Screener test renders only `ScreenerKind.Loading`. Nothing checks the `List` state: the 3-row cap, the 28 dp `inset = Spacing.m` and the clip on `CandidateRow`. A `List` state with 4 candidates that asserts 3 rows and a left text edge of 28 dp would cover it. Review 1 suggested it. The brief asked only for "real UI tests", which this is.

### FYI: carry-overs from review 1, not in the fix brief, unchanged (not reintroduced)
- NIT-3 (r1): `HoldingsCard` still hand-rolls `RowGroup`'s title (`StocksHome.kt:385-390`). Only the KDoc was fixed, as the brief asked.
- NIT-4 (r1): with `holdings == null && watch == null`, the `hold` item is an empty `BlockItem` that still takes a 6 dp gap (`:190-200`). HEAD showed a lone "Holdings" header there, so the header is gone in this one branch. Review 1 judged that harmless. I agree, and it is the only place a HEAD text no longer appears.
- NIT-5 (r1): `QuietRow` lives in `StocksHome.kt:216`, but the shared `ScreenerParts.kt:236-237` uses it.
- NIT-6 (r1): small spacing gaps against the board.
- Builder's open points: the empty-feed Alerts behaviour matches HEAD (`firstOrNull() ?: return` on HEAD), and `stocks_not_loaded` on the holdings side never existed on HEAD. Neither is a regression.

## Point 4: review-1 findings
MINOR-1 to MINOR-5 and NIT-1/NIT-2 are closed. NIT-3 is closed in its KDoc part. Nothing from review 1 has come back: there is no unscoped `substringAfter` to end of file (apart from NIT-2's fail-open delimiter), no 16 dp news lines and no 20 dp empty text.

## Point 5: unrelated changes
None. The diff touches only the four UI files, the new test, the PM's W2-Q2a spec row and the `runs/W2d/` docs. `tickets.md` and `suggestions.md` were ignored as instructed. No `/*M…*/` markers were present in `StocksHome.kt` when I read it.
