# TB1 build report: readable chat tables (Q-TB1 = A)

Base: HEAD `dee3ad5`, clean tree. Not committed.

## Files changed
- `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatMarkdown.kt`: `ChatTable`, `tableRows`, `TableGrid`, `TableCell`, `TABLE_LINE`. Unused imports removed (`Row`, `width`, `HorizontalDivider`, `Dp`, `findChildOfType`).
- `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatText.kt`: `TableColumns` and `ChatTables` (pure sizing).
- `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/chat/ChatLayoutTextTest.kt`: the table test was replaced by 4 tests.
- `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/chat/ChatTableUiTest.kt`: new, 3 Robolectric tests.

Paths below are relative to `ui/chat/`.

## Per goal item

### 1. Every table is a grid
- `ChatMarkdown.kt:237-249` `ChatTable`: the `asMono(columns)` fallback is gone.
- `ChatMarkdown.kt:251-257` `tableRows`: returns the header's cells, then each body row's cells.
- `MonoBlock` now appears only when the table has no header row or the header has no cells.
- `ChatText.kt:261-310`: `MAX_COLUMNS`, `asMono` and `cellWidth` were removed.
- Rows with fewer cells than the header get empty cells.
- Cells past the header's count are dropped, because the header sets the column count.

### 2. Header band, row lines, shape, column lines
**Header band** (`ChatMarkdown.kt:326`)
- Header cells are filled with `surfaceContainerHighest` and use W600 as today (`:267`).
- Why not `secondaryContainer`: design.md §1 reserves it for "the user's own message bubbles and tonal buttons" (also tags and the avatar). A tan band inside assistant text would read like a user bubble.
- `surfaceContainerHighest` is design.md's code/banner token (§3 and line 184), so it is already part of the assistant-content palette.
- Contrast: design.md §1 gives onSurfaceVariant on this surface 5.6 (light) and 6.8 (dark). Header text is onSurface, which is higher.

**Row lines** (`ChatMarkdown.kt:333-343`)
- A 1 dp `outlineVariant` line is drawn with `drawBehind` at the top of every body row after the first.
- `TABLE_LINE` is defined at `:99`.
- The old `HorizontalDivider` under the header was removed, because design.md §7 rules out dividers on Chat. The header band now marks that boundary instead.

**Outer shape and fill**
- `clip(MaterialTheme.shapes.small)` plus the `surfaceContainerLow` fill, as today (`:278-279`).

**Column lines: none.**
- Columns are sized to their content, and every cell has 12 dp of horizontal padding (`Spacing.m`), so columns are already 24 dp apart.
- The header band and row lines carry the row structure.
- Vertical lines would add a third set of lines in a 15 sp text block without making it easier to read.
- The one vertical line is the fixed column's edge (item 4).

No hex values, shadows or text below 11 sp were added. The table text style is still `chatText` 15/23.

### 3. Column widths from content
`ChatText.kt:273-310` `ChatTables.columns(natural, available, min, max)` is pure and works in pixels:
- Each column's width is its widest cell on one line, padding included, clamped to `CELL_MIN` = 64 dp and `CELL_MAX` = 240 dp (`:274-275`). These are the brief's numbers, unchanged.
- **Fits:** the table fills the width (`fill`, `:296-309`). Spare room goes first to columns that wrap, up to their natural width, so text does not wrap when the table has room. The rest is shared evenly. In this case a column can grow past 240 dp ("the table may fill the width").
- **Single column:** takes the full width, never scrolls, and wraps at the width.
- **Wrapping:** cells past their column width wrap with `maxLines = Int.MAX_VALUE` and `TextOverflow.Clip`. They are measured at the row's height, so they are never cut (`:352`, unchanged call).

**How cells are measured:** one custom `Layout` (`ChatMarkdown.kt:268-313`) asks each cell for its intrinsic sizes:
- `maxIntrinsicWidth` gives the natural one-line width (`:288`).
- `minIntrinsicHeight(columnWidth)` gives the cell's height at its column width (`:295`).
- Cells are then measured once at a fixed width × row height (`:296`).

