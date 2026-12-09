# RD4b — fix round for RD4 (Home), from the RD45 review

Repo /home/justcallmesu/project/personal/Aristotle, base = the RD3b commit (PM gives the sha in your context). Read: `PROJECT.md`,
`docs/redesign-v3/runs/RD45/review-report.md` (RD4 findings + predicted survivors 7–10), `docs/redesign-v3/runs/RD4/build-report.md`,
`docs/design.md` §5 Home v3 / PC chip / Switch sheet, `docs/redesign-v3/spec.md` Q175, P3, P10.
A parallel builder (RD5b) edits `ui/chat/` only; never touch it.

## Fix (all required)
1. **MAJOR-3 — Switch PC sheet vanishes when Home flips between list and error page.** One Switch PC sheet host for Home
   (e.g. in `SessionsContentView` or above it), opened by the PC name button, the Stocks chip line and the error pages' chip alike;
   an open sheet survives list ↔ error-page flips (4503 retry, list-failed retry, Hermes stopping). Keep focus rules and the
   accessibility contract (design.md "Switch sheet", "PC chip"). Test the open state's owner (pure or source scan) and that only one
   host exists.
2. **MINOR-4** — an approval read before a disconnect is not shown after reconnecting until a fresh read answers (clear the waiting set
   on link loss).
3. **MINOR-6** — a burst of list refreshes must not starve the approval read: the read in flight is not cancelled by a new listing
   unless the profile/PC changed (or coalesce so the last listing always gets one completed read).
4. **MINOR-5** — make `HomeApprovalViewModelTest`'s "the list is not held back by the read" real: a fake that suspends the read and a
   check that the list shows before it answers.
5. Predicted survivors 7–10: profile check in `readWaiting`, cancel on offline, the 5 s timeout in `HomeApproval.read`, waiting-set
   reset on profile switch — add tests that kill each.
6. NITs in your files: `newChatEnabled(listShown)` parameter always `true` (remove it or feed the real value), `HomeBar.kt` KDoc
   lower-case sentence, `PcBlock.kt` / `PlanLimitsRow.kt` locale read one way, `HomeBlocks.kt` See-all duplication if a small shared
   composable inside `ui/sessions/` fixes it.

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/*`, `ui/pcs/*`, `data/HomeApproval.kt`, tests under
`.../ui/sessions/`, `.../ui/pcs/`, `.../data/HomeApprovalTest.kt`, report `docs/redesign-v3/runs/RD4b/build-report.md`.
No strings, theme, components, stocks or docs; if one is needed, stop that item and list it.

## Rules
- New tests RED first in a scratch copy of `android/` (old file via `git show <base>:<path> > <scratch path>`), never via git in the tree.
- Run only your test packages while iterating (`--tests 'io.github.justcallmesu.aristotle.ui.sessions.*' --tests
  'io.github.justcallmesu.aristotle.ui.pcs.*' --tests '*HomeApprovalTest'`); at the end `lintDebug assembleDebug` once. Process wait,
  never long sleeps. Lint clean on new files.
- Never `git checkout/restore/stash/reset`, no commits/pushes. Kill only PIDs you started. No installs.
- Shell: one simple command per call or a script file run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
- Do not edit skills, memory or agent config. Load `antislop-code`.

## Report
Per item: change, test names, RED evidence; gate result; deviations.
