# W2e4 review: Holdings and News pages on the block look

Reviewer: fresh context, read-only. Base HEAD `1260fe6`. Diff: `StocksPages.kt` (+120/−95) and the new `StocksPagesBlocksUiTest.kt` (8 tests). `tickets.md` ignored. I did not run Gradle. The PM's gate is the build evidence. No `/*M1xx*/` markers were in the file when I read it.

## Verdict: APPROVE-WITH-FINDINGS

The behaviour matches HEAD in every branch I traced, including TalkBack grouping. The spacing follows the W2d–W2e3 pattern. There are no blockers and no majors. The findings are about test strength and report completeness.

## 1. Behaviour vs HEAD (all kept)

**Holdings** (`StocksPages.kt:99-232`)
- Branches are unchanged: `holdings == null` shows loading if reachable, else not-loaded (:129). Empty shows `stocks_no_holdings_body` (:130). Otherwise summary + rows (:132-135). The texts are the same and only `QuietLine` became `QuietBlock`. Both quiet branches use key `"state"`, which is safe because only one is ever present.
- Summary (:160-186): the order is label, value, P/L after fees with Today beside it, then the fee rule. The muted rule `offline || any stale` and the colours are unchanged. `fees ?: StockFees()` is unchanged.
- "By value" (:190-197): the order is still `holdings.byValue`, and `HoldingRowView` gets the same arguments as before: `muted`, `labelsFor(code)`, `muted || screen?.labelsMuted == true`, `locale` and `viewModel::editHolding` (:134).
- Row (:201-227): code, lots/avg, `LabelLine(max = 1)` and the value/change with muted `offline || row.stale` are all the same.
- **Row TalkBack is unchanged: one stop that reads exactly the description.** HEAD had `clickable(role = Button)` + `semantics(mergeDescendants = true) { contentDescription }` on one Row. Now `SettingRowLayout` puts `semantics(mergeDescendants = true) {}` on the same Row, followed by the caller's `clickable(role = Button).semantics { contentDescription = description }`. These are still semantics modifiers on one layout node, so they form one merged node with the same role, click and description. No child adds a content description: the `ChangeText` arrow and the `SetupLabelBox` arrow are `contentDescription = null`, and `LabelLine`/`Surface` set none. So the merged `ContentDescription` is still `[description]`, and the children's text goes only into the `Text` list, as before. Nothing is read twice.
- FAB only `if (state.reachable)` → `viewModel::addHolding`. `FAB_CLEARANCE` is still the list's bottom padding. Pull-to-refresh, snackbar, `StocksSheets` and the `holdingsVisible` effects are untouched.

**News** (`StocksPages.kt:234-332`)
- Chips (:268-298): `NewsFilter.entries` in order, the same labels, `selected`, the check icon only when selected, `shapes.small`, the `Role.RadioButton` semantics, `selectableGroup()` on the FlowRow, and `onFilter` → `viewModel::setNewsFilter` (:246).
- The failing-sources line shows only when `news != null` and `failing` is non-empty: `news?.let { failing }.orEmpty()` (:246) plus `if (failing.isNotEmpty())` (:288). It is the same condition, text and style as HEAD. Only its padding changed.
- Quiet texts per branch are unchanged (:251-254): a problem shows `stocks_news_failed` + the error text, otherwise loading; for an empty list it is `stocks_news_empty` on All and `none_matched` on any other filter.
- Days: `NewsLists.byDay(items)` order, `dayLabel` (today/yesterday/undated) and key `day-${day.date}` are all as in HEAD (:256). The items keep feed order.
- Row (:314-327): meta, headline as written, and ticker chips with quote and muted `!reachable || stale`. Row click → `openLink(item.link)`, chip → `onOpenStock`.
- **News row TalkBack: equivalent by construction.** HEAD's row `clickable` already merged its descendants. The new row adds an explicit merge on the same node, so it is one stop with the meta and headline. `TickerChip` is an `AssistChip`, which is clickable and therefore its own merge boundary, so each chip stays a separate clickable node in both versions. The test at `StocksPagesBlocksUiTest.kt:216` relies on this already: `onNode(hasClickAction() and hasContentDescription("BBRI"))` would match two nodes and fail if the row had absorbed the chip. The build report lists this as "open" (deviation 2). It can be closed.
- `newsVisible` effect, pull-to-refresh and the `Spacing.l` bottom padding are unchanged.

## 2. Spacing and pills
- Text sits at 28 dp everywhere. Summary and chips: 8 (gutter) + 20 (`blockPadding`). Titles and rows in a `RowGroup`: 8 + 8 + 12.
- Each block has exactly one `BlockSlot`. `QuietBlock`, `HoldingsSummary`, `HoldingsByValue`, `NewsFilterBlock` and `NewsDayBlock` each own theirs, and no caller wraps them again. That gives one 6 dp gap between blocks and nothing slotted twice.
- No pills. Measured against the 28 dp radius:
  - chips block: 8 + 48 (chip touch target) + 8 = 64 dp, and the test asserts ≥ 56;
  - `QuietBlock`: 8 + 56 + 8 = 72 dp;
  - one-row day block: title + 64 dp row + 16 dp padding, more than 100 dp;
  - summary: multi-line.

