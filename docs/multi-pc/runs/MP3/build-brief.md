# MP3 — Android data: drafts, connection history and stock alerts kept per PC (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md`, `docs/multi-pc/spec.md` (Q151, Q152, Q156),
`docs/multi-pc/runs/MP-RT/red-team-report.md` §M6 (binding: items 1-6) and m7, m10; board `docs/multi-pc/tickets.md` (deferred
MPD3). Built on MP2 (`CredentialStore.pcs`, `remove`) and MP2b (`LinkState`/`ConnectionEvent` carry `pcId`). Code root
`android/app/src/main/java/io/github/justcallmesu/aristotle/` (below `A/`).

## Goal
Each PC keeps its own drafts, connection history and stock-alert cursor/seen state on the phone; existing data moves to the
current PC without loss; an older app (rollback) still works on what it can see; data of removed PCs does not pile up.
Nothing in the UI changes (the switch UI is MP4/MP6). With one PC the user sees exactly what he sees today.

## Rules (from red-team M6, PM-accepted)
1. **No one-time flag.** Every start, BEFORE any reader, each store migrates its own legacy keys in ONE `edit()`; running it
   twice changes nothing. Legacy shapes: `draft:<sid>` + `draft_time:<sid>` (`A/data/chat/ChatDrafts.kt:51-56`); the stock slot
   `alerts_pc`/`alerts_after`/`alerts_seen` (`A/data/stocks/Alerts.kt` `StockAlertStore`, companion keys); history lines with no
   `pc` field (`A/data/ConnectionLog.kt` `LogEntry`). They move to the pcId in `active_pc` (clear text; read it through the
   store/KeyValueStore without the Keystore). With no `active_pc`: drafts and history lines stay as they are until one exists;
   the stock slot moves to `alerts_pc`'s own pcId (it names its PC).
2. **Drafts:** new prefix `pcdraft:<pcId>:<sid>` / `pcdraft_time:<pcId>:<sid>` (pcIds are `dev_<12 hex>`, no `:`;
   `server/internal/devices/devices.go:106`). `ChatDrafts` migrates lazily and synchronously on first access under a lock, so a
   draft typed before the migration is never overwritten (`ChatViewModel.kt:108` and `SessionsViewModel.kt:553` read early). A
   legacy draft with no timestamp gets one (now). If both a legacy and a new key exist for the same session, the NEWER timestamp
   wins. API takes the pcId (`get(pcId, sid)`, `put(pcId, sid, text)`, `clear(pcId)`, `prune()` all PCs); callers pass the
   active PC's id (`ChatViewModel`, `SessionsViewModel`, `PcRecords.unpair`). Unpair clears only that PC's drafts (Q152;
   today it clears all, `ChatDrafts.kt:42-49`).
3. **History:** `LogEntry` gains `pc: String? = null` (additive; old builds skip unknown fields? — VERIFY the old decoder: if
   the v2.3.0 `Json` is strict, a line with `pc` must still be skipped-not-crash; `read()` already skips a line it cannot read,
   `ConnectionLog.kt:155-157`; report which). Lines without `pc` are stamped ONCE, on disk, at start (rule 1), never attributed
   at read time. Every `ConnectionEvent` gets its pcId at the source: MP2b already stamps Connected/Switched/Offline/Demoted; add
   it to Found/NotFound/CantScan (PcFinder/LanAutoFind: the PC the search ran for), Saved (`CredentialStore.remember`, its
   `pcId` argument), Deleted (the address delete in Settings: the active PC). Views: `entries(pcId)`; clear per PC
   (`clear(pcId)`: only that PC's lines and queued items, not a global generation that drops every PC's queue, `:122`, `:135-141`).
   The 200-line / 7-day caps (`MAX_ENTRIES`, `MAX_AGE_MILLIS`) apply per PC (red-team m7).
