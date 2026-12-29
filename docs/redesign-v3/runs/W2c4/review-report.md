# W2c4 review report

Reviewer: fresh context, read-only (code-review-and-quality). Base: HEAD `5ec0694` plus the uncommitted W2c4 diff (`tickets.md` ignored). Gradle was not run. I read the library bytecode with `javap`: material3-android 1.4.0 (`TextFieldKt$TextField$3`, `OutlinedTextFieldKt$OutlinedTextField$3`) and foundation-android 1.11.4 (`CoreTextFieldSemanticsModifierNode`). The scratch files are in `~/.hermes/profiles/pm/cache/scratch/w2c4rev/`. Paths are under `android/app/src/{main,test}/java/io/github/justcallmesu/aristotle/` unless written in full.

## Verdict: **APPROVE-WITH-FINDINGS**

- W2c2 MINOR-1..4 are closed as the board and W2-Q1a describe.
- `FieldFrame` is the only copy of the frame pattern in the two files.
- The stock sheets look and behave exactly as before.
- There is no BLOCKER or MAJOR finding. There are two MINORs:
  - the fee field's help/error text is no longer part of the field's TalkBack node;
  - no test covers the new error ring (or the focus ring) or the moved error text.

---

## Findings

### MINOR-1: the fee range/help text is no longer read as part of the fee field (TalkBack)
`ui/stocks/StocksSettings.kt:140-145` (the help/error `Text` is now a sibling of the field), `:117-138`

- **HEAD:** the text was the `OutlinedTextField`'s `supportingText`. That slot is drawn inside the `BasicTextField` decoration box. In foundation 1.11.4, `CoreTextFieldSemanticsModifierNode.getShouldMergeDescendantSemantics()` returns `true`, so the label, value, `%` and the help/error text ("0 to 1" / the range message) were all one node. TalkBack read the reason together with the field.
- **Now:** the text sits outside `FieldFrame`, so it is a separate node. When the field gets focus, TalkBack reads the label, the value and only M3's generic error. Both `TextField` and `OutlinedTextField` add the generic error through `TextFieldImplKt.defaultErrorSemantics(isError, Strings.DefaultErrorMessage)`, which says "Invalid input". The real reason ("must be 0 to 1") is heard only on the next swipe, as unrelated text. The field and the reason are no longer linked.
- **Answer to brief check 1:** the error is still *flagged* on the field, but its *text* is no longer the field's error.
- **Fix (pick one):**
  - Build the field with `BasicTextField` + `TextFieldDefaults.DecorationBox(container = { FieldFrame(focused, Modifier, error = bad) {} }, supportingText = { … })`. The container slot covers only the field area, so the help text stays below the fill but inside the field's merged node. This is the M3-native shape.
  - Or keep the layout and set the field's semantics: `error(rangeText)` when `bad`, plus the help line as part of the description. Then hide the sibling `Text` with `clearAndSetSemantics {}` so it is not read twice.
- Either way, add a test that reads `SemanticsProperties.Error` (and/or the merged text) on the `hasSetTextAction()` node.

### MINOR-2: the `FieldFrame` error ring, the focus ring and the moved error text have no test
`ui/components/FieldFrame.kt:19-23`, `ui/stocks/StocksSettings.kt:117, :141-143`, `ui/stocks/StocksSheets.kt:141, :155`

- No test under `src/test` refers to `stocks_fee_range`, `stocks_fee_support`, `FieldFrame`, the search field's focus ring or a fee field in error. The only new fee test draws a valid, unfocused field.
- Each of these one-line mutations survives every test:
  - delete `error -> BorderStroke(FIELD_RING, colors.error)` (`FieldFrame.kt:20`);
  - swap the `error`/`focused` order;
  - drop `error = bad` (`StocksSettings.kt:117`);
  - help-text colour `error` → `onSurfaceVariant` (`:143`);
  - drop `focused -> …primary` (`FieldFrame.kt:21`). This also breaks the stock search field's focus ring.
