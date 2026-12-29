# W2d2 re-review (fix round): Stock detail on the wave-2 block look

Reviewer: fresh context, read-only. Base HEAD `66a4c25`, whole uncommitted diff (`StockDetailScreen.kt`, `StocksHome.kt`,
`StocksHomeBlocksUiTest.kt`, new `StockDetailBlocksUiTest.kt`). I did not run Gradle. The PM's gate and M64/M66–M68 run was in progress.
I reviewed a snapshot of the source with no mutation markers. I checked the source pin by running its exact string logic on mutated
copies (`~/.hermes/profiles/pm/cache/scratch/w2d2rev2/pins2.py`). I checked the UI-test kills by working out the geometry from
`Spacing` (`s` 8, `m` 12, `blockGutter` 8), `RowGroup` (`SettingsScreen.kt:440-454`) and `SettingRowLayout` (`:461-483`).
I also diffed the first-round diff against the current one, so the fix-round delta below is exact.

## Verdict: **APPROVE-WITH-FINDINGS**

Every fix-brief item is closed. There is no behaviour change, and none of the first review's findings came back. One optional NIT and some FYIs remain.

## 1. Fix-brief items

| Item | Result |
|---|---|
| 1 MINOR-1 | Holdings loading / not loaded: `else -> BlockSlot { HoldingLoading(reachable = page.reachable) }` (`StockDetailScreen.kt:174`). `HoldingLoading` (`:649-654`) is `RowGroup(QuietRow(...), title = stocks_your_holding)`, the same title and component as `HoldingCard` / `NotHeldRow` (`:621`, `:643`) and the same pattern as Stocks Home (`StocksHome.kt:177-180`). News failed: `BlockSlot { RowGroup(QuietRow(stocks_news_failed, stocksErrorText(it)), title = stocks_news_about) }` (`:661-666`), the same title text as the loaded `NewsBlock` (`:681`), also 22 sp block title at 28 dp. **Texts unchanged vs HEAD** (`stocks_your_holding`, `stocks_loading` / `stocks_not_loaded` on `page.reachable`, `stocks_news_about`, `stocks_news_failed` + `stocksErrorText`). **TalkBack unchanged**: HEAD's `SectionHeader` was a merged `heading()` row (`SessionsScreen.kt:637`). The `RowGroup` title is a `heading()` Text (`SettingsScreen.kt:448`). The quiet line is read as plain text in both. Same branch conditions (`held` / `state.holdings != null` / else; `news == null` + `problem`). `TEXT_INSET` and the `SectionHeader` / `QuietLine` imports are gone. |
| 2 MINOR-2 | All four mutations are now caught: (a) the loading `QuietLine` line no longer exists. Its replacement, dropping the loading slot, makes the pin `else -> BlockSlot { HoldingLoading(` fail (checked by script). `HoldingLoading` without its `RowGroup` puts the text at 20 dp, so `holdings loading … at 28 dp` (`StockDetailBlocksUiTest.kt:274-279`) fails. (b) `{ BlockItem(content) }` → `{ content() }` puts the slot at 0 instead of 8 dp, so `a slot keeps the block gutter` (`:253-258`) fails, and so do `:260`, `:266`, `:274`. (c) `BlockSlot { NewsBlock(` dropped puts the news title at 20 instead of 28 dp, so `:260-264` fails. (d) the failed-news `BlockSlot` dropped puts the title and line at 20 dp, so `:266-272` fails. All of these are real UI tests except (a)'s call site. Matches the builder's RED table. |
| 3 NIT-1 | Add is a `FilledTonalButton` (`:633`). `onClick = onAdd`, `enabled = enabled` and the icon + `stocks_add_holding` content are unchanged. Role Button and the disabled state are the same for TalkBack (Surface onClick, like the old `TextButton`). PM's M67 (`onAdd` → `{}`) is caught by `not held … working Add button` (`:218-220`, `added == 1`). |
| 4 NIT-2/3/4 | `twoLine = false` (correct P22 row kind) and no `leading = null` (`:630-631`). The 2 dp `padding(top = Spacing.xxs)` on the news headline is back (`:693`, same as HEAD). Test: `toggle` (`:156`). The can't-fail Add-left check is now "You don't hold X" text at 20 dp (`:221`, 8 + 12, so it fails if the row or `RowGroup` padding goes). No fully qualified names are left, and every import is used (script). |
| 5 M64 | `a live day change in the price head is drawn in its loss colour` (`:287-291`) renders `ChartBlock` with `muted = false`. The fixture change is −20, so the colour is `Direction.Down` → `AristotleStockColors.loss`. With the page's empty chart, `Readout` returns early (`model ?: return@Column`), so the only node with that text is the price-head `ChangeText` (`:300`). `muted = true` makes `changeColor` return `onSurfaceVariant` (`StockParts.kt:46`), so M64 fails. The muted twin (`:293-297`) catches the reverse mutation (`muted = false`). Both guard what they claim. |

