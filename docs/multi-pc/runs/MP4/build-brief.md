# MP4 — switch and forget per PC (deep)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md`, `docs/multi-pc/spec.md` (Q150-Q164, P10-P13),
`docs/multi-pc/runs/MP-RT/red-team-report.md` §M1, §M2, §M3, §M4, §M5 and MINOR m4, m5, m6, m8, m9, m10 (binding: each "Plan
change (MP4)"), `docs/multi-pc/runs/MP2b/review-report.md` (MINOR 1-4, NIT 5-8, item 2), `docs/multi-pc/runs/MP2/review-report.md`
(MINOR-3 = board MPD2), board `docs/multi-pc/tickets.md` (MP4 row, deferred MPD2 and MPD5). Built on MP2 (`CredentialStore.pcs`,
`activate`, `remove`), MP2b (`LinkState` carries `pcId`, `PcForget`), MP3 (per-PC drafts/history/alerts, `PcDataMigration`).
Code root `android/app/src/main/java/io/github/justcallmesu/aristotle/` (below `A/`).

## Goal
The app can switch the active PC and forget ONE PC correctly, as a data/container layer the UI ticket (MP6) calls. No new
screens here (MP6 draws the chip, sheet, Settings list, banner, dialogs). After this ticket every behaviour below is reachable
from `AppContainer` (or a small class it owns) and unit-tested.

## Build
1. **Switch API:** `switchTo(pcId): SwitchResult` (wraps `credentials.activate`, returns Activated / Unavailable / Unreadable /
   Missing) and a `pcs` view for the UI: per PC id, display name (from `/v1/me` `pc.name` — store it as
   `pcname.server.<pcId>`, written only while that pcId is still stored (red-team m3); a user rename key `pcname.user.<pcId>`
   reserved for MP6), address fallback, last used, active flag. Expose the active pcId (MPD2).
2. **On every active-PC change** (switch, fallback after a removal, revoke): clear session notifications + `AlertRouter` state and
   the stock tray (Q158); the NEW PC's stock alert backlog is marked seen before its long-poll can notify (Q156, red-team M3 — a
   "switched to" path, NOT `clear()`: the per-PC cursor from MP3 must survive, red-team M2); a late stock answer for a PC that
   is not active posts nothing (`postStockAlerts` re-checks); notification taps carry the pcId and a tap for a non-active PC
   opens Home and nothing else (Q158, m6); `ResumedSessions`/`SessionWatcher` keyed by PC + generation + profile so B's profile is
   never listed on A's socket (red-team M1; the profile follows credentials, not the link — order them). Route keys for chat,
   cron, running include the pcId (m6). Cancel a running app-update download that belongs to a PC being forgotten (m8).
3. **Revoke as an event, not a state** (MP2b review item 2): the link sends `Revoked(pcId)` to a non-conflated channel BEFORE
   publishing the state; `AppContainer` consumes the channel. Move the revoke wiring (`AppContainer.kt` revoke collector) into a
   small testable class (MP2b review MINOR 1). Test: `Revoked(A)` followed at once by `activate(B)` still removes A; keep the
   reviewer's no-loop probe as a test (A dialled at most twice).
4. **Forget one PC — every caller** (red-team M5 + MP2b MINOR 3), each a row in the tests:
   a) revoke (`PcForget.revoked`), b) unreadable entry (D28), c) Home error page "Pair again" -> re-pair THAT PC (Q160: keeps its
   settings — here only route to the re-pair flow for that pcId; MP5 builds the carry-over), d) Keystore page "Pair again",
   e) Settings Unpair `PcRecords.unpair(pcId)` (`A/data/PcRecords.kt:33` wipes the ACTIVE PC today: must remove THAT pcId).
   Per-PC clears only: that PC's history lines and queued items (MP3 `clear(pcId)`), drafts, alert keys, `profile.`/`pins.`/
   `pcname.`/home-mode keys, `ServerVersions.clear(pcId)` (not `clearAll`). The debug log: keep it (it is diagnostics, not PC
   data; red-team m9) except on removing the LAST PC (today's behaviour). Q157: with another PC stored, removal switches to the
   most recently used remaining PC and raises a `pcRemoved` notice state (PC name + reason) for the Home banner; a second removal
   replaces the first (Q164); never set the pair-screen notice in that case (MP2 NIT-2). With no PC left: pair screen + today's
   notice. Unpair confirm needs "which PC comes next": expose `nextAfterRemoving(pcId)` (Q164).
5. **LAN** (red-team M4 second half): cancel a running search on a switch; one search after a switch when offline on Wi-Fi.
6. **Background service** (m5, MPD5): `keepRunning` must not stop the service on a `Revoked` of a PC that is no longer active, and
   a removal that switches to another PC keeps the service; test both.
7. **Home mode per PC** (Q162): Chats/Stocks stored per pcId, default Chats; forgotten with the PC.
8. **Ongoing notification** names the active PC (Q164, P11 strings: add the EN/ID strings
   "Connected to %1$s via %2$s" etc. per `docs/design.md` §5 Ongoing notification), fallback to the address (MP2b review MINOR 4).
9. Stocks ViewModels: add the wrong-PC test to the five that lack one (MP2b MINOR 2). Terminal entry follows the active PC
   (NIT 8).

## Non-goals
No chip/sheet/Settings list/banner/dialog UI (MP6). No "Add a PC" or carry-over on re-pair (MP5). No server change.

## Acceptance tests (RED first in a scratch COPY where the types allow; else the PM mutates)
Race tests (sequential case per order, plus staggered): M1 (profile/socket), M2 (late stock answer after switch posts nothing;
cursor survives a switch), M4 (find for A after switch to B ignored, search cancelled), revoke-event race (item 3).
One row per forget caller (item 4 a-e) asserting exactly which PC's keys go and which stay, and the resulting active PC/notice.
Q156: switching to a PC with a backlog notifies nothing and its list shows them seen. Q158 taps. Q159 at start. m5 service.
One-PC behaviour unchanged except where a decision above says otherwise (list each). Lint 0 errors on new files. Own classes
first, then ONE full `testDebugUnitTest`.

## Files you may edit
`android/app/src/main/**` (incl. `res/values*/strings.xml` for item 8 only), `android/app/src/test/**`, `docs/multi-pc/runs/MP4/**`.
A read-only reviewer may be reviewing the committed MP3 in parallel (scratch copy); nobody else builds.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (restore from your own copy or `git show HEAD:<f> > <f>`). RED runs and mutants
in a scratch COPY under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp4/` (copy CHANGELOG.md and docs/quotes.json next
to it). Shell: one simple command per call or a script with plain `bash`; no `bash -c`, heredocs, `{ }`, chained `$(...)`; never
retry a blocked command in the same form. One Gradle run at a time; wait with the process tool; kill only PIDs you started (never
`pkill`/`gradlew --stop`). ~3 GB RAM. No installs, no adb. Do not edit skills, memory or agent config. The user is asleep:
decide technical calls yourself inside these rules and list them; stop only for the cases below.

## Stop and ask if
A rule above contradicts a spec decision (Q/P id) in the code's reality; a one-PC user-visible behaviour must change beyond the
listed decisions; an existing test's EXPECTED value must change for a reason other than the decisions above.

## Report
`docs/multi-pc/runs/MP4/build-report.md`: API for MP6 (signatures), each item 1-9 with files, tests (names) + RED evidence,
changed existing tests (and why each still tests its title), technical calls you made, assumptions.
