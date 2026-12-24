# W2a — shared floating sheet (W2-Q4 A) + first sheets onto it

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD. Read `PROJECT.md`, `docs/design.md` (v3 tokens, Block, P-rules),
`docs/redesign-v3/spec.md` (W2-Q1..Q4, P1–P21), `docs/design/v3-redesign/wave2-notes.md` (Sheets section),
`docs/design/v3-redesign/wave2-mockups.html` + `wave2-sheets.py` (the sheet frames, option A). Load `antislop-code`, `antislop-ui`,
`antislop-layoutmobile`, `frontend-ui-engineering`.

## Goal (look only; no behaviour change)
1. One shared component in `ui/components/` (e.g. `FloatingSheet.kt`) wrapping Material3 `ModalBottomSheet` as the board's option A:
   inset 8 dp from the screen sides and bottom (above the navigation bar), 28 dp radius on **all** corners, same container colour
   the board uses, no divider lines, no grab handle unless the board shows one, rows 48–56 dp. Same `skipPartiallyExpanded` and
   dismiss behaviour as today. Tokens from the theme (`Spacing`, shapes), no raw colours. Copy the pattern of `ui/components/Block.kt`.
2. Move these sheets onto it, content and order unchanged, dividers removed: Theme (`ui/settings/SettingsSheets.kt`), Switch PC
   (`ui/pcs/SwitchSheet.kt`), Model (`ui/chat/ModelSheet.kt`), session View / Hermes profile / row actions / rename
   (`ui/sessions/SessionSheets.kt`), message actions (`ui/chat/MessageActions.kt`).
3. NOT in this ticket (W2b): `StocksSheets.kt`, `TrackRecordScreen.kt`, `ScreenerSettingsScreen.kt`, `PromptSheet.kt`, dialogs.
   Do not touch approval code (`ApprovalDock.kt`, `ChatDock.kt`, `PromptSheet.kt`).

## Tests
- Robolectric Compose UI test (pattern: `ui/components/FloatingBarUiTest.kt` + `testutil/RegisterComposeActivityRule`): the floating
  sheet shows its content, dismisses on the same triggers as before, and is inset from the screen edges (bounds check).
- Source test: none of the five files above calls `ModalBottomSheet(` directly any more; only the component does.
- RED for both in a scratch copy of `android/` (never via git in the tree).
- Existing tests that pin the old sheet source (grep `ModalBottomSheet`/`SheetState` in `src/test`) updated, with the reason.

## Rules
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time
  (11 GB RAM), wait with the process tool.
- No commits/pushes, no git checkout/restore/stash/reset, no adb. Shell: simple commands or script files with plain bash; no
  `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config.
- Stop and report if: a floating inset sheet breaks keyboard handling (rename sheet with IME) or insets in a way you cannot fix inside
  the component; any behaviour (dismiss, back, state) would have to change; the board and the code disagree on a sheet's content.

## Report → `docs/redesign-v3/runs/W2a/build-report.md`
Component API, each moved sheet with `file:line`, tests + RED evidence, IME/insets check, gate result, deviations.
