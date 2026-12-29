# TB1 review report: chat tables as a real grid (Q-TB1 = A)

Reviewer: fresh context, read-only. Base HEAD `dee3ad5` + uncommitted TB1 diff (`ChatMarkdown.kt`, `ChatText.kt`,
`ChatLayoutTextTest.kt`, new `ChatTableUiTest.kt`). I did not run Gradle. Library facts come from bytecode in `~/.gradle/caches`
(markdown-renderer 0.41.0, compose ui-unit 1.11.4).
Paths: `ChatMarkdown.kt` / `ChatText.kt` = `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/…`.

## Verdict: CHANGES-REQUIRED (two small, targeted fixes)

The change is a clear step up from the 4+ column mono block. The sizing core is clean and pure, the single-`Layout` row alignment is
correct, and the RED evidence is real. Two MAJOR findings need fixing before commit; both are a few lines each:
1. A new crash path on tall tables.
2. On a phone, the widest (most text-heavy) column is never fully visible beside the fixed column, which defeats "readable".

The rest are MINOR or NIT and can be fixed now or filed.

## Findings

### MAJOR-1: tables taller than 262,142 px crash the app
`ChatMarkdown.kt:298` (edge measured for every table, scrolling or not), `:275`.
- The edge `Box` is measured with `Constraints.fixed(TABLE_LINE.roundToPx(), height)`, where `height` is the **whole table's** height.
- Compose 1.11.4 packs `Constraints` with an 18-bit focus dimension: `MaxAllowedForMaxNonFocusBits = 262142`, from
  `javap ConstraintsKt`. A larger value hits `throwInvalidConstraintsSizeException` (IllegalArgumentException).
- At density 2.75, a one-line row is 39 dp ≈ 107 px, so about 2,450 rows crash. With 3-line wrapped rows at font scale 2.0 it is
  about 600 rows.
- The input is untrusted model output, and the message stays in history: when it is the last message, the chat crashes each time it
  is opened.
- The old `Column`/`Row` table had no fixed-height measure and could not crash this way.
- Fix: drop the edge child. Draw the hairline in the first-column cells' `drawBehind` while the table scrolls (pass `scrolls`/the
  edge flag down), or use `drawWithContent` on the grid. Then `Constraints.fixed` is only ever used per row.
- Optional extra guard: rows are already measured per row (`:296`), so a single giant cell is the only remaining limit, which is
  acceptable.

### MAJOR-2: a column wider than "viewport − fixed column" can never be read whole
`ChatText.kt:290-293`, used at `ChatMarkdown.kt:293`.
- When the table scrolls, only the first column is capped (40 %). The scrolling columns keep `CELL_MAX` = 240 dp, but the visible
  scrolling area is `available − widths[0]`.
- On a ~328 dp transcript with a capped first column, that area is 197 dp. On ~380 dp it is 228 dp.
- The test fixture shows it (320 px, first column 128): Notes = 240 px, visible area 192 px.
  - At max scroll, its first 48 px sit under the pinned column.
  - At any scroll where its start is clear of the pinned column (s ≤ 290), its last 48 px are past the viewport.
- So every wrapped line of the widest column has to be read in two scroll positions. In LLM tables that is typically the
  "Notes/Description" column, the one users most want to read.
- The brief's "is the last column reachable" holds only in the weak sense: each pixel is visible at some scroll, but never the whole
  column.
- Fix (pure, unit-testable): in the scroll branch, clamp the scrolling columns to `min(max, available − widths[0])` (they wrap
  more). Add:
  - a `ChatLayoutTextTest` case: every scrolling width ≤ `available − widths[0]`;
  - optionally, a UI assertion that at some scroll the widest column lies fully right of the pinned edge and inside the viewport.

### MINOR-1: RTL breaks the pinned column and the column order
`ChatMarkdown.kt:306, 311`.
- The manifest has `supportsRtl="true"`, and the old `Row`/`Column` mirrored under RTL.
- The new layout uses `place(...)`, which does not mirror. Meanwhile `horizontalScroll`'s `ScrollingLayoutNode` uses
  `placeRelativeWithLayer`, so in RTL scroll 0 shows the right end of the content.
- Result on an RTL device locale:
  - columns run left-to-right;
  - column 0 is off-screen at scroll 0;
  - the "fixed" column drifts while scrolling.
- Fix: use `placeRelative` for the cells and the edge, with the same `shift` math. Mirroring then pins column 0 at the RTL start
  edge for free.

### MINOR-2: taps on the fixed column can open a hidden link underneath
`ChatMarkdown.kt:306`, `TableCell` `:331-333`.
- Compose hit-testing walks siblings in reverse z-order. It continues to lower siblings when the top one has no pointer-input hit.
  First-column cells (zIndex 1) only have pointer input on their own link ranges.
- So a tap on plain text or padding in the pinned column falls through to the scrolled-under cell, and opens its link if one sits
  there (web links only, via `ChatLinks`).
- Fix: give first-column cells a non-consuming pointer sink, e.g. `pointerInput(Unit) { awaitPointerEventScope { while (true)
  awaitPointerEvent() } }`, so the hit stops there.
- Not device-verified.

### MINOR-3: `horizontalScroll` is now always on, and the infinite-width branch is dead and its comment is wrong
`ChatMarkdown.kt:280, 291-292`.
- The old code added the scroll only when the table scrolled. Now fitting tables carry a scrollable too:
  - Likely effects (Compose's `scrollable` starts a drag past slop regardless of range, and `horizontalScroll` uses the local
    overscroll factory): a stretch overscroll when swiped sideways, and mostly-horizontal drags taken from the transcript's vertical
    scroll.
  - This needs a phone check.
