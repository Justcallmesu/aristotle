# W2c2 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2c2 diff on HEAD `8aa508a` (`git diff`, `git status`; ignore
`docs/redesign-v3/tickets.md`; `spec.md` has the PM's new row W2-Q1a). Read `runs/W2c2/build-brief.md`, spec W2-Q1 / **W2-Q1a** (look
only; board extras NOT built), `W2c2/build-report.md`, `runs/W2c3/review-report.md` MINOR-1..4, the board `wave2-settings.py`
(`stocks_settings`, `battery`, `history`, `licences`, `whats_new`). The PM runs Gradle now (markers `/*M42*/`..`/*M47*/` may appear
briefly in the page files, `SubPageTopBar.kt`, `SettingsScreen.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. Behaviour preserved vs `git show HEAD:<file>` on all five pages: text, click targets, enabled states, values, callbacks, the fee
   save/validation flow, alert toggles, screener/broker navigation, battery-guide intents and checkboxes, Clear-history confirm, licence
   open/back, What's new content; TalkBack roles/headings/merge; lazy lists stay lazy (History, Licences).
2. Look vs board within W2-Q1a; `BlockSlice` corners/edges right for 1, 2, n items; gutters consistent with W2c pages.
3. MINOR-1..4 closed and their tests guard what they claim (the builder notes MINOR-4's RED also failed with the old marker — is the new
   marker test meaningful?). History/Licences tests pin `BlockSlice(` in source only — acceptable or a gap?
4. `private` → `internal` on `FeesBlock`/`ScreenerBlock`/`BrokerBlock` acceptable; no unrelated changes.

## Report → `docs/redesign-v3/runs/W2c2/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