## 2. Behaviour
No new behaviour change. The fix-round delta adds `HoldingLoading`, the failed-news `RowGroup`, tonal Add, `twoLine = false`, the restored 2 dp gap,
`TEXT_INSET` removed and three visibility changes. All of it is look. There is no ViewModel, navigation, string or data change. Call order, callbacks
(`actions.onHolding`, `onOpenNews`, `openLink(item.link)`, `detail::*`) and enabled rules are the same as in round 1, which matched HEAD.

## 3. Source pin and visibilities
- The remaining pin (`StockDetailBlocksUiTest.kt:299-308`) is one `contains` per statement, each string being the statement head
  (`BlockSlot { ChartBlock(`, `… KeyNumbers(`, `… HoldingCard(`, `… NotHeldRow(`, `else -> BlockSlot { HoldingLoading(`) within the scroll
  column. Each slot drop fails exactly its own assertion (script: chart, holding, not-held and loading each checked on their own). The pin is
  only used where the screen needs a live ViewModel. The news slots sit inside `RelatedNews` and are UI-tested. Acceptable.
- New `internal`: `BlockSlot`, `HoldingLoading`, `RelatedNews` (plus round 1's). These are package-level test seams that follow the same pattern
  as `QuietRow` / `BlockItem` on Stocks Home. Acceptable. Putting the news `BlockSlot` inside `RelatedNews` is right: it can draw nothing, and an outer slot would
  leave an empty 6 dp gap (the same reason Stocks Home gives at `StocksHome.kt:171`).

## 4. Regressions / scope / hygiene
- None of the first review's findings came back. MINOR-1, MINOR-2 and NIT-1 to NIT-4 are closed. NIT-5 (Consider) is still open by choice, and `TEXT_INSET`, one half of it, is gone.
- No unrelated changes. `StocksHome.kt` and `StocksHomeBlocksUiTest.kt` are the same as in round 1 (one keyword, one pin).
- No dead code, no unused imports (`getValue` / `setValue` are used by `by` delegates, the same as HEAD). `TEXT_INSET`, `NEWS_ROW_PADDING`,
  `HorizontalDivider`, `GroupedRows`, `SectionHeader`, `QuietLine` are all removed cleanly.

## Findings

### NIT-1 (optional): the muted price-head test only says "not loss"
`StockDetailBlocksUiTest.kt:296` asserts `!= loss`. It would still pass if muted drew the gain colour. Assert
`MaterialTheme.colorScheme.onSurfaceVariant` (the rule in `StockParts.kt:40-46`) so the test states what muted means.

### FYI
- The loading and failed titles' `heading()` is not asserted directly. It comes from the shared `RowGroup` (`SettingsScreen.kt:448`), and the news
  heading test (`:244`) covers the loaded block.
- `QuietRow` and `BlockItem` (`StocksHome.kt:210-218`) are now used by two screens. This extends the first review's NIT-5 (move to `ui/components`) and is fine as a follow-up.
- `:249`: the assertion message says "at least 64 dp" but also checks `left >= 8 dp`. This is from round 1 and harmless.
- The UI tests for chart / numbers / holding / not held / loading wrap the composable in `BlockSlot` themselves. The source pin is what guards the
  screen's own wrapping at the call site. The builder documented this.
