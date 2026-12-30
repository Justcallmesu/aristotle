# W2e2 review: Screener page on wave-2 blocks (fresh context)

Base `5f8d5ee`. The uncommitted diff touches `ui/stocks/ScreenerScreen.kt` and `ui/stocks/ScreenerParts.kt` and adds
`ui/stocks/ScreenerBlocksUiTest.kt` (`tickets.md` ignored). This is a read-only review. I did not run Gradle, so the gate result is
the PM's. I read the builder's mutation log at `scratch/w2e2-mutations.json`: a green baseline and 28 one-line mutations, all RED.
Paths below are under `android/app/src/main/java/io/github/justcallmesu/aristotle/` unless another path is given.

## Verdict: APPROVE-WITH-FINDINGS

There is no BLOCKER and no MAJOR. I compared every branch with `git show HEAD:` and the behaviour is kept. The look follows the
committed W2d–W2e1 pattern: `BlockSlot` + `RowGroup`/`Block`, titles inside blocks, text at 28 dp. Two things should still be fixed
in this ticket because each is a one-line change: the partial-scan block is drawn as a pill (MINOR-1), and the stale notice is off
the 28 dp line (MINOR-2). The other findings are gaps in the tests and the report.

## Behaviour checked against HEAD (all kept)
- **`PageBody` branches** (`ui/stocks/ScreenerScreen.kt:153-178`). Each branch has the same expressions as HEAD, only re-indented:
  - Loading: `stocksErrorText(problem)`, or "Loading" when there is no problem.
  - NotLoaded: unchanged.
  - NoBars: building title + `screener_building_page(count, nextRun ?: "16:20")` + Settings.
  - NoScanYet: `noScanBody`, no button.
  - Empty with the All filter: `noneBody` + Settings. Flags still render below it, followed by the footer, exactly as at HEAD.
  - Nothing for this filter: title + body, no button.
  - Order kept: candidates, then flags with the bearish note last, then the footer under the same condition
    `(body != null && kind == List) || flags.isNotEmpty()` (`:176`).
- **Screen** (`:105-131`), all unchanged:
  - Top bar: subline, gear → `onOpenSettings`, `ScanMenu(state, viewModel::scanNow, icons)`.
  - Partial note, then the offline line *or* the stale notice, then mode + filter. The choices are still hidden for NoBars.
  - `PullToRefreshBox(onRefresh = viewModel::refresh)`, `SnackbarHost`, `ScreenerMessages`.
- **Choices** (`ChoiceBlock` `:371-381`, `ModeChoice`, `FilterRow`). Both modes and all 6 filters keep their labels, `selected`,
  callbacks, `selectableGroup`, `Role.RadioButton` and the check icon.
- **Notices**:
  - `OfflineLine` keeps its merged live region, Retry → `viewModel::retry` and the kept line.
  - `StaleNotice` keeps its words-only live region, countdown and Scan now enabled state. `StaleNoticeSourceTest` still matches the
    source.
- **Rows**: `CandidateRow` is untouched. Its merged description and `Role.Button` are kept, the row click opens `row.code`, muted
  colours are kept and flags still have no score. The clip is `shapes.medium`, the same as the Home rows.
- **Headings**: "Candidates · N" and "Your stocks · bearish · N" are still headings, set by the `RowGroup` title's `heading()` as
  `SectionHeader` did. State titles had no heading at HEAD and still have none.
- **Stocks Home**: `ScreenerHomeSection`, `CandidateRow`, `StateBlock` and `Note` have no diff lines. The page reaches them only
  through existing parameters (`gutter`, `inset`, `modifier`).
- **LazyColumn padding** (`:125`): top `xs` was dropped and bottom went from `l` to `xxl`. This is look only and matches
  `AlertsScreen.kt:58` and `TrackRecordScreen.kt:103`. The first body block now sits one `blockGap` under the choice block.
- **TalkBack grouping**: unchanged. `StateBlock` is a plain `Column` with no merge, so a state's title and body are still two
  stops, as at HEAD. This differs from Track's `EmptyRow`, which merges (see NIT-1).

## Spacing / look (W2-Q2a)
- **Slots**: every element sits in exactly one `BlockSlot`, so there is one 6 dp gap after each and nothing is slotted twice
  (`CandidatesBlock`, `StateBlockSlot`, `NoteBlock`, `Footer`, `ChoiceBlock`, the offline and stale slots). `PageBody`'s
  `Column` only stacks them.
