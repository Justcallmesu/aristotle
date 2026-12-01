# AE2 — chat load failure: keep Hermes' reason, plain-language cause, busy auto-retry

Spec: `docs/chat-errors/spec.md` (read §1-§4 first; decisions Q140, Q143 apply). Board: `docs/chat-errors/tickets.md`.
Repo: `/home/justcallmesu/project/personal/Aristotle` (read `PROJECT.md` first: code shape and hard rules).

## Goal
When `session.resume` (or the chat's other subscribe call) fails, the chat page tells the user WHY in plain words, keyed on
Hermes' refusal reason, and a chat that is busy in another Hermes runtime on the PC (`4001 runtime_coordination_required`)
retries by itself every 15 s while the chat is on screen, opening as soon as it succeeds.

## Non-goals
- No new visual style. A separate ticket (AE3) restyles all error pages after the user picks a design. Here, keep the current
  `LoadFailed` layout (`ChatScreen.kt:808-818`) and only make its title/body depend on the cause and add the auto-retry line.
- No change to the session-list connection pages (`ui/sessions/ConnectionPage.kt`) or to server code.

## Current code (read it yourself; these are pointers)
- `android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt:27-33` `ChatFeedState.problem: String?`;
  `:134-139` a failed `session.resume` publishes only `e.message` ("session.resume failed: 4001"). Find EVERY writer and reader
  of `problem` (e.g. `ChatLive.of`, tests in `android/app/src/test/java/io/github/justcallmesu/aristotle/ui/chat/ChatTextTest.kt:68`).
- `android/app/src/main/java/io/github/justcallmesu/aristotle/data/RpcFrames.kt:25-26` `RpcError(code, message, data)` with
  `reason` from `data.reason`; `data/RelayRpc.kt:15` `RpcException(error, message, linkClosed, written)`.
- `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatViewModel.kt:131-144` `retry()` / `start()`;
  `ui/chat/ChatScreen.kt:131` `LifecycleEventEffect(ON_START)`, `:349` shows `LoadFailed(feed.problem, onRetry)`.
- Pattern to copy for a typed problem: `android/app/src/main/java/io/github/justcallmesu/aristotle/data/stocks/Analysis.kt:161+`
  (`sealed interface AnalysisProblem` + mapping from server reasons).
- Pattern to copy for visibility-gated polling: `ui/chat/BackgroundControl.kt` (TB1: polls only while visible + live + online,
  stops on ON_STOP and when leaving; `:113`), and its tests `ui/chat/ChatViewModelBackgroundTest.kt`.
- Hermes reasons: spec §3 table. Confirm against the Hermes source the user runs (`~/.hermes/hermes-agent/tui_gateway/`
  `methods_session.py` `session.resume` handler and `session_registry.py:303-320`, `gateway/session_controls.py`) and grep
  `runtime_coordination_required`, `not_found`, `profile_mismatch` there. Read-only. Note: the probe saw
  `runtime_coordination_required` on Hermes v0.23.1 on another PC; if this PC's Hermes source does not contain that string, say
  so in the report (do not guess) and still map it.

## What to build
1. A typed cause instead of the bare string, e.g. `sealed interface ChatLoadProblem` in `data/chat/` with at least:
   `BusyElsewhere` (4001 `runtime_coordination_required`), `NotFound` (4001 `not_found`, 4007, message "session not found"),
   `ProfileUnavailable` (4001 `profile_mismatch`), `Unknown(details: String)` (everything else). Every case keeps the raw
   technical text (code + reason/message) for a details line. One pure function maps `RpcException` -> cause; unit-test it
   table-style (each reason, missing data, null error).
2. `ChatFeedState` carries the cause (rename/replace `problem`; update every reader). Keep `linkClosed` behaviour unchanged
   (`ChatFeed.kt:138`: a closed link publishes no problem).
3. Auto-retry (Q143): while the cause is `BusyElsewhere` AND the chat screen is visible (ON_START..ON_STOP) AND the link is
   online, retry every 15 s (constant, named). Stop on ON_STOP, on leaving, when the cause changes, and once the chat loads.
   Expose the next attempt time (or seconds left) in UI state so the page can show "Trying again in N s". A manual Retry
   resets the 15 s timer. Never poll in the background service. Virtual-time tests: retries at 15/30 s while visible+online;
   none while stopped or offline; resumes on ON_START; stops after success; manual retry resets.
4. Copy (EN `values/strings.xml` + ID `values-in/strings.xml`), plain, cause + the one fix, no blame, no emoji, no "!":
   - Busy: title "This chat is busy on your PC"; body "Hermes on <PC> is working in this chat in another window (the Hermes
     Desktop). It opens here as soon as that finishes." + line "Trying again in N s". Use the paired PC's display name if
     the chat screen can reach it cheaply; otherwise "your PC" (say which in the report).
   - NotFound: "This chat isn't on your PC anymore" / "It may have been deleted in Hermes. Go back to your chats." Retry stays
     (one button; AE3 may add Back).
   - ProfileUnavailable: "This chat's profile isn't running" / "Hermes on your PC doesn't serve the <profile> profile right now."
   - Unknown: keep the current title/body strings.
   Indonesian: natural Indonesian, same meaning (no word-for-word calques). These strings are provisional; AE3 may reword them
   to the chosen design.
   The details line (mono) stays on every case, showing the raw code/reason.
