# AE2d review (deep, fresh context)

Verdict: **CHANGES-REQUESTED (one MAJOR).** The two AE2d edits are correct and safe: no claim can now leak, and
NIT-1 is closed. But the watcher guard only helps when the chat's accepted resume is answered **before** the
watcher's refusal. Hermes answers a socket's `session.resume` calls in the order they arrive, and the watcher's call
always goes out first. So in the race MINOR-1 describes, the refusal comes back first, and the user still loses the
sudo/secret prompt: it is hidden in the chat and no notification is posted (MAJOR-1). A one-line chat-side fix closes
both orders. It was tried in scratch, and every suite stays green.

Paths are relative to `android/app/src/main/java/io/github/justcallmesu/aristotle/` unless they start with `~`,
`docs/` or `android/app/src/test`. Hermes is in `~/.hermes/hermes-agent`. All experiments ran in
`~/.hermes/profiles/pm/cache/scratch/ae2d-review/`:
- `android/`, a copy whose sha256 matches the repo for `SessionWatcher.kt`, `ChatFeed.kt`, `ResumedSessions.kt` and
  `ChatViewModel.kt`. The scratch `ChatFeed.kt` was restored after the fix trial, and its sha256 matches again.
- The AE2b and AE2c probes, unchanged.
- The new probe `ReviewProbeAE2dTest.kt`, which runs the **real** `SessionWatcher` and `ChatFeed` on one
  `ResumedSessions` and one link. Each resume answer is held until the probe releases it.
- Scripts `copy.sh`, `probes.sh`, `runs.sh`, `fix.py`; logs `out-probes.log`, `out-current.log`, `out-fixed.log`.

The repo was not touched, apart from this report.

