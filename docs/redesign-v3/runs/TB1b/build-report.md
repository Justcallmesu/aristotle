# TB1b build report — TB1 review fixes

Base: HEAD `dee3ad5` + the uncommitted TB1 diff (kept). Touched only `ChatMarkdown.kt`, `ChatText.kt`, `ChatLayoutTextTest.kt`,
`ChatTableUiTest.kt` and `docs/design.md`. No commits, no adb, no new dependencies. Lines below are in the current tree.

RED runs: the new tests ran against an rsync copy of TB1's `android/` in
`~/.hermes/profiles/pm/cache/scratch/tb1b/red/`, with `../CHANGELOG.md` and `../docs/quotes.json` copied in because the build reads
them. The only change to TB1 code in that copy: `ChatTable` was made `internal` so the mono-block test compiles. RED result: 9 of 11 UI
tests and 2 of 14 layout tests fail. The GREEN run in the tree passes 11/11 and 14/14.

## 1. MAJOR-1: crash on tall tables
- **Change:** `ChatMarkdown.kt:263-316` (`TableGrid`)
  - The separate edge child is gone. The first-column cells draw the hairline themselves with `drawWithContent` (`fixedColumn`,
    `:361-374`).
  - Each row's height is the largest `minIntrinsicHeight` of its cells. Each cell is measured with `Constraints.fixed(width,
    rowHeight)` (`:299-301`), so no constraint ever holds a summed height. The summed height only goes to `layout(...)`, which takes
    a size, not a `Constraints`.
  - No other `Constraints.fixed` takes a summed height.
- **Test:** `ChatTableUiTest` "a table taller than the largest Constraints composes without throwing" (`:119-127`)
  - Setup: 2,500 rows at xxhdpi and font scale 2, inside a `verticalScroll` like the transcript.
  - It asserts the grid is taller than 262,142 px and that the last row is present.
- **RED (TB1):** `IllegalArgumentException: Can't represent a width of 3 and height of 385154 in Constraints`.

## 2. MAJOR-2: widest scrolling column unreadable
- **Change:** `ChatText.kt:280-296` (`ChatTables.columns`)
  - When the table scrolls, each scrolling column is capped at `available − widths[0]` (`beside`, `:292-293`).
  - If the caps alone make the table fit, it fills the width and does not scroll (`:294`). Two columns therefore always fit, with the
    second one wrapping.
  - The KDoc was updated.
- **Tests:**
  - `ChatLayoutTextTest.aTableTooWideScrollsWithItsFirstColumnFixed` (`:111`): expectation updated to `[144,120,216,64,200]`.
  - `ChatLayoutTextTest.everyScrollingColumnFitsBesideTheFixedColumn` (`:124`), using the review's numbers:
    - 320 → Notes 192
    - 328 → 197
    - 380 → 228
    - (400,300)/360 → fits, no scroll
    - a sweep over 280–412 asserts every scrolling column ≤ `available − widths[0]`
  - UI test "the widest scrolling column fits on screen whole beside the fixed column" (`ChatTableUiTest:129-139`): scrolls to the
    end, then checks that Notes starts after the fixed column and ends inside the table. The fixture's Notes cell is now a long note
    (`LONG_NOTE`). The old "Waiting on the keystore" was narrower than 192 dp, so it could not show the bug.
- **RED (TB1):**
  - Layout tests: `[144,120,240,64,200]` and `[128,101,100,89,240]` returned instead of the expected widths.
  - UI test: Notes sits at `80..320`, under the fixed column `0..128`.

## 3. MINOR-1: RTL
- **Change:** `ChatMarkdown.kt:302-314`. Every cell is placed with `placeRelative`. The first column sits at the scroll offset with
  `zIndex = 1f` (`:309`). The edge hairline is drawn at the end side in LTR and the start side in RTL (`:370`).
- **Test:** "in RTL the first column stays at the start edge while the rest scroll" (`:141-158`), under `LocalLayoutDirection` Rtl.
  - Before scrolling, the first column is flush right and Status sits to its left.
  - After scrolling, the header and body first cells keep their x, a later column moves, and the first column is still flush right.
- **RED (TB1):** `the first column starts at the right expected:<320.0> but was:<-154.0>`.

## 4. MINOR-2: tap-through under the fixed column
- **Change:** `ChatMarkdown.kt:361-374`. The first-column cells carry
  `pointerInput { awaitPointerEventScope { while (true) awaitPointerEvent() } }`.
  - Since that cell is the top sibling (zIndex 1), it takes the hit, and cells scrolled under it do not.
  - It consumes nothing, so a link inside the cell still opens. The stop condition (a fix that breaks those links) did not occur.
- **Test:** "a tap on the fixed column does not reach a link under it, and the fixed column's own link opens" (`:160-175`).
  - The link opens while it is in view (`ACTION_VIEW` caught via `shadowOf(activity).nextStartedActivity`).
  - After scrolling by the link column's width, the link lies inside the fixed cell. A tap there opens nothing.
  - A link in the fixed column still opens.
- **RED (TB1):** `the tap stays on the fixed column expected null, but was:<https://example.com/hidden>`.

