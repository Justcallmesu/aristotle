# Suggestions

Review findings that are not needed for what the user asked for. Nothing here is scheduled or counted until the user picks it.
Reported once, at the end of the feature.

| Id | From | Suggestion | Why it may matter |
|---|---|---|---|
| S1 | TB1b review MINOR-1 (`ChatMarkdown.kt:303-309`) | Chat tables: draw the scrolling columns as a separate pane beside the fixed first column instead of sliding under it | TalkBack/keyboard focus can scroll a cell under the fixed column (speech correct, highlight hidden). The split pane would also remove the tap sink and the column clamp |
| S2 | TB1b review NIT-1 (`ChatText.kt:292`) | Floor the scrolling-column clamp at 64 dp (`coerceAtLeast(min)`) instead of 1 px | Unreachable at today's minimum window width |
| S3 | TB1b review NIT-2 (`ChatTableUiTest.kt:120-127`) | Tall-table test with multi-line rows (about a tenth of the rows) | Test takes 20 s today |
| S4 | TB1b review NIT-3 (`docs/design.md:382`) | "each cell with text is one TalkBack node" | Blank cells are not focusable |
| S5 | TB1b review NIT-4 (`ChatTableUiTest.kt:134,145,217`) | Measure the real viewport in the table test helper | Assertions only hold at the scroll positions used |
| S6 | TB1 review nits | First-layout cost of big tables (~2 text layouts per cell); inline code chip lighter than the header band in light theme | Possible hitch when a large table first appears; small contrast mismatch |
| S7 | W2b review NIT-1 (`FloatingSheetSourceTest.kt:64`) | Insets-once pin also catches `navigationBarsPadding()` / `safeDrawingPadding()`; soften "applied twice" message | Guard is narrower than its message |
| S8 | W2b review NIT-2 (`FloatingSheetSourceTest.kt:73`) | Match `dismiss(` instead of any `semantics` | Would block legitimate semantics later |
| S9 | W2b review NIT-4 (`PromptSheet.kt:70`) | Import order | Cosmetic |
| S10 | W2b3 review NIT-1 (`FloatingSheet.kt:35`) | KDoc: the keyboard inset comes from Material's `imePadding()` at the dialog root | Stale comment |
| S11 | W2b3 review NIT-2 (`StockContrastTest.kt:53`, `StocksSheets.kt:391-393`) | Drop `flat` from the contrast test/KDoc or check `onSurfaceVariant` (what flat text really uses, ≥ 6.77 light) | Test checks a colour no text uses |
| S12 | W2b3 review NIT-3 (`StockContrastTest.kt:46`, `FloatingSheetUiTest.kt:41`) | Fix stale comments (detail surfaces; removed TalkBack dismiss) | Stale comments |
| S13 | W2b3 review NIT-4 (`FloatingSheetUiTest.kt:164`) | Control tap at the same scrim point with outside-tap on | Test precision |
| S14 | W2b2 review NIT-2 (`FloatingDialogSourceTest.kt:58`) | Include `StocksSheets.kt` in the "no caller draws its own error colour" check | Guard misses the file that did it before |
| S15 | W2b2 review NIT-3 (`FloatingDialog.kt:72`) | Gap above the buttons 12 dp vs board 10 px | 2 dp |
| S16 | W2b2 review NIT-4 | UI test for a long dialog body scrolling | Only a source pin today |
| S17 | W2b4 review NIT-1 (`MessageActions.kt:52-53`) | Import grouping | Cosmetic |
| S18 | W2b4 review NIT-2 (`FloatingDialogUiTest.kt:248-261`) | Rename the keyboard-inset test as a smoke check (passes on old code too) | Test name overclaims |
| S19 | W2b4 review NIT-3/4 (`AppLockSecure.kt:7`, `FloatingDialog.kt:44`) | KDoc why `staticCompositionLocalOf`; wrap 150-char line | Docs |
| S20 | W2b4 review FYI | DropdownMenu popups: on Android 10–12 a menu still open when the app leaves is not secure in recents (labels only; activity window is) | Small residual of Q-AL1 |
| S21 | W2c3 review NIT-1 (`DialogBarIconsTest.kt:23`) | Class KDoc: only Select text follows the theme | Stale comment |
| S22 | W2c3 review NIT-2 (`SubPageTopBar.kt:31-32`) | Wrapped title: back button top-aligned, vertical padding on the text | Look at large font only |
| S23 | W2c3 review NIT-3 (`SettingsBlocksUiTest.kt:191-203`) | Merged-node test on the real About / saved-address rows; assert a switch row's role | Test precision |
| S24 | W2c3 review FYI | `ic_arrow_back` not auto-mirrored for RTL (pre-existing; app ships en/id only) | Only matters for an RTL language |
| S25 | W2c2 review NIT-2/3 (`SettingsBlocksUiTest.kt:224-230`, `SubPageTopBar.kt:22`) | Three-line title test asserts the ellipsis; KDoc says "cut at 3 lines" | Test precision / stale comment |
| S26 | W2c2 review NIT-4 | Broker "Open" tonal per board (text today); fees block title marked as heading | Look / a11y polish |
| S27 | W2c2 review NIT-5 | Same top padding on every settings page (4 dp on some, 0 on others) | Look polish |
| S28 | W2c2 builder + review | Licences list subline "2.001 · Licence: SIL OFL 1.1" per board (list today omits "Licence:") | Text; user's call |
| S29 | W2c2 review FYI | Clear history has no confirm (before and after); one tap empties the 7-day log | Behaviour; user's call |
| S30 | W2c4 review FYI (`SessionsScreen.kt:533-537`, `:671`) | Sessions search keeps its own copy of the field frame; `FieldFrame` could take a colour parameter | Duplication |
| S31 | W2c4 review2 NIT-1 (`StocksSettings.kt:146`, `:158`) | Invalid fee: TalkBack may read the range sentence twice (help + error); hide the help text from TalkBack while bad. Unconfirmed without a device (W2R) | A11y polish |
| S32 | W2c4 review2 NIT-2/3 (`StocksSettings.kt:119`, `:126-127`, `:145`, `:160`) | Drop the unneeded `@OptIn`; one focus source (`collectIsFocusedAsState`); drop default `modifier = Modifier` | Cleanup |
| S33 | W2c4 review2 NIT-4 (`SettingsPagesBlocksUiTest.kt:167-186`) | Tests: valid field has no semantic error; `isError` red label/help; disabled-but-invalid look (`FeesBlock(online = false)`) | Test precision |
| S34 | W2d review MINOR-5 | Board-only on Stocks Home error state: tonal Retry when prices fail (code has Retry only when offline) and copy "Prices are not coming in" (not in `strings.xml`) | New behaviour + text; user's call |
| S35 | W2d review NITs (`StocksHome.kt:190-202`, `:370-384`) | `HoldingsCard` copies `RowGroup`'s title code (reuse); empty holdings item keeps a 6 dp gap while both are loading; `QuietRow` lives in `StocksHome.kt` but is used by shared `ScreenerParts.kt`; small spacing gaps vs board (watch-row gaps, price column, news card padding) | Duplication / look polish |
| S37 | W2d2 review NIT-5 + review2 FYI | `BlockItem` and `QuietRow` are shared by Stocks Home and Stock detail (and `ScreenerParts.kt`) but live in `StocksHome.kt`; `TEXT_INSET` repeats a local value at `StocksHome.kt:230` → move them to `ui/components`. Also: muted price-head test asserts "not loss" instead of `onSurfaceVariant` (`StockDetailBlocksUiTest.kt:296`); assertion message at `:249` mentions only 64 dp | Structure / test precision |
| S36 | W2d review2 NITs (`StocksHome.kt:342`, `StocksHomeBlocksUiTest.kt:298-299`) | "Your watchlist is empty" is now a heading in the 22 sp block-title style (board draws it so; HEAD: smaller, not a heading) → two heading stops and two stacked titles; list-gap source pin cut at a `// TBA2` comment (match the unique `verticalArrangement = Arrangement.spacedBy(Spacing.blockGap)` instead); no UI test for Home Screener with candidates (3-row cap, 28 dp inset) | Look / test precision |
| S38 | W2d3 review MINOR-1 (`wave2-stocks.py:87,91,124,128,129`, `wave2-style.css:149-150`) | Board-only AI analysis look: verdict as a coloured container (code: large coloured word); Analyze filled, full width, with icon; refresh icon on Analyze again; failed block offers tonal "Analyze again" (code: "Retry now" text button); confidence as a caption (code: chip); running line without spinner | Look/behaviour beyond W2-Q2a; user's call |
| S39 | W2d3 review2 (`StockDetailAnalysisBlocksUiTest.kt:236,320,18-22`, `AnalysisSection.kt:102,128,172,240`, `runs/W2d3/build-report.md:12,22`) | Test names: "Analyze again … off when it is not" covers only reachable (disabled case is at the next test); the live-region test does not assert Retry is inside the region; test import order. Code: dead `modifier` on `AnalysisBody`, unused `ColumnScope` receivers, `result != null` repeats `showCard`, `VerdictCard` comment omits the failure above it. Build report's board-vs-code section stale (gaps listed under Fix round) | Test precision / tidy |
| S40 | W2e1 review NIT-3/4 + FYI (`AlertsScreen.kt:11,70-74`, `TrackRecordScreen.kt:14,48`) | `QuietBlock` used by Alerts and Track record lives in `AlertsScreen.kt` → move beside `QuietRow` (with S37); three unused imports (already unused at HEAD); dialog-drawing test helper now copied in four stocks tests; filter block 8 dp top/bottom padding vs board 20 dp | Structure / look |
| S48 | W2f2 review MINOR + NITs (`PairScreen.kt:59,215,318`, blocks' inner padding) | `BlockSlot` lives in `ui/stocks/StockDetailScreen.kt` but pairing now uses it → move to `ui/components` beside `Block`; the compare step's "no step buttons" is decided twice (`:215` and `StepArea` `:318`) → one place; pair blocks pad 16 dp top/bottom vs 20 dp block padding | Structure / look |
| S47 | W2f2 build (`PairScreen.kt` pair title) | Mark the "Pair with your PC" title as a TalkBack heading like the state-page titles (HEAD has none; the worker added one, removed under W2-Q2a) | Accessibility; user's call |
| S46 | W2f1 review MINOR-2 + NIT (`StatePagesBlocksUiTest.kt:93`, `:160`, `:165`) | Title font-family assertion compares against `pcName`'s own family (any Literata style passes; the size and line-height assertions do catch a swap); inline fully qualified names where imports would do | Tests |
| S45 | W2e5 review NIT-4 (`ScreenerSettingsScreen.kt:374-393`, `:488`) | `SettingsOfflineNotice` is a near-copy of `ScreenerScreen.kt` `StaleNotice` with its own `NOTICE_ICON` constant → one shared notice block (icon, words with live region, action) | Structure |
| S44 | W2e4 review FYI (`StocksPages.kt` News day items, `StockLists.kt:41-49`) | Lazy key `day-${date}` repeats if the feed is not sorted by date (pre-existing, same at HEAD); a repeated LazyColumn key crashes the page → group by date after sorting, or key by date + index | Robustness |
| S42 | W2e3 review NIT-2/NIT-3 (`BriefScreen.kt:284,306,312`) | Brief point rows are 64 dp even for one line without cites; footer meta line + disclaimer each take a 56 dp row (~184 dp footer) → tighten when the brief is next touched | Look |
| S43 | W2e3 build gate (`PcStatusPollerTest.kt:79-88`) | `nothingIsReadUntilBothHold` failed once (`expected:<0> but was:<1>`) on an unchanged rerun: visible=false and online set with only 100 ms waits, the poller can still see visible → make the test wait on the poller state, not on time | Test flake |
| S41 | W2e2 review NIT-4 (`ScreenerParts.kt:150-151,301,310`) | `modifier` params and `gutter`/`inset` defaults on shared `CandidateRow`/`StateBlock`/`Note` no longer used by any caller → trim when the Home screener is next touched | Tidy |
