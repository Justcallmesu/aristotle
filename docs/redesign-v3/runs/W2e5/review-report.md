# W2e5 review — Screener settings page onto blocks (look only)

Reviewer: fresh context, read-only. Base `49583c6`, uncommitted diff: `ScreenerSettingsScreen.kt`, `AlertsScreen.kt`, new
`ScreenerSettingsBlocksUiTest.kt` (`tickets.md` ignored). I did not run Gradle. I diffed against
`git show HEAD:…/ScreenerSettingsScreen.kt` from a snapshot taken without PM mutation markers.

## Verdict: **APPROVE-WITH-FINDINGS**

I found no behaviour regression. All three MINORs are test-only. The NITs are optional.

## Findings

| id | sev | where | finding | why it matters / fix |
|---|---|---|---|---|
| MINOR-1 | MINOR | `ScreenerSettingsScreen.kt:378`; `ScreenerSettingsBlocksUiTest.kt:401` | The offline block avoids being a pill only because of the Row's `top/bottom = Spacing.s`. The test passes without that padding (M12 survived) because the 75-char `screener_settings_offline` wraps to 3–4 lines at Robolectric's narrow default width. On a wide screen (tablet, landscape) the text fits on one line: without the padding the Row is 48 dp tall (TextButton touch target), so the block becomes a 48 dp block with 28 dp corners, which is a stadium. With the padding it is 64 dp. W2e2 review2 MINOR-1 found the same class of bug and M99 killed it there. | Test-only fix: render `SettingsOfflineNotice` in a wide box (e.g. `Modifier.requiredWidth(840.dp)`), assert height > 56 dp and confirm M12 goes RED. |
| MINOR-2 | MINOR | `ScreenerSettingsBlocksUiTest.kt:353-355` | "Banner inside the block" is checked against the tagged box, but that box wraps the whole of `UniverseBlock`, including `BlockSlot`. A banner drawn outside the `Block` (e.g. above `RowGroup` in the slot's Column) would still pass. The colour check only proves the banner is not the block colour. | Add `image.getPixel(slot.left + px(10), bounds.center.y) == block` (the block surface shows left of the banner, which starts at 28 dp). A banner outside the block would put the dialog background there. |
| MINOR-3 | MINOR | `ScreenerSettingsScreen.kt:160-172` (setup row), `:357-365` (universe row); no test | TalkBack grouping change: each setup's title and description are now one stop (HEAD: two stops), and the universe count and source are one stop (HEAD: two). The Switch stays its own node with the title as its description, because `toggleable` merges itself and is not folded into the merging row. Edit list stays its own node. The build report lists this correctly. It is acceptable as a look-only change under the W2e3 MINOR-1 ruling, but that ruling was "keep, list **and pin**", and nothing pins it here. | Add one semantics test: the merged node with the setup title also has the description, and the toggleable node is separate with `contentDescription = title`. |
| NIT-1 | NIT | `ScreenerSettingsScreen.kt:261` | `NumberStepper` was made `internal`, but no test renders it directly: tests go through `LiquidityBlock`/`SetupsBlock`. The brief allows `internal` only where a test renders the composable. | Put it back to `private`. |
| NIT-2 | NIT | `ScreenerSettingsBlocksUiTest.kt:259` | The test name says "…and a stepper is off when the page is", but its body only checks the end of the range. The read-only case is the next test (`:270`). | Rename it, e.g. "a stepper at its end cannot go further". |
| NIT-3 | NIT | `ScreenerSettingsScreen.kt:101` | `SettingsEdits` (a plain class, compared by identity, holding fresh `viewModel::` references) is rebuilt on every recomposition. The three draft blocks therefore never skip; HEAD passed the stable `viewModel`. The real cost is small, because draft edits recompose these blocks anyway. | Optional: `remember(viewModel) { SettingsEdits(…) }`. The source pin at test `:415` would need to follow. |
| NIT-4 | NIT | `ScreenerSettingsScreen.kt:374-393`, `:488` vs `ScreenerScreen.kt:313-335`, `:454` | `SettingsOfflineNotice` is a near-copy of `StaleNotice` (`BlockSlot{Block{Row(icon, live words, TextButton)}}`, same padding), and adds a second private `NOTICE_ICON = 18.dp`. The brief asked for "as StaleNotice", so this is in scope. Extracting a shared notice block would change W2e2 code. | Log it in `docs/suggestions.md`; do not fix it in this ticket. |
| FYI-1 | FYI | `ScreenerSettingsScreen.kt:387` | The offline live region is now on the words only (HEAD: on the whole non-merging Surface, so the announcement could include "Retry now"). The build brief asked for this explicitly ("as W2e2"), the report lists it, Retry is still its own focusable button, and the words are static, so nothing re-announces. Acceptable: no question to the user needed. | — |
| FYI-2 | FYI | `ScreenerSettingsScreen.kt:273-296`, `:343-353` | Nested look (report only, no redesign). The steppers are `OutlinedTextField`s: 1 dp outline, small corners, transparent fill, so the block colour shows through. They read as controls rather than cards, but in the same settings area `FeesBlock` uses filled `TextFieldDefaults` fields, so sibling settings blocks now use two field styles. The `errorContainer` expired banner (medium corners) inside the 28 dp block reads as card-in-card; the brief kept it on purpose. | Check both on the device in W2R. |
| FYI-3 | FYI | `NumberStepper`, `GapChip` | Keyboard type, and prefix/suffix being absent when not wide, are not tested. A diff against HEAD shows both functions are byte-identical apart from the callback seam (`edits.edit`/`edits.step`), so the old behaviour stands. | — |

## Check results

**1. Behaviour (vs HEAD), all unchanged:**
- **Draft and universe states**
  - Draft null: same expression, problem → not loaded / loading (`:105`); `QuietLine` → `QuietBlock`.
  - Universe null: same strings; the title is still shown above the quiet line (`:337`).
  - Expired banner is above the count (`:341-355`). File-error note (`:367`).
  - `baseEvery` null shows only the unknown note (`:222-227`).
- **Setup switch** (`:162-167`): checked, `enabled = editable`, `contentDescription = titleText`, `setupOn(key, it)`. Fields show only when `isOn` (`:173`).
- **Setup field layout**: same per-setup layout, and the MA fixed text is the same.
- **Steppers**: label, keyboard, Rp/unit only when `wide`, `canStep` −/+, descriptions, `isError`, supporting text. Identical apart from the seam.
- **Gap chips** (`:186-187`): `gap(it, draft.gapDown)` and `gap(draft.gapUp, it)` map to `setGap(up = up, down = down)`, so each chip keeps the other side.
- **Liquidity note**: same `under` source (`state.home?.skipped?.illiquid`), and the plural is added only when known (`:205-206`).
- **Edit list**: `enabled = reachable` → `openUniverse`.
- **Bottom bar**: Defaults/Save enabled rules and the Saving label are unchanged (`:118-121`).
- **Screen wiring**: offline Retry → `retry`. `settingsVisible` effect, `leave` → `discardDraft` + `onBack`, BackHandler and top bar are unchanged.
- **Sheet**: `UniverseSheetView`…`SheetError` diff empty against HEAD.
- **`SettingsEdits` seam** (`:101`): `setSetupOn(SetupKey, Boolean)`, `setGap(up, down)` with named args, `editField(ScreenerField, String)`, `stepField(ScreenerField, Int)`. Matches the `ScreenerViewModel.kt:257-263` signatures and argument order.

**2. `QuietBlock(text, title: String? = null)`** (`AlertsScreen.kt:72-74`): an optional parameter passed through to the existing `RowGroup` title, which is the same `blockTitle` heading at 28 dp used everywhere else. It is reuse, not a second component. All 11 existing call sites are positional single-argument calls, so they are unchanged.

**3. TalkBack:** see MINOR-3 (acceptable, needs a pin) and FYI-1 (acceptable).

**4. Spacing**
- Every part puts itself in exactly one `BlockSlot`. The screen does not wrap any part again, so nothing is double-slotted.
- Text sits at 28 dp: 8 gutter + 8 `RowGroup` padding + 12 row padding, for titles, setup text, field labels, notes and count/source. The offline icon is at 28 dp and its words at 58 dp, as in `StaleNotice`.
- Pills (none found):
  - Quiet blocks: 56 dp row + 16 = 72 dp.
  - Scan-unknown block: about 88 dp.
  - Offline block: 64 dp, but only guarded on narrow screens (MINOR-1).
  - Expired banner: about 44 dp tall with medium corners, so not a stadium.
- The expired banner is a row inside the universe block.

**5. Tests**
- 22 tests (counted). They are real UI tests and the claims hold, except MINOR-2 (inside-block check is weak) and NIT-2 (name).
- Source pins are each scoped to one statement (`substringAfter(start).substringBefore("\n")`), and each first match lands in the screen, not the sheet.
- The worker's `results.txt` matches the build report: M7 and M12 survived, and M7b/M7c/M12b replaced them.
- The surviving M12 does need a test (MINOR-1).
- New `internal` declarations: `SettingsEdits`, `SetupsBlock`, `LiquidityBlock`, `ScanBlock`, `UniverseBlock` and `SettingsOfflineNotice` are needed by the tests; `NumberStepper` is not (NIT-1).
- No existing test needed an update: `FloatingSheet`/`FloatingDialog` source tests cover only the untouched sheet.

**6. Hygiene**
- No unrelated changes.
- `Card`, `CardNote`, `UniverseCard`, `OfflineNotice`, `CARD_BOTTOM` and the `GroupedRows`/`QuietLine`/`SectionHeader` imports are gone. Those three shared helpers are still used by other files, so they are not dead.
- `BANNER_ICON` is still used (`:350`).
- Duplicated helper: NIT-4.
- The build report's deviations list is complete, apart from not mentioning that MINOR-3 has no pin.
