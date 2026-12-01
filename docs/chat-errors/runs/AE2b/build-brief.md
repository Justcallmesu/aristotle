# AE2b — fix round for AE2 (review CHANGES-REQUIRED)

Input: `docs/chat-errors/runs/AE2/review-report.md` (read it fully). AE2 brief: `docs/chat-errors/runs/AE2/build-brief.md`.
Spec: `docs/chat-errors/spec.md` (Q140, Q143). Repo `/home/justcallmesu/project/personal/Aristotle`; read `PROJECT.md`.
The AE2 code is uncommitted in the working tree; you fix it in place.

## Fix (required)
1. **MAJOR-1** (PM re-checked the source and confirms it). `android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt:122-148`:
   `resumed.claim` at `:124` is released only on `RpcException` (`:136-137`). When the attempt is CANCELLED (a new
   `ChatViewModel.start()` cancels the job: auto-retry, manual Retry, link change) the claim stays, and the next round takes
   the `!fresh` path at `:126-128` and publishes the chat as confirmed/live without any `session.resume`.
   a. In `ChatFeed.subscribe`, release a claim THIS call took (`fresh == true`) when the call ends without `resumed.subscribed`
      (cancellation included: `try/finally` or catch `CancellationException`, rethrow it). Do not release a claim someone else
      (the `SessionWatcher`) holds (`fresh == false`). Keep today's behaviour for refusals (`:137`) and link close.
   b. Auto-retry must not cancel an attempt in flight: the next 15 s countdown starts only after the previous attempt has
      finished (its result published: success, refusal, or link end). Choose the simplest mechanism consistent with the code
      (e.g. the ViewModel exposes "attempt in flight" and `ChatBusyRetry` waits for it); a manual Retry may still restart.
   c. Tests: (i) a feed test where the resume call is suspended, the collector is cancelled, then a new `states()` run
      on a LOADED chat performs a real `session.resume` (not the `!fresh` shortcut) — seen RED on the current code first;
      (ii) the claim the watcher holds is not released by a cancelled chat attempt; (iii) the busy retry never starts a new
      attempt while one is in flight (virtual time, a resume that answers after 20 s).
2. **MINOR-1** `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/chat/ChatViewModelBusyRetryTest.kt:128-138`:
   the manual-retry test passes without `busyRetry.reset()`. Drive it with the `busySleep` virtual clock (NIT-2: that
   parameter is unused today) so it fails when `reset()` is removed from `ChatViewModel.retry()`. Prove it: run it once with
   `reset()` removed in a scratch COPY of the android dir (never in the repo) and record the failure.
3. **MINOR-2** `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/BusyRetry.kt:67-69,82`: treat a launched but not
   yet started (LAZY) job as running (`!isCompleted && !isCancelled`), so two `onState` calls cannot start two loops.
4. **NIT-4** `android/app/src/main/res/values-in/strings.xml:225`: "dtk" -> "detik".

## Not in this round (board rows, leave as is)
NIT-1 (shared visibility-gated loop helper with `BackgroundControl`), NIT-3 (countdown ticks on the banner path), the
"obrolan"/"percakapan" and "chat"/"conversation" wording (AE3 unifies copy with the design).

## Acceptance
- `GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2b/gate-self` GREEN; report the test count.
- RED evidence for 1c(i) and MINOR-1 as above (scratch copy only).
- lint clean on new/changed files, no suppressions.

## Files you may edit
`data/chat/ChatFeed.kt`, `ui/chat/BusyRetry.kt`, `ui/chat/ChatViewModel.kt` (under
`android/app/src/main/java/io/github/justcallmesu/aristotle/`), `android/app/src/main/res/values-in/strings.xml`, tests under
`android/app/src/test/java/io/github/justcallmesu/aristotle/` for these, and your report
`docs/chat-errors/runs/AE2b/build-report.md`. If `ResumedSessions.kt` truly needs a change, stop and explain first.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (restore your own edit from a copy or `git show HEAD:<f> > <f>`; note AE2
files are uncommitted, so keep your own pre-edit copies in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2b/`).
Shell: one simple command per call or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
chained `$(...)`. Never broad pkill/killall; kill only PIDs you started; wait on Gradle with the process tool, no long sleeps.
No installs, no adb. Do not edit skills, memory or agent config.

## Stop and ask if
The in-flight wait changes what the user sees in a way Q143 does not cover, or the fix needs `ResumedSessions` or
`SessionWatcher` changes.

## Report
What changed per finding (file:line), tests added with RED evidence, gate summary + count, anything not verified.
