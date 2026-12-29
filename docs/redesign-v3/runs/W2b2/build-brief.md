# W2b2 — every AlertDialog onto one shared floating dialog (look only)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD `b946625` (clean except PM docs). Read `PROJECT.md`, `docs/design.md`,
`docs/redesign-v3/spec.md` (W2-Q4: "dialogs follow the same block language"), the board: `docs/design/v3-redesign/wave2-sheets.py:100-112`
(`dlg_unpair`, `dlg_addr`) and the CSS in `wave2-mockups.html:546-548` (`.dlg`), `:242` (`.btn.text`), `:500` (`.btn.err`), `:502-503`
(`.brow.end`), `--raised` at `:34` (light) / `:43` (dark). Pattern: `ui/components/FloatingSheet.kt`, `ui/components/Block.kt`,
`ui/theme/Surfaces.kt`. Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Board look (what the dialog must be)
- Raised block colour (`--raised` = light `surfaceContainerLowest`, dark `surfaceContainerHigh`; check whether `AristotleSurfaces.block`
  already is exactly that and reuse it), 28 dp corners (`BlockShape`), 20 dp from the screen sides, vertically centred, padding 24 top /
  20 sides / 12 bottom.
- Title: display font, 24/32. Body: 14/20 `onSurfaceVariant`. Buttons right-aligned, 8 dp gap: Cancel = text button in `primary`; the
  destructive action = text button in `error` (not filled). Non-destructive confirm = text button in `primary`.
- Scrim and dismiss behaviour unchanged per dialog (Back / outside tap exactly as each dialog does today).

## Work
1. One shared component (e.g. `ui/components/FloatingDialog.kt`) built on Material3 `AlertDialog`/`BasicAlertDialog` (do not reimplement
   window/scrim handling). Slots: title, text/content, confirm, dismiss; a destructive flag or button style for the error colour.
2. Move every `AlertDialog(` call onto it, content/text/callbacks/enabled-state/validation/keyboard actions unchanged:
   `ui/pcs/PcDialogs.kt:61,110`, `ui/stocks/StocksSheets.kt:83`, `ui/stocks/ScreenerSettingsScreen.kt:396`,
   `ui/sessions/SessionSheets.kt:271` (Rename — has a text field: keyboard must not cover it), `ui/pair/PairScreen.kt:127`,
   `ui/settings/SettingsConnection.kt:117`, `ui/settings/NotificationPermissionPrompt.kt:34`, `ui/CrashDialog.kt:39`,
   `ui/cron/CronScreen.kt:314`, `ui/chat/ModelSheet.kt:372`, `ui/chat/StatusStack.kt:326`. Grep again; list any others found.
3. Source test (like `FloatingSheetSourceTest`): no file except the component calls `AlertDialog(`/`BasicAlertDialog(`.
4. UI test: the dialog's block has the board's radius/colour/insets (measure bounds as `FloatingSheetUiTest` does), destructive button uses
   `error`, Back/outside-tap behaviour per dialog kept (at least Unpair and one non-dismissable dialog if any exists — say which).
5. **Carried from W2b3 review MINOR-1 (secret prompt, Q51):** in `PromptSheetWindowTest` add (a) a test with the activity present that the
   activity window is `FLAG_SECURE` while a sudo prompt shows and cleared after it is withdrawn (fails if `SecureWhileShown()` at
   `PromptSheet.kt:341` is deleted), (b) one composition that switches clarify → secret and the sheet window becomes secure. Tests only; do
   not change `PromptSheet.kt` unless a test exposes a real bug (then stop and report).

## Tests and verify
- RED for items 3, 4, 5 in a scratch copy of `android/` (never via git). Existing tests pinning old dialog source updated with the reason.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with the
  process tool.

## Rules
- No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies. Shell: simple commands or script files with plain
  bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config. `docs/redesign-v3/tickets.md`,
  `spec.md`, `docs/suggestions.md` are the PM's.
- Stop and report if: a dialog's content on the board differs from the code (text changes are not in scope); a dialog needs a custom
  layout the shared component cannot carry without a special case per caller; the crash dialog shows before the theme is available.

## Report → `docs/redesign-v3/runs/W2b2/build-report.md`
Per item: change with `file:line`, tests + RED evidence, IME check for Rename, gate result, deviations.
