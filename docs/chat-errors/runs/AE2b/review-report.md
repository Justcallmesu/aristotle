# AE2 + AE2b review report (deep, fresh context)

Verdict: **CHANGES-REQUIRED**. There is one MAJOR, reproduced in a scratch probe: MAJOR-1 is only partly closed. `ChatFeed`
now releases a cancelled attempt's claim, but `ChatViewModel.start()` cancels the old load without waiting for it. The new
load can therefore take the claim before the old one's `finally` gives it back, and then it uses the `!fresh` shortcut.
On a loaded busy chat, a manual Retry while a resume is out shows the chat as live without any resume in **74 of 400**
trials. The fix is one line plus one test, verified in scratch (0 of 400). Everything else in AE2b works as described:
the claim bookkeeping in `subscribe`, the in-flight wait, ON_STOP and leaving, P1's display, MINOR-1, MINOR-2 and NIT-4.

Paths below are relative to `android/app/src/main/java/io/github/justcallmesu/aristotle/` unless they start with
`android/`. Experiments ran only in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2b-review/`: a copy of
`android/` plus `CHANGELOG.md` and `docs/quotes.json`, the probe `ReviewProbeCancelRaceTest.kt`, and logs
`out-probe.log` and `out-probe-fixed.log`.

## Findings

### MAJOR-1: a manual Retry during an attempt in flight still makes the chat look live without a resume (cancel/claim race)
- **Where:** `ui/chat/ChatViewModel.kt:155-169`. `start()` calls `job?.cancel()` (`:156`), then immediately launches
  the new load. Cancellation is asynchronous:
  - The old load's upstream runs on `background` (`Dispatchers.Default`). Its `finally` at `data/chat/ChatFeed.kt:158-160`,
    which releases the claim, runs only when that coroutine is resumed on a Default thread.
  - The new load's upstream starts on another Default thread and calls `resumed.claim` (`ChatFeed.kt:128`).
  - If the new load claims first, it gets `fresh == false`. A loaded chat then catches up and publishes
    `problem = null, confirmedGeneration = generation` at `ChatFeed.kt:133-135`, with no `session.resume`. The old
    `finally` releases the claim afterwards, so nobody holds it.
- **What the user sees:** the same as the original MAJOR-1. The banner goes away, the auto-retry stops, the composer is
  armed and `ChatLive.of` is true, but Hermes never re-subscribed this socket, so no events arrive.
- **Evidence:** scratch probe `ReviewProbeCancelRaceTest.probe`.
  - Setup: the real ViewModel, scope `Dispatchers.Unconfined` (inline like `Main.immediate`), `background = Dispatchers.Default`,
    and a link whose hanging resume goes through a real `RelayRpc` (so it unwinds through `withTimeout` like production).
  - Steps: load on socket 1; socket 2's resume is refused as busy (banner); `retry()` with the resume hanging; `retry()` again.
  - Result: `PROBE trials=400 shortcut=74 resumedAgain=326 other=0`.
- **When it happens:**
  - A double tap on the banner's Retry while a slow PC answers.
  - A tap while an automatic attempt is out. AE2's auto-retry makes such attempts periodic.
  - Rarely, the automatic retry itself, when it cancels the feed's own untracked re-subscribe after a reconnect
    (build report "Untracked reconnect").
  - The build report calls the manual-Retry restart "safe now because of 1a". It is only safe when the old load has
    finished first.
- **Why the tests miss it:** `ChatFeedTest.kt:273` uses `first.cancelAndJoin()`, so the release always runs before the
  second run. The ViewModel never joins.
- **Fix (verified in scratch):** in `start()`, run the new load only after the old one has finished:
  ```kotlin
  val previous = job
  previous?.cancel()
  ...
  val load = work.launch(start = CoroutineStart.LAZY) {
      previous?.join()
      val self = coroutineContext.job
      ...
  ```
  - Probe with this patch: `shortcut=0 resumedAgain=400 other=0`.
  - `ChatViewModelBusyRetryTest` (6) and `ChatFeedTest` (16) stay green (`out-probe-fixed.log`).
  - `attempt` is set before `start()`, so the busy loop keeps waiting through the join. No new hang.
- **Regression test (deterministic):** a ViewModel test whose link's hanging resume blocks cancellation:
  `try { awaitCancellation() } finally { withContext(NonCancellable) { gate.await() } }`. Call `retry()` twice, then
  assert that the second load calls `session.resume` before publishing `problem == null`, and complete `gate` only after
  that. The link's `finally` runs before `ChatFeed`'s, so the claim stays held until `gate` opens. Without the join the
  new load takes the shortcut every time; with it, the new load waits.

### MINOR-1 (pre-existing, AED4 confirmed): a timeout keeps the claim, and the next manual Retry on a loaded chat takes the shortcut
- **Where:** `data/chat/ChatFeed.kt:145`. `RpcException(null, "...no answer in 15 s")` (`data/RelayRpc.kt:38`) has
  neither `linkClosed` nor `error`, so `fresh` is not released. The same holds for "empty result" (`RelayRpc.kt:36`)
  and "unexpected result" (`ChatFeed.kt:142`).
- **Evidence:** scratch probe `ReviewProbeCancelRaceTest.timeoutProbe`. The chat loads, a busy refusal follows, then a
  resume times out, then the user taps Retry once:
  `afterTimeout.problem=Unknown(session.resume: no answer in 15 s) afterTimeout.busyRetryIn=null resumes=3 problem=null confirmed=2 live=true`.
  No resume was made after the timeout, yet the chat reads as live.
- **Does AE2 make it more likely? Yes, moderately.**
  - Every automatic retry is one more `session.resume` that can time out on a slow PC.
  - Since AE2b, the automatic attempt runs until the 15 s RPC timeout. Before, the next tick cancelled it at the same 15 s.
  - A timeout publishes `ChatLoadProblem.Unknown` (`data/chat/ChatLoadProblem.kt:33`), which does **not** auto-retry
    (`BusyRetryLogic.runs` needs `BusyElsewhere`). The loop stops and the user is left with the generic banner, whose
    natural next step (Retry) hits the shortcut.
  - An unloaded chat is not affected: `caughtUp == null` always resumes.
- **Fix (one line, can be deferred):** in the chat, release a fresh claim on every resume failure, timeout included
  (`if (fresh) resumed.release(...)` at `:145`). The class comment (`ChatFeed.kt:40-41`) notes Hermes reuses the
  subscription, so if the late answer did subscribe, the next resume only costs one snapshot poll. The watcher can keep
  its own rule (`data/SessionWatcher.kt:195,202`). Otherwise, add a board row.

### MINOR-2 (pre-existing, more exposed by the auto-retry): the shortcut also trusts the watcher's claim while its resume is still in flight
- **Where:** `data/chat/ChatFeed.kt:133-135` treats any claim this call did not take as "the watcher holds the
  subscription already". `SessionWatcher.resume` claims before its call (`data/SessionWatcher.kt:198`) and releases on a
  refusal (`:202`).
- **How it happens:** a chat busy in the Desktop is `running`, so each watcher pass (`resumeRunning`, `:188`, on
  `sessions.changed`) claims it, gets refused as busy and releases it. If a chat attempt on the loaded chat claims inside
  that window (one round trip), it publishes live without a resume; the watcher's refusal then frees the claim.
  - Before AE2 this needed a manual tap. The 15 s auto-retry now tries again for as long as the Desktop is busy.
  - Not reproduced. It follows directly from the code.
- **Fix:** the shortcut should require a confirmed subscription, not a claim. That needs a "claimed vs subscribed" state
  in `ResumedSessions`, which is outside AE2's files. Board row.

### NIT-1: `settled` means two different things
- `data/chat/ChatFeed.kt:130` uses `settled` for "the claim is not this call's to release". `ChatViewModel.settled()`
  (`ui/chat/ChatViewModel.kt:172`) and `ChatBusyRetry.settled` mean "no load in flight".
- Suggest renaming the feed's local to `keepClaim`.

## Verified, no finding
1. **Every exit path of `ChatFeed.subscribe` (check 1):**
   - Catch-up cancelled: `catchUp` catches only `RpcException`, so the `CancellationException` reaches the `finally`,
     which releases.
   - Catch-up `RpcException`: returns null, and the full resume follows.
   - Refusal / link close: `settled = true` at `:144`, released once at `:145` as before, so no double release.
   - Cancelled inside `session.resume`: `RelayRpc` catches only `TimeoutCancellationException`, so a job cancel propagates
     and the `finally` releases.
   - Success: `settled = true` at `:149`. There is no suspension point before `subscribed` at `:155`.
   - Epoch recursion (`:150-154`): the outer call is settled, and the inner call releases the outer claim and guards its
     own, so there is no double release. Recursion is only reachable with `fresh == true`, because `caughtUp != null && !fresh`
     returns at `:135`.
   - A claim this call took is never left behind except on the null-error failures (MINOR-1).
2. **Release against a concurrent `SessionWatcher` claim:**
   - While the chat holds the ref, the watcher cannot claim it.
   - The watcher's replay-gap release and `leave()` skip open chats (`SessionWatcher.kt:164`, `ResumedSessions.kt:70`).
   - `closeChat` runs after `subscribe`'s `finally`.
   - A release on an older generation is a no-op (`ResumedSessions.kt:96-98`).
   - So the `finally` only removes this call's own ref. M4 (PM) covers the watcher-held case.
3. **The in-flight wait (check 2):**
   - No AED5 hang in production:
     - A load's first publication is always its outcome (shortcut, refusal or success).
     - A `linkClosed` failure publishes nothing, but the link then always goes offline, which stops the loop, or comes
       up on a new generation (`LinkManager.kt:413` `++generation`, `:459` `failAll`), and the feed re-subscribes and
       publishes.
     - A load that ends with a non-cancellation exception would leave `attempt` set, but in `viewModelScope` that
       already crashes the app.
   - No leaked waiter: `attempt.first` lives inside the countdown job and is cancelled with it.
   - ON_STOP, leaving and offline cancel the loop while it waits in `settled()` and clear the countdown (`BusyRetry.kt:74-83`).
     Guarded by `onStopWhileAnAttemptIsInFlightEndsTheCountdown`.
   - The manual Retry order is right: `reload()` sets the new `attempt`, then `reset()` starts a loop that waits for it.
   - P1 is what the code does: `BusyRetry.kt:93` shows 15, `:94` waits, then `:96-101` count 15..1. "15 s" stays up for
     the answer time plus 1 s.
4. **Scope (check 3):**
   - Compared with the AE2-review snapshot, AE2b changed only `ChatFeed.kt`, `BusyRetry.kt`, `ChatViewModel.kt`,
     `values-in/strings.xml` ("detik") and the three test files. That matches the brief.
   - `ChatScreen.kt`, `LoadFailedCopy.kt`, `ChatLoadProblem.kt` and `values/strings.xml` are unchanged since that review.
5. **Tests (check 3):**
   - `theBusyRetryNeverStartsAnAttemptWhileOneIsInFlight`, `theNextCountdownWaitsUntilTheAttemptInFlightAnswered` and
     `onStopWhileAnAttemptIsInFlightEndsTheCountdown` guard their titles. Virtual time with `Unconfined` is deterministic.
   - The rewritten `aManualRetryResumesAtOnceAndTheCountdownStartsOver` now guards `reset()` (builder's RED log).
   - `aCancelledResumeLeavesNoClaim...` guards the feed's release (M3 killed), but only with `cancelAndJoin`; see MAJOR-1.
   - Removing `attempt.compareAndSet` would hang the countdown and fail the 1c(iii) test.
   - The AE2 ViewModel tests still use real 30 ms intervals and 250 ms "nothing more" windows. These can falsely pass but
     cannot flake into a failure. Accepted in the first review.
6. **MINOR-2 of AE2** (`BusyRetry.kt:89`): `running()` counts a stored LAZY job, and a cancelled job is no longer
   running, so the stale-countdown cleanup (`:83`) still works.

## Summary
| Id | Severity | Where | One line |
|---|---|---|---|
| MAJOR-1 | MAJOR | `ui/chat/ChatViewModel.kt:156-168` | New load can claim before the cancelled one releases, then shortcuts to "live" (74/400); fix: `previous?.join()` first |
| MINOR-1 | MINOR | `data/chat/ChatFeed.kt:145` | AED4 confirmed: timeout keeps the claim; next Retry on a loaded chat shows live without resume; AE2 makes it more likely |
| MINOR-2 | MINOR | `data/chat/ChatFeed.kt:133-135` | Shortcut trusts the watcher's in-flight claim; periodic exposure via auto-retry; needs `ResumedSessions` change (board row) |
| NIT-1 | NIT | `data/chat/ChatFeed.kt:130` | `settled` names two different ideas; rename the feed's local |
