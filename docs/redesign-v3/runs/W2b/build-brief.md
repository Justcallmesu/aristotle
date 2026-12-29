# W2b — remaining sheets onto FloatingSheet + W2a2 review findings

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD (clean). Read `PROJECT.md`, `docs/design.md`, `docs/redesign-v3/spec.md`
(W2-Q4, P22), `docs/design/v3-redesign/wave2-notes.md:14` and the sheet frames in `wave2-mockups.html` / `wave2-sheets.py`,
`docs/redesign-v3/runs/W2a2/review-report.md`, `runs/W2a/review-report.md` (NIT-2). Pattern: `ui/components/FloatingSheet.kt`,
`ui/components/SelectedRow.kt` and the sheets already moved (`ui/pcs/SwitchSheet.kt`, `ui/settings/SettingsSheets.kt`).
Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Part 1 — fix the shared component first (W2a2 review)
1. **MINOR-1:** margin tap and the TalkBack dismiss action go through the sheet state's hide animation, then `onDismissRequest`
   (same as scrim / Back / swipe). Test: dismissal is animated (state goes through hide) or at least `onDismissRequest` fires once after hide.
2. **MINOR-2:** the `dismiss` action must sit on a node TalkBack focuses, or be removed if the scrim's "Close sheet" already covers it —
   decide by reading Material3 1.4.0 (`~/.gradle/caches`, javap) and justify in the report. Test pins the result.
3. **MINOR-3:** a source pin that the moved window insets are applied exactly once in `FloatingSheet.kt` (Robolectric has zero insets).
4. **NIT-1:** `values-in/strings.xml` `sheet_dismiss` → "Tutup sheet" (matches Compose's scrim label; "lembar" means stock shares here).
   **NIT-2:** `ModelSheet.kt:333,342` use `selectedRowContent`; widen `FloatingSheetSourceTest.kt:68`. **NIT-3:** `FloatingSheet.kt:34` KDoc
   says one-line rows 48–56 dp, two-line rows 64 dp (P22). **NIT-4:** `SwitchSheetTest.kt:95` fails loudly if `SwitchRow` is not found.
   **W2a NIT-2:** `PromptSheet.kt:308-309` `SheetChoiceGroup` KDoc no longer names the Settings pickers.

## Part 2 — move the remaining sheets onto `FloatingSheet` (look only)
- `ui/stocks/StocksSheets.kt:104` (stock code search), `:230` (watchlist actions), `:268` (holding form);
  `ui/stocks/TrackRecordScreen.kt:401` (scoring); `ui/stocks/ScreenerSettingsScreen.kt:354`; `ui/chat/PromptSheet.kt:107` (sudo/secret).
- Content, order, callbacks, state, validation, keyboard actions unchanged; dividers removed; selected rows via `SelectedRow`.
- **PromptSheet is approval-adjacent:** change only the container/look. Do not touch prompt logic, timeouts, answer sending, secret
  masking, `ApprovalDock.kt` or `ChatDock.kt`. Diff of `PromptSheet.kt` must be container-only; list every changed line in the report.
- Holding form and code search have text fields: the keyboard must still push the field above it (the insets now live in
  `FloatingSheet`); say how you verified.
- `FloatingSheetSourceTest`: after this, no file except `FloatingSheet.kt` calls `ModalBottomSheet(` (remove the W2b allow-list).
- Not here: AlertDialogs (W2b2).

## Tests and verify
- RED for Part 1 items 1–3 and the source test in a scratch copy of `android/` (never via git). Existing tests pinning old sheet source
  updated with the reason.
- `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time, wait with the
  process tool.

## Rules
- No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies. Shell: simple commands or script files with plain
  bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config.
- Stop and report if: moving PromptSheet needs any logic change; the hide-then-dismiss path races with a caller that also hides the
  sheet; a stock sheet's content on the board differs from the code.

## Report → `docs/redesign-v3/runs/W2b/build-report.md`
Per item: change with `file:line`, tests + RED evidence, IME check, gate result, deviations.
