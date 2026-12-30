# W2e5 — Screener settings page onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `49583c6`. Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(**W2-Q2a** look only, both directions: nothing added or removed), `docs/design/v3-redesign/wave2-notes.md`. Not drawn on the board:
apply the block-and-rows pattern of the drawn stocks pages.
Code: `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/ScreenerSettingsScreen.kt` — screen :79-147 (offline notice
:99, quiet line :101-104, section headers :106/:108/:118/:130, liquidity card :109-117, scan card :119-128, universe :131, Defaults/Save
bar :133-141), `SetupCards` :150 (`GroupedRows`), `GapChip` :200, `NumberStepper` :220, local `Card` :285, `CardNote` :292,
`UniverseCard` :298 (expired banner :304-311), `OfflineNotice` :330. `UniverseSheetView` :349+ is a sheet (done in W2b): **out of scope**.
**Pattern = W2d–W2e4 as committed**: `StocksPages.kt` (W2e4 summary block, `NewsFilterBlock`, day blocks), `ScreenerScreen.kt`
(choice block, `StaleNotice` = `BlockSlot { Block { Row } }` with vertical padding and live region on the words, `OfflineLine`),
`BriefScreen.kt` footer, `StocksSettings.kt` `FeesBlock` (title + fields + buttons inside one `Block`, done in W2c2),
`AlertsScreen.kt` `QuietBlock`, `settings/SettingsScreen.kt` `RowGroup`/`SettingRowLayout`; tests `StocksPagesBlocksUiTest.kt`,
`ScreenerBlocksUiTest.kt`. Reuse `Block`/`BlockSlot`/`RowGroup`/`QuietBlock`; no second block or row component (the local `Card` goes
away, replaced by the shared ones); titles inside blocks, one size in every state (`blockTitle`); text at 28 dp; nothing
double-slotted; **no pills** (a 28 dp-corner block shorter than 56 dp is a stadium). Load `antislop-code`, `antislop-ui`,
`antislop-layoutmobile`.

## Scope
- "Setups": one titled block; each setup a row (title, description, Switch) with its fields under it when on (steppers, the MA fixed
  text, the Gap stepper + Up/Down chips), as in the block row pattern.
- "Liquidity" and "Scan": each a titled block with its stepper and note inside (the scan "unknown" note when `baseEvery == null`).
- "Universe": a titled block with count, source/period, Edit list, the file-error note, and the expired banner (keep it an
  `errorContainer` banner inside the block); universe loading / not loaded → `QuietBlock` (title still shown or not exactly as now:
  today the header shows above the quiet line — keep that).
- Loading / problem / not loaded for the draft → `QuietBlock`.
- Offline notice: on the slot in a block like W2e2 `StaleNotice` (icon, words, Retry; polite live region on the words only, as W2e2).
- The bottom Defaults/Save bar, top bar, snackbar, BackHandler/leave (discard draft), and the universe sheet stay unchanged.

## Invariants (W2-Q2a)
Every text and order; Switch checked/enabled/contentDescription (title) and `setSetupOn`; fields shown only when the setup is on;
steppers (label, value, keyboard type, Rp prefix / unit suffix only when wide, −/+ enabled by `canStep`, their content descriptions,
error state + supporting text, `editField`/`stepField`); Gap chips (`setGap` with the other side kept, check icon, enabled);
liquidity note with the "under" plural only when known; Edit list enabled = reachable → `openUniverse`; Defaults enabled = editable →
`defaults`; Save enabled = editable && canSave → `save`, "Saving" label; offline Retry → `retry`; `settingsVisible` effect; Back
discards the draft. No ViewModel, navigation, string or data change. Existing tests keep passing (find them: `grep -rln
ScreenerSettings android/app/src/test`); a test that pins the old look is updated with the reason in the report.

## Tests and verify
- New `ScreenerSettingsBlocksUiTest.kt` under `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/stocks/`: real UI tests
  (render page parts with plain data; make private composables `internal` only where a test renders them): each section a block on
  the 8 dp slot with its title inside and text at 28 dp; a setup Switch toggles via its callback and its fields appear only when on;
  a stepper − / + calls `stepField`-equivalent callbacks (or render the part that takes callbacks); Edit list click and disabled
  offline; expired banner inside the universe block; offline notice: one live region on the words, Retry clicks; quiet blocks and the
  offline block are not stadiums (height ≥ 56 dp). ViewModel-only wiring: source pins scoped to one statement. Each RED on a single
  one-line mutation in a scratch copy of `android/` refreshed from the working tree; record results as they finish; several short runs.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, waited with the
  process tool, never left running when you finish. `PcStatusPollerTest` is a known flake (S43): report the text and rerun once.

## Stop and report if
Something must be added or removed, a new shared component seems needed, the steppers cannot keep their behaviour inside a block row,
or a test needs the ViewModel in a way the existing tests do not already do.

## Rules
No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe.
Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory,
agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Scratch: `~/.hermes/profiles/pm/cache/scratch/w2e5/` (copy `CHANGELOG.md`
and `docs/quotes.json` beside it: the build reads them).

## Report → `docs/redesign-v3/runs/W2e5/build-report.md`
Change with `file:line`, deviations (complete: text styles, heights, ripples, TalkBack grouping), tests + single-mutation RED list,
gate result.
