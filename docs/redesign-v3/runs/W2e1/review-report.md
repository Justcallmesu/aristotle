# W2e1 review: Alerts + AI track record on wave-2 blocks (fresh context)

Base `f3b5414`, uncommitted diff: `ui/stocks/AlertsScreen.kt`, `ui/stocks/TrackRecordScreen.kt`, new
`ui/stocks/AlertsTrackBlocksUiTest.kt` (`tickets.md` ignored). Read-only review. Gradle not run; the gate result is the PM's.

## Verdict: APPROVE-WITH-FINDINGS

No BLOCKER and no MAJOR. Behaviour matches `git show HEAD:` in every branch I traced. The look follows the W2d2/W2d3 pattern
(`BlockSlot` + `RowGroup` + `SettingRowLayout`/`QuietRow`, title inside the block). The findings are gaps in test guards and in the
report, plus small nits.

## Behaviour checked against HEAD (all kept)
- **Alerts** (`AlertsScreen.kt:58-64`): the problem line still comes before the empty line or the list, and both show when both
  exist. The empty text is still `stocks_alerts_empty` when reachable and `stocks_not_loaded` when not. Row content and order are the
  same: title (bodyLarge, weight 1) + time on the right, the text only when not blank, then the notes "data as of · silent" joined by
  " · " in tabular bodySmall (`:84-98`). The row click is still `onOpen(StockOpen.of(alert))`. It is still one merged node with
  `Role.Button`: `SettingRowLayout` merges descendants and the row adds `clickable(role = Button)` (`SettingsScreen.kt:468-475`).
  `AlertsHomeRow` is untouched.
- **Track record**: the `when` branches (`TrackRecordScreen.kt:105-122`) are 1:1 with HEAD. Loading → quiet line. Offline and
  Failed → text + Retry calling `viewModel::retry`. NoHistory and OnlyPending → title/body (the plural keeps its argument) + How
  calling `showSheet(true)`. Content keeps the order filters, pending (only if > 0), no-match or section, footer (`:129-140`).
  `noMatch = records.isEmpty()` (`TrackRecordViewModel.kt:83`), so `VerdictsBlock` never gets an empty list. That matters because
  `RowGroup` returns early on empty rows, which would also drop the title. Subline, top bar, info icon → sheet, `ScoringSheet`,
  `FilterMenu`/`MenuChoice` (labels, All + options, check on the selected one, `open = false` before `onPick`),
  `VerdictRecordCard` content, `Average` ink rule and `barColor` tones are all unchanged. `FilterRow`'s callbacks are wired
  correctly: `clearFilters`/`setModel`/`setTrigger`/`setConfidence` (`:131`), and no-match Clear all is `clearFilters` (`:135`).
- **TalkBack**: How, Retry and Clear filters are still `TextButton`s, so they keep the Button role (the tests check How and Retry).
  "By verdict · N" is still a heading: the `RowGroup` title sets `heading()`, as `SectionHeader` did.

## Spacing / look (W2-Q2a)
- One `blockGap` (6 dp) after every block. Nothing is slotted twice: NoHistory/OnlyPending stack two slots in a plain `Column`, and
  `FilterRow` is one slot around one `Block`. No top padding, the same as the stock detail page and the board's `.w-sc`. Subline
  and top bar are unchanged.
- Text at 28 dp everywhere: 8 slot + 8 `RowGroup` + 12 row (`SettingRowLayout`, `VerdictRecordCard` `padding(Spacing.m)`,
  `TextButton` content padding). Chips at 8 + 20 = 28, the same as the board's plain `blk`. The alert row's padding is 12 dp
  horizontal and 8 + 4 = 12 dp vertical, matching board `alerts` :134. The rows are at least 64 dp (P22, two-line).
- The one block title ("By verdict · N") uses `blockTitle`, like every other block. It exists only in Content, as before; adding it
  to the other states would add text, which W2-Q2a forbids. Buttons as bare `RowGroup` rows (`ProblemBlock`, `NoMatchBlock`,
  footer) follow the committed `AnalysisSection.kt:191`.

## Findings

