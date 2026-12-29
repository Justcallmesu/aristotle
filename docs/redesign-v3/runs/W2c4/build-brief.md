# W2c4 — W2c2 review fixes (look + one test)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `5ec0694` (clean). Read `runs/W2c2/review-report.md` MINOR-1..4, the
board `docs/design/v3-redesign/wave2-settings.py` (`stocks_settings` :114, `battery` :138-147, `history` :157) and the W2c2 code.
Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

1. **MINOR-1** `ui/stocks/StocksSettings.kt:115-135`: fee fields without the label notch cut into the fill. Copy the field pattern already
   in `ui/stocks/StocksSheets.kt:135-143` (filled field, `FieldShape`, 2 dp focus/error border); if that pattern is a private helper,
   extract it once to a shared place and use it from both files (no duplicate). Validation, keyboard type, error text, saving state
   unchanged.
2. **MINOR-2** `ui/settings/BatteryGuideScreen.kt:117-128`: one block holding the three steps as inset items (board :143-147), not three
   page-level blocks. Badges, "I've done this" checkboxes, intents unchanged (W2-Q1a).
3. **MINOR-3** `ui/settings/ConnectionHistoryScreen.kt:83-94`: history rows start on the same 28 dp inset as other block rows (icon and
   text), keep icon, time line, one TalkBack node per row; list stays lazy.
4. **MINOR-4** `PcSettingsUiTest.kt:56-57`: add the guard that the sliced section is shorter than the whole connection source; RED = move
   the fingerprint call (`SettingsConnection.kt:62`) below the saved-addresses block in a scratch copy.

Tests: each fix gets a test that fails on a single one-line mutation in a scratch copy of `android/` (never via git): fee field back to
`OutlinedTextField` / notch present (choose an observable: e.g. the field's container colour under the label from a drawn bitmap, or a
source pin if a pixel check is impossible — say which), battery steps as three blocks, history row inset back to 16 dp, the MINOR-4 move.
Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with
the process tool; unrelated timing-test failures (LinkManagerTest, PcSwitcherTest): report the text, don't silently rerun.

Rules: no commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies, never edit-then-revert tracked files to probe
(use the scratch copy). Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do
not edit skills, memory, agent config, `tickets.md`, `spec.md`, `docs/suggestions.md`. Stop and report if a fix needs a behaviour change.

Report → `docs/redesign-v3/runs/W2c4/build-report.md`: per fix change with `file:line`, test + single-mutation RED, gate result, deviations.
