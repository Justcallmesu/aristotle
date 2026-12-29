# TB1b review report: TB1 review fixes (chat tables)

Reviewer: fresh context, read-only. Base HEAD `dee3ad5` + uncommitted TB1+TB1b diff (`ChatMarkdown.kt`, `ChatText.kt`,
`ChatLayoutTextTest.kt`, new `ChatTableUiTest.kt`, `docs/design.md`). I did not run Gradle. Library facts come from bytecode in
`~/.gradle/caches` (compose ui/foundation 1.11.4, markdown-renderer 0.41.0). I read the RED results in
`~/.hermes/profiles/pm/cache/scratch/tb1b/red/…/test-results` (UI 9/11 fail, layout 2/14 fail; the messages match the build report).
Paths: `ChatMarkdown.kt` / `ChatText.kt` = `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/…`.

## Verdict: APPROVE-WITH-FINDINGS

All eight TB1 findings are closed. Each code fix has a test that fails on TB1 code (I checked the RED XML). I found no new
correctness or crash risk. One MINOR is inherited from TB1's pinned-overlay design and is unverified; the rest are NITs. None
blocks the commit.

## 1. TB1 findings: closed?

| TB1 finding | Fix | Test that fails without it (RED message checked) | Status |
|---|---|---|---|
| MAJOR-1 tall-table crash | Edge child removed. The edge is drawn in the first-column cells (`ChatMarkdown.kt:365-373`). Each cell is measured with `Constraints.fixed(width, ownRowHeight)` (`:300-301`). | `ChatTableUiTest.kt:120-127`: "Can't represent a width of 3 and height of 385154" | Closed |
| MAJOR-2 widest column never whole | Scrolling columns capped at `available − fixed` (`ChatText.kt:291-294`) | Layout `:124` sweep plus UI `:130-139` (Notes was at 80..320 under the fixed column at 0..128) | Closed |
| MINOR-1 RTL | `placeRelative` for every cell (`ChatMarkdown.kt:309`); edge side follows the layout direction (`:370`) | UI `:142-158`: "expected 320 but was -154" | Closed |
| MINOR-2 tap-through | Non-consuming sink on first-column cells (`:374`) | UI `:161-175`: hidden URL opened on TB1. The fixed cell's own link still opens. | Closed |
| MINOR-3 always-on scroll, dead branch | `horizontalScroll(enabled = scrolls.value)` (`:273, :289`); Infinity branch deleted | UI `:214-222`: TB1 had a `ScrollBy` node | Closed |
| MINOR-4 TalkBack | Every cell with text merges; blank header cells are not headings (`:349-354`) | UI `:179-199`: "(1, 0) but was (null, null)" | Closed |
| MINOR-5 test gaps | Tests for ragged rows, mono path and fitting table (`:202-238`) | Ragged and fit fail on TB1. Mono is a guard (RED not required). | Closed |
| MINOR-6 docs | `docs/design.md:377-392`, `:503-504` | n/a | Closed (wording NIT-3) |

Arithmetic check: I recomputed the layout expectations by hand from `columns()`: `[128,101,100,89,192]`, `[131,197,197]`,
`[152,228,228]`, `[144,216]`, `[144,120,216,64,200]`. All correct.

Visibility proof for MAJOR-2: for scrolling column i at content x_i with width w_i ≤ A − F, any scroll
s ∈ [x_i + w_i − A, x_i − F] shows it whole. That range is non-empty and lies inside [0, Σw − A]. So the clamp is
sufficient, not just tested at sample widths.

## 2. New risks (brief item 2)

**Sink on first-column cells (`ChatMarkdown.kt:374`).** No breakage found:
- **Hit test.** `InnerNodeCoordinator.hitTestChild` stops at the first hit sibling unless `shouldSharePointerInputWithSiblings`.
  The sink makes the zIndex-1 fixed cell that sibling, which is exactly the intended block.
- **Links in the fixed cell.** They are descendants, so they get the Main pass first. The sink only calls `awaitPointerEvent()` and
  consumes nothing. The UI test proves the fixed cell's own link still opens.
