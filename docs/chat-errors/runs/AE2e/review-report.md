# AE2d + AE2e review (deep, fresh context)

Verdict: **APPROVE. AE2d MAJOR-1 is closed. No BLOCKER and no MAJOR remain.** The re-claim at `ChatFeed.kt:162`
records the chat's confirmed subscription in both answer orders. It cannot create a claim without a live Hermes
subscription behind it, and it cannot record on a stale generation. One MINOR can wait: a short window where
`requestFor` is false while the chat's resume is out. Two NITs about tests.

Paths are relative to `android/app/src/main/java/io/github/justcallmesu/aristotle/` unless they start with
`android/app/src/test`, `docs/` or `~`. Hermes is in `~/.hermes/hermes-agent`.

All experiments ran in `~/.hermes/profiles/pm/cache/scratch/ae2e-review/`:
- `android/`, a fresh copy. Its sha256 matches the repo for `SessionWatcher.kt`, `ChatFeed.kt`, `ResumedSessions.kt`,
  `ChatReducer.kt`, `ChatViewModel.kt` and `ChatWatcherRaceTest.kt`.
- Copies of the AE2b/AE2c/AE2d probes, unchanged.
- The new `ReviewProbeAE2eTest.kt`.
- Scripts `copy.sh`, `probes.sh`, `mutants.sh`, `mutate.py`; logs `out-probes.log`, `out-mutA.log`, `out-mutB.log`.

After the mutant runs, both scratch files were restored, and their sha256 matches the repo again. The repo was not
touched, apart from this report.

