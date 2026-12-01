# MP0 — multi-PC discovery (READ-ONLY, deep)

Repo `/home/justcallmesu/project/personal/Aristotle` (Go server `server/`, Android app `android/`, desktop app `desktop/`). Read
`PROJECT.md`, `docs/spec.md` (esp. Q25, Q60, Q65, Q73), `docs/protocol.md`, `docs/multi-pc/spec.md`. Goal: the facts a PM needs to
design "the phone is paired with several PCs and switches between them without re-pairing". You design nothing final; you answer
the numbered questions with evidence and propose options.

Every claim: **VERIFIED** with `full/path:line` (re-open each cite before writing it) or **ASSUMED** with what would confirm it.
Never shorten paths with `...`.

## Questions
1. **Phone storage per PC.** `data/CredentialStore.kt` (entries, `entryKey(pcId)`, "active" PC, `wipeActive`): can it already
   hold several PCs? List EVERY piece of per-PC or per-pairing state on the phone and how it is keyed (pcId or global):
   credentials/pin/addresses/lastGood, ProfileSelection, SessionPins, ChatDrafts, ServerVersions, connection log, diagnostics,
   home views, ResumedSessions, alert router / notifications, stocks caches/settings (watchlist, holdings, brief, alerts feed),
   app-update state, What's new, terminal access, anything else. Say which would mix data between PCs if two existed.
2. **Link.** `data/LinkManager.kt`, `LinkService`, `RelayLink`, `AppContainer`: one process-wide link today? What would it take
   to (a) switch the active PC (tear down, rebuild), (b) keep several links at once (cost: sockets, battery, foreground service,
   4-per-device server cap)? Where does `pcId` flow today?
3. **Pairing / re-pair / unpair.** `PcRecords.replace`, `unpair`, pairing UI (`ui/pairing/*`, `RepairRoute` in `ui/AristotleApp.kt`):
   how would "add another PC" differ from re-pair; what is wiped today and why; what happens to the server-side device entry.
4. **Background work per PC.** Session watcher notifications, stocks alert long-poll, PC-status poll, app-update check: per
   active PC only? What would "notifications from all paired PCs" require?
5. **Discovery & addresses.** LAN discovery filters on the pinned fingerprint (`data/LanDiscovery.kt` `DiscoveryTxt`): impact of
   several pins (scan once, match any); address store per PC.
6. **App updates.** Server offers an APK (`/v1/app/update`, `/v1/app/apk`): with two PCs on different versions, which one
   updates the phone; downgrade risk; compatibility banner (ServerVersions, D48).
7. **PC identity on screen.** The app has no PC name (`data/PcCredentials.kt:20-30`). What can the server provide cheaply
   (`/v1/me`, `/v1/pc-status`, pairing payload `PairPayload.kt`, mDNS instance name "Aristotle on <host> (<fp8>)")? Server
   changes needed, protocol version impact.
8. **Stocks.** Each server runs its own stocks engine and state (watchlist, holdings, alerts). What does the phone cache, and
   what would a user see when switching PCs?
9. **Server side.** Does anything on the server assume one phone/one PC that matters here (device caps, tokens)? Anything the
   desktop app needs (probably none — say so with evidence).
10. **Migration.** Existing installs have one pairing: how does it become "PC #1" with no data loss; rollback to an older app.
11. **Template search.** Existing patterns to follow (e.g. ProfileSelection per pcId, the profile picker sheet) and what not to copy.

## Output (write `docs/multi-pc/discovery.md`, the only file you may write)
- Answers 1-11 with cites.
- 2-3 design options for the smallest useful multi-PC (e.g. A: one active PC at a time with a switcher, others idle;
  B: active PC + notifications from all; C: ...), each with cost (files/areas touched, server changes, protocol bump), risks,
  and what is deferred.
- The BUSINESS questions the user must decide (2-4 options each, recommended first, consequence each), e.g. switch UX,
  notifications from inactive PCs, per-PC vs shared stocks, what "unpair one PC" deletes, PC naming, update source.
- A proposed ticket list with dependencies (server / android / docs), each small enough for one worker.

## Rules
READ-ONLY on the repo except `docs/multi-pc/discovery.md`. No builds needed; if you run tests or Gradle, do it in a scratch copy
under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp0/`. No git checkout/restore/stash/reset/commit/push. Shell: one
simple command per call or a script run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Do not touch the phone, the
PCs' services, Hermes, or `~/hermes-mobile-remote/`. Do not edit skills, memory or agent config.
