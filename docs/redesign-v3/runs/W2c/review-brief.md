# W2c review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2c diff on HEAD `f9da684` (`git diff`, `git status`, new tests;
ignore `docs/redesign-v3/tickets.md`). Read `runs/W2c/build-brief.md`, `W2c/build-report.md`, `runs/W2b4/review-report.md` MINOR-1/2,
spec W2-Q1, P1, P22, the board (`docs/design/v3-redesign/wave2-notes.md:12-13`, `wave2-settings.py`, `wave2-style.css`). The PM runs
Gradle now (markers `/*M36*/`..`/*M38*/` may appear briefly in `FloatingDialog.kt` / `SettingsScreen.kt`; ignore them).
**Do not run Gradle**; edit only your report.

## Check
1. Behaviour preserved per row vs `git show HEAD:<file>`: text, click target, enabled state, switch/radio value + callback, TalkBack
   role/state/heading, no route change. Update row (About): moved off `ListItem` — progress states, button, a11y unchanged?
2. Look vs board: list hero, 4 blocks, 64 dp category rows with icon + chevron, no captions/dividers; sub pages one block per old group,
   titles inside blocks, Literata page title + square back; Connection & PCs (fingerprint mono, address grouping/source tag/"worked").
   Row heights per P22. Shared `SubPageTopBar` change now hits Pair, Running, Cron, Licences, What's new, Battery guide, Connection history:
   anything broken there (long titles, the "smaller when over 14 characters" rule — localisation, Indonesian strings, font scale)?
3. `DialogBarIcons` (`FloatingDialog.kt:115-129`): the W2b4 reviewer suggested always-light icons over the dim scrim; builder made them
   follow the in-app theme. Which is right given the scrim colour/alpha in both themes (compute icon/background contrast)? Does it restore
   anything when the dialog closes, and can it touch the activity window by mistake (`view.parent` cast)?
4. Tests guard what they claim (`SettingsBlocksUiTest`, `DialogBarIconsTest` — the two Light cases pass on old code; the placement test in
   `FloatingDialogSourceTest`). `private` → `internal` on `SettingsList` / `AppearanceSection` acceptable?
5. No unrelated changes; Stocks settings untouched.

## Report → `docs/redesign-v3/runs/W2c/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
