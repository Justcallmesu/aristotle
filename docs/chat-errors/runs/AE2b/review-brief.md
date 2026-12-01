# AE2 + AE2b review brief (deep, fresh context, READ-ONLY)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md`, `docs/chat-errors/spec.md` (Q140, Q143, P1),
the AE2 brief/report/review (`docs/chat-errors/runs/AE2/build-brief.md`, `build-report.md`, `review-report.md`) and the AE2b
brief/report (`docs/chat-errors/runs/AE2b/build-brief.md`, `build-report.md`).

## Scope
The whole uncommitted Android change (AE2 + AE2b together): `git diff -- android` plus the untracked files under
`android/app/src/main/java/io/github/justcallmesu/aristotle/` (`data/chat/ChatLoadProblem.kt`, `ui/chat/BusyRetry.kt`,
`ui/chat/LoadFailedCopy.kt`) and `android/app/src/test/...` (new tests). Ignore `docs/`.

## Already checked by the PM
- AE2 gate GREEN; mutants M1 (visible gate forced true) and M2 (busy reason mapped away) KILLED.
- AE2b gate and mutants M3 (no release on cancel) / M4 (watcher's claim released too): results in
  `docs/chat-errors/runs/AE2b/pm-gate-mut.out`. Hunt elsewhere.
- The first review's checks that passed (retryNow while online is a no-op, Hermes wire path, mapping, copy args) need no redo
  unless AE2b changed them.

## Check specifically
1. MAJOR-1 closed: `ChatFeed.subscribe` (`data/chat/ChatFeed.kt:121-161`) — every exit path (catch-up throws, refusal,
   link close, cancellation in `catchUp` or in `session.resume`, the replay-epoch recursion at `:150-154`, success). Can a
   claim leak or be double-released? Can the `!fresh` shortcut still mark a chat live without a resume via AE2b's paths?
   Is releasing in `finally` safe against a concurrent `SessionWatcher` claim on the same (generation, profile, id)?
2. The in-flight wait (`ChatViewModel.kt` settled tracking, `BusyRetry.kt:91-104`): can it hang forever (AED5: a load that ends
   without publishing), leak a waiter, or miss ON_STOP/leave? Is P1's display ("holds 15 s") what the code does?
3. Anything AE2b changed outside its brief; the new tests guard what their titles say; no flaky real-time waits.
4. AED4 (timeout keeps its claim, pre-existing): confirm or refute, and say whether AE2's auto-retry makes it more likely
   (does a timeout publish `Unknown`, which does not auto-retry?).

## Rules
READ-ONLY: write only `docs/chat-errors/runs/AE2b/review-report.md`. Experiments only in a scratch COPY under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2b-review/`. No git checkout/restore/stash/reset/commit. Shell: one
simple command per call or a script run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you
started. Do not edit skills, memory or agent config. This is the LAST allowed fix round for AE2: separate real BLOCKER/MAJOR
(wrong user-visible behaviour, a chat that looks live but is not, a hang) from what can be deferred.

## Output
Verdict APPROVED / APPROVED-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line`, evidence, fix.
