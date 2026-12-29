# W2c2 — Settings standalone pages onto the wave-2 block look (look only) + W2c3 review MINORs

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `8aa508a` (clean except PM docs). Read `PROJECT.md`, `docs/design.md`,
`docs/redesign-v3/spec.md` (W2-Q1 A, P1 type slots, P22 row heights), the board source `docs/design/v3-redesign/wave2-settings.py`
(`stocks_settings` :114, `battery` :138, `history` :157, `licences` :168, `whats_new` :179; CSS in `wave2-style.css` /
`wave2-mockups.html`). **Pattern = what W2c/W2c3 just built** (`git show 8aa508a`): `RowGroup` / `SettingRowLayout` / `SettingRow` in
`ui/settings/SettingsScreen.kt`, `SubPageTopBar.kt`, `Block.kt`, and its tests `SettingsBlocksUiTest`. Reuse them; do not add a second
row or block component. Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope
1. Pages: `ui/stocks/StocksSettings.kt` (Stocks settings), `ui/settings/BatteryGuideScreen.kt`, `ConnectionHistoryScreen.kt`,
   `LicencesScreen.kt`, `WhatsNewScreen.kt`. Each page: groups become blocks per the board, rows on the shared row layout where they are
   rows; history entries / licence entries / what's-new text inside blocks as the board shows; Clear history stays a text button in the
   top bar. `WhatsNewCard.kt` (home card) is out of scope.
2. **W2c3 review** (`runs/W2c3/review-report.md`):
   - MINOR-1 `SubPageTopBar.kt:37-41`: title `maxLines = 3` + ellipsis (titles include user text: `CronScreen.kt:218` job name).
   - MINOR-2 title-wrap test asserts the real result: `lineCount >= 2`, no visual overflow, bar at least as tall as the text; and a
     very long title is cut at 3 lines.
   - MINOR-3 `SettingsScreen.kt:499` `twoLine = body.isNotEmpty()`: a test on the real `SettingRow` at fontScale 0.5 asserts exactly 64 dp
     with a body and 56 dp without (must fail if `twoLine` is forced `false`).
   - MINOR-4 `PcSettingsUiTest.kt:56`: end marker on `title = stringResource(R.string.settings_saved_addresses)` so the fingerprint-before-
     addresses order is guarded again.

## Invariants
Every row/button keeps its text, click target, enabled state, value and callback; Clear history keeps its confirm flow; battery guide
intents unchanged; licence list content and links unchanged; no route change; TalkBack labels/roles/headings unchanged (rows one node,
as W2c3); settings storage untouched.

## Tests and verify
- Update source/UI tests that pin the old look, with the reason. Add at least one UI test per page that would fail if its blocks were
  removed (single-mutation RED: swap that page's `Block(`/`RowGroup(` for `Column(` in a scratch copy of `android/`, never via git), plus
  the MINOR-2/3/4 tests with single-mutation RED.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with the
  process tool. If an unrelated timing test (LinkManagerTest, PcSwitcherTest) fails, report its failure text; do not silently rerun.

## Rules
- No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies. Shell: simple commands or script files with plain
  bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config. `tickets.md`, `spec.md`,
  `docs/suggestions.md` are the PM's.
- Stop and report if: the board shows a row, text or data the code does not have (or vice versa); a change needs a navigation change.

## Report → `docs/redesign-v3/runs/W2c2/build-report.md`
Per page: change with `file:line`, board vs code differences, tests + single-mutation RED evidence, gate result, deviations.
