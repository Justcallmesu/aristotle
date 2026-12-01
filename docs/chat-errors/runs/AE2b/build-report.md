# AE2b build report (fix round for AE2 review CHANGES-REQUIRED)

Result: all four findings fixed. `GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2b/gate-self`
is **GREEN**: `SKIP server / PASS android / PASS licences / SKIP scripts`. Unit tests: **1524, 0 failures, 0 errors,
0 skipped** (summed from `app/build/test-results/testDebugUnitTest/TEST-*.xml`). Paths below are relative to
`android/app/src/main/java/io/github/justcallmesu/aristotle/` unless they start with `android/`.

## Changes per finding

### MAJOR-1a: a cancelled attempt gives its claim back (`data/chat/ChatFeed.kt:121-161`)
- `subscribe` now wraps everything after `resumed.claim` in `try/finally` (`:131-160`).
- A local `settled` (`:130`) starts as `!fresh`, so a claim the watcher holds is never released here.
- `settled` becomes true at two points:
  - when the resume is refused (`:144`); the release on `linkClosed || error != null` at `:145` is unchanged;
  - when the resume answered (`:149`), with no suspension point before `resumed.subscribed` (`:155`).
- The epoch-mismatch rebuild (`:150-154`) counts as settled because the rebuild call releases this claim and takes
  its own. So the outer `finally` never releases a claim the inner call or the watcher took in between.
- `finally` (`:158-160`) releases only when `!settled`. That means this call took the claim (`fresh`) and ended,
  cancellation included, before the resume answered. `CancellationException` keeps propagating.
- `ResumedSessions` and `SessionWatcher` are unchanged.

### MAJOR-1b: the auto-retry never cancels an attempt in flight
- `ui/chat/ChatViewModel.kt:118-119`: new `attempt: MutableStateFlow<Job?>`, the load that `start()` began and whose
  outcome has not been published yet.
- `start()` (`:155-169`):
  - launches the load `LAZY`, stores it in `job` and `attempt`, then starts it. With an immediate or Unconfined
    dispatcher the first outcome can arrive before `launch` returns.
  - the collector clears `attempt` with `compareAndSet(self, null)` after the first published state (`:163`), so a
    late emission from a cancelled load cannot clear a newer one.
- `settled()` (`:171-174`) suspends until `attempt` is null. It is passed to `ChatBusyRetry` (`:114`).
- `ui/chat/BusyRetry.kt`:
  - new constructor parameter `settled: suspend () -> Unit` (`:41-42`); KDoc updated (`:32-34`).
  - `countdown()` (`:91-104`) first shows the full interval (`busyRetryIn = 15`, `:93`), then waits for `settled()`
    (`:94`), then counts the 15 s and retries. The next countdown therefore starts only after the previous attempt
    published success or a refusal. A link end is covered too: offline stops the loop, and when the link is back the
    loop waits for the feed's outcome on the new socket.
- A manual Retry still restarts: `retry()` → `reload()` cancels the load (safe now because of 1a), and `reset()`
  restarts the loop, which waits for the new load.
- What the user sees (Q143): while an attempt is out, the busy page keeps "Retrying in 15 s" instead of counting. For
  a normal sub-second answer this looks the same as before (the countdown snapped back to 15 at once). Only a slow PC
  shows 15 s held until Hermes answers. The interval becomes 15 s + answer time, which fits "about every 15 s". I did
  not stop for this, because it is the least visible option. The alternatives were hiding the line while waiting (the
  Retry button would jump every 15 s) or keeping the stale "1 s". PM: please confirm.

### MINOR-1: the ViewModel's manual-retry test now guards `reset()`
- `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/chat/ChatViewModelBusyRetryTest.kt:147-161` runs on
  the `busySleep` virtual clock: a rendezvous `Channel`, helpers `virtual()` and `pass()` at `:70-82`. This also closes
  NIT-2, since the parameter is now used.
- The test lets 10 s pass (asserts 5 s left), calls `retry()`, then asserts the countdown is back at 15 and no
  automatic resume happens within the next 14 s. The test no longer uses real-time sleeps.

### MINOR-2: a stored but unstarted (LAZY) loop counts as running (`ui/chat/BusyRetry.kt:71,86,88-89`)
- New `Job?.running() = this != null && !isCompleted && !isCancelled` (`:89`), used by `onState` (`:71`) and
  `counting()` (`:86`).

### NIT-4 (`android/app/src/main/res/values-in/strings.xml:225`)
- "Mencoba lagi dalam %1$d dtk" → "Mencoba lagi dalam %1$d detik".

