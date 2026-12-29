# W2b2 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2b2 diff on HEAD `b946625` (`git diff`, `git status`, new
`ui/components/FloatingDialog.kt` + tests; ignore `docs/redesign-v3/tickets.md`, `spec.md`, `runs/W2b4/`). Read `runs/W2b2/build-brief.md`,
`W2b2/build-report.md`, spec W2-Q4, the board (`docs/design/v3-redesign/wave2-sheets.py:100-112`, `wave2-mockups.html:242,500,502-503,546-548`,
`--raised` at `:34`/`:43`). The PM runs Gradle now (markers `/*M29*/`..`/*M31*/` may appear briefly in `FloatingDialog.kt`; ignore them).
**Do not run Gradle**; edit only your report.

## Check
1. Behaviour preserved per dialog vs `git show HEAD:<file>`: text, callbacks, enabled state, validation, keyboard actions, Back /
   outside-tap per dialog (any dialog that was non-dismissable stays so; `BasicAlertDialog` defaults vs old `AlertDialog` defaults).
   Crash dialog: works before/without the normal app theme path? Pairing dialog: nothing security-relevant changed.
2. Look vs board: block colour = `--raised` both themes, 28 dp, 20 dp side inset, padding 24/20/12, title font is the display face at
   24/32 (check `headlineSmall` in the theme), body 14/20 `onSurfaceVariant`, buttons right-aligned with 8 dp gap, destructive in `error`.
   Every former filled/outlined confirm now a text button — any lost emphasis that matters (e.g. a primary action that now reads like
   Cancel)? PM decision to check: the Replace-PC dialog keeps its filled/tonal buttons (three choices, no board counterpart) — fine?
3. Long text + Rename field: scroll/`imePadding` sane; `weight(1f, fill = false)` inside a Block that wraps content works as intended?
4. Tests guard what they claim (`FloatingDialogSourceTest`, `FloatingDialogUiTest`, the two new `PromptSheetWindowTest` tests: do they
   fail if `SecureWhileShown()` at `PromptSheet.kt:341` is deleted?). The updated old pins (`PcSettingsUiTest`, `Mp6cSweepTest`,
   `ChatRd5cSourceTest`) not weakened beyond the move.
5. Build reported flaky `LinkManagerTest` / `PcSwitcherTest`: anything in this diff that could touch them?

## Report → `docs/redesign-v3/runs/W2b2/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