- `ScrollingLayoutNode` calls `checkScrollableContainerConstraints`, which throws on an infinite max width. So the
  `available == Constraints.Infinity` branch can never run, and its comment ("then the table is as wide as its columns") is false:
  that caller would crash.
- Fix: `horizontalScroll(scroll, enabled = scroll.maxValue > 0)` (or keep it conditional). Delete the dead branch, or make the scroll
  conditional so the branch becomes true.

### MINOR-4: TalkBack claims are only partly backed, and untested
`ChatMarkdown.kt:344-349`.
- Header cells merge, so they get `heading()` and `CollectionItemInfo` on the focused node. Good.
- Body cells do not merge: TalkBack focuses the inner text node, while `CollectionItemInfo` sits on the non-focusable parent `Box`.
  "Row n, column m" may not be announced for body cells; the report's "every cell has CollectionItemInfo" overstates the effect.
- Consider `mergeDescendants = true` for all cells, after checking that links inside a merged cell stay actionable.
- An empty header cell (`| | Q1 |` is common) becomes a focusable merged node announced only as "Heading". Skip `heading()` when
  the cell text is blank.
- Order: the cells form one traversal group with `traversalIndex = row*columns+column`, which is correct and needed while scrolled.
  No regression versus before.
- No test asserts the heading, traversal order or collection info (only a manual tree dump). A mutation that removes `heading()` or
  `traversalIndex` passes every test. Add one semantics assertion test.
- Real TalkBack: still unverified, as the report says.

### MINOR-5: test gaps on structure paths
`ChatMarkdown.kt:251-256, 272`, `ChatTableUiTest.kt`.
- Not covered:
  - ragged rows: fewer cells padded with `getOrNull`, extra cells dropped;
  - the remaining `MonoBlock` path;
  - a fitting table in the UI (`fill` is unit-tested only).
- A regression from `cells.getOrNull(column)` to `cells[column]` would crash on ragged input with all tests green.
- Add one UI fixture with a short row and a long row.

### MINOR-6: design.md does not record the table
`docs/design.md:486`.
- design.md has no table entry at all.
- §7 says "No dividers on Chat". The row lines are a user-decided exception (Q-TB1). The tokens, the 64/240 dp bounds, the 40 % cap
  and the fill-past-max rule are not documented.
- This is the PM's doc follow-up, not a code change.

### NIT
- `ChatMarkdown.kt:288, 295-296`, first-measure cost: each cell costs one desired-width pass plus two `StaticLayout`s, since the
  intrinsic-height cache and the measure cache are separate in `MultiParagraphLayoutCache`.
  - The old ≤ 3-column table did one layout per cell; a 4+ column table used to be one `Text`.
  - Example: 50×6 = 300 cells ≈ 600 layouts when the item first composes. That may hitch on a mid phone; it was not measured.
  - Streaming re-measures are cheap: unchanged cells hit the text caches, and scrolling only re-places (`scroll.value` is read in
    placement only). Acceptable; worth a device look with a large table.
- `ChatMarkdown.kt:333`: inline code chips (`surfaceContainerHigh`) on the `surfaceContainerHighest` header band are a lighter chip on
  a darker band in light theme. Readable (text is `onSurface`), just inverted versus body cells.
- `ChatMarkdown.kt:311`: the pinned column could be moved with `graphicsLayer { translationX = … }` to skip the placement pass per
  scroll frame. Optional; the current cost is O(cells) placement with no measure.

## Brief checks

1. **Q-TB1 delivered:** yes, with MAJOR-2 aside.
   - Every table with a header is a grid; the mono fallback stays only for header-less parses.
   - Header band and row lines are present; no ellipsis (`maxLines = MAX`, measured at row height).
   - The first column is pinned.
   - Inline markdown uses the same `MarkdownTableBasicText` call. That function builds `BasicText` (no SubcomposeLayout), so
     intrinsics are safe. Checked via `javap` of `MarkdownTableKt`/`TextWrapperKt`.
2. **Layout:**
   - Intrinsics are right for wrapping text: `maxIntrinsicWidth` = one-line natural width; `minIntrinsicHeight(w)` = height at that
     width (min = max for text).
   - 0 columns is unreachable (mono path); ragged rows are safe; empty cells get padding height; long tokens break (no overflow).
   - Huge heights: MAJOR-1. Unbounded width: MINOR-3.
   - The scroll placement is correct in LTR at both ends: pinned cells paint opaque fills; the edge has zIndex 2. Last column: MAJOR-2.
3. **TalkBack/selection:** order is correct and better than before; heading present; MINOR-4.
   - Selection is unchanged: `ChatMarkdown` is not inside a `SelectionContainer` (`ChatItems.kt:119`, `WhatsNewScreen.kt:55`).
4. **Deviations:** none needs to go back to the user.
   - Intrinsic sizing: accept. Simpler than SubcomposeLayout and measures the real cell.
   - 40 % cap: accept, but it is not enough by itself (MAJOR-2).
   - Fill past 240 dp when fitting: accept; the brief allows it, and assistant prose is full-width anyway.
   - `surfaceContainerHighest` header: accept. `secondaryContainer` is the user-bubble role (design.md:46), and onSurface on Highest is
     12.1/10.1 (design.md:70); links are ink, so the tertiary trap (design.md:80) does not apply.
   - Removing the header divider: correct under §7.
5. **Tests:** they guard the main claims, and the RED evidence (3/3 UI, 4/13 unit, 3/3 layout mutations) shows they bite.
   - The `ChatLayoutTextTest` replacement is stronger than what it removed (`cellWidth`/`asMono` no longer exist). I checked the
     expected values by hand: `[87,403]`, `[144,120,240,64,200]`, `[200,100]` are all correct.
   - Gaps: MINOR-4 (semantics) and MINOR-5 (ragged rows/mono/fit).