- **Long-press.** `messageActions` (`MessageActions.kt:234-238`, `detectTapGestures(onLongPress)`) sits on an ancestor and sees
  unconsumed events, so it still fires.
- **Transcript scroll and fling.** The LazyColumn's and the table's `scrollable` are ancestors and still see unconsumed drags. Fling
  velocity tracking is unaffected.
- **Selection.** None: chat Markdown is not in a `SelectionContainer`.
- **Cost.** The pointer coroutine starts lazily on the first event, so a 2,500-row table does not hold 2,500 idle coroutines.

**Per-row measurement.** No `Constraints` is built from a summed size anymore:
- Every `measure` uses one column width × one row height.
- The intrinsics take a single width or `Infinity`.
- The summed sizes go only to `layout(w, h)`. Its limit is 16,777,215 px (`MeasureScope.layout` bytecode), about 64× the old
  262,142. At xxhdpi with font scale 2 that is about 100k rows, so not reachable.
- The one remaining ceiling is a single cell taller than 262,142 px (about 25k characters in one cell). TB1's review accepted that.

**`horizontalScroll(enabled = …)` on a fitting table.** With `enabled = false`:
- the `scrollable` drag is off, so there is no drag stealing and no overscroll stretch;
- there is no `ScrollBy` action (tested).

Before the first measure, `maxValue` is `Int.MAX_VALUE`, so the derived state reads false. A scrolling table is therefore not
draggable for one frame, which is harmless. `table.scrolls` (placement shift) and `scrolls` (drag and edge) are two sources for one
fact. They agree because both use the same `BoxWithConstraints` width.

**Merged cells and links under TalkBack.** Reachable, by analysis:
- The renderer emits `LinkAnnotation.Url` (`AnnotatedStringKtxKt` bytecode).
- Compose 1.11 hides the per-link `combinedClickable` boxes from accessibility (`isAccessibilityIgnoredLink`, via
  `LinkTestMarker`) and exposes links as spans in the text.
- Accessibility is built from the unmerged tree (`getAllSemanticsNodesToMap` → `unmergedRootSemanticsNode`). The text node keeps
  its own `info.text` with spans (`getInfoText` reads the unmerged config). The merged cell becomes the focusable node, so
  TalkBack's Links menu collects the spans from its non-focusable child.
- This is the same pattern as any merged row containing linked text. No test covers it, and it is not device-verified. Add it to
  the device check.

## 3. Test hygiene (brief item 3)

**The clock change in `show()` (`ChatTableUiTest.kt:67-87`) is sound and does not hide a production bug.**
- `MarkdownStateImpl` parses with `withContext(Dispatchers.Default)` and publishes through a `MutableStateFlow`.
- The composition collects that flow on the Recomposer's effect context. In production that is `AndroidUiDispatcher` (main), so
  the collector, recomposition and layout always run on main.
- Under the v1 `createComposeRule`, that context is an `UnconfinedTestDispatcher`, which resumes the collector inline on the
  parser's thread. That is the reported `CalledFromWrongThreadException`, a test-environment artifact.
- Holding the clock and stepping frames on the main thread is a correct local workaround. `ApprovalDockUiTest` already uses the same
  `autoAdvance = false` pattern.
- This is the only UI test that renders `ChatMarkdown`, so no other test is exposed to the same race.
- The v2 rule (`junit4.v2`, StandardTestDispatcher) is the cleaner fix later. File it as a suggestion; not required here.

**`ChatTable` made `internal`: acceptable.**
- The codebase has 122 top-level `internal` declarations in `main` and zero `@VisibleForTesting`, so this matches the convention.
- The KDoc states why the mono path exists. The header-less tree is built in the test because GFM always yields a header.

**Two TB1 tests now go through the merged-cell `cell()` helper.**
- They still guard a regression: `Constraints.fixed` → `Constraints(maxHeight = …)` would make cell heights differ.
- Each text is still checked to lie inside its cell box.
- Not counting them as RED evidence is honest.

