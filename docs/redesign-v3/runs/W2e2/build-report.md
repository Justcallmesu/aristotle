# W2e2 build report — Screener page on the wave-2 block look (look only)

Base HEAD `5f8d5ee`. No commits. No ViewModel, navigation, data, string or `ScreenerSettingsScreen.kt` change. `ScreenerHomeSection` untouched.

## Changes

`ScreenerParts.kt`
- :207 `CandidatesBlock` replaces `CandidateList`: a `BlockSlot` holding one `RowGroup(title = …)`, so "Candidates · N" / "Your stocks · bearish · N" sit inside the block. Rows use `inset = Spacing.m` (text at 28 dp); the bearish note is the last row of the flags block.
- `CandidateRow`, `StateBlock`, `Note`: no change. Home keeps its own `inset`/`gutter` defaults.

`ScreenerScreen.kt`
- :117 partial-scan note → `QuietBlock(...)`, a one-row block on the slot (no `NoteBlock`).
- :119 offline line → `BlockSlot { Block { OfflineLine } }`. :121 stale notice → `StaleNotice` (:303), its own `BlockSlot { Block { Row } }` with icon on the 28 dp line and `Spacing.s` above and below. `OfflineLine` lost its own 16 dp gutter (padding `blockPadding`/`s`). Text, colours, Retry and Scan now unchanged.
- :123 `ChoiceBlock` (:371): mode segmented buttons and filter chips share one block. `ModeChoice` and `FilterRow` stay `private` with `blockPadding` insets. Every option, label, selected state and callback is kept.
- :143 `ScreenerPageBody` (`internal`): every state goes into a block. Loading and not-loaded use `QuietBlock`. `StateBlockSlot` (:184) puts title and paragraph in row 1 and, where there was one, the Settings button in row 2. Footer (:227): scan note and "Change in settings" link are two rows of one block.
- Removed the `SectionHeaderLine` and `QuietLineOr` wrappers (no section header is left outside a block). Removed the top padding on the list.

Test: `ScreenerBlocksUiTest.kt` (new, 15 tests).

## Board vs code (kept as code, not built)
- The board has a "3 setups / LQ45 + IDX80 · 82 stocks" header in the chip block. The code has no such header.
- The board has watchlist-style rows with a sparkline and one setup line. The code keeps two-line candidate rows with label boxes, marks and score. Screener rows carry no sparkline data.
- The board has a full-width tonal "Scan now" with "Only while the market is open. Next scan in 12 min." at the bottom. The code keeps Scan in the top-bar menu plus the footer note.
- The board has no bearish-flags section. The code keeps it, in its own block with its note.
- The board's "Nothing matched" has an inline Scan now. The code keeps the Settings button.
- Board copy and numbers are samples; the code's strings are unchanged.

## Deviations
- Mode choice and filter chips share one block (board :164). Nothing changed in their options or callbacks.
- TalkBack: row merged description and Button role are unchanged. In state blocks the title and the paragraph are still two separate stops, as at HEAD (`StateBlock` was not changed). The Settings button and the footer link are separate rows and separate stops, as before.
- No existing test needed an update.
- `ScreenerPageBody`, `ChoiceBlock`, `StaleNotice` and `CandidatesBlock` are `internal` for the tests (`ModeChoice` and `FilterRow` are `private`; `NoteBlock` is gone).
- Screen-level wiring needs a live ViewModel, so the last test pins source statements, one statement each.

## Tests
`ScreenerBlocksUiTest` covers:
- candidates and flags blocks with the title inside, rows on the 8 dp slot with text at 28 dp, rows ≥ 64 dp touching
- the bearish note as the last row of the flags block
- merged TalkBack description, Button role, score for candidates only
- row tap → `onOpenStock(code)`
- nothing-for-filter block with no button
- building and nothing-matched blocks with a working Settings button
- no-scan-yet, loading and not-loaded blocks
- footer block with a working link
- partial-scan note block
- `ChoiceBlock` with every option, selected state and click
- the Home screener section unchanged
- source pins for the screen wiring

Single-mutation RED proof: scratch copy `~/.hermes/profiles/pm/cache/scratch/w2e2/`, refreshed from the working tree before each mutation. The baseline is green and all 28 one-line mutations go RED (`~/.hermes/profiles/pm/cache/scratch/w2e2-mutations.json`):
- `BlockSlot` → `Column`: CandidatesBlock, StateBlockSlot, NoteBlock, Footer, ChoiceBlock
- `Block` → `Column` (ChoiceBlock)
- the title removed (CandidatesBlock)
- the note dropped from the flags block
- Settings button dropped
- callbacks → `{}`: row tap, SettingsButton, building Settings, footer link, footer Settings, candidates open, mode, filter, Retry, Scan now
- swapped callbacks: flags open → settings, mode handler, ChoiceBlock handlers, body handlers
- `QuietBlock` → `Text` (loading, not loaded)
- partial note, stale notice and offline line moved out of their blocks

The mutation script was killed twice by the harness. It resumed from its results file, with no edits to the tree in between.

