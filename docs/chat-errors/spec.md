# Chat errors: clear reasons and a new error-page style

Status: design pass (AE1) before build. Ships inside release 2.3.0 (Q142).

## 1. Why
On 2026-12-01 the phone showed "Can't open this conversation … session.resume failed: 4001" for chats on cachyos-asus-1.
Diagnosis (PM, probe on that PC): Hermes refused `session.resume` with `4001 runtime_coordination_required`, because the
Hermes Desktop on that PC runs its own backend next to `hermes-gateway.service` and was busy in those chats. Our app and
relay sent the right request; the app hid the reason behind the bare code. Probe results: 10 of 11 pm chats resumed,
the busy one refused; resume without `profile` answers `4001 not_found`.

## 2. Current behaviour (VERIFIED)
- `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatScreen.kt:349` shows `LoadFailed` when
  `feed.problem != null`; `LoadFailed` (`ChatScreen.kt:808-818`) = fixed headline `chat_load_failed_title`, fixed body
  `chat_load_failed_body`, the raw problem string in mono, one Retry button.
- `android/app/src/main/java/io/github/justcallmesu/aristotle/data/chat/ChatFeed.kt:136-139` keeps only `e.message`
  ("session.resume failed: 4001") as `problem`; the Hermes reason (`RpcException.error.reason`) is dropped.
- `docs/design.md` §5 "Connection pages" is the binding style for these pages (headline, no icon, one paragraph, mono
  Details, one button): 4503 "Hermes isn't running", 4505 "Hermes was updated", and the chat load failure.

## 3. Hermes refusals seen on `session.resume` (asus Hermes v0.23.1, probe 2026-12-01)
| Code | reason | Meaning for the user |
|---|---|---|
| 4001 | `runtime_coordination_required` | Chat is busy in another Hermes runtime on that PC (the Desktop's own backend) |
| 4001 | `not_found` | Chat not found in that profile (deleted, or asked without its profile) |
| 4001 | `profile_mismatch` | Profile not served by the running Hermes (protocol.md §3) |
| 4007 | `session not found` | Same as not_found (older path, `tui_gateway/methods_session.py` `_resume_locate`) |
| 5000 | resume failed message | Hermes failed while loading the chat |
| other | — | Unknown: generic text + details |
Full list of reasons to map is a build-ticket discovery item (AE2), read from the Hermes source the server talks to.

## 4. Decisions
| Id | Decision | Source | Consequence |
|---|---|---|---|
| Q140 | Chat load errors show Hermes' reason in plain words instead of the bare code; the raw code stays available as details. | User 2026-12-01 ("sure clear error text") | Needs the reason kept in the chat feed state, a reason → text mapping, EN + ID strings. |
| Q141 | All three error pages (chat load failure, 4503 Hermes isn't running, 4505 Hermes was updated) get ONE new consistent style. Supersedes the `docs/design.md` §5 "Connection pages" form once the user picks an option (AE1). | User 2026-12-01; PM reading — confirm: the question named three pages, but `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/sessions/ConnectionPage.kt:35` has four kinds (HermesDown, HermesUpdated, CertificateChanged, ListFailed), so the style covers all five pages. | design.md §5 is rewritten with the picked option before the build. |
| Q142 | Ships inside release 2.3.0; the paused 2.3.0 release waits for these tickets. | User 2026-12-01 | Release steps on `docs/desktop/tickets.md` resume point run after AE2/AE3 commit. |
| Q143 | Busy chat (`runtime_coordination_required`): show why, and retry by itself about every 15 s while the page is on screen; the chat opens as soon as the PC frees it. A manual Retry stays. | User 2026-12-01 | Retry only while visible and online (no background polling); stops on leaving the page. Interval 15 s = user's pick. |
| Q144 | Visual options (HTML mockups, light/dark, EN/ID) first; the user picks before any UI build. | User 2026-12-01 | AE1 design pass blocks AE3. |
| Q145 | Error-page style = option **B "Link path"** from `docs/design/chat-errors/options.html` (three-tile strip showing where the link stops, then title, paragraph, retry line, mono details, pinned action). Needs a written exception to design.md §7 "no icon above state-page headlines" and a stacked strip at large font scale. | User 2026-12-01 ("B for the error pages good") | AE3 builds B for all error pages; design.md §5 + §7 rewritten from `docs/design/chat-errors/notes.md` (option B text). |
| Q146 | Copy says "PC" (not "laptop") and "chat" (not "session"), as on the board. | PM reading — confirm (user picked B without answering this) | Strings follow the board's option B copy. |
| P1 | While an auto-retry attempt is still waiting for Hermes, the busy page holds "Trying again in 15 s" (the countdown starts only after the answer). Builder addition in AE2b. | User confirmed 2026-12-01 ("OK, hold at 15 s") | On a slow PC the line stays at 15 s until Hermes answers; no jumping button, no stale "1 s". |
| Q147 | AE2 gets a third fix round (AE2c) beyond the 2-round cap: remove the bug class "chat shown live without a confirmed resume" (shortcut only when Hermes confirmed the subscription) + the reviewer's join fix + release on timeout + tests; PM gate + mutation, then a short focused deep re-review before the commit. | User 2026-12-01 | One more review cycle before AE2 commits; AE3 waits. |
| P2 | The app stores no PC name (`android/app/src/main/java/io/github/justcallmesu/aristotle/data/PcCredentials.kt:20-30`; the server sends none). Error pages say "your PC" on chat pages and keep the address on list pages (as today) instead of the board's `cachyos-asus-1`. A PC name arrives with the multi-PC spec. | PM technical call 2026-12-01 | No server change in 2.3.0. |
| P3 | Profile-unavailable chat page (not on the board): tile word "Profile not served" / "Profil tidak dilayani", body ends "Start that profile in Hermes, then retry." Builder addition in AE3. | PM reading — confirm | Copy only. |
| P4 | 4503 "Hermes isn't running" shows a static line "Aristotle tries again every 10 s" (no countdown bar): `LinkState.HermesDown` exposes no next-attempt time. Builder addition in AE3, PM accepted. | PM technical call 2026-12-01 | A real countdown needs `LinkManager` to publish the next attempt; not in 2.3.0. |
