# RD5c + RD5d short focused review (deep, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Review the approval-arming changes only: `git diff 024aa38 <RD5d sha>` limited to
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/` (ChatDock.kt, ChatScreen.kt, StatusStack.kt, ApprovalDock.kt)
and their tests. The PM gives the RD5d sha in context. Read: `docs/redesign-v3/spec.md` P12, P17, P19; `docs/redesign-v3/runs/RD5c/build-report.md`,
`docs/redesign-v3/runs/RD5d/build-report.md`; `docs/redesign-v3/runs/RD45b/review-report.md` MAJOR-A; design.md §5 Approval dock.

Question: can a docked approval still be answered by a tap the user did not aim at it? Check:
1. P19 still rule: `onGloballyPositioned` on the `Block`, bounds compare, time source vs the tap-time check, re-enable tick, Guard on every
   answer path (dock buttons, Always step, any keyboard / accessibility action path: TalkBack double-tap, hardware Enter on a focused button).
2. Can it block forever (bounds changing every frame while idle: countdown text, scroll, insets, the 40 % stack cap)?
3. RD5c signature + `step`: loops with the cover rule or the still rule, lost approvals, rotation.
4. Do the tests guard what their titles say? Name survivors.

READ-ONLY, no Gradle, no edits except `docs/redesign-v3/runs/RD5cd/review-report.md`. Do not edit skills/memory/config. Shell: one simple
command per call; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED;
separate real BLOCKER/MAJOR (an approval answerable by accident or unreachable) from what can be deferred.
