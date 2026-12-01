# AE2c focused re-review (deep, fresh context)

Verdict: **APPROVED-WITH-FINDINGS.** No BLOCKER or MAJOR. The class fix does what Q147 asks: a loaded chat publishes
"live" without a `session.resume` only when Hermes confirmed a subscription on this socket. The join cannot hang or
deadlock and does not reorder states. The reviewer's 400-trial race probe on the new code gives **0 of 400** (it was
74 of 400 on AE2b). Variants also give 0: a triple tap, answers that carry a `subscription_id`, and the join alone with
the class fix reverted. Clearing the ViewModel during a chained join never hung (0 of 200).

The builder's remaining gap is real. It is MINOR, older than AE2c in its shape, and AE2c makes its effect smaller
(MINOR-1). Two more MINOR/NIT findings can wait: one older and not reproduced (MINOR-2), and one new but practically
unreachable in this app (NIT-1).

Paths are relative to `android/app/src/main/java/io/github/justcallmesu/aristotle/` unless they start with `~` or
`docs/`. Hermes paths are in `~/.hermes/hermes-agent`. All experiments ran in
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2c-review/`:
- `android/`, a copy whose sha256 matches the repo for `ChatFeed.kt`, `ChatViewModel.kt` and `ResumedSessions.kt`.
- The AE2b probe `ReviewProbeCancelRaceTest.kt`, unchanged.
- New probes `ReviewProbeAE2cVmTest.kt` and `ReviewProbeAE2cFeedTest.kt`.
- Scripts `probe.sh`, `probes2.sh`, `joinonly.sh` + `mutate.py`.
- Logs `out-probe.log`, `out-probes2.log`, `out-joinonly.log`.

The repo was not touched. The scratch `ChatFeed.kt` was restored after the mutant, and its sha256 matches the repo again.

## Probe results (item 3)
Production-like dispatchers: an `Unconfined` scope (it runs inline like `Main.immediate`), `background = Dispatchers.Default`,
and a hanging resume that goes through a real `RelayRpc`.

| Run | Code | Result |
|---|---|---|
| AE2b probe, unchanged (`probe`) | AE2c | `PROBE trials=400 shortcut=0 resumedAgain=400 other=0` |
| AE2b AED4 probe (`timeoutProbe`) | AE2c | `resumes=4 ... live=false`. After the timeout a real resume follows (AE2b: `resumes=3 ... live=true`) |
| Triple tap (`PROBE-TRIPLE`) | AE2c | `trials=400 shortcut=0 resumedAgain=400 other=0` |
| Answers carry `subscription_id` (`PROBE-IDS`) | AE2c | `trials=400 shortcut=0 resumedAgain=400 other=0` |
| ViewModel cleared during a chained join, 3 taps + `onStart` (`PROBE-CLEARED`) | AE2c | `trials=200 hung=0 maxMs=2` |
| Join only: class fix reverted to `!fresh` (`mutate.py`) | AE2c minus class fix | `probe` 0/400, `TRIPLE` 0/400, `IDS` 0/400, `CLEARED hung=0 maxMs=6` |

The two layers each close the race on their own under these dispatchers. The existing suites stay green in the scratch
copy: `ChatFeedTest` 18, `ChatViewModelBusyRetryTest` 8, `ResumedSessionsTest` 8, `SessionWatcherTest` 15, 0 failures.

## Verified, no finding
1. **No live chat without a confirmed subscription (item 1):**
   - Only two publications clear `problem`:
     - the shortcut at `data/chat/ChatFeed.kt:138-141`, gated on `ResumedSessions.isSubscribed`;
     - a successful real resume at `:160`.
   - `isSubscribed` (`data/ResumedSessions.kt:50-52`) reads `subscriptions`. Only `subscribed()` writes that map
     (`:40-44`), and only for a claimed ref with a non-empty id. `release` (`:34`), `leave` (`:80`) and a socket switch
     (`:110`) clear it.
   - `isSubscribed` has no side effect on the generation, so a newer socket that has not been claimed yet reads false.
   - So a bare claim (the watcher's in flight, a timeout's, or a cancelled attempt's) never takes the shortcut. An older
     Hermes that sends no id always resumes.
   - The one remaining "live without subscription" path is older than AE2c (MINOR-2).
2. **No claim leak, and the chat never releases the watcher's claim:**
   - `ownClaim = fresh` (`ChatFeed.kt:135`). It is cleared only after a successful answer (`:152`), with no suspension
     point before `subscribed` (`:159`).
   - Every `RpcException` returns with `ownClaim` intact (`:148-151`), and so does a cancellation. The `finally`
     (`:162-164`) then releases this call's claim only.
   - The epoch rebuild passes `releaseFirst = fresh` (`:156`):
     - With its own claim, the inner call releases and reclaims, and then owns the claim.
     - With the claim held elsewhere, the inner call finds it held, runs a full resume and leaves the claim alone.
     - The inner call has `caughtUp == null`, so it never takes the shortcut.
   - The replay-gap path still releases whoever holds the claim (`releaseFirst = rebuild`). That is correct: Hermes
     ended the socket's subscription, not one holder's.
   - Read and confirmed. The rebuild with the claim held elsewhere has no dedicated test, as the builder says.
3. **A double resume is harmless. The builder's Hermes citations are correct:**
   - `gateway/session_controls.py:136-165`: one `AuthorityConnection` per socket, with one `Principal` whose
     `transport_id` is a uuid (`:154-156`).
   - `:668-674`: `refresh_resumed_policy(attached=...)` runs, then `authority.attach(self.actor, ...)`, then the id is
     stored.
   - `gateway/session_authority.py:357-361`: under `event_stream.lock`, the same actor gets its existing subscription key
     back.
   - `:369-371`: `catch_up` runs only when the transport is not already in the fan-out.
   - `tui_gateway/transport.py:168-175`: `attach` returns `False` with no new peer when the peer is already attached.
   - A resume that overlaps another one costs one more policy refresh (`attached=False`).
     `gateway/session_policy_refresh.py:245-260` says it "never fails the resume" (best effort, compare-and-swap).
   - The busy refusal (`runtime_coordination_required`) happens in `resolve_local_target` (`session_controls.py:639-642`
     → `gateway/session_local_migration.py:333-340`), before `attach` (`:672`). A refused resume therefore never
     detaches an existing subscription.
4. **The join (item 2), `ui/chat/ChatViewModel.kt:157-174`:**
   - **It cannot join itself.** `previous` is read before `job = load`.
   - **The chain is finite.** Each load waits for its predecessor, and the first one unwinds promptly: `RelayRpc.call` is
     cancellable (`data/RelayRpc.kt:28-41`), and the only other `NonCancellable` in `main/` is in `AppUpdates.kt:374`.
   - **Clearing the ViewModel mid-join** ends every load. `withContext(NonCancellable)` returns after the join and then
     throws the cancellation (`PROBE-CLEARED` 0/200 hung, at most 6 ms).
   - **The busy loop keeps working.** `attempt` is the newest load, and `settled()` waits for it. The newest load
     publishes after the join, so the busy loop neither hangs nor double-fires.
   - **Reading `state.value.feed` after the join is correct.** It is the last state the old load published. A cancelled
     load publishes nothing after `cancel()` runs on the main thread, so in practice it equals the old read, with no
     visible reorder. Until the join ends, the banner just stays as it was, for milliseconds.
   - **Was `NonCancellable` needed?** Yes. The builder's M1 shows why, and `PROBE-TRIPLE` agrees.
5. **The timeout release (MINOR-1 of AE2b):**
   - Any failed resume now gives back this call's claim. AED4 is closed (`timeoutProbe`: 4 resumes, not live).
   - If the late answer did subscribe, the next resume is a snapshot poll on the same attachment (point 3).
6. **The PM mutants M5 and M6** (`docs/chat-errors/runs/AE2c/pm-gate-mut.out`) are killed by the tests their titles
   claim. The ViewModel tests' fake answers carry no `subscription_id`, so the (a) tests check the join (the count of
   resumes before `unwound`) rather than the shortcut. With both layers in place, that is the right thing to check.

## Findings

### MINOR-1 (builder's residual, confirmed; older than AE2c in shape, smaller effect now): the watcher's refusal drops a claim the chat's successful resume relies on
- **Where:** `data/SessionWatcher.kt:202` releases on any refusal. `data/ResumedSessions.kt:31-35` removes both the claim
  and the recorded `subscription_id`.
- **Sequence:**
  1. The watcher claims and its resume is out.
  2. The loaded chat does a real resume (`omit_messages`), Hermes accepts it, and `subscribed()` records the id under
     the watcher's claim.
  3. The watcher's resume is refused, so the watcher releases.
  4. The chat stays live with `confirmedGeneration` set and its events flowing. But `requestFor` is false, so
     `ChatFeed.kt:91` drops `sudo`/`secret`/batch-clarify/vault server requests, and the watcher's `ours()`
     (`SessionWatcher.kt:150`) drops them too, so no notification is sent either. Approval and clarify events are not
     affected.
- **Evidence:** `ReviewProbeAE2cFeedTest.watcherRefusalAfterTheChatResumedDropsTheClaim` prints
  `mid[isSubscribed=true requestFor=true] afterRelease requestFor=false prompts=0 live=true confirmed=2`.
- **How likely:**
  - The watcher's resume was sent first, so the busy state has to flip to free between the two calls. That is exactly
    when the Desktop lets go, and the chat's 15 s auto-retry and the watcher's `sessions.changed` pass both run during
    a busy Desktop.
  - It heals on the next watcher pass that finds the session `running`: `Subscriptions.toResume` picks it again because
    it is no longer in the snapshot. A sudo prompt raised before that pass is not shown until the next resume.
- **Older or new?** The shape is older: a shared claim with no owner, released by one party while another relies on it.
  Before AE2c the chat took the shortcut on the watcher's bare claim, and the same refusal left it live with no
  subscription at all (AE2b MINOR-2). AE2c reduces the effect to "server requests hidden until the next resume".
- **Fix (deferrable, board row):** the watcher's refusal should not end a subscription Hermes confirmed on this socket,
  since a refusal never detaches (Verified 3). One line at `SessionWatcher.kt:202`:
  `if ((e.linkClosed || e.error != null) && !resumed.isSubscribed(generation, id, profile)) resumed.release(...)`.
  Add a test: the watcher claims, the chat's resume records `sub`, then the watcher's resume is refused, and the
  sudo request is still shown.
  - An alternative, chat-side only: after a successful resume with `!fresh`, claim if the claim is free, then call
    `subscribed`.

### MINOR-2 (older than AE2c, not reproduced): a replay gap that arrives while an open chat's feed is idle leaves a stale confirmed id
- **Where:**
  - `SessionWatcher.kt:164` ignores `session.replay_gap` for an open chat.
  - `ChatFeed` sees a gap only inside `applyUntilGap` (`ChatFeed.kt:107-111`), and its collector is cancelled after a
    failed `subscribe` (`:98-103`).
- **Sequence:**
  1. The watcher holds a confirmed subscription.
  2. The chat's own attempt fails, for example on a timeout.
  3. Hermes retires the socket's subscription on overflow (`gateway/session_authority.py:389-395`,
     `gateway/session_events.py:66-73`).
  4. Nobody releases, so the id stays recorded.
  5. A Retry on the loaded chat catches up and takes the shortcut (`:138`): the chat is live with no subscription.
- **How likely:** it needs a watcher-confirmed subscription, a failed chat attempt and a 4 MB backlog overflow, all in
  one socket. Very rare.
- **Older or new?** Older: before AE2c a bare claim was enough. Not reproduced; it follows from the code.
- **Fix (deferrable):** at `SessionWatcher.kt:164`, release on a gap even for an open chat, and only skip the resume:
  `if (resumed.release(generation, id, profile) && !resumed.chatOpen(id, profile)) scope.launch { resume(id) }`.
  An active chat's own rebuild then finds nothing to release and claims as before.

### NIT-1 (new in AE2c, practically unreachable here): the shortcut taken on this call's own fresh claim still releases it in `finally`
- **Where:** `data/chat/ChatFeed.kt:138-140` returns with `ownClaim == true` when `fresh`. Then `:163` releases the
  claim and, through `ResumedSessions.kt:34`, the confirmed id.
- **How it happens:** only when another party calls `subscribed()` under this call's fresh claim during its catch-up.
- **Evidence:** `ReviewProbeAE2cFeedTest.shortcutWithOwnClaimReleasesTheConfirmedSubscription`, with two `ChatFeed`s
  of one session:
  `before[isSubscribed=true requestFor=true] after[isSubscribed=false requestFor=false snapshot=[]] aPrompts=0 bPrompts=0 aLive=true`.
- **Why it is practically unreachable:**
  - The app has one chat route (`ui/AristotleApp.kt:659-681`), and a new ViewModel starts unloaded, so it never takes
    the shortcut.
  - The same ViewModel's old load is serialised by the join.
  - The watcher calls `subscribed` only under its own claim.
  - Before AE2c a fresh claim always resumed, so this is new, but latent.
- **Fix (one line, optional now):** set `ownClaim = false` in the shortcut branch before `publish`. A confirmed
  subscription now stands behind the claim.

## Summary
| Id | Severity | Where | One line |
|---|---|---|---|
| MINOR-1 | MINOR (defer, board row) | `data/SessionWatcher.kt:202`, `data/ResumedSessions.kt:31-35` | Builder's residual confirmed: the watcher's refusal drops the claim and id the chat's real resume relied on; sudo/secret hidden until the next resume. Older in shape, smaller effect now |
| MINOR-2 | MINOR (defer) | `data/SessionWatcher.kt:164`, `data/chat/ChatFeed.kt:98-111` | Replay gap while an open chat's feed is idle is dropped by both, so a stale id lets a later Retry take the shortcut. Older, very rare, not reproduced |
| NIT-1 | NIT | `data/chat/ChatFeed.kt:138-140,163` | Shortcut on its own fresh claim still releases the claim and the confirmed id. New, but needs two feeds of one session. Fix: `ownClaim = false` in the branch |

Probe count: **0 / 400** (AE2b: 74 / 400). Triple tap 0/400, with ids 0/400, join alone 0/400, cleared mid-join 0/200 hung.
