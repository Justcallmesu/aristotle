# RD5b + RD4b focused re-review (deep, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Review the commit the PM names in your context (RD5b + RD4b on top of `52cbb69`),
via `git show <sha>` / `git diff 52cbb69 <sha>`; ignore the working tree. Read: `docs/redesign-v3/runs/RD45/review-report.md` (the
findings being fixed), `docs/redesign-v3/runs/RD5b/build-brief.md` + `build-report.md`, `docs/redesign-v3/runs/RD4b/build-brief.md` +
`build-report.md`, `docs/design.md` §5 "Approval dock" (now says covered = disarmed), `docs/redesign-v3/spec.md` P12 (amended).

PM already did: full gate on the tree (see the PM's note in context); mutants M8 (model sheet no longer covers the dock), M9 (covered open
approval not hidden), M10 (waiting set kept after the link drops) — results in context. RD5b ran 17 own mutants; RD4b 4.

## Focus (approval path first)
1. BLOCKER-1 closed? For every window the chat can show (grep `ChatScreen.kt` and everything it composes: sheets, dialogs, popups,
   dropdowns, full-screen pages, the subagent page, the slash menu, the attach menu, the secret menu, the long-press menu), is it fed
   into `ChatDock.covered`, and is the dock disarmed for the WHOLE time it covers (including the first frame: is there a frame where
   the sheet is open and the dock still armed and reachable)? After the last window closes, does the arm restart from zero? Can a
   tap that closes a window (scrim tap, item tap) also reach the dock?
2. `ChatDock.step` state machine: loops (hide ↔ raise every recomposition), lost approvals (an approval that never re-raises:
   covered by two windows closing in either order, a window open when the approval arrives, chat reload, rotation, process death,
   the approval withdrawn while hidden), interaction with clarify/secret sheets the user lowered (MINOR-3), "Always allow" confirm
   cleared on hide.
3. MAJOR-1: Stop / Queue / `/` usable during a docked approval; Send and Steer off; hint text true; nothing else changed.
4. MAJOR-2: 48 dp target, title heading node, P14 description.
5. RD4b: one Switch PC sheet host, coalesced approval read (can the "again" loop spin forever or run after the profile switched?),
   offline clear.
6. Tests: does each new test guard what its title says? Name survivors.

READ-ONLY: no edits, no commits, no Gradle. Do not edit skills/memory/config. Shell: one simple command per call; no `bash -c`,
heredocs, `{ ...; }`, nested `$(...)`. Write `docs/redesign-v3/runs/RD45b/review-report.md` (the only file you may write): verdict
(APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED); this is the LAST allowed fix round, so separate real BLOCKER/MAJOR (wrong
user-visible behaviour, an approval answerable by accident or unreachable) from what can be deferred.
