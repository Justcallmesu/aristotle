# W2g1 review 2 (fix round)

Verdict: APPROVE-WITH-FINDINGS. No blocker. Static review only, no Gradle run. I relied on the worker's `gate2.log` ("BUILD SUCCESSFUL", 6m19s) and its mutation table.

## Brief points
1. **Row swap: OK.**
   - List row (`CronScreen.kt:175-195`): `Modifier.clickable(Role.Button).heightIn(min = 72)` is passed as `modifier`. `SettingRowLayout` applies it with `.then(modifier)` (`SettingsScreen.kt:473`), before its own `heightIn(64)` and padding.
   - Because `clickable` is outside the `heightIn`, the whole 72 dp row is tappable. The outer 72 wins over the inner 64.
   - The Switch has `contentDescription = cron_active`. It is its own node, because `clickable` also merges descendants and Compose does not merge a child that merges its own descendants. The tests confirm it: `performClick` on the toggleable node pauses the job instead of opening it.
   - Job page (`:232-246`): one `toggleable(Role.Switch)` with `twoLine = true`, so 64 dp. This is the deliberate 56→64 dp change from HEAD and is pinned (test at `CronBlocksUiTest.kt:477`).
   - Padding (`Spacing.s` block + `m`/`s` row), text indent and the absence of pills match the other wave-2 rows (`StocksPages.kt:315`, `AlertsScreen.kt:84`). `SettingRowLayout` is untouched.
2. **Banner: OK.** `CronScreen.kt:351-357` is a `Box` with `heightIn(min = Sizes.listRowHeight)` (56 dp) and a centred start-aligned text. Text style, colour and padding are as before. The one-line pixel test (`:486`) probes x = 200 dp, clear of the text, and goes RED on min 0 dp.
3. **Fix-brief items 1-9: all done.**
   - Item 1 (`BlockRow` swap), item 2 (64 dp), item 3 (banner), item 4 (`navBottom` at `:105`).
   - Item 5: insets, via the `navInset = 48` seam.
   - Item 6: Active description test at `:500`, long-name ellipsis test at `:508`.
   - Item 7: the Prompt assertion is gone from the failed-fact test (`:467`).
   - Item 8: the report's "not covered" list is corrected.
   - Item 9: see F1.
   - The `CronArm.keys` claim is true. `CronViewModel.kt:124` returns `emptySet()` when `!online || unscoped`, and `change()` calls `rearm()` (`:371-381`), so `armed` is emptied in the same update that flips `online`. The offline arm is therefore unreachable through the view model, `state.online` in Delete's `enabled` (`CronScreen.kt:259`) is redundant in practice, and the behavioural test `CronBlocksUiTest.kt:452` cannot catch M138.
4. **`navInset = 48` seam: real.** `screen()` (`CronBlocksUiTest.kt:172-181`) dispatches a navigation-bar `WindowInsetsCompat` to `LocalView.current`. Compose's `safeDrawing` listens on that view, so the screen reads a non-zero bottom inset through `navBottom` (`CronScreen.kt:105`), the `NewJobBar` inset and the list padding. The bar test asserts bottom = `root.bottom - (48+16)` dp, which would fail with a 0 inset. The worker's three inset mutations (bar, list, snackbar) went RED.
5. **No other main-code change.** `CronScreen.kt` is the only main file touched in this round. `Type.kt` and `V3ThemeTokensTest.kt` carry the round-1 `listTitle` only. No stray `/*M14x*/` markers are left in `android/app/src`.

## Findings
- **F1 (Minor, optional, `CronDeleteSourceTest.kt:22-24`):** the source pin is acceptable as a stop-gap but weak in two ways.
  - It uses `contains`, so `!state.online`, `state.online ||` or `state.online` in a comment on that line all pass. It guards M138 but not an inverted condition.
  - It is formatting-brittle: a ktlint wrap of Delete's `enabled =` line breaks the anchor. That fails loudly rather than silently.
  - The `File(path)` / `File("app/$path")` fallback is fine.
  - Better, behavioural: extract `internal fun CronUiState.canDelete(job: CronJob, busy: Boolean) = online && !unscoped && !busy && CronArm.deleteKey(job.id) in armed` next to `canToggle` (`CronViewModel.kt:102`). Use it at `CronScreen.kt:259` and unit-test it with a hand-built `CronUiState(online = false, armed = setOf("delete:j1"))`. Four one-line assertions then kill M138 and any inversion. This needs a small main-code change, so it should be PM's call.
- **F2 (Nit, `CronBlocksUiTest.kt:452-465`):** "Delete is disabled while offline" passes on M138 and so is not a guard against it. It is still fine as a regression test of the view-model arm drop. Say so in a comment so nobody reads it as covering the screen condition.
- **F3 (Nit, `CronScreen.kt:235`):** `twoLine = true` is the `SettingRowLayout` default (`SettingsScreen.kt:463`). Passing it is explicit and harmless. The list row (`:175`) relies on the default 64 dp plus its own 72 dp min.
- **F4 (FYI):** the 64 dp page-row test asserts height ≈ 64 dp (±1). It would break under a larger font scale, which is already listed as not covered.