- Before this change, the error look came from M3's `isError` on the `OutlinedTextField` itself. Now it is our own code in a shared helper, so it needs its own guard. This answers brief check 3.
- **Fix:** one Robolectric test on `FeesBlock`:
  - type `5` into the buy field;
  - assert the range text exists;
  - read one pixel 1 dp inside the frame's left edge at the field's vertical centre and expect `colorScheme.error`;
  - optionally focus the sell field and expect `primary` on its frame;
  - RED = the `FieldFrame.kt:20` deletion.

### NIT-1: a disabled fee field that holds an invalid value now shows a red ring and red help text
`ui/stocks/StocksSettings.kt:117, :143`

- In M3, a disabled field takes the disabled colours ahead of the error colours. So in HEAD, an invalid value that became disabled (the user types `5`, then the PC goes offline: `enabled = fees != null && online`) showed no red border and disabled-colour help text.
- Now `FieldFrame(error = bad)` and the help colour ignore `enabled`, so the disabled field keeps a 2 dp error ring and red text.
- It is harmless and arguably informative. To keep HEAD's look, use `error = bad && enabled` (and the same for the text colour).

### NIT-2: the fee test's "outlined" RED fails for a geometry reason, not the notch
`test/.../ui/settings/SettingsPagesBlocksUiTest.kt:125-143`

- `OutlinedTextField` puts `semantics(mergeDescendants = true)` **before** `padding(top = minimizedLabelHalfHeight)` (`OutlinedTextFieldKt$OutlinedTextField$3`: `semantics`, then `padding`). So in HEAD the node's top is about 8 dp above the outline, and `top + 4 dp` reads the block colour even where there is no notch.
- The one-line mutation (a) (`onBlock` → `Transparent`) is the real RED, and the test does guard what matters: the field's top band is filled across its width.
- The name "no notch under the label" overclaims a little. It scans a row 4 dp below the top across the whole width. The test is fine as it is.

### FYI
- `ui/sessions/SessionsScreen.kt:533-537` (and its own `FOCUS_RING`, `:671`) is the same frame on `surfaceContainerHigh`. It is outside this brief (the colour differs). Later, `FieldFrame` could take a `color` parameter so that copy can go.
- The MINOR-4 guard (`PcSettingsUiTest.kt:58`) catches a missing **end** marker. A missing start marker makes both sides fall back to the whole file. The order check then runs over the file's prefix, which is still meaningful, so this is not a gap worth closing.

---

## Checks the brief asked for

### 1. Behaviour vs `git show HEAD:<file>`
- **Stock sheets (`StocksSheets.kt`)**
  - Only `SearchField` changed. `Surface(FieldShape, AristotleSurfaces.onBlock, border = focused ? BorderStroke(2.dp, colorScheme.primary) : null, modifier.fillMaxWidth())` became `FieldFrame(focused, modifier.fillMaxWidth())`. That is the same shape, fill, ring width, ring colour and modifier, and the inner `Row`/`BasicTextField` are untouched.
  - The value, keyboard (`Characters`, `ImeAction.Search`), focus request on open, `onFocusChanged`, content description and clear button are unchanged.
  - `NumberField` (`:333-347`, the holding sheet) and every other sheet field are untouched.
  - The private `FOCUS_RING` is removed and has no other users.
  - Nothing in the sheets looks different beyond the identical framing.