## 3. Findings

**MINOR-1: the row TalkBack check is weaker than the claim.** `StocksPagesBlocksUiTest.kt:150-153` only substring-checks that the joined description contains the code and the value. The message says "code, lots and value", but lots are not checked. The real invariant is "one stop reading exactly `stocks_holding_description(...)` + spoken labels", and it is not guarded: a child that added a content description (doubled speech) or a dropped `spoken` suffix would pass. Fix: `assertEquals(listOf(string(R.string.stocks_holding_description, "BBCA", StockFormat.number(20), StockFormat.rupiah(19_700_000), <changeWords>)), cd)`. Also render one row with a label so the `". " + labelsSpoken` part is covered.

**MINOR-2: the news row grouping has no test.** `StocksPages.kt:315` is equivalent to HEAD (see §1), but nothing pins it. One render assertion would close it: the merged row node (`hasClickAction() and hasText(headline)`) has `Text == [meta, headline]`, and the chip code is not in it.

**MINOR-3: wiring that could be render-tested is only source-pinned.**
- `selectableGroup` (pin `:246`): `NewsFilterBlock` is already rendered at `:177`, so `SemanticsProperties.SelectableGroup` on the chips' parent can be asserted directly.
- Holding row muted colour when `offline = true` or `stale`, and summary muted when any holding is stale: both are renderable through `HoldingsByValue` and `HoldingsSummary`. Today only the screen's argument is pinned (`:237`), and nothing checks the colour.
- The check icon on the selected chip is not asserted at all. It is optional: the icon has no semantics, so it would need a pixel or child-count check.

The remaining pins genuinely need the ViewModel and are fine as source pins: the quiet branches (`:233-234`, `:242-243`), the summary/rows items, `FAB_CLEARANCE`, FAB `if (state.reachable)` → `addHolding`, `setNewsFilter`/`failing` at the call site, and the day item. Each is scoped to one statement. A missing anchor falls back to the file's first line, so the pin fails rather than passing by accident.

**NIT-1: the test name overclaims.** `StocksPagesBlocksUiTest.kt:159` is named "…and has no divider between rows" but asserts only height and gutter. The no-divider part is covered only by the file-wide pin at `:249`. Rename it or drop the claim.

**NIT-2: the chip pins duplicate render tests.** `StocksPagesBlocksUiTest.kt:245` (chip `onClick`) and `:247-248` (row buttons) are already covered by render tests at `:189-190`, `:150-155` and `:212-215`. They are harmless, but they pin formatting for no extra guard.

**NIT-3: the deviations list is incomplete.** These look-only changes were not listed:
- "By value" and the day labels changed from `SectionHeader` (labelMedium, onSurfaceVariant, 16 dp gutter, heading on a merged Row) to the `RowGroup` title (`AristotleTextStyles.blockTitle`, heading on the Text). The text spoken as a heading is the same.
- Row ripples are now clipped to `shapes.medium`.
- Holding row padding went from 16/12 to 12/8, with a `Spacing.l` gap before the value column.
- The summary moved from a 16 dp to a 28 dp text inset.

**FYI-1: possible duplicate day keys (old risk, unchanged).** `NewsLists.byDay` (`StockLists.kt:41-49`) groups consecutive items only. If the feed is not date-sorted, or has undated items between dated ones, two days get the same key `day-<date>` (or `day-null`) and the LazyColumn throws. HEAD used the same key, so this is not a regression. It may be worth a suggestion.

**FYI-2: one lazy item per day.** Scroll position now anchors to the day, not the item, and a large day composes all its rows at once. The brief allows this.

**FYI-3: an old comment is stale.** The KDoc at `StocksPages.kt:93` still says the summary is "in one line". It was already inaccurate at HEAD.

## 4. Scope and hygiene
- No unrelated changes. Nothing is left from `GroupedRows`, `HorizontalDivider`, `SectionHeader`, `QuietLine`, `lazy.items` or `HOLDING_ROW_HEIGHT`, and the `@OptIn(ExperimentalLayoutApi)` moved with `FlowRow`.
- No duplicated helpers. `Block`, `BlockSlot`, `RowGroup`, `SettingRowLayout` and `QuietBlock` are reused.
- The new `internal` visibilities on `HoldingsSummary`, `HoldingsByValue`, `NewsFilterBlock` and `NewsDayBlock` are each needed, because a test renders each of them.
- The reported deviations themselves are accurate: 64 dp news rows, the failing line inside the chips block, and TalkBack grouping. The TalkBack item can be closed as equivalent; the only incomplete part is the list in NIT-3.
