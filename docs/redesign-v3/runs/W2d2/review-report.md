# W2d2 review: Stock detail on the wave-2 block look

Reviewer: fresh context, read-only. Base HEAD `66a4c25`, uncommitted diff (`StockDetailScreen.kt`, `StocksHome.kt`,
`StocksHomeBlocksUiTest.kt`, new `StockDetailBlocksUiTest.kt`; `spec.md` W2-Q3a is the PM's row, `tickets.md` ignored).
I did not run Gradle. I checked the source pins by running their exact string logic on mutated copies of the source in
`~/.hermes/profiles/pm/cache/scratch/w2d2rev/pins.py`.

## Verdict: **APPROVE-WITH-FINDINGS**

Behaviour is kept. No BLOCKER or MAJOR findings. There are two MINORs: the loading and failed states have a different
title look from the loaded states, and the source-pin test misses four one-line mutations. The rest are NITs.

## 1. Behaviour vs HEAD (`git show HEAD:…/StockDetailScreen.kt`)

| Area | Result |
|---|---|
| Quote null / stale / unreachable | `PriceHeader` body is the same. Only the 16 dp side padding went (the block's 20 dp replaces it). Texts, `priceText`, muted colour, `ChangeText` with `HEADER_ARROW`, and the as-of line choice (`prices_as_of` / `closing_prices` / `prices_delayed`) are unchanged. |
| Chart loading / problem / retry | Same empty-text `when`, same `ProblemLine` branches and texts, Retry only when reachable. `detail::retry` is now passed as `onRetry`. `ProblemLine` is still needed (used inside the block). |
| Ranges | Same `ChartRange.entries`, `FilterChip` selected state, border, `Role.RadioButton`, `selectableGroup` + "range" description, and `onRange(r)` → `detail::selectRange`. Chips are now `weight(1f)` with a centred label (board `.rng .o{flex:1}`). |
| Type toggle | `TypeToggle` is unchanged: radio group, descriptions, `onType` → `detail::selectType`. It moved to its own row under the chips (board `type_toggle`, margin-top 8). |
| Crosshair / readout / gestures / chart description | `Readout`, `ChartHold`, the crosshair state, `PriceChart(...)` arguments and `chartDescription` are unchanged. Only the paddings changed. The gesture-exclusion strips are relative to the chart, so the chart now starts 28 dp from the screen edge, outside the default back-gesture zone. No regression (FYI). |
| Key numbers | Same 8 cells, `na` / `missing`, `priceText`, `StockFormat`, `KeyValue` muted look and merge. The "Today" heading is now the `RowGroup` title (`heading()` kept). |
| Held | Same lots · avg, Stop/Target, Value, Today, P/L texts and formats, `ChangeText` colours, muted rule (`offline || row.stale || quote.stale`). **Stop/Target line**: same strings, same `" · "` join, same bodySmall `onSurfaceVariant`, still only when set. Only its padding changed (`end m, bottom s` → `top xs`). |
| Edit (brief Q) | Yes, the button kind changed: HEAD had a **`TextButton`** on the lots line (`HEAD:…:571`). Now it is a **`FilledTonalButton`** on the P/L row (`StockDetailScreen.kt:622`), as on the board (`wave2-stocks.py:82`, `btn("Edit","tonal")`). TalkBack still hears "Edit, button", always enabled, same `onEdit`. The reading order changed: HEAD read heading → lots → **Edit** → levels → Value → Today → P/L; now Edit comes last, after P/L. No description lost. Fine as a look change, and the builder lists it as a deviation. |
| Not held | Same text, `onAdd = actions.onHolding`, `enabled = page.reachable`, icon and label. The "Your holding" title is kept as the `RowGroup` title (HEAD showed the `SectionHeader` above all three branches). |
| Holdings loading / not loaded | Same strings and `SectionHeader` heading, now on `TEXT_INSET` (28 dp). See MINOR-1. |
| News empty / problem / list | Empty → nothing. `news == null` with a problem → same header + failed line (28 dp). The list keeps the same title text (heading), All → `onOpenNews`, `take(NEWS_COUNT)`, meta + 2-line title, and `clickable(role = Button)` → `openLink(item.link)`. Dividers dropped (the board has none). |
| Order / ⋮ / broker (W2-Q3a) | Section order is unchanged: chart, Today, Analysis, PastCalls, holding, news. ⋮ is in `DetailTopBar`, Open in broker is pinned. `AnalysisSection`, `VerdictCard`, `PastCalls` are untouched. |

## 2. `StocksHome.kt`
Only `private` → `internal` on `BlockItem` (`StocksHome.kt:210`). Stocks Home is unchanged.

## 3. Look vs board
- Chart block (W2-Q3): one `Block` + 20 dp padding holds price, readout, chart, chips, toggle and problem line. Text starts
  28 dp from the screen edge (8 gutter + 20). `RowGroup` blocks also start text at 28 dp (8 + 8 + 12), so does `NewsBlock`, and so does
  `TEXT_INSET`. That matches Stocks Home and Settings.
- `StockColors` + arrow/sign: every gain/loss still goes through `ChangeText` / `LabelledChange`. `StockContrastTest` already covers
  `AristotleSurfaces.block`.
- **Not-held row at 64 dp: acceptable.** HEAD drew it at 56 dp only because that row had no vertical padding. The board's `.rw`
  (min 56, padding 8) reaches 56 only because CSS has no 48 dp touch target. `SettingRowLayout` (8 dp padding) plus a 48 dp
  `TextButton` gives 64, the same as any Settings row with a 48 dp trailing control. P22 says "no tap-target shrink". Keep the 48 dp target.
- Board-vs-code gaps the builder lists (order, ⋮, broker row, sample labels, Stop/Target cells, no title on the board's keynums
  block, "News" vs "News about X") are within W2-Q2a/W2-Q3a. One extra: the board draws **Add holding** as tonal too (NIT-1).

## Findings

### MINOR-1: loading and failed states keep the old section-label title, while loaded states use the block title
`StockDetailScreen.kt:176-179` (holdings loading / not loaded) and `:657-660` (news failed) use `SectionHeader`
(12 sp labelMedium) + `QuietLine`. The loaded states use the 22 sp Literata block title (`RowGroup` / `NewsBlock`).

**Why it matters:** when holdings arrive, the "Your holding" heading jumps from a small grey label to the block title and gains a
block surface. News does the same between failed and loaded. Stocks Home, the pattern the build brief points to, solved this exactly:
its loading branches are `RowGroup(rows = listOf { QuietRow(...) }, title = ...)` (`StocksHome.kt:177-180`, `:193-196`).
Text there also sits at 28 dp, so it meets the build brief's "quiet line on the 28 dp inset" too, and `TEXT_INSET` would no longer be needed.

**Fix:** use `RowGroup` + `QuietRow` for both branches, inside `BlockSlot`. Texts and headings stay the same.

### MINOR-2: the source-pin test misses four one-line mutations
`StockDetailBlocksUiTest.kt:246-256`. I ran the test's exact string logic against mutated copies of the source. All four pins stay
green for each of these mutations:
1. `QuietLine(..., TEXT_INSET)` → `QuietLine(...)` (`:178`). `body.contains("TEXT_INSET)")` (`:253`) is also satisfied by the
   `SectionHeader(..., gutter = TEXT_INSET)` on the line above.
2. `BlockSlot`'s `{ BlockItem(content) }` → `{ content() }` (`:272`). The pin (`:254`) checks only `Spacing.blockGap`, not the
   gutter, and no rendered test goes through `BlockSlot`. Every block would touch the screen edge and nothing would fail.
3. `BlockSlot { NewsBlock(...) }` → `NewsBlock(...)` (`:664`). The body slice ends at the `Spacer` before `RelatedNews`, so the news slot is
   never pinned.
4. The news-failed `QuietLine(..., TEXT_INSET)` → default gutter (`:659`). Not pinned.

**Why it matters:** the builder's report says the pins cover "the slots and the 28 dp inset". They don't cover the gutter, the news slot
or either inset. Item 2 is the main structural look of the page.

**Fix:** pin `"BlockItem("` inside the `BlockSlot` slice. Pin each `QuietLine(` line on its own (for example,
`substringAfter("QuietLine(stringResource(if (page.reachable)").substringBefore("\n").contains("TEXT_INSET")`). Slice `RelatedNews`
and pin `BlockSlot { NewsBlock(`. If MINOR-1 is fixed, pin `RowGroup` + `QuietRow` instead.

### NIT-1: Edit became tonal but Add holding stayed a text button
`StockDetailScreen.kt:622` vs `:639`. The board draws both tonal (`wave2-stocks.py:82`, `:123`). Both are the "Your holding" slot's
single action, so they should share one button kind. Either make Add tonal as well (enabled state unchanged), or keep Edit as a
`TextButton` as on HEAD.

### NIT-2: `NotHeldRow` says `twoLine = true` for a one-line row
`StockDetailScreen.kt:636`. The flag has no effect: the builder's own `twoLine → false` mutation stayed green, because the 48 dp Add
target gives 64 dp either way. It also declares the wrong row kind under P22 (one line). Use `twoLine = false` (or the default with
an explicit comment), and drop `leading = null` (that is already the default).

### NIT-3: the news row lost its 2 dp gap between meta and headline
`StockDetailScreen.kt:685-686`. HEAD had `padding(top = Spacing.xxs)` on the title, and the board's `.nws` has `gap:2px`. It disappeared
in the move to `SettingRowLayout`.

### NIT-4: test readability
- `StockDetailBlocksUiTest.kt:144`: `price` holds the candles toggle's bounds, so the assertion message is misleading. Rename it `toggle`.
- `:210`: "the block insets the row" (`Add.left >= 8 px`) can't fail, because Add is right-aligned. Measure the "You don't hold" text's
  left edge, or drop the check.
- Fully qualified `io.github…ChartRange`, `StockFormat`, `RowGroup`, `SettingRowLayout`, `Text` and `hasContentDescription` should be imports.

### NIT-5 (Consider): shared bits now live in a screen file
`BlockItem` is now used by two screens but stays in `StocksHome.kt:210`. `TEXT_INSET` (`StockDetailScreen.kt:701`) is the same
value as the local `inset` in `StocksHome.kt:230`. Consider moving `BlockItem` next to `Block` in `ui/components` and the 28 dp into
`Spacing`. This is optional and fine as a follow-up.

### FYI
- `Row(...) { TypeToggle(...) }` (`:370`) exists only for the top padding. `TypeToggle` has no modifier parameter. Fine.
- No unused imports (checked with a script). The `HorizontalDivider`, `GroupedRows` and `NEWS_ROW_PADDING` removals are clean, no dead code
  is left, and every `SectionHeader` / `ProblemLine` use is still reached.
- No ViewModel, navigation or data change. No new dependency.

## 4. Tests
- 10 tests. The pixel checks (`blockPixelBehind` at left+2 px, mid-height, inside the block padding) are real guards for
  `ChartBlock` / `RowGroup` / `NewsBlock` being a `Block`. The two-column check, the chip click, the Edit / All / Add clicks, Add disabled,
  the gain/loss colours, the news heading, rows ≥ 64 dp and rows touching all guard what they claim. The gain/loss and Add-disabled tests mostly
  guard shared `StockParts` / unchanged code, which is fine.
- The not-held height test compares against a `RowGroup` + two-line `SettingRowLayout` reference. It catches a lost title or a different wrapper,
  but not a `SettingRowLayout` padding change (both sides move). The builder is honest that no one-line height mutation fails.
- The source pins are scoped to their own function (body slice, `BlockSlot` slice). For the gaps, see MINOR-2.
- `StocksHomeBlocksUiTest.kt:297`: `substringBefore("fun BlockItem")` ends at the same place as before (only `internal ` is now
  left at the end of the slice). It guards exactly what it did.

## 5. Scope
No unrelated changes. Gradle gate: the builder reports exit 0. I did not re-run it (the PM is running it now).
