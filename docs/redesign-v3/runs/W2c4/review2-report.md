# W2c4 fix-round review (review 2)

Reviewer: fresh context, read-only (code-review-and-quality). Base: HEAD `5ec0694` (W2c2, outlined fee field) plus the uncommitted W2c4 tree after the fix round. Gradle was not run. Library bytecode was read with `javap`: material3-android 1.4.0 (`TextFieldDefaults`, `TextFieldKt$TextField$3`, `internal.TextFieldImplKt`, `TextFieldMeasurePolicy`), ui-android 1.11.4 (`AndroidComposeViewAccessibilityDelegateCompat`) and ui-test-android 1.11.4 (`TextActionsKt`). Scratch: `~/.hermes/profiles/pm/cache/scratch/w2c4rev2/`. Paths are under `android/app/src/{main,test}/java/io/github/justcallmesu/aristotle/`.

## Verdict: **APPROVE-WITH-FINDINGS**

- **MINOR-1 is closed.** The help/range text is back inside the fee field's merged node (`supportingText` of the field's own decoration box), as on HEAD. The field's error is now the range text instead of M3's generic "Invalid input".
- **MINOR-2 is closed.** Both rings have a test, and RED was shown for the error ring, the focus ring, the container `error` flag and the semantic error.
- **NIT-1 and NIT-2 are closed.**
- I found no regression in value, save, keyboard, IME, single line, enabled, read-only, cursor or selection behaviour.
- There is no BLOCKER, MAJOR or MINOR finding. The four NITs below are optional.

---

## Findings

### NIT-1: TalkBack will probably read the range sentence twice on an invalid field
`ui/stocks/StocksSettings.kt:146` (`error(help)`), `:158` (`supportingText = { Text(help) }`); `test/.../SettingsPagesBlocksUiTest.kt:174`

- The a11y delegate in ui 1.11.4 works on the unmerged tree:
  - `setContentInvalid` + `setError` come from the field's own `Error`, which is now the range text;
  - the supporting `Text` is a non-focusable child that TalkBack reads into the field's announcement.
- So an invalid field probably sounds like "Buy fee, 6, %, Must be 0 to 5 %, … Error, Must be 0 to 5 %".
- HEAD also made two error-related announcements (the range text, then "Invalid input"), so the count has not grown. Only the wording now repeats.
- There is one `Error` property, so the error *state* is not announced twice. I could not confirm the exact speech without a device.
- **Optional fix:**
  - `Text(help, if (bad) Modifier.clearAndSetSemantics {} else Modifier)`. The error then carries the sentence once, and the valid-state help ("0 to 5") is still read with the field.
  - Change the assertion at `:174` to check the merged `Text` on a *valid* field (the support text), not the invalid one.

### NIT-2: `@OptIn(ExperimentalMaterial3Api::class)` is not needed
`ui/stocks/StocksSettings.kt:119` (and the `ExperimentalMaterial3Api` import)

- In material3 1.4.0, `TextFieldDefaults` has one `DecorationBox` (the 18-parameter version with `container`), and its only annotations are `@Composable`/`@ComposableInferredTarget`. The class is not experimental either.
- The only experimental members are the deprecated `indicatorLine-gv0btCI` overload and `ContainerBox`, and neither is used here.
- This is not a sign of the wrong API: the call binds to the current, stable overload.
- The build report's "Deviations: `@OptIn` … for `DecorationBox`" is inaccurate. Kotlin does not warn about an unneeded opt-in. Remove the annotation and the import.

### NIT-3: two focus sources for one field
`ui/stocks/StocksSettings.kt:126-127, :145, :154`

- `focused` comes from `onFocusChanged` and drives the frame ring and text colour. The decoration box reads focus from `interaction` for the label colour and float.
- The two agree, since the modifier sits ahead of BasicTextField's focus target, the same placement as `SearchField`.
- M3's own `TextField` keeps one source: `val focused by interaction.collectIsFocusedAsState()` would remove the `onFocusChanged` modifier, a `mutableStateOf` and an import.
- `modifier = Modifier` in the `FieldFrame` call (`:160`) is the default and can go.

### NIT-4: small test gaps left after the fix
`test/.../SettingsPagesBlocksUiTest.kt:167-186`

- Dropping `if (bad)` at `:146` (so a valid field reports an error) survives. One line closes it: `assertNull(rule.onAllNodes(hasSetTextAction())[1].fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error))` in the invalid-fee test (sell stays valid).
- `isError = flagged` → `false` on the decoration box (`:155`) survives. It controls the red label and help text, which the first review listed (help-text colour) as an unguarded mutation. The fix brief only asked for the frame edge, so this is optional.
- "Error ring wins over focus" is guarded, but only implicitly. `performTextReplacement` focuses the node first (`TextActionsKt.getNodeAndFocus`), so the buy field is focused *and* invalid at `:175`. Swapping the `error`/`focused` order in `FieldFrame` would turn it primary and fail. A comment at `:175` would make that intent visible.
- The build report says a disabled-but-invalid case "cannot" be tested without the PC state. It can: `FeesBlock` takes `online` directly, so the test can hold it in a `mutableStateOf`, type `6`, then set it to `false`. This is optional, as the brief allowed.

---

## Checks the brief asked for

### 1. MINOR-1 closed; nothing else lost (`FeeField`, `StocksSettings.kt:119-164` vs `git show HEAD:` `:112-136`)
- **TalkBack node.**
  - HEAD: `OutlinedTextField` → `BasicTextField` (merging, `CoreTextFieldSemanticsModifierNode`), with the label, `%` and supporting text drawn in its decoration box.
  - Now: the same `BasicTextField`, with the same three slots in `TextFieldDefaults.DecorationBox`. The structure is identical; only the container (the outline) is swapped for `FieldFrame`.
  - The test confirms it: the merged `Text` of the `hasSetTextAction` node contains the range text (`:174`).
  - The a11y `text` is still the `EditableText`, as on HEAD (`getInfoText` prefers `EditableText`).
