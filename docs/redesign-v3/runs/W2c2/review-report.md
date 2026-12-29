# W2c2 review report

Reviewer: fresh context, read-only (code-review-and-quality). Base: HEAD `8aa508a` plus the uncommitted W2c2 diff. I saved the android diff to `~/.hermes/profiles/pm/cache/scratch/w2c2rev/diff.patch`; it had no `/*M4x*/` markers. Gradle was not run. Material3 1.4.0 bytecode was read with `javap` (`TextFieldImplKt$CommonDecorationBox$3$*ContainerWithId*`). Paths are under `android/app/src/{main,test}/java/io/github/justcallmesu/aristotle/` unless written in full.

## Verdict: **APPROVE-WITH-FINDINGS**

- Behaviour is kept on all five pages. Every text, click target, enabled state, callback and intent is unchanged. The fee save and validation flow is unchanged, and lazy lists stay lazy.
- MINOR-1, MINOR-2 and MINOR-3 are closed, and their tests guard what they claim. MINOR-4 is fixed, but its RED evidence does not exercise the fix, and the suggested "section shorter than file" check is missing.
- Three look MINORs remain:
  - the fee field's label bites a notch out of the filled field;
  - the battery steps are not drawn as inset blocks inside one block, as the board shows;
  - the Connection history row inset is 16 dp where every other block row uses 20 dp.
- There is no BLOCKER or MAJOR finding. Each fix is small.

---

## Findings

### MINOR-1: the fee field's floating label bites a notch out of the filled field
`ui/stocks/StocksSettings.kt:115-135` (`label` :118, `colors` :126-133)

- The field is an `OutlinedTextField` with a filled container (`onBlock`) and a transparent resting border.
- In M3 1.4.0, an outlined field draws its whole container through `borderContainerWithId`, which applies `OutlinedTextFieldKt.outlineCutout`. `OutlinedTextFieldDefaults.Container` draws the border and the `textFieldBackground` fill in that one box (javap of `TextFieldImplKt.CommonDecorationBox` and `OutlinedTextFieldDefaults.Container`).
- So the label's cut-out removes a piece of the fill as well as the border: a rectangle the width of the label, half the label's height deep, out of the field's top edge.
- Once the field has a value, the label moves up into that notch. That is always the case here, because the fees load with values.
- Result: each fee field is a filled rounded box with a bite out of its top edge, and the label sits on the block colour. The board's `.fld` draws the label inside the fill, with no notch (`wave2-lib.py:58-61`, `wave2-style.css:62-68`).
- The repo already has a field built the board's way: `StocksSheets.kt:135-143` (a `FieldShape` `Surface` on `onBlock` with a 2 dp `primary` ring when focused).
- **Fix (pick one):**
  - a filled `TextField` (label inside) with `FieldShape`, transparent indicators, and a 2 dp `primary` / `error` border;
  - or keep the `OutlinedTextField` and drop the container fill.
- Either way, check on a device that the label and the error state look right.

### MINOR-2: battery-guide steps are three page-level blocks; the board draws one block holding three inset steps
`ui/settings/BatteryGuideScreen.kt:117-128` (and the column at :70-74)

- The board (`wave2-settings.py:143-147`) draws one `.w-blk.p8` block. Inside it are three `.w-blk.inset` steps (`raised-2`, `r-inner` corners, 16 px padding) with 6 px between them.
- The code draws three separate `Block`s (`block` colour, 28 dp `BlockShape`, 20 dp padding) with `blockGap` between them.
- This is look only, so W2-Q1a does not cover it. The build report's "Board vs code" list does not mention it.
- **Fix:** one `Block` with `Spacing.s` padding. Each step goes in a `Surface(shape = <r-inner>, color = AristotleSurfaces.onBlock)` with `Spacing.l` padding, `spacedBy(Spacing.blockGap)`.
- Or have the PM record it as a deliberate difference.

### MINOR-3: Connection history rows are inset 16 dp inside their block; other block rows are inset 20 dp
`ui/settings/ConnectionHistoryScreen.kt:83-94`, with the slice at :74

- `HistoryRow` is still an M3 `ListItem` (16 dp padding on each side), and `BlockSlice` adds no padding at the sides.
- So the icon starts at 8 + 16 = 24 dp from the screen edge. On the other pages, text in a block starts at 28 dp:
  - Licences rows: `LicencesScreen.kt:111`;
  - Home History: `HomeBlocks.kt:160`;
  - `RowGroup` + `SettingRow`: s + m = 8 + 12;
  - the board's `.p8` + `.rw`: 8 + 12 = 20.
- The empty-state text on the same screen (:60) sits at 28 dp, so the empty and filled states are not aligned either.
- **Fix:** `Modifier.padding(horizontal = Spacing.xs)` around the `ListItem`, or a plain `Row` padded with `Spacing.blockPadding`, as Home's `HistoryRow` does.