**MINOR-1: some screen wiring has no test guard.** Location: `AlertsTrackBlocksUiTest.kt:295-311` against
`TrackRecordScreen.kt:108,112,118,131`. The component tests cover each callback inside `FilterRow`, `HowBlock` and `ProblemBlock`.
The source pin, however, checks only `clearFilters` and `setConfidence` on the `FilterRow(...)` line, plus Offline's retry. These
one-line mutations compile and stay green:
- `onModel = viewModel::setTrigger`, or `onTrigger = {}` (all three callbacks share the type `(String?) -> Unit`, so swaps compile);
- `HowBlock(onClick = {})` in NoHistory or OnlyPending;
- Failed's `onRetry = {}`.

The brief asks directly whether `FilterRow`'s callbacks kept every wiring. The code does, but only half of it is pinned. Fix: add
`onModel = viewModel::setModel` and `onTrigger = viewModel::setTrigger` to the pin, and pin the two `HowBlock(onClick = { viewModel.showSheet(true) })`
statements and the Failed retry.

**MINOR-2: the board-vs-code list is incomplete.** Location: `build-report.md:25-29`. Not listed:
- Board `alerts_empty` (`wave2-stocks.py:142-143`): a display title "No alerts yet." (`.empty h4`, Literata 24) plus a body text.
  The code has one muted `QuietRow`, "No alerts yet.", and no body. Keeping the code is correct, since adding the body is new text,
  but the gap should be recorded.
- Board `record` puts "38 verdicts scored" in the top bar's sub. The code keeps it as `TrackSubline` in the body.
- Code-only elements the board does not draw: the footer note, the pending block, the no-match, problem and empty states, and the
  info icon.

W2-Q2a asks for the gap to be listed in both directions.

**NIT-1: two TalkBack stops became one.** Location: `TrackRecordScreen.kt:179-183`. `EmptyRow` now sits in `SettingRowLayout`,
which merges descendants. The empty, first-record and no-match title + body are now read as one focus stop instead of two. The
text is the same and this arguably reads better, but the report's "no TalkBack text changed" should mention it as a deviation. The
footer and pending rows also merge now; each is a single text, so nothing changes there.

**NIT-2: one assertion can never fail.** Location: `AlertsTrackBlocksUiTest.kt:210`. It checks that `"By verdict · 0"` is absent
under `EmptyBlock`, which cannot render that string. It does not guard anything. Drop it, or rename the test.

**NIT-3: `QuietBlock` sits in the wrong file.** Location: `AlertsScreen.kt:70-74`. It is defined in AlertsScreen.kt but also used
by `TrackRecordScreen.kt:106`. It would sit better next to `QuietRow` (`StocksHome.kt:216`) or `BlockSlot`. It is not a duplicate:
`HoldingLoading` (`StockDetailScreen.kt:649`) is titled and has no slot, and every other quiet `RowGroup` in the codebase has a
title.

**NIT-4: unused imports in the touched files.** Location: `AlertsScreen.kt:11` (`size`), `TrackRecordScreen.kt:14` (`heightIn`)
and `:48` (`semantics`). They were already unused at HEAD. The change removed the imports it made unused but left these three.

**NIT-5: one wrong line reference in the build report.** Location: `build-report.md:15`. The loading line is
`TrackRecordScreen.kt:106`, not ":135 area".

**FYI**
- The `drawn(...)` dialog-bitmap helper is now in its fourth stocks test (`StocksHomeBlocksUiTest`, `StockDetailBlocksUiTest`,
  `StockDetailAnalysisBlocksUiTest`, this one). A shared testutil would be worth a suggestion entry; this is not for this ticket.
- The filter block has 8 dp vertical padding, against the board's 20. With the chip's 48 dp touch target the visible gap is about
  16 dp. Fine.
- Dead code: none from this change. `GroupedRows`, `QuietLine` and `SectionHeader` imports are gone, and the old padded `Column`s
  and the tonal `Surface` were removed. Nothing else changed.

## Tests (14)
They are real Compose renders under Robolectric. The block surface is checked by a drawn pixel 2 dp inside the block, text left
edges by bounds, and roles, clicks and selected state by semantics. They catch these mutations:
- a `BlockSlot` changed to `Column` (the 28 dp check fails because the `RowGroup` `Block` moves to x = 0);
- a `RowGroup` or `Block` changed to `Column` (pixel);
- the title removed or moved out;
- any callback inside a component changed to `{}`.

Source pins are scoped to one line each with `substringAfter(..).substringBefore("\n")`. The new `internal` visibilities are fine:
only the composables the tests render, as in W2d2/W2d3. The gaps are MINOR-1 and NIT-2. `TrackSublineFitTest` and
`FloatingSheetSourceTest` still hold for this source.