- **28 dp text inset**:
  - `RowGroup` children: 8 slot + 8 group + 12 (`Note`/`StateBlock` `gutter = m`, `CandidateRow` `inset = m`, `TextButton`
    content padding).
  - Choices and the offline line: 8 slot + 20 (`blockPadding`).
  - The one exception is the stale notice (MINOR-2).
- **Titles**: block titles use `blockTitle` and sit inside their blocks. Every state uses one title style (`StateBlock`
  `titleMedium`, the same as Home and Track `EmptyRow`). The top bar is unchanged.

## Findings

**MINOR-1: the partial-scan block is a pill.** Location: `ui/stocks/ScreenerScreen.kt:137-139` (used at `:117`).
- The block's height is 8 (group padding) + 4 + 16 (one `bodySmall` line) + 4 + 8 = **40 dp**. `screener_partial` is always one
  line in both locales.
- `CornerBasedShape.createOutline` scales corner radii down to fit `minDimension`. I confirmed this with javap on foundation
  1.11.4. So the 28 dp `BlockShape` shrinks to 20 dp on a 40 dp block, which is a full stadium.
- design.md:126 (Q174): "Rounded, **no pills**: each radius is below half its control's height".
- Every other one-line block avoids this because its row is a 56 dp `SettingRowLayout` (`QuietBlock`, `ProblemBlock`).
- The tests cannot see it: they check a pixel 2 dp in from the side at the text's centre line, not the corners.
- **Fix**: replace `NoteBlock` with the canonical `QuietBlock(text)` (`AlertsScreen.kt:72`). That deletes a near-duplicate helper,
  gives a 72 dp block, and turns `bodySmall` into `bodyMedium` (look only). If the small caption must stay, wrap the `Note` in
  `SettingRowLayout(twoLine = false)` instead.

**MINOR-2: the stale notice is off the 28 dp line and is not a block.** Location: `ui/stocks/ScreenerScreen.kt:121`, `:319-324`.
- The 16 dp gutter was dropped, but the notice still draws its own `surfaceContainerHighest` `Surface` with `shapes.medium`
  (16 dp corners) directly on the slot.
- Its icon now starts at 8 + 12 = **20 dp**. At HEAD it was at 28 (16 + 12), and every other element on the page is at 28.
- The offline line, which sits in the same place, became a real `Block` (`:119`). The two notices now look different: different
  surface, different radius, different inset.
- Only the source pin covers it (`ScreenerBlocksUiTest.kt:329`). No test renders it.
- **Fix**: either `start = Spacing.blockPadding` on the notice's `Row` (`:324`), or put it in a `Block` the way the offline line
  is. Then add a rendered check like the other blocks have.

**MINOR-3: the board-vs-code list is incomplete.** Location: `docs/redesign-v3/runs/W2e2/build-report.md:20-26`. W2-Q2a asks for
both directions (the W2e1 review flagged the same gap, MINOR-2). Not listed:
- Board `screener_none` (`wave2-stocks.py:172`): the title is `.empty h4`, Literata 500 24/32 (`wave2-style.css:99`), and the body
  is two paragraphs. The code uses `StateBlock` `titleMedium` 16 and one joined string.
- Board chips are Breakout / Pullback / Volume spike and wrap (`.chips` flex-wrap). The code has All, Breakout, Volume, MA, RSI,
  Gap in a horizontally scrolling `LazyRow`.
- Board subline is "· scanned 09:30". The code keeps "80 stocks · scanned 10:45 · next 11:00" and its variants.
- Code-only elements the board does not draw:
  - the Today | Last close segmented choice;
  - the top-bar gear;
  - the partial-scan note, offline line and stale notice;
  - the loading, not-loaded, building, no-scan-yet and nothing-for-this-filter states;
  - the footer's skipped-stocks text and "Change in settings" link.

**MINOR-4: rewritten branches without a guard.** Location: `ScreenerBlocksUiTest.kt:133-141`. `Page()` always passes
`problem = null`. These one-line mutations compile and stay green:
- `ScreenerScreen.kt:155` with the `problem?.let { stocksErrorText(it) } ?:` part dropped. Loading would hide the error text.
- `:176` with `|| flags.isNotEmpty()` dropped. Empty+All with flags would lose its footer. No test renders Empty+All *with* flags,
  which is the state block + flags block + footer combination.
- `:159` args (count / next run). Only the building title is checked.

The behaviour is correct today; I compared each expression with HEAD. **Fix**: add a Loading-with-problem render and an Empty+All
render with flags that checks the flags title and the footer link.