## Probe results
| Probe | Code | Result |
|---|---|---|
| AE2b `PROBE` / `PROBE-TRIPLE` / `PROBE-IDS` | AE2d | 0/400 each (unchanged) |
| `PROBE-CLEARED` | AE2d | `trials=200 hung=0 maxMs=3` |
| `PROBE-AED4` | AE2d | `resumes=4 ... live=false` (unchanged) |
| `PROBE-TWOFEEDS` (NIT-1) | AE2d | `after[isSubscribed=true requestFor=true snapshot=[s1]] aPrompts=1 bPrompts=1` (AE2c: false/false, 0/0). **Closed** |
| `PROBE-WATCHERGAP` (AE2c MINOR-1) | AE2d | still `requestFor=false`. Not meaningful now: it calls `release()` itself and so skips the new guard. `CHATFIRST` replaces it |
| `PROBE-AE2D-CHATFIRST`: chat accepted, then watcher refused | AE2d | `isSubscribed=true requestFor=true snapshot=[s1] live=true chatPrompts=1 needsYou=1`. **Fixed** |
| `PROBE-AE2D-REFUSEDFIRST`: watcher refused, then chat accepted (Hermes' order) | AE2d | `isSubscribed=false requestFor=false snapshot=[] live=true confirmed=5 chatPrompts=0 needsYou=0`. **Not fixed.** Heals only on a `sessions.changed` pass: `HEAL[resumes=3 requestFor=true chatPrompts=1 needsYou=1]` |
| `PROBE-AE2D-NOSUB`: both refused, chat closes | AE2d | `snapshot=[] chatOpen=false requestFor=false`. No leak |
| `REFUSEDFIRST` / `CHATFIRST` / `NOSUB` | AE2d + `fix.py` | both orders `isSubscribed=true requestFor=true chatPrompts=1 needsYou=1`; NOSUB `snapshot=[]` |

The suites in scratch are green on both the current and the fixed code: `ChatFeedTest` 19, `SessionWatcherTest` 17,
`ResumedSessionsTest` 8, `ChatViewModelBusyRetryTest` 8, and the AE2c/AE2d probes. There were 0 failures.

## Verified, no finding
1. **A refusal keeps only a claim that has a real subscription behind it (item 1):**
   - Invariant: `subscriptions ⊆ resumed`.
     - `subscribed()` writes only for a claimed ref (`data/ResumedSessions.kt:42`).
     - `release` (`:34`), `leave` (`:80`) and a socket switch (`:110`) remove both together.
   - The watcher reaches the guard (`data/SessionWatcher.kt:203`) only after a fresh claim (`:198`), and at that
     moment no id exists. So `isSubscribed` can be true there only if another party's resume **succeeded** during the
     flight, on this generation.
   - Hermes never detaches on a refusal: `resolve_local_target` refuses before `attach` (AE2c Verified 3). So the claim
     that is kept stands for a live Hermes subscription.
   - A closed link with a confirmed id also keeps the claim, but the next socket clears it (`ResumedSessions.kt:107-111`).
2. **No claim is left forever (item 1):**
   - Without a confirmed id the release happens as before: test (b) and `PROBE-AE2D-NOSUB`.
   - A kept claim whose chat then closes is the same state AE2c already produced for a chat's own fresh claim:
     - `snapshot` lists it, so the watcher does not resume it again;
     - `ours()` is true, so it alerts;
     - `leave` detaches it with its id on a profile switch;
     - a replay gap with no chat open releases it and resumes (`SessionWatcher.kt:164`).
   - None of this is new.
3. **Interaction with AE2c's chat paths:**
   - The chat's `finally` releases only `ownClaim`, which is false on a `!fresh` call.
   - The rebuild's `releaseFirst = fresh` is untouched.
   - The replay-gap rebuild (`releaseFirst = rebuild`, `ChatFeed.kt:98-100,132`) still releases whoever holds the claim.
     That is right: Hermes ended the socket's subscription.
   - MINOR-2 (a stale id after an idle-feed gap) is not made worse. The guard runs only during a watcher flight,
     which always starts from an id-less fresh claim, so a stale id cannot block a release there.
4. **NIT-1 (item 2), `ChatFeed.kt:139`:**
   - `ownClaim = false` is set only after `isSubscribed` was true on this generation, so the claim kept always has an
     id recorded by a successful resume during this call.
   - A fresh claim had no id when it was taken, so the id cannot be stale.
   - Cancellation inside `publish` (`:140`) happens after the flag, and the subscription is real, so keeping the claim
     is correct.
   - No path leaves a claim with no subscription behind it.
5. **Tests and mutant (item 4):**
   - `docs/chat-errors/runs/AE3/pm-gate-mut.out`: M7 (guard forced off) is killed by
     `SessionWatcherTest.aWatcherRefusalKeepsASubscriptionTheChatsResumeConfirmed` at `SessionWatcherTest.kt:410`, the
     `requestFor` assertion. The scratch file is restored, and its sha256 matches.
   - The builder's RED (`scratch/ae2d/red.out`): `44 tests completed, 2 failed`. Tests (a) and (c) fail, and (b) passes
     as a guard on today's behaviour. So (c) also covers the `ChatFeed.kt:139` line.
   - Counts match: 18→19 and 15→17.

## Findings

### MAJOR-1: the guard covers only the order Hermes rarely produces; in the real race the sudo/secret prompt is still lost
- **Where:**
  - `data/SessionWatcher.kt:203` (the guard);
  - `data/chat/ChatFeed.kt:153,160`: after a `!fresh` success, `subscribed()` is a no-op once the claim is gone
    (`ResumedSessions.kt:42`).
- **Why this order is the real one:**
  - The watcher claims and sends its resume first. The chat sends its own only because it finds the claim held.
  - On the ws authority path, Hermes runs control calls one at a time, in arrival order, and writes each reply before
    it takes the next: `tui_gateway/ws.py:583-594` (`_dispatch_loop`, "Dispatch controls in arrival order").
  - `session.resume` is not a concurrent read (`ws.py:104`), and it is not a `DeferredReply`: only
    `session_llm_oneshot.py:262` returns one.
  - Frames held for a profile start also drain in order (`ws.py:529-531`).
  - The relay pumps each direction one frame at a time (`server/internal/relay/session.go:127,170`).
  - So when "busy flips to free between the two calls" (the AE2c MINOR-1 scenario), the watcher's refusal reaches the
    phone **before** the chat's acceptance.
- **Sequence:**
  1. The watcher's refusal comes back. `isSubscribed` is false, so the guard releases the claim.
  2. The chat's acceptance comes back: `ownClaim = false`, then `subscribed()` finds no claim and records nothing.
  3. The chat shows live (`confirmedGeneration` set), but `requestFor` is false. `ChatFeed.kt:91` drops the sudo/secret
     request and `SessionWatcher.kt:150` drops the notification.
  4. The AE2d test (a) builds the opposite order: `subscribed` runs inside the watcher's call
     (`SessionWatcherTest.kt:400`).
- **Evidence:**
  - Current code: `PROBE-AE2D-REFUSEDFIRST ... requestFor=false ... chatPrompts=0 needsYou=0`.
  - It heals only after a `sessions.changed` relist resumes the session again.
- **Severity:** this is the same harm the brief calls "prompts the user must answer go missing: fix it now". AE2d
  fixes that harm only for the rarer order, so the ticket's goal is not met.
- **Fix (one line, tried in scratch):** in `ChatFeed.kt`, just before `resumed.subscribed(...)` at `:160`, add
  `resumed.claim(generation, sessionId, profile)`.
  - The call is a no-op while the watcher still holds the claim. That order is the one `:203` now covers.
  - If a refusal answered first and released the claim, the chat takes it back, and the subscription Hermes just
    confirmed is recorded.
  - With this line both orders print `requestFor=true chatPrompts=1 needsYou=1`, NOSUB still releases, and all
    suites stay green (`out-fixed.log`).
  - Keep the watcher guard too.
  - Add a test with the refusal answered first: hold the watcher's resume, let the chat's go out, refuse the watcher's,
    then answer the chat's. Expect `requestFor` true and a `NeedsYou` alert. `ReviewProbeAE2dTest.race(chatFirst =
    false)` is a ready template.
  - The same line also heals a rarer relative: a replay gap rebuilds the chat during the watcher's flight, and the
    watcher's refusal then releases the chat's fresh, unconfirmed claim. That case is older than AE2d and was not
    reproduced.

### NIT-1: the KDoc still says every refusal leaves the session for the next pass
- **Where:** `data/SessionWatcher.kt:195`, "A refusal leaves the session for the next pass".
- **Problem:** a refusal now keeps a confirmed claim, and the next pass then skips the session.
- **Fix:** add "unless Hermes confirmed a subscription meanwhile".

### NIT-2: `assertTrue(!x)` should be `assertFalse(x)`
- **Where:** `android/app/src/test/java/io/github/justcallmesu/aristotle/data/SessionWatcherTest.kt:425`.
- **Fix:** use `assertFalse(resumed.requestFor(1, "a"))`, so a failure message names what failed.

## Summary
| Id | Severity | Where | One line |
|---|---|---|---|
| MAJOR-1 | MAJOR | `data/SessionWatcher.kt:203`, `data/chat/ChatFeed.kt:153,160` | Guard works only if the chat's accept is answered before the watcher's refusal; Hermes' serial lane answers the refusal first, so sudo/secret stay hidden (`REFUSEDFIRST`: requestFor=false, 0 prompts, 0 alerts). Fix: `resumed.claim(...)` before `subscribed` at `:160` + test |
| NIT-1 | NIT | `data/SessionWatcher.kt:195` | KDoc "a refusal leaves the session for the next pass" now has an exception |
| NIT-2 | NIT | `SessionWatcherTest.kt:425` | `assertTrue(!x)` → `assertFalse(x)` |

The previous NIT-1 is closed (`PROBE-TWOFEEDS` keeps the claim and the id; both feeds show the prompt). There is no
claim leak (`NOSUB`). The AE2b/AE2c race probes still give 0/400, and M7 is killed.
