# AE2 review brief (deep, fresh context, READ-ONLY)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md`, `docs/chat-errors/spec.md` (Q140, Q143),
the build brief `docs/chat-errors/runs/AE2/build-brief.md` and the report `docs/chat-errors/runs/AE2/build-report.md`.

## Scope (uncommitted working tree, Android only)
Main: `android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatLoadProblem.kt` (new),
`.../data/chat/ChatFeed.kt`, `.../ui/chat/BusyRetry.kt` (new), `.../ui/chat/LoadFailedCopy.kt` (new),
`.../ui/chat/ChatViewModel.kt`, `.../ui/chat/ChatScreen.kt` (LoadFailed + call site), `android/app/src/main/res/values/strings.xml`,
`values-in/strings.xml`. Tests: `ChatLoadProblemTest`, `ChatBusyRetryTest`, `ChatViewModelBusyRetryTest`, `LoadFailedCopyTest`,
`ChatFeedTest` (2 new), `ChatTextTest`, `StatusStackLogicTest`. Use `git diff` + read the new files.
Ignore `docs/design/chat-errors/` (design board, not code) and `docs/chat-errors/` boards.

## Already checked by the PM
- Android gate GREEN (`docs/chat-errors/runs/AE2/pm-gate/gate-summary.txt`).
- PM mutants (`docs/chat-errors/runs/AE2/mut.out`): M1 `visible` gate in `BusyRetryLogic.runs` forced true; M2 busy reason
  mapped away. Results are in that file; hunt elsewhere.

## Check specifically
1. Auto-retry correctness and concurrency in `ChatBusyRetry`: start/stop under `onState` re-entrancy (the countdown's own
   `change` calls `onState` again), the LAZY start outside the lock, a stale `busyRetryIn` left on screen, double loops,
   behaviour after the retry fails again with the same cause (loop must continue at 15 s, not spin, not stop), after it
   succeeds, after a manual Retry, ON_STOP/ON_START, app lock (`onScreenGone`), link offline/online, ViewModel cleared.
2. Every auto-retry calls `link.retryNow()` (`ChatViewModel.reload`). Prove from `data/LinkManager.kt` (`retryNow` sends
   `Wake.User`; read how the online loop treats a wake) that a wake while ONLINE does not close or reopen the relay socket or
   cost anything else every 15 s. If it does, it is a MAJOR.
3. `ChatLoadProblem.of`: correctness against the Hermes refusals (spec §3), `details` text, null error / linkClosed path
   (`ChatFeed.kt` publishes no problem on linkClosed: unchanged?). Optionally confirm in this PC's Hermes source
   (`~/.hermes/hermes-agent`, read-only) how `runtime_coordination_required` reaches `error.data.reason` on `session.resume`.
4. A loaded chat whose reattach fails with BusyElsewhere: the builder says the retry also runs then (banner shown, no countdown).
   Is that harmless (no duplicate subscriptions, no flicker), and does it stop once reattached?
5. Copy: EN/ID strings exist and match the Q140 intent; `%1$s` arguments line up with `stringResource` calls (a crash risk);
   Indonesian is natural.
6. Tests: does each test guard what its title says (incl. edited existing tests); virtual sleep vs real time; any flakiness risk.
7. Code shape per PROJECT.md (small named functions, no duplication, one responsibility).

## Rules
READ-ONLY: no edits to the repo, no git checkout/restore/stash/reset/commit. Any mutant or experiment runs in a scratch COPY
(`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2-review/`, e.g. `cp -r android <scratch>`), never in the repo.
Shell: one simple command per call or a script file run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`.
Kill only PIDs you started; no broad pkill. Do not edit skills, memory or agent config.

## Output
Write `docs/chat-errors/runs/AE2/review-report.md` (the only file you may write): verdict APPROVED / APPROVED-WITH-FINDINGS /
CHANGES-REQUIRED; findings as BLOCKER / MAJOR / MINOR / NIT, each with `file:line`, evidence and a concrete fix.
