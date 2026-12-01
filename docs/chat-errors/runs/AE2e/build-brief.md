# AE2e — AE2d fix round: the chat re-claims before recording its subscription

Inputs: `docs/chat-errors/runs/AE2d/review-report.md` (MAJOR-1, NIT-1, NIT-2; reviewer's probe
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2d-review/ReviewProbeAE2dTest.kt`, read-only), AE2d brief/report.
Repo `/home/justcallmesu/project/personal/Aristotle`; read `PROJECT.md`. AE2d is uncommitted in the tree; AE3 is committed.

## Problem (PM-verified)
Hermes dispatches a socket's `session.resume` calls one at a time in arrival order (`~/.hermes/hermes-agent/tui_gateway/ws.py:583-594`).
The watcher's resume goes out first, so its refusal is answered first and releases the claim (`data/SessionWatcher.kt:203`);
the chat's accepted resume then calls `resumed.subscribed` (`data/chat/ChatFeed.kt:160`), which records nothing because no claim
is held. The chat looks live, but sudo/secret prompts are hidden (`ResumedSessions.requestFor`) and no notification is posted.

## Fix
1. In `ChatFeed.subscribe`, after an accepted resume and before `resumed.subscribed(...)`, take the claim if it is free
   (`resumed.claim(generation, sessionId, profile)`; already held is fine). Keep AE2c/AE2d own-claim rules intact.
2. NIT-1: update the KDoc at `SessionWatcher.kt:195`. NIT-2: `assertTrue(!x)` -> `assertFalse(x)` at `SessionWatcherTest.kt:425`.
3. Tests (RED first in a scratch COPY of `android/`): the real order — watcher's refusal answered FIRST, then the chat's
   accepted resume -> `requestFor` true, the subscription id recorded, the chat's prompt reaches the alert router; the other
   order still works; no confirmed subscription still releases. Port the reviewer's probe idea.

## Acceptance
`GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2e/gate-self` GREEN with count; RED evidence; lint clean.
A parallel worker (AE3b) edits `ui/components/`, `ui/chat/ChatScreen.kt`, `ui/sessions/`, strings, `docs/design.md`: NOT yours;
iterate with your own test classes, report full-gate failures in their files as "not mine".

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt`, `.../data/SessionWatcher.kt` (KDoc only),
tests `SessionWatcherTest.kt`, `ChatFeedTest.kt` (and a new test file under `android/app/src/test/.../data/` if cleaner), report
`docs/chat-errors/runs/AE2e/build-report.md`.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (pre-edit copies in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2e/`).
Shell: one simple command per call or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
chained `$(...)`. Kill only PIDs you started; wait on Gradle with the process tool. No installs, no adb. Do not edit skills,
memory or agent config.

## Report
Change (file:line), tests + RED evidence, gate line + count, not verified.