This differs from the brief's options (see Deviations):
- It measures the real `MarkdownTableBasicText` composable, with inline bold, code and links. A `rememberTextMeasurer` would have to rebuild the renderer's annotated string.
- There is no second composition pass, as `SubcomposeLayout` would need.

**Streaming:** a re-parse re-runs this measurement. Scrolling only re-places cells: `scroll.value` is read in the placement block, not in measure.

**Sizes seen in the UI test** (320 dp wide, Robolectric native graphics, density 1):
- Columns: 128 / 101 / 100 / 89 / 240 px, 658 px in total.
- Scroll range: 338 px.

### 4. Fixed first column, shared scroll, equal row heights
- **Shared scroll:** the whole grid is a single `Layout` inside one `horizontalScroll(scroll)` (`:280`), so the header and body share one scroll state.
- **When it scrolls:** `ChatTables.columns` returns `scrolls = true` when the clamped widths exceed the width.
- **First-column cap:** the first column is capped at `FIXED_SHARE` = 40 % of the width (`ChatText.kt:278, 290`), and longer content wraps. Without the cap, a 240 dp fixed column on a ~328 dp transcript would leave 88 dp for everything that scrolls. If the cap alone makes the table fit, the table does not scroll (`:292`).
- **Pinning:** first-column cells are placed at `x = scroll.value` with `zIndex = 1`, so they stay put on screen while the other cells pass under them (`ChatMarkdown.kt:306`).
- **No show-through:** body cells in the first column paint the table's own `surfaceContainerLow`, and its header cell paints the header band. Nothing shows through underneath (`:324-328`).
- **Edge:** a 1 dp `outlineVariant` hairline is drawn on the fixed column's right edge, only while the table scrolls (`:311`). There is no shadow (design.md: no decorative shadows).
- **Equal row heights:** each row's height is the largest `minIntrinsicHeight` across all of its cells, fixed and scrolling alike. Every cell is measured at that height (`:295-296`). Because both parts are in one layout, they cannot drift apart. This is about 45 lines, not a heavy custom layout, so the brief's stop condition did not apply.

### 5. Inline markdown
Cells still render through `MarkdownTableBasicText(content, cell, style, maxLines, overflow)` (`:352`), the same call as before.

### 6. TalkBack and selection
- **Group:** the grid is a traversal group with `CollectionInfo(rows, columns)` (`:281-285`).
- **Reading order:** each cell is a traversal group with `traversalIndex = row * columns + column` (`:344-349`). Order stays row by row even while scrolled, when a pinned first-column cell sits to the right of the cells under it.
- **Header:** header cells merge their text and carry `heading()`, so TalkBack announces them as headers.
- **Cell position:** every cell has `CollectionItemInfo`. This is new compared with today.
- **Checked in the tree dump:** the Robolectric semantics tree showed `TraversalIndex`, `[Heading]`, `CollectionInfo(rowCount=3, columnCount=5)` and `ScrollBy`.
- **Not checked:** I did not try it with real TalkBack (no device; adb not allowed).
- **Selection:** unchanged. Assistant markdown is not inside a `SelectionContainer` (copying goes through the message-actions sheet), and nothing here adds one.

## Tests
**`ChatLayoutTextTest`** (13 tests, 0 failures in the gate)
- `tableColumnsShareTheWidthWithinBounds` was replaced, because it pinned the equal-share widths (120–240 dp) and `asMono(4)`. Q-TB1 A removes both.
- The 4 new tests:
  - `tableColumnsAreTheirWidestCellWithinBounds`: min/max clamp, and wrapping columns get the room first.
  - `aTableTooWideScrollsWithItsFirstColumnFixed`: on 360 px, `[400,120,300,30,200]` gives `[144,120,240,64,200]` and scrolls. A first column under the cap keeps its width. If capping alone makes it fit, it does not scroll.
  - `aSingleColumnWrapsAtTheWidthAndNeverScrolls`.
  - `aFittingTableFillsTheWidthExactly`.

