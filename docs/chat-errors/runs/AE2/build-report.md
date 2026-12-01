# AE2 build report

Gate: `GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE2/gate-self` -> `SKIP server (0) / PASS android (0) / PASS licences (0) / SKIP scripts (0)`.
Tests: 1519 run, 0 failed, 0 skipped (lintDebug + testDebugUnitTest + assembleDebug green). First gate run had 1 red test of mine (a wrong expected string in `ChatLoadProblemTest`); fixed and re-run green.

## Files
New (main): `data/chat/ChatLoadProblem.kt`, `ui/chat/BusyRetry.kt` (`BusyRetryLogic`, `ChatBusyRetry`), `ui/chat/LoadFailedCopy.kt`.
Edited (main): `data/chat/ChatFeed.kt`, `ui/chat/ChatViewModel.kt`, `ui/chat/ChatScreen.kt` (`LoadFailed` + call site only; one import), `res/values/strings.xml`, `res/values-in/strings.xml`.
New tests: `data/chat/ChatLoadProblemTest.kt`, `ui/chat/ChatBusyRetryTest.kt`, `ui/chat/ChatViewModelBusyRetryTest.kt`, `ui/chat/LoadFailedCopyTest.kt`.
Edited tests (type change `problem: String?` -> `ChatLoadProblem?`): `data/chat/ChatFeedTest.kt` (+2 new tests), `ui/chat/ChatTextTest.kt`, `ui/chat/StatusStackLogicTest.kt`.
Readers/writers of `ChatFeedState.problem`: writer `ChatFeed.kt` (resume failure; `problem = null` on catch-up unchanged); readers `ChatText.kt` (`ChatLive`, null checks only, no edit needed), `ComposerState.kt:89` (null check only), `BackgroundControl.kt` via `ChatLive`, `ChatScreen.kt`. Field name kept (`problem`), type changed.

## Cause type and mapping (`ChatLoadProblem.of(RpcException)`, pure)
| Input | Cause |
|---|---|
| `error.reason == runtime_coordination_required` | `BusyElsewhere` |
| `error.reason == not_found`; or code 4007; or message "session not found" (case-insens.) | `NotFound` |
| `error.reason == profile_mismatch` | `ProfileUnavailable` |
| any other reason/code (5000, `permission_denied`, ...), `data` missing/odd, `reason` non-string | `Unknown(details)` |
| `error == null` (timeout, unexpected result) | `Unknown(e.message)` |
`details` = `"<code> <reason ?: message>"` (e.g. `4001 runtime_coordination_required`), shown in the mono line on every case. Reason wins over code.

Hermes source (read-only, `~/.hermes/hermes-agent/`): the string `runtime_coordination_required` IS present on this PC: `gateway/session_local_migration.py:337,340` (active-session liveness guard: a chat active in another runtime), `gateway/session_bot.py:704`, `session_group_controls.py:115,121,207`, `session_mutations.py:222,224`. `profile_mismatch`: many sites (`gateway/session_authority.py:193`, `session_hosted_transport.py:192-199`, ...); `not_found` in `gateway/session_live_listing.py:25`, `relay/adapter.py:43`. `tui_gateway/methods_session.py:815` returns `4007 "session not found"` from `_resume_locate`; `:1269,:1300` return `4001 "session not found"`. NOT verified: the exact path that puts the gateway's `RuntimeStoreError.reason` into `error.data.reason` of the `session.resume` reply (grep of `tui_gateway/methods_session.py`/`session_registry.py` shows no `reason` emit; `session_registry.py:303-320` not matched to this). The reason-on-the-wire shape rests on the PM's probe (spec §1) and the existing `RpcError.reason` parser. No other call in the chat path needed handling: `session.events.since` failures already fall back to `session.resume`.

## Auto-retry (Q143)
- Lives in `ChatBusyRetry` (`ui/chat/BusyRetry.kt`), owned by `ChatViewModel`; copies the `ChatBackground` pattern (visible flag + `onState` after every `change`).
- Runs only when `BusyRetryLogic.runs`: visible (ON_START..ON_STOP; `onStart`/`onStop`/`onScreenGone` feed it) AND `feed.problem is BusyElsewhere` AND `link is Online`. `INTERVAL_MS = 15_000` (named constant; VM ctor param `busyRetryMs` for tests).
- Stops on ON_STOP, `onScreenGone` (leaving / app lock), offline, cause change, chat loaded (problem null), and with the VM scope. Restarts from the full 15 s on ON_START / online again. Background service never uses it.
- Countdown published as `ChatUiState.busyRetryIn: Int?` (whole seconds, ticks 1 s); the page shows "Trying again in N s" under the body. A manual `retry()` = reload + `busyRetry.reset()` (countdown restarts at 15). Auto-retry calls the same `reload()` (`link.retryNow()` + `start()` from the current feed state).
- Gated on the cause only, so it also covers a loaded chat refused after reconnect (banner path); the page line shows only on the full error page.
- Invariant kept: a loaded transcript is never replaced by the error page. Today's behaviour (unchanged): loaded + refused resume -> `ReattachBanner` over the transcript; the full page shows only when never loaded.
- `linkClosed` unchanged: a closed link publishes no problem.

