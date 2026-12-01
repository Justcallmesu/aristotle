# AE2c — remove the "live without a confirmed resume" bug class (third fix round, user Q147)

Inputs (read fully): `docs/chat-errors/runs/AE2b/review-report.md` (MAJOR-1, MINOR-1, MINOR-2, NIT-1, and the reviewer's
scratch probe `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2b-review/` incl. `ReviewProbeCancelRaceTest.kt`,
`fix-join.py`), `docs/chat-errors/runs/AE2/review-report.md`, AE2b brief/report. Spec `docs/chat-errors/spec.md` (Q143, P1,
Q147). Repo `/home/justcallmesu/project/personal/Aristotle`; read `PROJECT.md`. AE2 + AE2b are uncommitted in the tree.

## The class
`ChatFeed.subscribe` (`android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt:126-161`) treats
"someone holds the claim" (`!fresh`) as "the session is subscribed on this socket" and publishes a loaded chat as live
(`:133-135`) without `session.resume`. Three ways reach it with no subscription behind the claim:
(a) manual Retry while a resume is in flight: `ChatViewModel.start()` (`ui/chat/ChatViewModel.kt:155-168`) cancels without
joining, the new load claims before the old `finally` releases (reviewer: 74/400);
(b) a resume that times out keeps its claim (`ChatFeed.kt:145`);
(c) the `SessionWatcher` claim while ITS resume is still in flight (`data/SessionWatcher.kt:198-202`).

## Fix
1. **Class fix:** take the shortcut only when Hermes CONFIRMED the subscription on this generation. `ResumedSessions`
   (`data/ResumedSessions.kt`) already records it in `subscriptions` via `subscribed()` (only when `subscription_id` is
   non-empty). Add a small query (e.g. `isSubscribed(generation, id, profile)`) and use it at `ChatFeed.kt:133`. When the
   claim is held but not confirmed, do a real `session.resume` (with `omit_messages` as today when caught up) WITHOUT taking
   or releasing the other holder's claim, and record the subscription id if this call gets one. FIRST verify in the Hermes
   source this PC runs (`~/.hermes/hermes-agent`, read-only; `ChatFeed.kt:40-41` cites `session_authority.py:359-371`) that a
   second `session.resume` for a session already subscribed/being subscribed on the same socket reuses the subscription
   (no duplicate event stream, no refusal). Cite file:line in the report. If it is NOT idempotent, STOP and report.
   If an older Hermes returns no `subscription_id`, the fallback is a real resume (safe), never the shortcut.
2. **Join (reviewer's MAJOR-1 fix):** `start()` cancels the previous load and the new load joins it before collecting
   (`val previous = job; previous?.cancel(); launch(LAZY) { previous?.join(); ... }`), keeping AE2b's in-flight tracking intact.
3. **Timeout (MINOR-1 / AED4):** a failed resume (any `RpcException`, timeout included) releases a claim THIS call took.
4. **NIT-1:** rename the feed's local `settled` to `keepClaim` (or similar) so it does not collide with the ViewModel's meaning.
5. `SessionWatcher` keeps its own rules unless the class fix requires a change there; if it does, explain in the report.

## Tests (each seen RED on the current tree first, in a scratch COPY of `android/`)
- (a) deterministic: the cancelled call is held open until the test releases it; a manual Retry meanwhile must end with a real
  `session.resume` on the new load (not the shortcut). Port the reviewer's probe idea, no real-time sleeps.
- (b) a timed-out resume (RpcException with null error, link up) followed by a Retry on a loaded chat does a real resume.
- (c) watcher holds the claim with its resume in flight (no `subscribed` yet): the chat does a real resume; once the watcher's
  subscription is confirmed, the shortcut is taken (no extra resume).
- Existing ChatFeed/SessionWatcher/BusyRetry tests stay green; update an existing test only if the class fix changes its
  premise, and say in the report why each changed test still tests its title.

## Acceptance
`GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2c/gate-self` GREEN with the count; RED evidence for
(a)(b)(c); lint clean, no suppressions.

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt`, `.../data/ResumedSessions.kt` (the query
only), `.../ui/chat/ChatViewModel.kt`, `.../data/SessionWatcher.kt` only if step 5 requires it, tests under
`android/app/src/test/java/io/github/justcallmesu/aristotle/` for these, report `docs/chat-errors/runs/AE2c/build-report.md`.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (keep pre-edit copies in
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2c/`; AE2/AE2b files are uncommitted). Shell: one simple command per
call or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`, chained `$(...)`. Kill only PIDs
you started; wait on Gradle with the process tool. No installs, no adb. Do not edit skills, memory or agent config.

## Stop and ask if
Hermes' resume is not idempotent on one socket; the fix needs a behaviour change the user would see; or `SessionWatcher`
needs more than a one-line change.

## Report
Per item: change with file:line, Hermes citation for idempotency, tests + RED evidence, gate line + count, not verified.