## Probe results (current code, one Gradle run, 0 failures)
| Probe | Result |
|---|---|
| AE2b `PROBE` / `PROBE-TRIPLE` / `PROBE-IDS` | `shortcut=0 resumedAgain=400 other=0` each, i.e. 0/400 (unchanged) |
| `PROBE-CLEARED` | `trials=200 hung=0 maxMs=1` |
| `PROBE-AED4` | `resumes=4 ... confirmed=1 live=false` (unchanged) |
| `PROBE-TWOFEEDS` | `after[isSubscribed=true requestFor=true snapshot=[s1]] aPrompts=1 bPrompts=1` (unchanged) |
| `PROBE-WATCHERGAP` | `requestFor=false` (the probe calls `release()` itself; not meaningful, as AE2d noted) |
| `PROBE-AE2D-REFUSEDFIRST` (Hermes' order) | `resumes=2 [isSubscribed=true requestFor=true snapshot=[s1]] live=true chatPrompts=1 needsYou=1`. **Fixed** (AE2d: false/false, 0/0) |
| `PROBE-AE2D-CHATFIRST` | `isSubscribed=true requestFor=true ... chatPrompts=1 needsYou=1` (unchanged) |
| `PROBE-AE2D-NOSUB` | `snapshot=[] chatOpen=false requestFor=false`: no leak |
| `PROBE-AE2E-GAPREBUILD`: replay gap rebuilds the chat during the watcher's flight; the watcher's refusal then releases the chat's fresh claim | `afterRefusal[snapshot=[]] after[requestFor=true isSubscribed=true snapshot=[s1]] resumes=3 chatPrompts=1 needsYou=1`: the AE2d-noted relative is healed too |
| `PROBE-AE2E-CLOSEGAP`: re-claimed, then the chat closes, then a replay gap | `closed[snapshot=[s1] isSubscribed=true] needsYouWhileClosed=1 gapResumed=true afterGap[snapshot=[s1] isSubscribed=true]` |
| `PROBE-AE2E-STALEGEN`: gen 6 seen before the chat's gen-5 accept | `snapshot5=[] snapshot6=[other] isSubscribed6=false requestFor6=false requestFor5=false` |
| `PROBE-AE2E-LOOP`: the `ChatWatcherRaceTest` scenario ×50 per order, on a single thread and on `Dispatchers.Default` | 0/50 in all 4 cells |
| `PROBE-AE2E-WINDOW-OPEN`: sudo between the refusal and the accept; the reply's `open_requests` lists it | `requestForBetween=false ... chatPrompts=1 needsYou=0` (MINOR-1) |
| `PROBE-AE2E-WINDOW-NOOPEN`: the same, not in the reply | `chatPrompts=0 needsYou=0` (MINOR-1, micro-window) |

Suites in the same run: `ChatFeedTest` 19, `SessionWatcherTest` 17, `ChatWatcherRaceTest` 3, `ResumedSessionsTest` 8,
`ChatViewModelBusyRetryTest` 8, probe classes 17. All green.

Scratch mutants (`mutants.sh`):

**MA: re-claim line deleted.**
- Killed by `ChatWatcherRaceTest.aWatcherRefusalAnsweredBefore…` (`:90`), and by that test only.
- Probes: `REFUSEDFIRST` falls back to `requestFor=false chatPrompts=0 needsYou=0`, and `GAPREBUILD` does the same.
- `CLOSEGAP` gives `closed[snapshot=[]] needsYouWhileClosed=0 gapResumed=false`: without the re-claim, a closed chat's
  session is not watched at all until a `sessions.changed`.
- `LOOP` refused-first: 50/50 fail (single-threaded and threaded).

**MB: watcher guard forced off.**
- Killed by `SessionWatcherTest.aWatcherRefusalKeeps…` (`:411`) and `ChatWatcherRaceTest.theChatsAccepted…` (`:90`).
- `LOOP` chat-first: 50/50 fail.
- So both halves are needed, and each half has a test of its own.

## Checks
1. **Both orders (item 1).**
   - Hermes runs a socket's controls in arrival order (`tui_gateway/ws.py:583-594`), and `session.resume` is not a
     concurrent read (`ws.py:104`).
   - **Refusal first:** the guard at `SessionWatcher.kt:204` releases the claim, because no id exists yet. The chat's
     accept then re-claims (`ChatFeed.kt:162`) and records the id (`:164`). From then on, `requestFor` lets the sudo
     request through to the chat (`:91`) and to the watcher (`SessionWatcher.kt:133,150`).
   - **Accept first:** the claim is the watcher's, so the re-claim is a no-op. The id is recorded under that claim,
     and the guard keeps both claim and id.
   - In both orders, the claim and the id stay only behind an accepted resume. The no-subscription case still
     releases (`NOSUB`; `ChatWatcherRaceTest` third test).
2. **The re-claim (item 2).**
   - **No claim without a subscription.**
     - It runs only after an accepted `session.resume`. Hermes attaches the socket before it answers
       (`gateway/session_authority.py:371`, `gateway/session_controls.py:672`), so a live subscription is always
       behind the claim.
     - The epoch-mismatch path (`ChatFeed.kt:157`) returns before the re-claim and is unchanged.
     - The claim is taken with no suspension point before `subscribed`.
     - A chat cancelled while its call is out never reaches `:162`.
     - A chat cancelled in `publish` (`:165`) keeps a confirmed claim. That is correct, and it is the same state as
       AE2c's own fresh claim.
   - **Chat closed.** The claim stands for a real subscription: the watcher alerts on it (`CLOSEGAP`
     `needsYouWhileClosed=1`). A replay gap with no chat open releases it and resumes (`SessionWatcher.kt:164`;
     `gapResumed=true`). `leave` detaches it with its id on a profile switch. No leak.
   - **Rebuild / replay gap.**
     - `releaseFirst` is untouched. `ownClaim = false` (`:153`) comes before the re-claim, so `finally` (`:168`)
       never gives a re-taken claim back.
     - A rebuild's fresh claim that a watcher refusal released is taken back on the accept (`GAPREBUILD`).
   - **Generation.** `claim` returns false for a socket older than the newest one seen (`ResumedSessions.kt:104-106`),
     so a gen-5 accept after gen 6 records nothing (`STALEGEN`). If gen 6 has not been seen yet, the entry is cleared
     the moment it is (`:107-111`).
   - **Other releasers while the chat's resume is out:**
     - `leave` skips open chats (`:78`).
     - The watcher's replay-gap path skips open chats (`SessionWatcher.kt:164`).
     - Another feed's own-claim release is overridden correctly (TWOFEEDS).
     - The only one left is the guarded refusal.
3. **Probes (item 3):** see the table. All AE2b/AE2c counts are unchanged at 0/400. The AE2d `REFUSEDFIRST` finding is
   fixed.
4. **`ChatWatcherRaceTest` (item 4).**
   - The test is deterministic. Everything runs on `runBlocking`'s single thread, and every answer is released
     explicitly.
   - Loop results: PM 0/20 (`docs/chat-errors/runs/AE3b/pm-gate-mut.out:11`); scratch 0/100 single-threaded and 0/100
     on `Dispatchers.Default`.
   - AE3b's one failure (`AE3b/gate-self/gate-android.log:59`, 12:07) is exactly the builder's RED signature: the
     refused-first test at `:90` (`scratch/ae2e/red.log`, 12:01). AE2e's green gate ran at 12:10. So that gate
     compiled the new test against the pre-fix `ChatFeed.kt`. It was not a flake.
   - M9 is killed. Its chat-first failure is an artefact of the mutant: `sessionId + "_M9"` adds a phantom claim, so
     `snapshot != {s1}`. A real deletion (MA) is killed only by the refused-first test, which is the intended one.

## Findings

### MINOR-1 (deferrable): between the watcher's refusal and the chat's accepted answer, no one holds the claim
- **Where:**
  - `data/SessionWatcher.kt:204` (release on refusal);
  - the `requestFor` filters at `data/chat/ChatFeed.kt:91` and `data/SessionWatcher.kt:133,150,160`.
- **Why:** in the refused-first order the claim is gone from the refusal until the chat's accept is handled at
  `ChatFeed.kt:162`. Hermes attaches the chat's socket at `session_authority.py:371`, then awaits several thread hops
  (`:384,386`; `session_controls.py:683-693`) before it builds the reply, and the fanout writes from its own thread
  (`tui_gateway/transport.py`, `_drain`). So a sudo/secret request or an `approval.request` emitted in that span
  reaches the phone while `requestFor` is false.
- **Effect:**
  1. **No notification:** `WINDOW-OPEN` gives `needsYou=0`. The chat still shows the prompt, because the reply's
     `open_requests` is computed last (`session_controls.py:703`) and `fromSnapshot` reads it (`ChatReducer.kt:97`).
  2. **Lost in the chat too:** a request emitted after `:703` but written before the reply is dropped there as well
     (`WINDOW-NOOPEN`: `chatPrompts=0 needsYou=0`) until the next socket's catch-up. This window has no await of its
     own, so it is a micro-window.
- **Why deferrable:**
  - It needs the busy→free flip between two resumes (already rare) and a prompt in a window of milliseconds.
  - Case 1 is the common case of the two, and in it the chat that is open shows the prompt.
  - The accept-first order and the fresh-claim path do not have the window.
- **Fix (follow-up ticket):** count the resumes in flight per ref in `ResumedSessions`, so the claim lapses only when
  the last one fails without a subscription. Then `requestFor` stays true while the chat's resume is out. A
  `ChatWatcherRaceTest` case can emit a sudo between the two answers.

### NIT-1: every `race()` assertion reports `ChatWatcherRaceTest.kt:90` with no message
- **Where:** `android/app/src/test/java/io/github/justcallmesu/aristotle/data/chat/ChatWatcherRaceTest.kt:107-116`.
- **Problem:** the asserts sit inside `runBlocking` and have no message, so every failure is `AssertionError at :90`.
  The RED, M9 and MB outputs cannot tell `requestFor` from `NeedsYou` from the resume count.
- **Fix:** add a message to each assert, for example `assertTrue("requestFor", …)`.

### NIT-2: `ChatFeed.subscribe` KDoc does not mention the re-claim
- **Where:** `data/chat/ChatFeed.kt:121-130`.
- **Problem:** the inline comment at `:159-161` explains the re-claim, but the KDoc lists only the claim rules, which
  now have a third case.
- **Fix:** add the bullet "an accepted resume takes the claim back if a refusal released it meanwhile".

## Summary
| Id | Severity | Where | One line |
|---|---|---|---|
| AE2d MAJOR-1 | closed | `data/chat/ChatFeed.kt:162` | Refused-first now `requestFor=true chatPrompts=1 needsYou=1`; MA (line deleted) is killed by the refused-first test |
| MINOR-1 | MINOR (defer) | `data/SessionWatcher.kt:204`, `data/chat/ChatFeed.kt:91` | In refused-first, the claim lapses until the chat's accept: a prompt emitted during Hermes' attach→reply gets no notification (chat shows it via `open_requests`); in the micro-window after `open_requests` it is lost until reconnect |
| NIT-1 | NIT | `ChatWatcherRaceTest.kt:107-116` | Messageless asserts all report `:90` |
| NIT-2 | NIT | `data/chat/ChatFeed.kt:121-130` | KDoc omits the re-claim rule |

The AE2d NITs are closed: the KDoc is updated at `SessionWatcher.kt:195-196`, and `assertFalse` is at
`SessionWatcherTest.kt:426`.
