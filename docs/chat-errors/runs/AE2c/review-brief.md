# AE2c focused re-review (deep, fresh context, READ-ONLY) — last check before AE2/AE2b/AE2c commit (Q147)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/chat-errors/spec.md` (Q143, P1, Q147), then
`docs/chat-errors/runs/AE2b/review-report.md` (the findings this round fixes) and `docs/chat-errors/runs/AE2c/build-brief.md`
+ `build-report.md`.

## Focus (do not re-review all of AE2: two deep reviews already covered it)
1. The class fix: `android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt` `subscribe` (shortcut only on
   `ResumedSessions.isSubscribed`, own-claim release incl. timeout, the rebuild path's `releaseFirst`) and
   `data/ResumedSessions.kt:46-52`. Can a chat still be shown live without a confirmed subscription on this generation? Can a
   claim leak or the watcher's claim be released by the chat? Is the double resume while the watcher's resume is in flight
   harmless (builder cites `gateway/session_authority.py:357-371`, `gateway/session_controls.py:136-165,668-674`,
   `tui_gateway/transport.py:168-175` in `~/.hermes/hermes-agent`: verify those cites).
2. The join: `ui/chat/ChatViewModel.kt:157-173` (`withContext(NonCancellable) { previous?.join() }`). Can it deadlock or hang
   (a previous load that never completes, a load joining itself, ViewModel cleared mid-join), or reorder states visibly?
   `feed.states(state.value.feed)` now reads the state after the join: correct?
3. Re-run the earlier reviewer's 400-trial race probe against the NEW code: it lives in
   `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2b-review/` (`ReviewProbeCancelRaceTest.kt`, logs). Copy the current
   `android/` into a NEW scratch dir (`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2c-review/`), add the probe, run
   it, report the count (target 0/400).
4. The builder's stated remaining gap (chat resume OK, then the watcher's resume refused -> its release drops the shared claim,
   so a sudo/secret request for that chat is not shown until the next resume): confirm, rate severity, and say whether it is
   new or pre-existing.
5. The PM mutants M5 (shortcut on a bare claim) and M6 (no join) and their results are in
   `docs/chat-errors/runs/AE2c/pm-gate-mut.out`; hunt elsewhere.

## Rules
READ-ONLY on the repo; write only `docs/chat-errors/runs/AE2c/review-report.md`. Experiments only in the new scratch dir.
No git checkout/restore/stash/reset/commit. Shell: one simple command per call or a script run with plain `bash`; no
`bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started. Do not edit skills, memory or agent config. Separate real
BLOCKER/MAJOR (a chat that looks live but is not, a hang, lost prompts) from what can be deferred.

## Output
Verdict APPROVED / APPROVED-WITH-FINDINGS / CHANGES-REQUIRED; findings with severity, `file:line`, evidence, fix.
