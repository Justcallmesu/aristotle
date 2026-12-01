# AE2 review report (deep, fresh context)

Verdict: **CHANGES-REQUIRED**. There is one MAJOR, reproduced in a scratch probe: the 15 s auto-retry can cancel an attempt that is still running, and the next attempt then reports a loaded chat as reattached even though no resume succeeded. The fix is small and stays inside AE2's files. The rest of the change is sound: the cause mapping is confirmed against this PC's Hermes source, the `retryNow()` wake costs nothing while online, the copy placeholders line up and re-entrancy is safe on the main thread.

Scope reviewed: `git diff` of the 8 main files plus the 4 new main files and the 7 test files listed in the brief. Experiments ran only in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2-review/` (a copy of `android/` plus `CHANGELOG.md` and `docs/quotes.json`).

## Findings

### MAJOR-1: an auto-retry that cancels a slow attempt leaves the resume claim behind, and the next retry marks the chat reattached with no resume
- Where: `ui/chat/BusyRetry.kt:84-95` restarts the 15 s timer the moment it fires, so the next retry does not wait for the current attempt's outcome. `ui/chat/ChatViewModel.kt:144-151` (`reload` → `start` → `job?.cancel()`) cancels whatever attempt is in flight. The root cause sits in `data/chat/ChatFeed.kt:124-139`:
  - `resumed.claim(...)` is taken before `catchUp` (`:124-125`).
  - The claim is released only on an `RpcException` (`:137`). A cancellation never releases it.
  - The next attempt on the same socket gets `fresh == false`. When its catch-up succeeds, `:126-128` publishes `problem = null, confirmedGeneration = generation` ("the watcher holds the subscription already") without calling `session.resume`.
- Why it is reachable: `LinkTimings.rpcTimeoutMillis = 15_000` (`data/LinkManager.kt:80`) equals `BusyRetryLogic.INTERVAL_MS`. On a loaded chat (the banner path that AE2 deliberately covers, build report §Auto-retry), any `session.events.since` + `session.resume` pair that takes longer than the interval gets cancelled by the next tick. A manual double tap could already trigger this; AE2 makes it periodic and automatic.
- Evidence (scratch probe `ReviewProbeStaleClaimTest`, real ViewModel, `busyRetryMs = 300`):
  1. The chat loads on socket 1.
  2. Socket 2's resume is refused with `runtime_coordination_required`, which shows the banner.
  3. `onStart()` arms the retry. The first auto-retry's catch-up hangs; the second auto-retry cancels it.
  4. Result: `PROBE resumes=2 ok=1 since=3 confirmed=2`, test passes. Only one resume ever succeeded (on socket 1), yet the feed reads `problem == null`, `confirmedGeneration == 2`. `ChatLive.of` (`ui/chat/ChatText.kt:48`) is then true: the banner disappears, the auto-retry stops, the transcript shows as live and the composer is armed, but Hermes never re-subscribed this socket, so no events arrive.
- Fix:
  - (a) In `ChatFeed.subscribe`, release the claim when the attempt does not finish. Wrap the claim → resume section so that a `CancellationException` calls `resumed.release(generation, sessionId, profile)` when `fresh` and `subscribed(...)` has not run yet, then rethrow.
  - (b) Recommended as well: start the next 15 s only after the attempt's outcome. For example, `ChatBusyRetry` waits until the feed publishes the next refusal (a per-attempt counter, or `retry` returning the attempt's `Job`, which the loop joins) before counting again. Then a retry never overlaps an attempt in flight.
  - Add the probe above as a regression test.

### MINOR-1: `aManualRetryResumesAtOnceAndTheCountdownStartsOver` does not guard what its title says
- Where: `test/.../ui/chat/ChatViewModelBusyRetryTest.kt:128-138`.
- Evidence: the test waits for `busyRetryIn == 60`, which is true immediately after `onStart()`. It then calls `retry()` and asserts `60` again. Without the reset the countdown is still at 60, so the assertion passes either way.
- Mutant M3 (delete `busyRetry.reset()` from `ChatViewModel.retry()`, `ChatViewModel.kt:140`) **survived**: both `ChatViewModelBusyRetryTest` and `ChatBusyRetryTest` stayed green (log `scratch/ae2-review/out-M3.log`). `ChatBusyRetryTest.aManualRetryStartsTheCountdownOver` covers `reset()` only at the unit level, not the ViewModel wiring.
- Fix: pass the already-existing `busySleep` ctor parameter as a rendezvous channel (as in `ChatBusyRetryTest`). Let a few virtual seconds pass, assert `busyRetryIn < 60`, then call `retry()` and assert `60`. This also removes the real-time sleeps from that test.

### MINOR-2: lazy-start window: a job that is stored but not yet started counts as "not running", so two loops can start
- Where: `ui/chat/BusyRetry.kt:67-69` (`running = loop?.isActive == true`) and `:82` (`counting()`).
- Evidence: a `CoroutineStart.LAZY` job reports `isActive == false` until `start()`, and `start()` runs outside the lock (`:78`). If another thread calls `onState` in that window, it creates a second lazy job and overwrites `loop`. The first job then starts, nothing references it, and it retries every 15 s until the ViewModel scope ends, even off screen.
- In production every caller is on Main (`viewModelScope` + `flowOn(background)` only upstream), so this cannot happen there. It can happen in the ViewModel tests, which use `Dispatchers.Unconfined` + real `delay`: the countdown resumes on `DefaultExecutor` while the test thread calls `onStart`/`onStop`. The builder flagged the same risk under "Not verified". `ChatBackground` (`BackgroundControl.kt:124`) has the identical pattern, which predates AE2.
- Fix: treat a stored, unfinished job as running: `loop?.let { !it.isCompleted && !it.isCancelled } == true` in both places.

### NIT-1: the visibility-gated loop skeleton is duplicated
- Where: `ui/chat/BusyRetry.kt:43-82` vs `ui/chat/BackgroundControl.kt:99-139`. Both have the same gate, `visible`, `loop`, LAZY start outside the lock and cancel branch.
- PROJECT.md "Code shape: no duplication". The build brief said to copy the pattern, so this is not a defect of AE2.
- Fix (follow-up ticket): a small `GatedLoop(work, wanted: (Boolean, ChatUiState) -> Boolean, body)` used by both. MINOR-2's fix would then live in one place.

### NIT-2: `busySleep` ViewModel parameter has no caller
- Where: `ui/chat/ChatViewModel.kt:96-97`. Nothing in `src/` passes it.
- Fix: use it in the ViewModel test (MINOR-1) or drop it.

### NIT-3: the countdown ticks `change()` every second on the banner path, where it is never shown
- Where: `ui/chat/BusyRetry.kt:89`; `ui/chat/ChatScreen.kt:350` shows `busyRetryIn` only on the full page.
- On a loaded chat with a busy reattach, `change()` re-runs `PromptSheetLogic.track` / `Outbox.reconcile` / `ComposerLogic.track` every second, and `ChatContentView` recomposes every second. The banner also still says the generic "Couldn't reattach" rather than "busy".
- Cheap today. Fix: publish `busyRetryIn` only when `!feed.loaded`, or let AE3 show it on the banner.

### NIT-4: Indonesian unit and terminology
- `values-in/strings.xml:225`: "Mencoba lagi dalam %1$d dtk". The sentence-style countdowns elsewhere spell out "detik" (`:109`, `:324`); "dtk" is used only in compact labels. Use "detik".
- The new strings say "obrolan", while the same page's existing strings say "percakapan" (`:220-222`). EN likewise mixes "chat" (new) and "conversation" (kept Unknown copy, `values/strings.xml:228-229`, which still says "laptop"/"session" against Q146).
- The build brief asked to keep the Unknown copy, so leave this for AE3 to unify. Otherwise the Indonesian reads naturally.

## Verified, no finding
1. **Re-entrancy and stop paths (check 1).**
   - The countdown's own `change` re-enters `onState`. The LAZY job is stored before `start()`, and `Main.immediate` runs it inline, so the nested call sees it active and starts no second loop.
   - A stale `busyRetryIn` heals itself: any state carrying a countdown while no loop runs is cleared (`BusyRetry.kt:79`). This covers the cancelled loop's last write, because a running loop does not check for cancellation until its next suspend. Mutant M5 (drop `:79`) was killed by 7 tests.
   - Same-cause refusal: the loop continues at 15 s (VM test ≥ 4 resumes; the state change on an equal problem keeps `running`).
   - Success, cause change, offline, `onStop`, `onScreenGone` (M4 killed by `leavingTheScreenEndsTheRetries`) and ON_START restarting at the full 15 s all behave as intended. On ViewModel clear, `viewModelScope` ends the loop.
2. **`retryNow()` while ONLINE (check 2): no cost.**
   - `retryNow` only does `wakes.trySend(Wake.User)` (`LinkManager.kt:174-176`, channel `UNLIMITED` `:117`).
   - The online select (`:424-438`) handles a `User` wake as `else -> null`: no `Watch.Over`, no socket close, no refresh, no history line. `endWhileTrying` (`:480`) and `attempt` (`:301`) also ignore `User`, and `nextRound` drains stale wakes (`:262`), so a wake cannot cut a later backoff.
   - On the PC, each refusal is logged at debug only (`~/.hermes/hermes-agent/gateway/session_controls.py:65`), so there is no log flood.
   - Each retry costs one `session.resume` (plus one `session.events.since` for a loaded chat).
3. **Mapping (check 3).**
   - Confirmed in this PC's Hermes source, which the build report left unverified: `session.resume` raises `RuntimeStoreError('runtime_coordination_required')` from `gateway/session_local_migration.py:335-340` (liveness guard). `session_controls.py:367-372` turns it into `{code: 4001, message: reason, data: {reason}}` via `_refusal_data` (`:22-35`).
   - `profile_mismatch` comes from `_sibling_for` (`:182`, returned at `:309-312`).
   - `ChatLoadProblem.of` checks the reason first, then 4007 / "session not found". Null error gives `Unknown(e.message)`. The `details` text is right.
   - `linkClosed` is unchanged (`ChatFeed.kt:138`).
4. **Loaded chat refused as busy (check 4).** No duplicate subscriptions: each retry cancels the previous feed job, `openChat`/`closeChat` are counted, and a refused fresh resume releases its claim. No flicker: `from` keeps the problem until the outcome. The retry stops once reattached. The exception is the cancelled-attempt path in MAJOR-1.
5. **Copy (check 5).**
   - `chat_busy_retrying %1$d` gets an `Int`. `chat_profile_body %1$s` is called with the name only when one is known; the other bodies have no placeholder and are called without arguments.
   - All 8 keys exist in both locales, and `LoadFailedCopyTest` checks that placeholders match.
   - Q140 intent is met: cause and fix, no blame, no "!".
6. **Tests (check 6).**
   - `ChatBusyRetryTest` is deterministic (rendezvous `sleep` + `Unconfined`).
   - `ChatLoadProblemTest`, `LoadFailedCopyTest`, the two new `ChatFeedTest` cases and the edited `ChatTextTest` / `StatusStackLogicTest` lines guard their titles.
   - The ViewModel tests use real time (30 ms interval, 250 ms "stays" windows, 3 s waits). Flake risk is low, but they inherit MINOR-2's threads.
   - Mutants in scratch: baseline green; M3 survived (MINOR-1); M4 killed; M5 killed.