**`ChatTableUiTest`** (3 tests, 0 failures)
- Setup: Robolectric, `@GraphicsMode(NATIVE)`, pattern from `FloatingBarUiTest` plus `registeredFirst(rule)`. A 5-column table renders in a 320 dp `ChatMarkdown`.
- Test 1 checks:
  - no node has `|` text;
  - after `ScrollBy(150, 0)`, the header's first cell and the body's first cell keep their x;
  - the "Owner" header moves.
- Test 2 checks:
  - the long first cell wraps (more than 1 line);
  - its top and height equal its scrolling neighbour's;
  - its row is taller than a one-line row;
  - each of 10 cells has no visual overflow and no ellipsized line, and its text lies inside its cell box.
- Test 3: the same as test 2 at `fontScale = 1.3`.

## RED evidence
All RED runs were in a scratch copy: `rsync` of `android/` plus `CHANGELOG.md` and `docs/quotes.json`, at `~/.hermes/profiles/pm/cache/scratch/tb1/red/`. The base files came from `git show HEAD:…` into the copy only.

1. **Base code (HEAD `ChatMarkdown.kt`/`ChatText.kt`) with the new UI test: 3 of 3 failed.**
   - Test 1: `Did not expect any node but found '1' node that satisfies: (Text … contains '|' …)`. That node is the mono block.
   - Tests 2 and 3: `its row is taller than a one-line row`. Every cell resolves to the same mono text node.
2. **New code with `ChatTables.columns` mutated to the old equal-share rule: 4 of 13 failed.**
   - The mutation is equal widths within [min, max], with no fixed-column cap.
   - Failing lines in `ChatLayoutTextTest.kt`: 105, 114, 123 and 131 (one per new test).
   - On base code itself, the new unit tests do not compile, because `TableColumns`/`columns` do not exist yet.
3. **New code with two layout mutations: 3 of 3 failed.**
   - The mutations: no pinning (`shift = 0`), and each cell measured at its own height instead of the row's.
   - Test 1: `the header's first cell stays expected:<0.0> but was:<-150.0>`.
   - Test 2: `same height expected:<151.0> but was:<36.0>`.
   - Test 3 (font scale 1.3): `same height expected:<252.0> but was:<42.0>`.

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exited 0, BUILD SUCCESSFUL in 9m 30s.
- Tests: 2060 across 253 suites, 0 failures, 0 errors, 0 skipped.
- Lint report: `android/app/build/reports/lint-results-debug.html`.

## Deviations and notes
- **Measuring:** intrinsic measurement of the cell composables inside one `Layout`, instead of `rememberTextMeasurer`/`SubcomposeLayout`. Item 3 gives the reasons: it measures the real inline-markdown cell with no second composition, and is simpler than either.
- **First-column cap:** the 40 % cap (`FIXED_SHARE`) is not in the brief. It keeps the scrolling part readable on a phone.
- **Fitting tables fill the width:** columns can grow past 240 dp so that text stops wrapping, as the brief's "may fill the width" allows.
- **New semantics:** `CollectionInfo`/`CollectionItemInfo` and per-cell `traversalIndex`. Today has none of these, and they are needed for row-by-row order while scrolled. `heading()` on header cells meets item 6.
- **Streaming:** not checked on a device (no adb).
  - While a table streams, the cursor sits below the block (existing `StreamCursor` rule).
  - Each re-parse re-measures the cells, and a column widens when a longer cell arrives. That is inherent to content-sized columns.
  - Scrolling never re-measures.
  - Robolectric showed no layout loops, but whether a streaming table looks janky needs a phone check.
- **Test-only warning:** `createComposeRule` is deprecated. The existing UI tests use the same pattern.
- **Brief path:** the brief's `ChatMarkdown.kt:222-263` path is under package `io/github/justcallmesu/aristotle`.