### MINOR-4: W2c3 MINOR-4 is fixed, but its RED does not test the fix, and the rename guard is missing
`test/.../ui/pcs/PcSettingsUiTest.kt:56-57`

- **The new marker is meaningful.**
  - `title = stringResource(R.string.settings_saved_addresses)` appears exactly once in `SettingsConnection.kt` (:65), after `FingerprintBlock(pin)` (:62).
  - If the fingerprint moves below the saved addresses, it falls outside `section`. `indexOf` then returns −1, and `PcList (≥0) < −1` fails.
  - With the old, missing marker, `section` ran to the end of the file, and that mutation passed.
- **The reported RED is the wrong mutation.** It puts the fingerprint before `PcListSection`, which fails with either marker, as the builder notes. So it proves nothing about MINOR-4.
- The mutation that proves the fix: move `:62` below the saved-addresses `RowGroup`.
- `PcUi.between` still falls back silently to "rest of file" when the marker is missing (`PcUi.kt:29`). A future rename of that line would make the test meaningless again. W2c3's fix asked for this guard.
- **Fix:**
  - add `assertTrue(section.length < connection.length)` (or `assertTrue(connection.contains(marker))`);
  - re-run RED with the move-below-addresses mutation.

---

### NIT-1: the History and Licences slice tests pin source text only (acceptable)
`test/.../ui/settings/SettingsPagesBlocksUiTest.kt:144, :153`

- **What they kill:** `BlockSlice` → `Column`/`Surface`, and wrong `first`/`last` (RED shown for `last = true`). These are the two likely regressions.
- **What they miss:** a gutter or colour regression. They also break on a harmless reformat.
- This is the same convention as `HomeV3SourceTest:64`, and the slice's look lives in the shared `BlockSlice`. I accept it.
- **Gap:** no test anywhere paints `BlockSlice` and checks its colour or corners. That predates this change.
- The comment "Robolectric does not paint a LazyColumn into the bitmap" is unverified. If it is kept, word it as observed behaviour, or test `BlockSlice` once outside a lazy list.
- The Licences test does exercise the real list (open on click, open licence on a block), so open/back has some coverage.

### NIT-2: the three-line cut test does not check the ellipsis
`SettingsBlocksUiTest.kt:224-230`

- `lineCount == 3` + `hasVisualOverflow` kills `maxLines` = unlimited / 2 / 4.
- `overflow = TextOverflow.Clip` survives, but the brief asked for an ellipsis.
- **Optional fix:** `assertTrue(layout.isLineEllipsized(2))`.

### NIT-3: `SubPageTopBar` KDoc is now stale
`ui/components/SubPageTopBar.kt:22`

- The KDoc still says "either size wraps rather than cuts". The title is now cut at 3 lines (:25-26, :44-45).
- **Fix:** "wraps, up to three lines".

### NIT-4: board differences that the build report does not list
- Broker "Open" is a `TextButton` (`StocksSettings.kt`, `BrokerBlock` trailing). The board has a tonal button (`wave2-settings.py:119`).
- The fees title now uses the block-title font (`StocksSettings.kt:80`) but is not a `heading()`. `RowGroup` titles (`SettingsScreen.kt:448`) and the W2c3 fingerprint title are headings.
- Both are optional and look-level. Adding a heading would change TalkBack, so only do it if the PM wants it.

### NIT-5: top padding differs between pages
- Battery, What's new and the open licence pad `top = Spacing.xs`. The Settings pages (`SettingsScreen.kt:124`) and the Licences/History lists pad 0.
- 4 dp, cosmetic.

### FYI
- **No Clear-history confirm, before or after.** `TextButton(onClick = viewModel::clearHistory)` at `ConnectionHistoryScreen.kt:69` and `SettingsViewModel.kt:128-132` clear straight away. The build report's "confirm flow unchanged" is only true because there is none. If a confirm is wanted, that is a product question.
- **Alerts switch row (`StocksSettings.kt:158-173`) now reads its body too.** The switch is one TalkBack node with title + body; before, the body was a separate text node. This follows the W2c3 rule ("rows one node", as `SwitchRow`) and the board, so it is accepted as a change.
- **The Licences subline text differs from the board** ("Licence: " prefix, build report :28). The builder reported it and did not change it. W2-Q1a does not cover text, so the PM decides.
- **W2c3 MINOR-3 claim looks wrong.** The builder saw `twoLine → false` fail two older row-height tests too (3 of 9), so W2c3's "survives every test" was likely incorrect. Either way, the new exact test kills it.

---

## Checks the brief asked for

