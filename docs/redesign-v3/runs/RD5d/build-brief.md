# RD5d — approval taps need a still position (P19, removes the "moved under the finger" class)

Repo /home/justcallmesu/project/personal/Aristotle, base = the RD5c commit (PM gives the sha). Read: `PROJECT.md`, `docs/redesign-v3/spec.md`
P12, P17, P19, `docs/redesign-v3/runs/RD5c/build-report.md` (its "still open": the composer moves the approval too),
`docs/redesign-v3/runs/RD45b/review-report.md` MAJOR-A, `docs/design.md` §5 Approval dock.

## Goal
Whatever moves the approval block (stack folds, composer queued rows, slash menu, chips, keyboard, host switch, causes not yet known),
its answer buttons (Deny, Allow once, For this session, Always allow and its Confirm) accept a tap only once the block's position in the
window has not changed for `PromptSheetLogic.ARM_MS` (600 ms). This is in addition to the existing arm and RD5c's re-arm; keep both.

## Design (PM; deviate only with a reason in the report)
- In `ApprovalDock`, record the block's window bounds (`onGloballyPositioned` → `boundsInWindow()`, rounded to whole px) and the time
  of the last change (`SystemClock.uptimeMillis()` or the same clock the arm uses).
- One pure function, e.g. `ApprovalStill.accepts(lastMovedAt: Long?, now: Long): Boolean` = a position was seen and
  `now - lastMovedAt >= ARM_MS`. The buttons' existing busy/armed rule ANDs it in (`ApprovalDock`'s `promptBusy || !promptArmed`
  becomes `... || !still`). Taps refused here do nothing (no send, no state change).
- While not still, the buttons show their disabled look like the unarmed state; re-enable via a recomposition when the 600 ms pass
  (a `LaunchedEffect(lastMovedAt) { delay(...) }` tick is fine; no loops while the block is still).
- Do not call `hide()`/`openSheet()` for this; do not change `PromptSheetState`/`PromptSheetLogic`/`ChatViewModel`.

## Tests
- Pure: never positioned → refuse; moved at t, tap at t+599 → refuse, t+600 → accept; a second move resets.
- Source: every answer button in `ApprovalDock` goes through the still rule (count the buttons, fail if one does not), and
  `onGloballyPositioned` sits on the block (not a child that does not move with it).
- RED first in a scratch copy of `android/` (old files via `git show <base>:<path> > <scratch>`). Run your own mutants (drop the AND,
  off-by-one at 599/600, bounds not updated) and list them.
- design.md §5 Approval dock: one sentence for P19.

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/*`, tests under `.../ui/chat/`, `docs/design.md` (one sentence),
report `docs/redesign-v3/runs/RD5d/build-report.md`.

## Rules
- `--tests 'io.github.justcallmesu.aristotle.ui.chat.*'` while iterating, then the full
  `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` once (process wait, no long sleep).
- Never `git checkout/restore/stash/reset`, no commits/pushes. Kill only PIDs you started. No installs.
- Shell: one simple command per call or a script file run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
- Do not edit skills, memory or agent config. Load `antislop-code`.
- Stop and report if the still rule would also block a non-moving approval forever (e.g. bounds that change every frame while idle).