4. **Stock alerts:** per-PC keys `alerts_after.<pcId>`, `alerts_seen.<pcId>`; `cursor(pcId)` reads that PC's; `take` writes
   that PC's; `clear(pcId)` for one PC, `clearAll()` for today's Unpair-of-everything callers until MP4. The legacy slot migrates
   to its `alerts_pc`; if per-PC keys already exist for that pcId, keep the LARGER cursor and the LARGER seen (no re-notify after a
   rollback). `feed` stays the active PC's (reset on a PC change as today). Keep the `generation` drop rule.
5. **Orphan sweep at start** (after the migrations, same start step): delete every per-PC key whose pcId has no `pc.<id>`
   entry: drafts, `profile.<id>` and `pins.<id>.*` (`A/data/ProfileSelection.kt:62`, `:95`; Home views `pins.<id>.<p>#view`),
   alert keys, history lines, and `used.<id>` keys (MPD3). One `edit()` per file. Never delete legacy (un-migrated) keys.
   Read the stored PC ids from clear text (`CredentialStore.pcs` or the keys), never the Keystore.
6. Order of the start step: credentials loaded (pcs known) -> migrate each file -> sweep -> readers start. Put it in ONE place
   (e.g. a `PcDataMigration` run synchronously in `AppContainer` init before `connectionLog.start()` / before anything reads
   drafts or alerts); say where and why that is before every reader.

## Non-goals
No switch behaviour (clearing notifications, marking backlog seen on switch = MP4). No UI. No server change. Do not change
`CredentialStore`'s API. `PcRecords.replace` carry-over is MP5.

## Acceptance tests (RED first in a scratch COPY; where new APIs cannot compile against old code, show RED via a mutant)
- Each migration: legacy -> per PC; run twice = identical file; kill mid-migration impossible by construction (one edit) —
  assert one `edit()` per file with the instrumented store pattern used in `PcRecordsOrderTest` / `CredentialStorePcListTest`.
- Drafts: a `put` before the first `get` survives the migration; legacy + new for the same session -> newer wins; legacy without
  timestamp gets one; Unpair of A keeps B's drafts; old-build shape written AFTER migration (rollback then back) migrates again.
- History: unstamped lines stamped once on disk; a switch does not move lines between PCs; `clear(A)` keeps B's lines and B's
  queued lines; caps per PC; a line written by this build decoded by the v2.3.0 `ConnectionLog` (scratch copy of
  `git show v2.3.0:<path>`): skipped or read, never a crash, other lines intact.
- Stock: slot -> per PC; larger-cursor rule; `take` for A never touches B's keys; old-build slot after migration re-migrates.
- Sweep: keys of a pcId with no `pc.<id>` gone; keys of stored PCs and legacy keys untouched; `used.<orphan>` gone.
- One-PC behaviour unchanged: existing tests stay green with constructor/argument changes only; for each changed existing test
  say it still tests its title.
- Lint 0 errors on new files. Own classes first, then ONE full `testDebugUnitTest` at the end.

## Files you may edit
`android/app/src/main/java/**`, `android/app/src/test/java/**`, `docs/multi-pc/runs/MP3/**`. Not `server/**`, docs, strings.
A read-only reviewer may be reviewing the committed MP2b at the same time; nobody else builds.

## Hard rules
Never git checkout/restore/stash/reset/commit/push (restore from your own copy or `git show HEAD:<f> > <f>`). RED runs, mutants
and the v2.3.0 decode in a scratch COPY under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp3/` (copy CHANGELOG.md and
docs/quotes.json next to it). Shell: one simple command per call or a script with plain `bash`; no `bash -c`, heredocs, `{ }`,
chained `$(...)`; never retry a blocked command in the same form. One Gradle run at a time; wait with the process tool; kill only
PIDs you started (never `pkill`/`gradlew --stop`). No installs, no adb. Do not edit skills, memory or agent config.
The user is asleep: decide inside these rules; stop only for the cases below.

## Stop and ask if
A reader runs before the start step can run and cannot be moved; the v2.3.0 history decoder crashes on the new field; an
existing test's EXPECTED value must change.

## Report
`docs/multi-pc/runs/MP3/build-report.md`: where the start step runs, each migration + sweep, tests (names) + RED evidence,
v2.3.0 decode result, changed existing tests, assumptions.