### 1. Behaviour vs `git show HEAD:<file>`
- **Stocks**
  - Fees: the texts, `rememberSaveable(fees)` state, `MAX_FEE_CHARS`, `FeeInput.parse`, `isError`, the supporting text, both `enabled` conditions, the Defaults button and the Save `enabled`/`onSave` path are all unchanged. Only shape, colours and title style changed.
  - Alerts: `toggleable(value, enabled, Role.Switch, setAlertsOn)` and the `Switch` enabled state are the same. The status, auto-runs and Q109 lines are unchanged, and so is the snackbar.
  - Screener: `clickable(role = Role.Button, onOpen)` and the chevron are kept.
  - Broker: `LifecycleResumeEffect` re-check, Open only when installed, `BrokerApp.open`.
  - Row order is unchanged (W2-Q1a). `ListItem` already merged its row, so TalkBack is the same apart from the Alerts row (FYI).
- **Battery guide**
  - The intents (`openBatteryOptimisation`/`Saver`/`Autostart`), the resume re-check, `StepBadge` with its content description, `DoneLine`, `OpenSettingsButton`, and `MarkedCheck` (`toggleable`, `Role.Checkbox`, 48 dp) are unchanged.
  - Only the dividers are gone.
- **Connection history**
  - The empty state, Clear `TextButton` → `clearHistory`, `HistoryRow`, `iconOf`, `timeOf` and `lineOf` are unchanged.
  - The list is still a `LazyColumn` with `itemsIndexed`.
- **Licences**
  - `produceState` loading, `rememberSaveable` `openKey`, `BackHandler`, top-bar back (close the licence, else leave), row `clickable`, 56 dp min height and the subline are unchanged.
  - The `key` is kept (`{ _, c -> componentKey(c) }`), and the list is still lazy.
  - The open licence shows the same texts, in the same order and colours, including the error colour for missing text.
- **What's new:** same asset load, null / blank / Markdown branches, `ChatMarkdown(streaming = false)`. Inline-code and table fills (`surfaceContainerHigh`/`Low`) still differ from the block colour.

### 2. Look vs board (within W2-Q1a)
- **`BlockSlice` corners**
  - 1 item: `first && last`, all four corners, plus `s` padding at top and bottom.
  - 2 items: top corners, then bottom corners.
  - n items: square, flush slices in the middle.
  - Both call sites are correct (`ConnectionHistoryScreen.kt:74`, `LicencesScreen.kt:105`).
- **Gutters:** every page now uses `blockGutter`. Text in a block sits at 28 dp, except History (MINOR-3). `SettingsScreen.kt:124` drops the Stocks special case, and no stale comment is left.
- **Differences from the board:** the fee field (MINOR-1), the battery inset steps (MINOR-2), and NIT-4. The other differences are covered by W2-Q1a.

### 3. MINOR-1..4 and the tests
- **MINOR-1: closed.** `maxLines = 3`, `Ellipsis` (`SubPageTopBar.kt:44-45`). The signature is unchanged, and the cron job name case is capped.
- **MINOR-2: closed.**
  - `lineCount >= 2` kills `softWrap = false`.
  - `!hasVisualOverflow` kills a fixed `.height(64.dp)` bar, because the text is then height-constrained.
  - The bar ≥ text check is extra.
  - The 3-line test kills an unlimited `maxLines`. The ellipsis is not checked (NIT-2).
- **MINOR-3: closed.** The real `SettingRow` at fontScale 0.5:
  - forcing `twoLine` to `false` makes the "two" row 56 dp ≠ 64;
  - forcing it to `true` makes the "one" row 64 dp ≠ 56.
  - The tags sit on the same layout node as the row's merged semantics, so the bounds are the row's.
- **MINOR-4:** see MINOR-4 above.
- **Per-page UI tests:** each page has one.
  - The pixel 4 dp left of a text is inside block padding, so `Block`/`RowGroup` → `Column` turns it into the page or window colour. RED was shown per page.
  - The `assertNotEquals(page, block)` check stops a false pass.
  - History and Licences lists: see NIT-1.

### 4. Scope
- `private` → `internal` on `FeesBlock`/`ScreenerBlock`/`BrokerBlock` is acceptable. `internal` limits them to the app module, as the settings-package `RowGroup`/`SettingRow` already are. `@VisibleForTesting` is optional.
- **No unrelated changes.**
  - `spec.md` has only the PM's W2-Q1a row. `tickets.md` was ignored as instructed.
  - The test changes are limited to `PcSettingsUiTest:56`, `SettingsBlocksUiTest` (the wrap test is replaced because the title is now capped) and the new `SettingsPagesBlocksUiTest`.
  - No dead code is left behind. `GroupedRows`, `groupedRowShape` and `GroupedRowGap` are still used by other Stocks screens, `RunningScreen` and `PromptSheet`.
