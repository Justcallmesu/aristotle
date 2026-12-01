# AE3 — error pages in the picked style B "Link path" (all pages)

Spec: `docs/chat-errors/spec.md` (Q141 all error pages, Q143 busy retry, Q145 option B, Q146 copy words, P1, P2 no PC name).
Design source (binding for this ticket): `docs/design/chat-errors/notes.md` — "Shared rules", "Contrast", "Option B. Link path",
"Strings (key, EN, ID)" (B rows) — and the board `docs/design/chat-errors/options.html` (B screens; state → tile map in
`docs/design/chat-errors/options-src/src.html` `STATES`). Screens: `docs/design/chat-errors/shots/opt-b-{light,dark}{,-id}.png`.
Repo `/home/justcallmesu/project/personal/Aristotle`; read `PROJECT.md`, `docs/design.md` (tokens, §5, §7).

## Goal
Every error page uses option B: a link strip (`LinkPath`) showing where the link stops, then `headlineSmall` title, one paragraph
(cause + the one fix), the retry line where the page retries itself, the mono details caption, and ONE full-width action pinned
at the bottom (thumb zone).

## Pages
List pages (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/ConnectionPage.kt`, `PageKind`; call site
`ui/sessions/SessionsScreen.kt:292`): HermesDown (4503, Retry now), HermesUpdated (4505, Check again, tonal), CertificateChanged
(Pair again), ListFailed (Retry). Strip: Phone / Server / Hermes.
Chat pages (`ui/chat/ChatScreen.kt` `LoadFailed`, `ui/chat/LoadFailedCopy.kt`, cause from `data/chat/ChatLoadProblem.kt`):
BusyElsewhere (auto-retry line from `ChatUiState.busyRetryIn`, P1 "holds 15 s"; Retry now), NotFound (Back to chats — add the
navigation callback the chat route already has for back), ProfileUnavailable (Retry; tiles: Phone ok / Hermes "Profile not served"
or similar short word, EN+ID), Unknown (Retry). Strip: Phone / Hermes / Chat.

## Build
1. `LinkPath` composable in `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/` per notes "Option B"
   (tiles, connectors, dashed broken segment, icons `close`/`schedule` from the app's existing icon set — check what is
   available, no new icon dependency), one accessibility node with a full contentDescription, stacked rows above font scale
   1.15 (notes: "collapse the strip into three stacked rows"). Tile state model + state→tiles mapping as PURE functions with
   table tests (every page kind and every chat cause).
2. One shared error-page layout composable used by BOTH ConnectionPage and LoadFailed (no duplicated layout code): strip,
   title (heading semantics, liveRegion Polite on the title only), body, optional retry cue, details caption, pinned action.
3. Retry cue per notes "Shared rules": tabular text + 4 dp determinate tertiary bar updated once per second, no looping
   animation; the countdown text is NOT a live region; reduced motion drops the bar. Busy chat uses `busyRetryIn`. For 4503,
   use what `LinkState` / `LinkManager` already exposes about the next attempt; if no next-attempt time is exposed, show a
   static line ("Aristotle tries again every 10 s" / ID) instead of inventing a countdown, and say so in the report.
4. AED2: only count `busyRetryIn` every second when the full error page is the one shown (not on the reattach-banner path), or
   explain why that is not cheap.
5. Copy: B strings from the notes table (EN + ID) with P2 applied: chat pages say "your PC" (no PC name); list pages keep the
   address as `%1$s` like today. AED3: one word for the thing — "chat" in EN; ID pick one (prefer "chat" as the board does) and
   use it on every error page; do not reword strings outside the error pages. Keep existing keys where the page is the same;
   remove keys that become unused (lint will tell).
6. `docs/design.md`: replace §5 "Connection pages" with the notes' Option B replacement text (adapted to P2), and add the §7
   exception line. Keep the rest of design.md untouched.

## Tests
Pure mapping tables (page kind / cause → tiles, copy, action), font-scale switch rule, retry-cue text formatting, both strings
files contain every new key with the same placeholders (follow `ui/chat/TrMinorsTest.kt`). Existing ConnectionPage/LoadFailed
tests updated only where the page content changed (say why each still tests its title).

## Acceptance
`GATE_ONLY=android bash docs/v1-tickets/gates.sh docs/chat-errors/runs/AE3/gate-self` GREEN with count; lint clean on new files,
no suppressions; contrast only from existing tokens (no new colours).
A parallel worker (AE2d) edits `data/SessionWatcher.kt`, `data/chat/ChatFeed.kt`, `data/ResumedSessions.kt` and their tests: NOT
yours. Iterate with your own test classes; if the full gate fails in AE2d's files, report "not mine".

## Files you may create/edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/components/` (new files), `ui/sessions/ConnectionPage.kt`,
`ui/sessions/SessionsScreen.kt` (call site only), `ui/chat/ChatScreen.kt` (LoadFailed + call site + back callback wiring),
`ui/chat/LoadFailedCopy.kt`, `ui/chat/BusyRetry.kt` + `ui/chat/ChatViewModel.kt` (AED2 only), `ui/AristotleApp.kt` (only if the
chat's Back-to-chats needs wiring there), `android/app/src/main/res/values/strings.xml`, `values-in/strings.xml`, tests under
`android/app/src/test/...` for these, `docs/design.md` (§5 error pages, §7 exception), report `docs/chat-errors/runs/AE3/build-report.md`.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (pre-edit copies in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae3/`).
Shell: one simple command per call or a script file run with plain `bash /abs/script.sh`; no `bash -c`, heredocs, `{ ...; }`,
chained `$(...)`. Kill only PIDs you started; wait on Gradle with the process tool. No installs, no adb. Do not edit skills,
memory or agent config. Load and follow the `antislop-ui` skill.

## Stop and ask if
A page cannot be built without a server/protocol change, or the design notes contradict `docs/design.md` tokens.

## Report
Files, the shared layout + LinkPath API, mapping tables, cue behaviour per page (and 4503 next-attempt source), AED2/AED3
outcome, design.md diff summary, gate line + count, NOT verified (device look, TalkBack, 1.3x font).
