# AE2e build report

## Change
- `android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt:159-162`: after an accepted resume, before `resumed.subscribed(...)`, `resumed.claim(generation, sessionId, profile)` takes the claim if free (already held is fine). The AE2c/AE2d own-claim rules (`ownClaim`, `releaseFirst`, the rebuild path) are untouched.
- `.../data/SessionWatcher.kt:195-196`: KDoc of `resume` (NIT-1) now says a refusal keeps claim and id when Hermes confirmed a subscription. KDoc only.
- `.../data/SessionWatcherTest.kt:425` (+ import): `assertTrue(!x)` -> `assertFalse(x)` (NIT-2).
- New `.../data/chat/ChatWatcherRaceTest.kt` (3 tests, real `SessionWatcher` + `ChatFeed`, shared `ResumedSessions`, one link, each `session.resume` held until released; ported from the reviewer's probe):
  1. `aWatcherRefusalAnsweredBeforeTheChatsAcceptedResumeStillRecordsTheChatsSubscription`: `isSubscribed`, `requestFor`, snapshot `{s1}`, the chat's prompt (1) and one watcher `NeedsYou` alert, no third resume.
  2. `theChatsAcceptedResumeAnsweredBeforeTheWatchersRefusalStillWorks`: same asserts, other order.
  3. `noConfirmedSubscriptionStillGivesTheClaimBack`: both resumes refused, chat closes: snapshot empty, not subscribed, `requestFor` false.

## RED
Scratch copy `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2e/android` (pre-fix `ChatFeed.kt`, new test), `--tests '*ChatWatcherRaceTest'`, log `scratch/ae2e/red.log`:
`3 tests completed, 1 failed` — the refusal-answered-first test fails with `AssertionError` (ChatWatcherRaceTest.kt:90, inside `runBlocking`); the chat-first order and the no-subscription test pass already, as expected. Pre-edit copies: `scratch/ae2e/*.pre`.

## Gate
`GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2e/gate-self`: `PASS android`, `PASS licences`, server/scripts SKIP. Lint clean. Unit tests: 1553 run, 0 failures, 0 errors, 0 skipped (summed from `testDebugUnitTest/*.xml`; includes `ChatWatcherRaceTest` 3/3, `SessionWatcherTest` 17/17). The tree held AE3b's in-progress files at gate time; no failure of theirs showed.

## Not verified
- No device/adb run, no real Hermes: the order of resume answers rests on `ws.py:583-594` as the brief states it.
- A resume that times out (no answer) is not covered by the new tests.