**NIT-1: the build report's TalkBack and housekeeping lines are inaccurate.** Location: `build-report.md:30`, `:50`, `:16`.
- `:30` says the state title and paragraph "are one row … as the Track `EmptyRow` does". That reads as one focus stop. In fact
  `StateBlock` does not merge, so they stay **two** stops, as at HEAD, while Track's `EmptyRow` merges into one. Also, the footer
  has no title.
- `:50`: the mutation file is `scratch/w2e2-mutations.json`, not inside `scratch/w2e2/`.
- `:16` mentions the dropped top padding but not the bottom change from `l` to `xxl`.

**NIT-2: wider visibility than the tests need, and a generic name.** Location: `ui/stocks/ScreenerScreen.kt:386,402,143`.
- The tests render `PageBody`, `ChoiceBlock` and `NoteBlock`, never `ModeChoice` or `FilterRow`. Making those two `internal`
  adds a second `internal fun FilterRow` overload to package `ui.stocks`, beside `TrackRecordScreen.kt:257`. Keep them `private`.
- `internal fun PageBody` is a very generic package-wide name. `ScreenerPageBody` would avoid future collisions.

**NIT-3: one assertion cannot fail.** Location: `ScreenerBlocksUiTest.kt:217`. "the button sits inside the block, not on the
slot" checks the *label text* left edge (≈ 52 dp) against 28. The text would still be past 28 if the button sat on a 16 dp page
gutter outside the block. The pixel check on `:216` is what actually guards this. Check the button node's bounds
(`clickable(settingsLabel)`) instead, or drop the line.

**NIT-4: parameters on shared helpers that no caller uses any more.** Location: `ui/stocks/ScreenerParts.kt:301,310,150-151`.
- After this change, no caller passes `modifier` to `StateBlock` or `Note`, and every caller passes `gutter`, so the
  `listGutter` default is unused.
- `CandidateRow`'s `inset = Spacing.l` default is also unused; Home and the page both pass `Spacing.m`.
- Removing them is a cleanup for later (W2e4 or a suggestion entry). It is not needed here, because the brief allowed changing
  these helpers only through defaults.

**FYI**
- **Choice block padding**: `ChoiceBlock` (`:374-378`) has 8 dp on top and an 8 dp `Spacer` at the bottom. With the 48 dp touch
  boxes around 40 dp segments and 32 dp chips, the visible gaps come to about 12 dp above and 16 dp below. Fine, but slightly
  uneven.
- **No dead code from this change**: `SectionHeaderLine`, `QuietLineOr` and `CandidateList` have no references left, and
  `GroupedRows` is no longer imported in `ScreenerParts.kt`. I found no unused imports in either touched file.
- **No duplicate helpers**:
  - `StateBlockSlot` is not a duplicate of `HoldingLoading`, which is titled with "Your holding" and not slotted.
  - Reusing `StateBlock` instead of Track's `EmptyRow` keeps HEAD's TalkBack, which is the right call for a look-only ticket.
  - `NoteBlock` duplicates `QuietBlock` apart from the row, which is covered in MINOR-1.
- **Test helper**: the dialog-bitmap `drawn(...)` helper is now in its fifth stocks test. A shared testutil is still worth a
  suggestion entry (also noted in W2e1).

## Tests (15)
These are real Robolectric Compose renders:
- the block surface is checked by a drawn pixel 2 dp inside the block's left edge;
- the 28 dp inset by text bounds;
- role, merged description, selection and clicks by semantics.

What they guard:
- They claim `BlockSlot`/`Block` → `Column`, the title moved out, the note dropped, the Settings button dropped, and each
  callback set to `{}` or swapped. The mutation log confirms all of these go RED.
- The Home test pins the 20 dp row inset, the block pixel, the row click and See all.

Source pins:
- Each is scoped to one line with `substringAfter(..).substringBefore("\n")`. The start strings are unique: the
  `ScanMenu(state, ` pin cannot match the `ScanMenu(state:` declaration, and the `PullToRefreshBox(` pin cannot match the import.
  The gear pin is a whole-file `contains`, but the string is unique.
- Covered by the pins: mode, filter, Retry, Scan now, refresh, the body callbacks, and "no `SectionHeader`".

Gaps: MINOR-4 and NIT-3. The new `internal`s on `PageBody`, `ChoiceBlock`, `NoteBlock` and `CandidatesBlock` are fine (W2d2–W2e1
did the same); `ModeChoice` and `FilterRow` are covered in NIT-2.
