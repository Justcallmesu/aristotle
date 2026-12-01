# AE3 build report: error pages in style B "Link path"

## Files
New (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/`): `LinkPath.kt`, `LinkTiles.kt`, `RetryCue.kt`, `ErrorPage.kt`.
New tests: `ui/components/ErrorPageTest.kt`, `ui/sessions/ConnectionPageSpecTest.kt`.
Edited: `ui/sessions/ConnectionPage.kt`, `ui/chat/ChatScreen.kt` (`LoadFailed` + call site only), `ui/chat/LoadFailedCopy.kt`, `ui/chat/BusyRetry.kt` (AED2), `res/values/strings.xml`, `res/values-in/strings.xml`, `ui/chat/LoadFailedCopyTest.kt`, `ui/chat/ChatBusyRetryTest.kt` (+1 test), `docs/design.md`.
`SessionsScreen.kt`, `ChatViewModel.kt`, `AristotleApp.kt` unchanged: the `ConnectionPage` signature is the same, `busyRetryIn` is already in state, and `ChatContentView` already had `onBack`.

## API
- `LinkPath(spec: LinkPathSpec, modifier)`: `LinkPathSpec(tiles: List<PathTile>(3), cuts: List<Boolean>(2))` (init `require`s the sizes); `PathTile(@StringRes name, @StringRes status, state: TileState)`; `TileState { Fine, Failing, Busy, NotReached }`.
  Pure `LinkPathRules`: `stacked(fontScale)` (> 1.15), `icon(state)` (`ic_close` Failing, `ic_schedule` Busy, none otherwise; both drawables already existed), `description(names, statuses)`. One a11y node via `clearAndSetSemantics` ("Phone: Connected. Server: Answered. Hermes: Not running."). Wide: Row of 3 tiles (min 88 dp, 12/8/12 padding) + 16 dp connectors, dashed if cut. Stacked (font scale > 1.15): 3 rows (name left, status right, min 48 dp) + 12 dp vertical connectors. Colours only existing M3 slots (`surfaceContainerLow`, `errorContainer`/`onErrorContainer`, `surfaceContainerHighest`, transparent + 1 dp `outline`, `outline` connectors).
- `ErrorPage(path, title, body, details, action: ErrorAction, onAction, modifier, cue: RetryCue = None)`: scrolling column (strip, `headlineSmall` title with `heading()` + `liveRegion = Polite` on the title only, `bodyMedium` body, `RetryCueLine`, mono details caption) over a pinned full-width button (16/8/16/12 dp). Used by both `ConnectionPage` and chat `LoadFailed`; no layout code elsewhere.
- `ErrorAction { RetryNow, Retry, CheckAgain (tonal), PairAgain, BackToChats }` carries label + tonal flag.
- `RetryCue { None, Countdown(secondsLeft, intervalSeconds), Every(seconds) }`, pure `RetryCues.line/progress/showsBar`. `RetryCueLine`: tnum text, 4 dp determinate `tertiary` bar on `surfaceContainerHighest` (countdown only; dropped under reduced motion via existing `reducedMotion()`), no animation; text not a live region; the countdown node has static description "Trying again soon".
- `ConnectionPage` unchanged signature; pure `specOf(kind): PageSpec` (internal). `LoadFailedCopy.of(problem, profile)` now also returns `action` and `path`; `LoadFailedCopy.cueOf(problem, retryingIn)`. Chat Back to chats calls the existing `onBack`.

## Mapping tables (tile = status word, state)
| Page | Action | Phone | Middle | Last | Cuts (1-2, 2-3) |
|---|---|---|---|---|---|
| 4503 HermesDown | Retry now | Connected, Fine | Server: Answered, Fine | Hermes: Not running, Failing | no, yes |
| 4505 HermesUpdated | Check again (tonal) | Connected, Fine | Server: Stopped relaying, Failing | Hermes: Updated, Fine | no, yes |
| CertificateChanged | Pair again | Refused, Fine | Server: Certificate changed, Failing | Hermes: Not reached, NotReached | yes, yes |
| ListFailed | Retry | Connected, Fine | Server: Answered, Fine | Hermes: List failed, Failing | no, no |
| Busy | Retry now | Connected, Fine | Hermes: Answered, Fine | Chat: Busy in Desktop, Busy | no, yes |
| NotFound | Back to chats | Connected, Fine | Hermes: Answered, Fine | Chat: Not found, Failing | no, no |
| ProfileUnavailable | Retry | Connected, Fine | Hermes: Profile not served, Failing | Chat: Not reached, NotReached | no, yes |
| Unknown | Retry | Connected, Fine | Hermes: Answered, Fine | Chat: Didn't load, Failing | no, no |

First six rows follow the board's `STATES`. ProfileUnavailable is not on the board: I chose "Profile not served" / ID "Profil tidak dilayani" and a not-reached Chat tile. Please confirm the wording.

## Retry cue per page
- 4503: static line "Aristotle tries again every 10 s" (new key `conn_retry_every`), no bar, no countdown. **Source:** `LinkState.HermesDown` carries only `details` + `address`; only `Offline` has `nextAttemptAtMillis`. The 10 s is read from `LinkTimings().hermesDownRetryMillis` (the default `LinkManager` uses). I did not invent a countdown. A real one needs a next-attempt time on `HermesDown` in `LinkManager` (not mine).
- Busy chat: `Countdown(busyRetryIn, 15)`, "Trying again in N s" + bar; none while `busyRetryIn` is null.
- 4505, certificate, list failed, not found, profile, unknown: no cue.
- "Trying now…" (`conn_retrying`) is not built: nothing exposes an attempt in flight (the countdown shows the full interval meanwhile, as `BusyRetry` documents), so the key was left out.

## AED2: done
`busyRetryIn` was published every second whenever the cause was BusyElsewhere, including the loaded/reattach-banner path where nothing reads it. `BusyRetryLogic.showsCountdown(feed) = !feed.loaded`; `ChatBusyRetry` now publishes seconds only then (null otherwise) and, when not shown, sleeps the whole interval in one step instead of 15 wakeups. Retries still happen under the banner. Test added: `underTheReattachBannerNoSecondsArePublishedAndTheWaitIsOneSleep`.

## AED3: done
EN "chat", ID "chat" (as on the board) on every error page; strings changed: all `conn_*` page keys, `chat_busy/notfound/load_failed/profile_*`. A test fails if any of those strings contains conversation / session / percakapan / obrolan / sesi. Old words are untouched elsewhere (e.g. `chat_loading`, `chat_reattach_failed_*`).
Strings: notes table B rows EN+ID; P2 applied (chat pages "your PC" / "PC Anda", no placeholder; list pages keep `%1$s` = address). Added `conn_retry`, `conn_retry_in`, `conn_retry_every`, `conn_retry_soon`, `chat_back_to_chats`, 17 `link_*` keys. Removed `conn_details` (Details block gone) and `chat_busy_retrying` (replaced by `conn_retry_in`). Profile bodies got a fix sentence I wrote ("Start that profile in Hermes, then retry." / ID), not from the notes.
List-failed action is now "Retry" (was "Retry now") per the notes; `conn_retry_now` is still used elsewhere.

## design.md
§5 "Connection pages" replaced by "Error pages" (Option B text adapted to P2, with per-page actions, cue behaviour, "chat" word). §7: added "Exception (AE3)" line after the Q46 exception. Nothing else touched.

## Tests changed
- `LoadFailedCopyTest`: still tests each cause's title/body (and the profile naming); updated because `LoadFailedCopy` gained `action`/`path`, adds strip/cue tables; key list and placeholders updated (no `chat_busy_retrying`; chat keys carry no PC name).
- `ChatBusyRetryTest`: one test added; others unchanged and pass. `ConnectionNoticeTest` unchanged, passes.
- New: strip stack rule at 1.15, icons, description, spec size guard, cue line/progress/bar rules, action table, both strings files (same keys and placeholders, removed keys gone, wording rules), session-list table (title/body/action/strip/cuts/cue for every kind).

## Gate
`GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE3/gate-self`: `PASS android (0)`, `PASS licences (0)`; BUILD SUCCESSFUL. 1549 tests, 0 failures, 0 skipped. `lintDebug`: 0 errors, no finding on my new files or keys (58 warnings pre-existing, e.g. OldTargetApi). No suppressions, no new colours. AE2d ran its own gate in parallel; no failures in its files.

## Not verified
Device look at 393 dp; TalkBack order and the static "Trying again soon" description; font scale 1.3 (the stacked layout is built, never drawn); reduced-motion bar drop; dashed connector rendering; the pinned button against the nav bar on a real device (chat passes the screen's bottom inset as padding).