## 4. design.md vs code (brief item 4)

These match the code:
- tokens: `surfaceContainerLow` / `small` = 12 dp (`Shape.kt:10`), chat text 15/23 (`Type.kt:136`, `table = text`), padding
  12/8 (`Spacing.kt:11-12`);
- header band `surfaceContainerHighest` with W600;
- row lines only above body rows after the first (`row > 1`, `ChatMarkdown.kt:339`);
- no column lines;
- 64–240 dp columns, fill when the table fits, the 40 % fixed column, the edge only while scrolling, the scrolling-column clamp;
- RTL, no tap-through, single column wraps;
- the §7 exception at `design.md:503-504`.

Two small mismatches are listed as NIT-1 and NIT-3.

## Findings

### MINOR-1: TalkBack show-on-screen and keyboard focus can land a cell under the fixed column (inherited from TB1; unverified)
`ChatMarkdown.kt:303-309` (the fixed column is an overlay inside the same scroll viewport).

How it happens:
- The scroll container's viewport is the full width. Compose's `ACTION_SHOW_ON_SCREEN` handler (`scrollOntoScreen` /
  `legacyScrollOntoScreen` via `ScrollBy`, in the delegate bytecode) and focus `bringIntoView` both scroll so the target lies inside
  that viewport. Neither knows that the start-side `F` px are covered.
- Reading row by row, TalkBack goes from the last column of row r, at max scroll, to row r+1. Column 1 of row r+1 is off-screen to
  the start. Bringing it on screen aligns its start edge to the viewport start, which is under the fixed column.

Effect:
- The focus highlight sits on the fixed cell, while the focused text is hidden.
- The same happens with Tab/D-pad focus on a link in a scrolling cell.
- Speech is correct, so blind users are unaffected. Low-vision TalkBack users and keyboard users see the wrong content.

What to do:
- Device-check it with TalkBack on a 5-column table.
- If confirmed, the structural fix is two panes: the fixed column, plus a separate `horizontalScroll` pane whose viewport starts
  after it, sharing row heights. That also removes the need for the tap sink and the `beside` clamp.
- Not a blocker; file it to `docs/suggestions.md` and the W2R checklist.

### NIT-1: `beside` is floored at 1 px, not at the 64 dp minimum
`ChatText.kt:292`. Below a 128 dp table width, scrolling columns go under the 64 dp that `design.md:388` promises. Below about 24 dp
the text width is 0, so text wraps one character per line and rows get very tall. Android's minimum window width (220 dp) keeps
this unreachable today. `coerceAtLeast(min)` costs nothing: a column wider than the room cannot be seen whole anyway, so the
minimum should win.

### NIT-2: the tall-table test takes 20.3 s
`ChatTableUiTest.kt:120-127`. It is the slowest test in the class by about 10× (2,500 rows × 2 cells under Robolectric native
graphics). Rows with a multi-line cell would pass 262,142 px with about a tenth of the rows. This is also a reminder of the
non-lazy grid's first-layout cost, already filed as a TB1 NIT.

### NIT-3: design.md says "each cell is one TalkBack node"
`docs/design.md:382`. Blank cells are not merged and are not focusable (`ChatMarkdown.kt:349`), so the code matches "each cell with
text". The KDoc at `:321` already says it that way.

### NIT-4: the test helper calls the grid node's bounds "viewport"
`ChatTableUiTest.kt:134, 145, 217`. The node carrying `CollectionInfo` has its semantics after `horizontalScroll` in the chain, so
its bounds may be the scrolled content rather than the viewport. The assertions hold only at the positions used (scroll 0, max
scroll, a fitting table). Optional: take the viewport from the `BoxWithConstraints` parent or the root.

## Device check (no adb this run)
- Stretch overscroll on a scrolling table. The fixed column is inside the stretched content, so it will stretch too; confirm this
  looks acceptable.
- No drag or overscroll on a fitting table.
- A real RTL locale.
- TalkBack: row-by-row reading (MINOR-1), headings, and the Links menu on a linked cell.