## Gate
`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL, exit 0 (8 m). `StaleNoticeSourceTest`, `ScreenerViewModelTest`, `StocksHomeBlocksUiTest`, `LinkManagerTest` and `PcSwitcherTest` all pass.

## Fix round
Items from `fix-brief.md`, no behaviour change (texts, callbacks, TalkBack and colours as before).

1. MINOR-1: the partial-scan note is `QuietBlock(...)` (`ScreenerScreen.kt:117`); `NoteBlock` is deleted. Test `the partial-scan note is a quiet block, not a pill` checks the text at 28 dp and slot height ≥ 56 dp. The old `NoteBlock` is gone, so I could not run the test against it; the source pin and this test go RED when `QuietBlock(` becomes `Text(`.
2. MINOR-2: `StaleNotice` (now `internal`, :~300) is `BlockSlot { Block { Row } }`, like the offline line. The icon starts on the 28 dp line (`Spacing.blockPadding` start) and the text follows at 28 + 18 + 12 dp. Texts, Scan now, countdown and the single `liveRegion` on the words are unchanged. `StaleNoticeSourceTest` pinned the old `Surface(`; it now looks for `internal fun StaleNotice(` and checks the `Row(` header for the live region. Same intent, reason: the `Surface` is gone. Screen pin updated: `StaleNotice(whyLine(screen).orEmpty(), state, onScan = viewModel::scanNow)`.
3. MINOR-4: new tests for Loading with a problem (error text shown, "Loading" not), Empty + All with flags (state block, flags block and footer shown), NoBars arguments (the loading text with count 80 and the 16:20 fallback), and the stale notice render test (block surface behind the text, text at 28 dp + icon, Scan now calls its callback).
4. MINOR-3 + NIT-1: board-vs-code additions, all kept as code:
   - The board's "Nothing matched" is 24 sp Literata in two paragraphs; the code uses `titleMedium` and one string.
   - The board's chips wrap, with a different set; the code scrolls one row with All · Breakout · Volume · MA · RSI · Gap.
   - The board's subline is a sample; the code's `pageSubline` format is unchanged.
   - Code-only: the Today | Last close mode choice, the settings gear, the stale and offline notices, the extra states (building, no scan yet, nothing for this filter, loading, not loaded) and the footer.
   - Bottom padding of the list went from `Spacing.l` to `Spacing.xxl`.
   - TalkBack and mutations-file path are corrected above.
5. NIT-2: `ModeChoice` and `FilterRow` are `private` again (only `ChoiceBlock` renders them). `PageBody` is renamed `ScreenerPageBody` and stays `internal`. NIT-3: the `boundsOf(settingsLabel).left >= px(28)` assertion is replaced by an exact check on the button's own bounds (`== px(28)`), plus the building paragraph text.

Single-mutation RED (scratch `~/.hermes/profiles/pm/cache/scratch/w2e2/`, refreshed from the working tree for each; results `~/.hermes/profiles/pm/cache/scratch/w2e2-fix-mutations.json`). Baseline green; 13 of 13 RED:
- `QuietBlock(` → `Text(` for the partial note → the source pin
- stale notice: `Block` → `Column`, `BlockSlot` → `Column`, icon start `blockPadding` → `m`, Scan now → `{}` → the stale render test
- stale notice: `liveRegion` moved onto the `Row` → `StaleNoticeSourceTest`
- Loading ignores the problem → the Loading-with-problem test
- `|| flags.isNotEmpty()` dropped from the footer condition (:170), and the flags block gated on candidates → the Empty + flags test
- building: count → 0, fallback time `16:20` → `16:30`, Settings → `{}`, button padding `m` → `xs` → the building test

Gate after the fix round: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL, exit 0 (9 m).

## Fix round 2
Items from `fix-brief2.md`. No behaviour change.

1. MINOR-1: the stale-notice `Row` now has `top = Spacing.s, bottom = Spacing.s` (`ScreenerScreen.kt:315`), like `OfflineLine`. A one-line notice is 64 dp, not a stadium. New test `a one-line stale notice is a block taller than 56 dp, not a stadium` renders "Scan failed.", asserts the words are one line and `slot.height - 6 dp > 56 dp`.
2. MINOR-2: `StaleNoticeSourceTest` now asserts that no `liveRegion` sits anywhere from `BlockSlot` to `Icon(` (the `BlockSlot`, `Block(` and `Row(` headers).
3. NIT-1: the partial-note check is `slot.height - px(6) > px(56)`. NIT-2: the stale render test is renamed "words on the 58 dp line" (it does not assert the icon). NIT-3: the Changes section above now lists `QuietBlock`, `ScreenerPageBody`, `ModeChoice`/`FilterRow` private, no `NoteBlock`. NIT-4: imports sorted.

Single-mutation RED (scratch `~/.hermes/profiles/pm/cache/scratch/w2e2/`, refreshed from the working tree; results `~/.hermes/profiles/pm/cache/scratch/w2e2-fix2-mutations.json`). Baseline green; 7 of 7 RED:
- Row vertical padding removed, and top padding only removed → the one-line stale test
- `liveRegion` added on the `Block(` modifier → `StaleNoticeSourceTest`. This also raises the count to 2, so the count assertion fires first. A one-line mutation cannot move the region, so the wrappers assertion has no RED of its own; it is the guard for the move, checked by reading.
- `liveRegion` removed from the words → `StaleNoticeSourceTest`
- `Block` → `Column`, icon start `blockPadding` → `m`, Scan now → `{}` → the stale render test

Gate: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL, exit 0 (8 m 45 s).