## Tests added (test root `android/app/src/test/java/io/github/justcallmesu/aristotle/`)
| Test | Guards |
|---|---|
| `data/chat/ChatFeedTest.kt:255` `aCancelledResumeLeavesNoClaimSoTheNextAttemptResumesAgain` | 1c(i): loaded busy chat on socket 3; the first `states()` run's resume hangs; the collector is cancelled; the next run on the same feed performs `events.since` **and** `session.resume`, and only then publishes confirmed (problem null, generation 3). |
| `data/chat/ChatFeedTest.kt:285` `aCancelledAttemptLeavesTheWatchersClaimAlone` | 1c(ii): the watcher's claim (taken before the chat) is still in `resumed.snapshot(1)` after a cancelled chat resume. |
| `ui/chat/ChatViewModelBusyRetryTest.kt:166` `theBusyRetryNeverStartsAnAttemptWhileOneIsInFlight` | 1c(iii), real ViewModel, virtual time: the automatic retry's resume answers only after 20 s. `pass(20)` consumes **0** seconds and no third resume starts; after the answer the countdown runs 15 s and then retries. |
| `ui/chat/ChatViewModelBusyRetryTest.kt:147` `aManualRetryResumesAtOnceAndTheCountdownStartsOver` (rewritten) | MINOR-1. |
| `ui/chat/ChatBusyRetryTest.kt:177` `theNextCountdownWaitsUntilTheAttemptInFlightAnswered` | 1b at unit level (rendezvous clock). |
| `ui/chat/ChatBusyRetryTest.kt:194` `onStopWhileAnAttemptIsInFlightEndsTheCountdown` | ON_STOP while waiting clears the countdown; nothing retries afterwards. |

`ChatBusyRetryTest` passes the new `settled` parameter: a `MutableStateFlow` that "slow" retries leave set.

## RED evidence (scratch copies only; the repo was never mutated for this)
Scratch dir: `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2b/`. Pre-edit copies of every edited file are in
`pre/`.

- **1c(i) and 1c(iii) on the unfixed AE2 code** (`red/`: copy of `android/` taken before any edit, plus the new
  `ChatFeedTest` and `ChatViewModelBusyRetryTest`). Log `red-old-code.log`: `34 tests completed, 2 failed`.
  - `aCancelledResumeLeavesNoClaimSoTheNextAttemptResumesAgain`:
    `expected:<[session.events.since, session.resume, session.events.since, session.resume]> but was:<[session.events.since, session.resume, session.events.since]>`.
    This is the `!fresh` shortcut: no second resume.
  - `theBusyRetryNeverStartsAnAttemptWhileOneIsInFlight`: `expected:<0> but was:<20>`. The old loop kept counting
    during the in-flight resume.
  - `aCancelledAttemptLeavesTheWatchersClaimAlone` passes on the old code too, as expected: it guards against an
    over-eager release, not the original bug.
- **MINOR-1** (`red-m1/`: copy of the fixed `android/` with the `busyRetry.reset()` line deleted from
  `ChatViewModel.retry()`). Log `red-m1-no-reset.log`: `36 tests completed, 1 failed`,
  `aManualRetryResumesAtOnceAndTheCountdownStartsOver` `expected:<15> but was:<5>` (`ChatViewModelBusyRetryTest.kt:158`).
- The fixed repo with the targeted classes: `green-targeted.log`, BUILD SUCCESSFUL (ChatFeedTest 16, ChatBusyRetryTest
  14, ChatViewModelBusyRetryTest 6, all pass).

## Gate
- `docs/chat-errors/runs/AE2b/gate-self/gate-summary.txt`: SKIP server, PASS android, PASS licences, SKIP scripts.
  `gate-android.log`: BUILD SUCCESSFUL in 9m 5s.
- Tests: 1524 passed, 0 failed.
- Lint: `lint-results-debug.xml` reports no issue in `ChatFeed.kt`, `BusyRetry.kt` or `ChatViewModel.kt`. The only
  `values-in/strings.xml` issue is the existing `TypographyDashes` on `cron_form_advanced_help`, which this round did
  not touch. No compiler warnings for the changed files. No suppressions added.

## Not verified / for the PM
- **The timeout path still keeps the claim.** A resume that times out (`RpcException(null, "no answer in 15 s")`,
  `RelayRpc.kt:38`, neither `linkClosed` nor `error`) keeps its claim, as the brief asked (`ChatFeed.kt:145` unchanged;
  `SessionWatcher.kt:202` has the same rule). The next attempt on that socket then takes the `!fresh` shortcut and shows
  the chat live without a confirmed resume. This is the same symptom as MAJOR-1, through a timeout instead of a cancel.
  It may be intended (the late answer may have subscribed), but it is worth a board row.
- **Untracked reconnect.** "In flight" tracks only loads begun by `start()`. On a loaded, busy-refused chat, the feed's
  own re-subscribe after a reconnect is not tracked, so the 15 s retry can still cancel it. That is now harmless: the
  claim is released by 1a and the next attempt resumes for real. I did not track it because doing that from the link
  collector would race the feed thread and could leave the loop waiting forever.
- **A load that never publishes.** If a load's resume fails with `linkClosed` while `LinkState` stays Online, it
  publishes nothing and the auto-retry waits until the link changes or the user taps Retry. Before this round the
  retry would have fired after 15 s. I did not reproduce this; the LinkManager sets the state offline after the
  socket closes.
- **MINOR-2 has no dedicated test.** The LAZY window needs two threads and cannot be shown deterministically. The
  change is a one-line predicate.
- Not run on a device (no adb this round).