5. Tests: mapping table; feed publishes the typed cause for a refused resume (extend the existing ChatFeed/ViewModel tests,
   follow their fakes); auto-retry gates above; string resources exist in both languages (follow `TrMinorsTest.kt`, which
   parses both strings.xml files).

## Invariants
- A loaded transcript is never replaced by the error page on a later catch-up failure unless that is today's behaviour
  (read `ChatFeed` and keep current behaviour; report what it is).
- No change to what is sent to Hermes (params of `session.resume`, profile routing via `ProfileLink`).
- No secrets or prompt text in logs.

## Acceptance
- Gate GREEN: from the repo root, `GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2/gate-self`
  (lintDebug, testDebugUnitTest, assembleDebug). Report the test count from the gate summary.
- New tests seen RED before the fix: keep copies of the original files in your scratch dir
  (`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2/`) and run the new tests against the old code once, or describe
  exactly which assertion failed on the old code.
- Repo linter (lintDebug) clean on every new file, test files included (no suppressions).

## Files you may create/edit
- `android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/` (ChatFeed.kt + a new problem file)
- `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/` (ChatViewModel.kt, ChatScreen.kt `LoadFailed` +
  its call site only, a small auto-retry helper if you need one)
- any other reader of `ChatFeedState.problem` you must update to compile (list them in the report)
- `android/app/src/main/res/values/strings.xml`, `android/app/src/main/res/values-in/strings.xml`
- tests under `android/app/src/test/java/io/github/justcallmesu/aristotle/` for the above
- your report: `docs/chat-errors/runs/AE2/build-report.md`
NOT yours: `docs/design/` (a parallel design worker writes `docs/design/chat-errors/`), `server/`, `desktop/`, any other docs.

## Hard rules
- Never `git checkout/restore/stash/reset/commit/push`. To undo your own edit restore from your copy or `git show HEAD:<f> > <f>`.
- Shell: each terminal call one simple command, or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs,
  `{ ...; }` groups or chained `$(...)` one-liners (they hang on an approval prompt). Never retry a blocked command as is.
- Never broad `pkill`/`killall`/`pkill -f`; kill only PIDs you started. Wait on long commands with the process tool's wait,
  never a long `sleep`.
- No installs; `android.builder.sdkDownload=false` stays as configured. Do not touch the phone (no adb).
- Do not edit skills, memory or agent config; put proposed notes in the report.

## Stop and ask (write it in the report, stop) if
- The chat screen cannot know visibility/online without changes outside your whitelist.
- Hermes returns the busy refusal on a call other than `session.resume` in the chat path and handling it needs a design choice.

## Report (`docs/chat-errors/runs/AE2/build-report.md`)
Files changed; the cause type and mapping table (with Hermes source cites); auto-retry gating and where it lives; tests added
(names) and the RED evidence; gate summary line and test count; anything not verified; proposed doc notes.