- **Fee fields (`StocksSettings.kt:113-147`)**
  - Unchanged: value and `rememberSaveable(fees)` state, `take(MAX_FEE_CHARS)`, the label, the `%` suffix, `KeyboardType.Decimal` + `ImeAction.Next` (the default Next moves focus to the next field, and `onFocusChanged` sits ahead of the field's focus target, as in `SearchField`), `isError = bad`, `enabled`, `singleLine`, `FeeInput.parse`, and the Defaults/Save `enabled` and `onSave` paths.
  - The help/error text has the same string, `bodySmall` and colours, and the padding 16/4 dp matches M3's supporting text and the board's `.help`. The differences are its TalkBack node (MINOR-1) and the disabled-colour case (NIT-1).
  - Filled `TextField` with a transparent container and indicators: the label sits inside the fill at 56 dp min height with 8/16 dp content padding, which matches the board's `.fld` (`wave2-style.css:62-68`). The error ring wins over focus, as in `.fld.bad`, which comes after `.fld.focus`.
  - The `Surface` border is drawn inside the shape, matching `outline-offset:-2px`.

### 2. W2c2 MINOR-1..4 vs the board and W2-Q1a
- **MINOR-1: closed.** There is no notch. The fill comes from `FieldFrame`, and the field draws no container.
- **MINOR-2: closed.**
  - One `Block` with `Spacing.s` (8 = `.p8`) padding and `spacedBy(blockGap)` (6 = `sp(6)`).
  - Each step is a `Surface(shapes.medium = 16 dp = --r-inner, onBlock = raised-2)` with `Spacing.l` (16) padding (board :143-147).
  - `StepBadge` (content description), `DoneLine`, `OpenSettingsButton` and the intents (`openBatteryOptimisation`/`Saver`/`Autostart`) are unchanged, and so is `MarkedCheck` (the "I've done this" checkbox). The resume re-check is unchanged.
  - On non-Xiaomi phones, step 1 is the only item in the block.
- **MINOR-3: closed.**
  - The icon starts at 8 (gutter) + 4 (`Spacing.xs`) + 16 (ListItem) = 28 dp. The right side matches (20 dp inside the block).
  - `ListItem` still merges its row into one node, and the padding sits outside that merge.
  - The icon is 24 dp, the default `Icon` size. The brief's "28 dp" is the inset, not the icon size.
  - The `LazyColumn` + `itemsIndexed` + `BlockSlice` list is unchanged.
- **MINOR-4: closed.** The guard is added, and RED was shown with the move-below-addresses mutation and the marker rename.

### 3. Tests
- **Fee pixel test:** valid. The `hasSetTextAction` node bounds equal the `FieldFrame` bounds, because `Surface` propagates min constraints. At `top + 4 dp` with `x ≥ 16 dp` the scan stays clear of the 16 dp corner (that corner is 5.4 dp wide at that row). See NIT-2.
- **Battery test:** valid.
  - `x = gutter + 4 dp` falls in the outer block's 8 dp padding all the way down.
  - Three separate blocks would show the page colour in the 6 dp gaps.
  - Outer `Block` → `Column` shows the page colour.
  - Step `Surface` → `Block` breaks the `onBlock`-beside-text check.
- **History 68 dp:** valid. 28 + 24 (icon) + 16 (`ListItem` leading gap). HEAD gives 64.
- **PcSettingsUiTest guard:** valid for a missing end marker (FYI).
- **Error ring:** not covered (MINOR-2).

### 4. `FieldFrame` API, placement, scope
- `ui/components/FieldFrame.kt` sits next to `Block`, public like `Block`.
- The parameter order follows Compose convention: required `focused`, then `modifier`, then optional `error`, then `content`.
- The KDoc is accurate, and there is one copy in the two files (SessionsScreen FYI).
- **No unrelated changes:**
  - main: 4 files + the new helper;
  - test: `PcSettingsUiTest` (+1 line) and `SettingsPagesBlocksUiTest` (new fee test, stricter battery test, history inset assert, `capture()` split, `onBlock` capture);
  - the unused imports (`OutlinedTextField*`, `AristotleSurfaces`, `FieldShape`, `BorderStroke`) are removed.
- **Verification:** the build report says `lintDebug testDebugUnitTest assembleDebug` is green, with per-fix RED in a scratch copy. I did not re-run Gradle; the PM's gate is running now.
