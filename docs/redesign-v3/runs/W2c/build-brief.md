# W2c — Settings list + RowGroup sub pages onto the wave-2 block look (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `f9da684` (clean except PM docs). Read `PROJECT.md`, `docs/design.md`,
`docs/redesign-v3/spec.md` (W2-Q1 A: keep grouped blocks + sub pages, no navigation change; P1 type slots; P22 row heights),
`docs/design/v3-redesign/wave2-notes.md:12-13` and the board source `wave2-settings.py` (`settings_list`, `connection`, `pc_block`,
`notifications`, `appearance`, `language`, `security`, `about`; CSS in `wave2-style.css` / `wave2-mockups.html`). Pattern components:
`ui/components/Block.kt`, `GroupedRows.kt`, `SubPageTopBar.kt`, `SelectedRow.kt`, and how W2a/W2b moved the sheets onto `Block`
(`ui/components/FloatingSheet.kt`, `ui/pcs/SwitchSheet*`). Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Scope (this ticket)
- Settings list (`ui/settings/SettingsList.kt`, `SettingsScreen.kt`, `SettingsPage.kt`): hero title (Literata 36 per board), the 4
  existing groups as 4 blocks, rows 64 dp with icon, title, summary, chevron; no lines between rows, no section captions.
- Sub pages built from `RowGroup`/`SettingRow`/`SwitchRow` in `SettingsScreen.kt`, `SettingsConnection.kt`, `SettingsPcs.kt`,
  `SettingsModel.kt`, `UpdateRow.kt`: Connection & PCs, Notifications, Appearance, Language, Security, About. Literata page title with the
  back square button (`SubPageTopBar`), one block per old `RowGroup`, switches and radios inside the block. Connection & PCs: address rows
  grouped Wi-Fi then Tailscale with source tag and "worked …" text **only if the data is already on screen today** (no new data); fingerprint
  in mono.
- Prefer changing the shared `RowGroup`/`SettingRow` once over per-page edits. Row height: one-line vs two-line per P22.
- **Carried from W2b4 review** (`runs/W2b4/review-report.md`): MINOR-1 dialog windows (`FloatingDialog`, Select text) set status/nav bar
  icon colour from the in-app theme (as M3's sheet window does), with a Robolectric test of the window's light-bars flags for forced Dark
  and forced Light; MINOR-2 a test that fails if `AristotleApp` is moved outside the `LocalAppLockOn` provider in `MainActivity`.
- Not in scope (W2c2): Stocks settings, Battery guide, Connection history, Licences, What's new.

## Invariants
Every row keeps its text, click target, enabled state, switch/radio value and callback; no navigation or route change; TalkBack labels
(role, state) unchanged; settings values and their storage untouched.

## Tests and verify
- Update source/UI tests that pin the old look, with the reason. Add a UI test for block grouping and row height on one sub page and the
  list. RED for new tests in a scratch copy of `android/` (never via git).
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with the
  process tool. If an unrelated timing test (LinkManagerTest, PcSwitcherTest) fails, report its failure text; do not silently rerun.

## Rules
- No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies. Shell: simple commands or script files with plain
  bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config. `tickets.md`, `spec.md`,
  `docs/suggestions.md` are the PM's.
- Stop and report if: the board shows a row, text or data the code does not have (or vice versa); a change would need a navigation change;
  the list rows need icons that don't exist in the app.

## Report → `docs/redesign-v3/runs/W2c/build-report.md`
Per page: change with `file:line`, board vs code differences, tests + RED evidence, gate result, deviations.
