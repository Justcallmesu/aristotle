# RD6b — device findings R1–R3 (redesign v3, 2.5.0 on the phone)

Repo /home/justcallmesu/project/personal/Aristotle, base = current HEAD (`ec277d5` or later; `git log -1`). Read: `PROJECT.md`,
`docs/redesign-v3/spec.md` (Q173–Q176, P1–P19), `docs/redesign-v3/tickets.md` rows R1–R3, the device screenshots
`docs/redesign-v3/runs/RD6/home-a.png`, `chat-a.png` (look at them), `docs/design.md` §5 Home v3 / Chat v3. Nobody else edits the tree.

## Items
1. **R3 → Q176 (user decision):** Live now shows only chats that are running or have an approval waiting. A live-but-idle chat goes to
   History in its normal place (by its last activity, pinned rules unchanged). Decision in one pure function with tests (running → Live,
   waiting → Live, idle live → History, stale list → as today's stale rules). Update design.md §5 Home "Live now" with one sentence (Q176).
   If Live now is empty: the block is not drawn (no empty block); say what the code did before and what it does now.
2. **R1 (investigate first, then fix if it is a regression):** on the device the PC block shows no Claude limits row. Find out why:
   is `PlanUsage` / `HomeLimits` data never read on Home v3 (wiring lost in RD4/RD4b: compare with `git show v2.4.0:<path>` for
   `SessionsScreen.kt`, `PlanLimitsRow.kt`, the old `PcStatusCard.kt`, `SessionsViewModel.kt`, `data/HomeLimits.kt`), or does this PC/profile
   simply have no limits data (then 2.4.0 hid it too)? Report the evidence with `file:line`. Regression → fix and a test that fails on the
   current code. Not a regression → no code change, explain.
3. **R2:** the chat status stack shows "Running" without "· step N" while the turn ran tools. Trace where `ChatState.step` comes from and
   what the stack's first line reads (`ChatDock.liveLine`, `StatusStack.kt`, `ChatStatus`); compare with v2's subtitle at `v2.4.0`. Fix so
   the step shows whenever v2 showed it; test.

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/*`, `ui/chat/*`, `ui/pcs/*`, `data/HomeLimits.kt` and
`data/PlanUsage.kt` only if R1 needs it, tests for these, `docs/design.md` (item 1 sentence), report
`docs/redesign-v3/runs/RD6b/build-report.md`. No strings, theme, components.

## Rules
- Tests RED first in a scratch copy of `android/` (old files via `git show <base>:<path> > <scratch>`), never via git in the tree.
- Approval code (`ApprovalDock`, `ChatDock.step/covered/buttons`, `PromptSheet*`) must not change.
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0 (process wait, no long sleep).
- Never `git checkout/restore/stash/reset`, no commits/pushes. Kill only PIDs you started. No installs. Do not touch the phone (no adb).
- Shell: one simple command per call or a script file run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
- Do not edit skills, memory or agent config. Load `antislop-code`.

## Report
Per item: cause (with `file:line`), change, tests + RED evidence, gate result, deviations.