- **Error.**
  - HEAD: `TextField`/`OutlinedTextField` add `defaultErrorSemantics(isError, "Invalid input")` to the BasicTextField modifier (`TextFieldKt$TextField$3` @72).
  - `CommonDecorationBox` sets no semantics, so plain `BasicTextField` + `DecorationBox` adds no error of its own.
  - The user `semantics { if (bad) error(help) }` sits on the same layout node, so there is exactly one `Error` and it is the range text. There is no double error *state* (see NIT-1 for the repeated wording).
- **Unchanged vs HEAD:**
  - label text, `%` suffix, help strings and their format argument;
  - `KeyboardType.Decimal` + `ImeAction.Next` with the default actions (Next moves focus);
  - `singleLine = true` on both the field and the decoration box;
  - `enabled`, `readOnly` (default `false` on both), `VisualTransformation.None` (the BasicTextField default);
  - `take(MAX_FEE_CHARS)`;
  - `FeesBlock` (state, parse, Defaults, Save `enabled`/`onSave`), which the fix round did not touch.
- **Colours.**
  - Text colour order is disabled → error → focused → unfocused, the same order as M3's internal `textColor(enabled, isError, focused)`.
  - Cursor: `errorCursorColor`/`cursorColor` by error state, matching M3's `cursorColor(isError)`.
  - Selection: M3 wraps the field in `LocalTextSelectionColors provides colors.textSelectionColors`, and this code does not. `TextFieldDefaults.colors()` takes its selection colours *from* `LocalTextSelectionColors` (from `MaterialTheme`), and the app never overrides that local (no match in `src/main`), so handles and highlight are the same.
  - Filled vs outlined default colours are the same for label, text, suffix and supporting text. Container and indicator colours are unused, because the container is replaced.
- **Size.**
  - HEAD's field had `defaultMinSize(280 dp × 56 dp)` from M3, and the BasicTextField path does not.
  - Width: `fillMaxWidth`.
  - Height: `TextFieldMeasurePolicy.calculateHeight` reserves `max(2 × minimizedLabelHalfHeight, label)` plus the text plus 8 + 8 padding. That is 56 dp whether the label is floated or not (including the empty value before fees load), so nothing changes.
- **Touch.** Tap-to-focus is handled on the BasicTextField's root node, which covers the decoration box. The `Surface` in `FieldFrame` has an empty `pointerInput` that consumes nothing.

### 2. `DecorationBox` use
- `visualTransformation = None` matches the BasicTextField (its default).
- `interaction` is one `remember`ed `MutableInteractionSource`, passed to both `BasicTextField` and `DecorationBox`, so the label float/colour follows real focus.
- `contentPadding` is the default `contentPaddingWithLabel()` (16/8 dp), as in `TextField`.
- `container` is placed by `TextFieldMeasurePolicy` over the field area only (not the supporting text). The ring pixel at 28 dp and the filled top band confirm it.
- `value`, `enabled`, `singleLine` and `isError` are consistent with the field.
- The `OptIn` is not needed (NIT-2) and does not point to a wrong API.

### 3. Tests
- `an invalid fee is read with its field and draws the error ring` (`:167`):
  - `Error` == range text kills M52 and the pre-fix tree (generic "Invalid input");
  - the range text in the merged `Text` is the structural MINOR-1 guard (it fails if the text moves out of the field again);
  - the frame edge is `error`, which kills M49, the error-line deletion and `error = false` on the container;
  - the untouched sell field shows `onBlock`.
- `a focused fee field draws the primary ring` (`:180`): `onBlock`, then `requestFocus`, then `primary`. It kills M53 and so covers the ring shared with the stock search field.
- `frameEdge` reads 1 dp inside the 2 dp ring at the vertical middle of the 56 dp field area, well clear of the 16 dp corners.
- The remaining gaps are in NIT-4.

### 4. NIT-1 semantics (disabled but invalid)
- Now: no red look (frame, text and label colours follow `flagged = bad && enabled`), while the range text and the semantic error still follow `bad`.
- This is **exact parity with HEAD**:
  - HEAD's supporting text was the range text whenever `bad`;
  - `isError = bad` gave `error("Invalid input")` even when disabled;
  - only M3's disabled-first colours hid the red.
- **Acceptable, not confusing.** The text stays true: the value is out of range, and Save stays off when the PC comes back. TalkBack reports "disabled" plus the reason, which is more useful than dropping it while offline. No change needed.

### 5. Scope
- Since the first review, only `StocksSettings.kt` (`FeeField` + imports) and `SettingsPagesBlocksUiTest.kt` changed.
- `FieldFrame.kt`, `StocksSheets.kt` (`SearchField` only), `ConnectionHistoryScreen.kt` (+1 line), `BatteryGuideScreen.kt` and `PcSettingsUiTest.kt` (+1 line) match the first review's description.
- In the docs, `tickets.md` (status) and `suggestions.md` (S30) changed.
- Imports: every added import is used, and the removed ones (`OutlinedTextField*`, `Color`, `AristotleSurfaces`, `FieldShape`) have no other users in the file.
- **Verification:** the build report shows `lintDebug testDebugUnitTest assembleDebug` green, with single-mutation RED logs in `scratch/w2c4/summary3.txt` (M49, error-line deleted, focus-line deleted, semantics emptied, container `error = false`). I did not re-run Gradle; the PM's M49/M52/M53 gate is running.