## Copy (EN / ID, provisional for AE3)
- Busy: "This chat is busy on your PC" / "Hermes on your PC is working in this chat in another window (the Hermes Desktop). It opens here as soon as that finishes." / "Trying again in N s". ID: "Obrolan ini sedang dipakai di PC Anda" / "Hermes di PC Anda sedang mengerjakan obrolan ini di jendela lain (Hermes Desktop). Obrolan akan terbuka di sini begitu pekerjaan itu selesai." / "Mencoba lagi dalam N dtk".
- NotFound, ProfileUnavailable (with and without profile name), Unknown (old strings kept) in both files; keys `chat_busy_*`, `chat_notfound_*`, `chat_profile_*`.
- PC name: the chat screen has no cheap access to the paired PC's display name (not in `ChatUiState`/`ChatContentView`; it would need a new parameter through the nav graph), so the copy says "your PC". Profile name is used when known (`chat.profileName ?: fallbackProfile`), else the unnamed variant.
- Layout unchanged (same `LoadFailed` column, one Retry button, mono details line).

## Tests added (29)
- `ChatLoadProblemTest` (6): busy / not_found (reason, 4007, message) / profile_mismatch / unknown reasons / missing, odd or non-string `data` / null error.
- `ChatFeedTest` (+2): refused resume with busy reason publishes `BusyElsewhere("4001 runtime_coordination_required")`, not loaded; null-error failure publishes `Unknown(message)`. Existing refusal tests kept (updated for the type).
- `ChatBusyRetryTest` (12, virtual time via a rendezvous `sleep`): retries at 15 s and 30 s; whole-second countdown; none until visible; none offline, starts when online; stops going offline; ON_STOP stops, ON_START restarts from 15; stops once loaded; stops on cause change; manual reset restarts; ends with scope; rule table; interval/rounding.
- `ChatViewModelBusyRetryTest` (5, real short interval): cause shown, no retry before ON_START; retries on screen then opens once free and stops; ON_STOP stops and ON_START resumes; `onScreenGone` stops; manual retry resumes at once and countdown resets.
- `LoadFailedCopyTest` (4): cause -> title/body mapping, profile named vs unnamed, all keys exist in `values` and `values-in`, placeholders match across languages, no "!".
- No `kotlinx-coroutines-test` dependency exists, so virtual time is an injected `sleep` instead of `runTest`.

## RED evidence
Not run against the old code (a full gate is ~10 min and the new tests reference `ChatLoadProblem`, `BusyRetryLogic`, `ChatBusyRetry`, `LoadFailedCopy`, `busyRetryIn`, none of which exist on the old code, so they fail to compile there). Behavioural difference on old code, by inspection: the old feed published `problem = "session.resume failed: 4001"` (a `String`) for the busy refusal; the new `ChatFeedTest` asserts `ChatLoadProblem.BusyElsewhere("4001 runtime_coordination_required")`. Originals are in `.../scratch/ae2/orig/` (ChatFeed, ChatViewModel, ChatScreen, and the three edited tests). The first gate run did show one genuine red (`ChatLoadProblemTest` line 30, my wrong expectation) before the fix.

## Not verified
- On-device look and the countdown ticking on a real screen (no phone use, per rules); Compose `LoadFailed` has no UI test.
- The wire path of `error.data.reason` for `session.resume` on this PC's Hermes (see above); `runtime_coordination_required` itself was seen only by the PM probe on the other PC.
- A rare race in `ChatBusyRetry.onState` (a lazily started job is not `isActive` until started) could in theory start two countdowns from two threads; same pattern as `ChatBackground`, not hit in tests.

## Proposed doc notes
- spec §3: add the 4007 vs `4001 not_found` split and that unknown reasons fall to a generic page with the raw code.
- design.md §5 (AE3): the busy page needs a "Trying again in N s" line; `ChatUiState.busyRetryIn` carries it; the NotFound page may want a Back button.
- PROJECT.md: no `kotlinx-coroutines-test`; virtual-time tests inject a `sleep` function.