## 5. MINOR-3: scroll only when needed
- **Change:** `ChatMarkdown.kt:271-274, 289`, using the review's own option: `horizontalScroll(scroll, enabled = scrolls.value)`.
  - `scrolls` = `scroll.maxValue in 1 until Int.MAX_VALUE`. `maxValue` is `Int.MAX_VALUE` until the first measure.
  - A fitting table therefore has no drag, no fling and no `ScrollBy` action.
  - The dead `available == Constraints.Infinity` branch and its comment are gone. `Constraints.Infinity` is left only as the height
    argument of `maxIntrinsicWidth` (`:296`).
- **Test:** "a fitting table fills the width and does not scroll" (`:213-222`) asserts there are no `ScrollBy` nodes.
- **RED (TB1):** `Failed to assert count of nodes` (TB1 had a `ScrollBy` node).

## 6. MINOR-4: TalkBack
- **Change:** `ChatMarkdown.kt:349-354` (`TableCell`)
  - Each cell with text uses `semantics(mergeDescendants = true)`, so `CollectionItemInfo`, `heading()` and the text sit on the one
    focused node.
  - `heading()` is set only on header cells with text; a blank header cell is not a heading.
  - Each cell is a traversal group with `traversalIndex = row * columns + column`, so reading goes row by row whatever the scroll.
  - The grid keeps `CollectionInfo` and `isTraversalGroup` (`:290-293`).
  - No conflict with the custom layout, so the stop condition did not apply.
- **Test:** "each cell is one TalkBack node with its row and column, read row by row" (`:177-199`), on a 3×3 table with a blank
  header cell.
  - Every cell with text carries its row and column; only row 0 is a heading.
  - The blank header is not a heading.
  - Sorting by traversal index gives row-major order.
- **RED (TB1):** `Docs: row, column on the focused node expected:<(1, 0)> but was:<(null, null)>`.

## 7. MINOR-5: missing tests
- "ragged rows fill to the header's columns" (`:201-211`)
  - A short row gets three cells of one height.
  - The extra cell of a long row is dropped.
  - Rows stack without gaps.
- "a fitting table fills the width and does not scroll" (`:213-222`): two columns run edge to edge with no scroll.
- "a table without header cells shows its source in a mono block" (`:224-238`)
  - The GFM parser always gives a table a header cell (checked against the parser's AST in scratch), so the test builds a
    header-less `TABLE` node and calls `ChatTable` directly.
  - For this, `ChatTable` is now `internal` (`ChatMarkdown.kt:237-242`), without `@VisibleForTesting`, matching the codebase. Its KDoc
    states the guard.
- RED is not required for item 7.
  - On TB1, the mono-block test passes.
  - The fitting test fails, through item 5.
  - The ragged test fails because TB1 does not merge cells, so `cell()` returns text bounds instead of cell bounds.

## 8. MINOR-6: docs
- `docs/design.md:377-392` adds a "Tables" entry in §5 Components. It covers:
  - grid on `surfaceContainerLow` / `small`
  - chat text 15/23 and cell padding
  - the `surfaceContainerHighest` header band with W600 and headings
  - row lines as the one exception to "no dividers on Chat", with the reason
  - no column lines
  - 64–240 dp columns, fill when the table fits, the 40 % fixed column with its edge, and the scrolling-column clamp
  - RTL, no tap-through, a single column wraps
- `docs/design.md:503-504`: the §7 "no dividers" rule now names the exception.

## Gate
- Command: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`, waited on with the process tool.
- Result: **exit 0**, `BUILD SUCCESSFUL in 7m 58s`.
- Tests: 253 suites, 2,069 tests, 0 failures, 0 errors, 0 skipped.
- Lint: 0 errors, 71 warnings, none in the touched files.

## Deviations / notes
- **Two existing TB1 tests changed through the shared `cell()` helper.** "rows keep one height…" and "at font scale 1_3…" are
  unchanged in intent. `cell()` now reads the merged cell node, which is the cell box, instead of the text node. On TB1 these two fail
  because TB1 has no merged node, not because of a layout bug. They are not counted as RED evidence.
- **`show()` holds the test clock while the renderer parses.**
  - The first GREEN run failed once with `CalledFromWrongThreadException`.
  - Cause: the markdown renderer parses on `Dispatchers.Default`, and under the deprecated v1 `createComposeRule`
    (`UnconfinedTestDispatcher`) the frame its result requests ran on the parser's thread.
  - Fix: `show()` sets `mainClock.autoAdvance = false` and advances frames on the main thread until the table appears
    (`ChatTableUiTest:67-87`).
  - The same race was possible in TB1's version of this test, which used the same rule and the same wait.
  - Moving to `junit4.v2.createComposeRule` is the cleaner fix, but it was left alone: it would be the codebase's first use and needs a
    migration check.
- **Scope of item 5's literal wording.** The modifier stays in the chain with `enabled = scrolls`, as the review suggested, instead of
  being added conditionally. Adding it conditionally would need the scroll decision before measure.
- Not device-verified (no adb). Still worth a phone check: the drag and overscroll feel on fitting tables, and RTL with a real RTL
  locale.
- Review NITs (first-layout cost, inline code chip vs header band contrast) are not addressed here; they go to `docs/suggestions.md`,
  added by the PM.
