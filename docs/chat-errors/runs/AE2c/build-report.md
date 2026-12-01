# AE2c build report: no "live" chat without a confirmed `session.resume`

Result: **done, gate GREEN.** `GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2c/gate-self` →
`SKIP server (0) / PASS android (0) / PASS licences (0) / SKIP scripts (0)`. Unit tests: **1529, 0 failures, 0 errors,
0 skipped** (198 suites; AE2b had 1524, plus 5 new). Lint: 0 errors, and no lint finding in any file this round touched. No
suppressions added. `SessionWatcher.kt` is unchanged.

Paths are relative to `android/app/src/main/java/io/github/justcallmesu/aristotle/` unless they start with `android/`,
`docs/` or `~`. Scratch work is in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2c/`: `pre/` holds the
pre-edit copies (sha256 in `pre-sha.txt`), and there is a copy of `android/`, plus `red.sh`, `mut.sh`, their logs and summaries.

## 0. Hermes idempotency check (done first, read-only, `~/.hermes/hermes-agent`)
A second `session.resume` for a session that is already subscribed on the same socket, or is being subscribed there,
**reuses the subscription**. It does not refuse, and it does not open a second event stream:
- **One actor per socket.** `gateway/session_controls.py:136-165`: each socket has one `AuthorityConnection` with one
  `Principal`, whose `transport_id` is a uuid (`:154-156`). Every resume on that socket is sent as the same actor.
- **Resume attaches through that actor.** `session_controls.py:609-674`: `resume()` → `authority.attach(self.actor, ref, ...)`
  (`:672-673`). It then stores the id it got (`:674`).
- **Same subscription id.** `gateway/session_authority.py:357-361`: under `live.event_stream.lock`,
  `subscription = next((key for key, member in live.subscribers.items() if member == actor), None) or uuid4`. The same
  actor gets back its existing key, so there is no second subscriber entry.
- **No second stream.** `session_authority.py:369-371`: the replay catch-up runs only when the socket is not yet in the
  fan-out (`not fanout.contains(transport)`). `fanout.attach(transport)` then reaches `tui_gateway/transport.py:168-175`,
  which returns `False` with no new peer when the transport is already attached.
- **Two resumes in flight at once** are serialised by the same lock (`:357`). The second one finds the key the first
  one stored.
- **No refusal path.** Nothing in `resume()` refuses an already-subscribed session. The comment at
  `session_controls.py:664-666` calls a repeat resume "a snapshot poll on this attachment".
- **Cost only:** a resume that overlaps one still in flight sees `attached=False` at `:668`, because `subscriptions` is
  set only at `:674`. It re-reads the config-derived local policy once more. That is not a refusal and not a duplicate stream.

Idempotent, so I did not need to stop.

## 1. Class fix: take the shortcut only on a confirmed subscription
- `data/ResumedSessions.kt:46-52`: new query `isSubscribed(generation, id, profile)`. It is true only when this socket's
  `subscriptions` map has the ref. `subscribed()` (`:40-44`) writes that map only for a claimed ref with a non-empty
  `subscription_id`. The query reads `this.generation` and has no side effect on the socket switch. Nothing else in the
  file changed.
- `data/chat/ChatFeed.kt:138`: the shortcut is now `caughtUp != null && resumed.isSubscribed(...)`. It was `&& !fresh`.
- **Claim held by someone else, not confirmed** (`:142-161`): the chat does a real `session.resume` (`omit_messages`
  when caught up, as before). It does not take or release that claim, because `ownClaim` starts as `fresh == false`.
  On success, `subscribed()` (`:159`) records the id while the holder's claim stands.
- **Older Hermes without a `subscription_id`:** nothing is recorded, so the next attempt resumes again and never
  takes the shortcut (`:158` comment, guarded by `ResumedSessionsTest.aClaimedSessionIsSubscribedOnlyOnceHermesGaveItsSubscriptionId`).
- **Epoch-mismatch rebuild** (`:153-157`): before this change it could only be reached with `fresh`. Now it can also be
  reached when someone else holds the claim. A new parameter `releaseFirst` (`:131-132`, default `rebuild`) handles
  this: the rebuild gives back only this call's own claim (`releaseFirst = fresh`). With the claim held elsewhere, the
  inner call finds it held and does a full resume without touching it. The replay-gap path is unchanged
  (`releaseFirst = rebuild = true`).
- **Class KDoc** `ChatFeed.kt:42-44` and **function KDoc** `:121-130` now state the rule and cite the Hermes lines above.

## 2. Join the previous load (MAJOR-1)
`ui/chat/ChatViewModel.kt:157-173`: `val previous = job; previous?.cancel()`. The new LAZY load first runs
`withContext(NonCancellable) { previous?.join() }` (`:164`) and only then reads `state.value.feed` and collects. Imports `:33`, `:44`.
- **Why `NonCancellable`:** with a plain `join()`, a double tap cancels the load that is still waiting. That load ends
  at once, so the third load waits only for it and not for the first attempt, which is still unwinding and still holds
  the claim. Mutant M1 below shows this. With `NonCancellable`, a cancelled waiting load still waits for its
  predecessor, and `withContext` then throws its cancellation, so loads chain.
- **AE2b's in-flight tracking is unchanged:** `job`/`attempt` are still set before `load.start()`, and `settled()`
  still waits on `attempt`. The busy loop keeps waiting through the join.
- **`from` is read after the join**, so the new load starts from the last state the old load published. The old code
  read it at the tap.

## 3. Any failed resume gives back this call's claim (MINOR-1 / AED4)
`data/chat/ChatFeed.kt:146-151` + `:162-164`: the `catch` no longer filters on `linkClosed || error != null`. Every
`RpcException` returns with `ownClaim` still true, so the `finally` releases a claim this call took. That covers a
refusal, a link close, a timeout (`RelayRpc.kt:38`), an empty result and an "unexpected result". A claim held by
someone else is never released (`ownClaim == false`).
- **Small order change:** on failure, the problem is published before the `finally` releases the claim. Before, it was
  released first. With the join in step 2, a following load always starts after the release.

## 4. NIT-1
The feed's local `settled` is now `ownClaim` (`ChatFeed.kt:135`). Its sense is inverted: true means "this call's claim,
still to give back". So it no longer collides with `ChatViewModel.settled()` / `ChatBusyRetry.settled`.

## 5. SessionWatcher
**No change.** The class fix sits entirely on the chat side. The watcher never shortcuts, and its own rules can stay:
claim before the call, release on a refusal or link close, and keep the claim on a timeout ("may have subscribed").
The chat no longer trusts an unconfirmed claim, whoever holds it. Case (c) is closed without touching the watcher.

## Tests
New or changed tests are under `android/app/src/test/java/io/github/justcallmesu/aristotle/`:

| Case | Test | Determinism |
|---|---|---|
| (a) | `ui/chat/ChatViewModelBusyRetryTest.aRetryWhileAResumeIsOutWaitsForTheCancelledAttemptThenResumes` (`:221`) | `Unconfined` everywhere. The fake link's `stuck` resume (`:56-68`) waits in `awaitCancellation()` and, once cancelled, unwinds only after the test completes `unwound` (`withContext(NonCancellable) { unwound.await() }`), so the old attempt holds the claim until the test releases it. No sleeps decide the outcome. |
| (a) double tap | `...aDoubleTapWhileTheCancelledAttemptUnwindsStillWaitsForIt` (`:242`) | Same setup, three taps |
| (b) | `data/chat/ChatFeedTest.aTimedOutResumeLeavesNoClaimSoARetryOnTheLoadedChatResumesAgain` (`:287`) | `RpcException(null, "…no answer in 15 s")` with the link up. Asserts the claim is gone, then a Retry does `events.since` + a real `session.resume` |
| (c) | `data/chat/ChatFeedTest.aWatcherClaimIsNoSubscriptionUntilHermesConfirmedIt` (`:320`) | The watcher claims with no `subscribed`, and the chat really resumes (`omit_messages`) and leaves the watcher's claim. After `subscribed(..., "sub-w")`, a Retry on the same socket only catches up |
| query | `data/ResumedSessionsTest.aClaimedSessionIsSubscribedOnlyOnceHermesGaveItsSubscriptionId` (`:89`) | Claim only, an empty id, another profile, another socket and a release all return false |

**What (a) checks:**
- Load on socket 1. On socket 2 the resume is refused as busy. Retry: that resume hangs. Retry again.
- Before `unwound` opens: still `BusyElsewhere`, and still 3 resumes, so no shortcut.
- After it opens: 4 resumes, `problem == null`, `confirmedGeneration == 2`, and the claim is held on socket 2.

**Changed existing test:** `ChatFeedTest.whenTheWatcherAlreadyResumedOnTheNewSocketTheCatchUpIsEnough` (`:245`) gains
`resumed.subscribed(2, session, null, "sub-w")`.
- Why: its premise was "the watcher already resumed". Before AE2c a bare claim stood for that. After the class fix,
  "resumed" means Hermes answered with a subscription id, so the test now sets up exactly that.
- It still asserts the title: `[session.resume, session.events.since]`, so the catch-up alone is enough.
- All other existing ChatFeed / SessionWatcher / BusyRetry tests are unchanged and green.

**RED on the current tree** (scratch copy with the pre-AE2c main sources; sha256 matched `pre/`; `red.sh`, log `out-red.log`, `red-summary.txt`):
```
ChatFeedTest > aTimedOutResumeLeavesNoClaimSoARetryOnTheLoadedChatResumesAgain FAILED   expected:<[]> but was:<[s1]>
ChatFeedTest > aWatcherClaimIsNoSubscriptionUntilHermesConfirmedIt FAILED             expected:<[session.events.since, session.resume]> but was:<[session.events.since]>
ChatViewModelBusyRetryTest > aDoubleTapWhileTheCancelledAttemptUnwindsStillWaitsForIt FAILED   (assertTrue BusyElsewhere: the shortcut showed it live)
ChatViewModelBusyRetryTest > aRetryWhileAResumeIsOutWaitsForTheCancelledAttemptThenResumes FAILED (same)
26 tests completed, 4 failed
```
The changed watcher test was green on the old tree too. The `ResumedSessionsTest` case is for a new API, so it has no RED run.

**Mutants on the fixed tree** (scratch copy, `mut.sh`, `mut-summary.txt`; baseline 34/34 green; the sources were
restored and their sha256 matched the repo afterwards):

| Mutant | Killed by |
|---|---|
| M1: `previous?.join()` without `NonCancellable` | the double-tap test |
| M2: no join | both (a) tests |
| M3: shortcut back on `!fresh` | (c) |
| M4: a timeout keeps the claim | (b) |

## Not verified
- **Live Hermes and the phone:** not run (no adb). The idempotency check is a source reading of this PC's Hermes, not a live run.
- **Production dispatchers:** the ViewModel tests run on `Unconfined`, not `Main.immediate` + `Default`. The reviewer's
  400-trial probe was not re-run.
- **Residual edge, not covered:** the chat's own resume succeeds while someone else holds the claim, and then the
  watcher's in-flight resume is refused, so the watcher releases. The release drops the claim and the recorded id
  (`ResumedSessions.release`).
  - The chat is subscribed in Hermes, but `requestFor` is false until the next resume, so a sudo/secret server request
    for it is not shown.
  - Both resumes go to the same session on the same socket, so diverging answers need the busy state to change between
    them. The previous shortcut had the same gap, with no resume at all.
  - Possible follow-up: after a successful resume, take the claim if it is free.
- **Epoch rebuild with the claim held elsewhere:** the `releaseFirst = fresh` choice for this path has no dedicated test.
