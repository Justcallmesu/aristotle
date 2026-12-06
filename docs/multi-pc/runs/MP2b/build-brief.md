# MP2b — the link says which PC it belongs to (deep) — red-team BLOCKER B1

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md` first, then `docs/multi-pc/spec.md` (Q150-Q160),
`docs/multi-pc/runs/MP-RT/red-team-report.md` (B1 in full; M4 for found addresses; m5/m8 for context), `docs/multi-pc/tickets.md`
(MP3/MP4 build on this; deferred MPD2). MP2 (committed `4dc01e8`) gave `CredentialStore` `pcs`, `activate(pcId)`, `remove(pcId)`.
Code root `android/app/src/main/java/io/github/justcallmesu/aristotle/` (below `A/`).

## The bug (PM-VERIFIED)
`A/AppContainer.kt:301`: `link.state.collect { if (it == LinkState.Revoked) forgetPc(PairNotice.Revoked) }`; `forgetPc`
(`:361-376`) calls `credentials.wipeActive()` (`A/data/CredentialStore.kt`), which removes WHICHEVER PC is active at that moment.
`LinkState` (`A/data/LinkState.kt:4-47`) carries no PC. Once the active PC can change (MP4), a revoke of PC A processed after a
switch to PC B deletes B's working pairing. The same missing PC id lets consumers pair the NEW PC's credentials with the OLD
PC's address for a moment after a switch: `combine(credentials.state, link.state, ...)` in `UpdateTarget.of`
(`A/data/update/AppUpdate.kt:28-30`), `AlertPolicy.target` (`A/data/stocks/Alerts.kt:145-149`), `TerminalAccess`
(`A/AppContainer.kt:189`), and the stocks ViewModels reading `link.serverEndpoint` (`A/ui/stocks/*ViewModel.kt`).

## Goal
Every link state that belongs to a PC names that PC, and every consumer that pairs a PC's credentials with a link address checks
it is the same PC. A revoke removes exactly the PC that was revoked.

## Required shape (technical calls are yours inside these invariants; explain them in the report)
1. `LinkState` states produced by a PC session carry `pcId`: at least `Online`, `Offline`, `HermesDown`, `HermesUpdated`,
   `Revoked` (today an `object`; becomes a class with `pcId`). `Idle`/`Stopped` may stay PC-less. Provide one extension
   (e.g. `val LinkState.pcId: String?`) and a PC-checked address helper (e.g. `fun LinkState.serverEndpointFor(pcId: String)`)
   so consumers never compare by hand. Keep `serverEndpoint` only if a caller truly needs a PC-less read; otherwise replace it.
2. `LinkManager` (`A/data/LinkManager.kt`): the `PcSession(paired)` stamps `paired.pcId` on every state it publishes. A state
   from a cancelled session is never published after the next session started (check `collectLatest` + `current.value` writes
   at the end of `run()`/`finally`).
3. Revoke: `AppContainer` reacts to `Revoked(pcId)` by removing THAT pcId (`credentials.remove(pcId)` via a `forgetPc(reason,
   pcId)`), never `wipeActive()`. Keep today's other clears in `forgetPc` (history, diagnostics, `ServerVersions.clearAll`,
   alerts, stock state) as they are; MP4 makes them per PC. With one PC stored, the user-visible result is identical to today
   (pair screen + Revoked notice). The other forget paths (Home "Pair again", Keystore page, D28) stay unchanged here (MP4).
4. Found addresses (red-team M4, first half): `useFound` takes the pcId the discovery ran for (`LanAutoFind`
   `A/AppContainer.kt:299`, `onFound = link::useFound` `:172`, `A/data/LanDiscovery.kt:435`); a find for another PC than the
   running session's is dropped; `found` is reset when a `PcSession` starts (`LinkManager.kt:217-219` resets only `removed`).
5. Connection history: the `ConnectionEvent`s `LinkManager` records (`A/data/ConnectionLog.kt:43-64`) carry the session's pcId
   in memory (field on the event). Do NOT change the stored `LogEntry` format (MP3 owns that, with migration); just make the
   pcId available at `record`.
6. Consumers: `UpdateTarget.of`, `AlertPolicy.target`, `TerminalAccess`, `LanAutoFind`, the stocks ViewModels, `BackgroundRules`
   (`A/data/BackgroundRules.kt:16`, `:34`), `LanDiscovery.kt:372-377`, `SessionRepository`, `RunningWork`, `SessionWatcher`,
   `ChatFeed`, `linkLogLine` (`A/AppContainer.kt:422-426`, keep no address in the log): each uses the PC-checked helper where it
   pairs credentials with an address, and otherwise compiles unchanged in behaviour. List every consumer you touched and why.

## Non-goals
No switch UI, no `activate` caller, no per-PC clears, no watcher re-keying (M1), no cancel of searches on switch (M4 second half),
no stored-format change (MP3), no notification changes (MP4). No server change.

## Acceptance tests (RED first in a scratch COPY where the types allow; where the new types cannot compile against old code, say
so — the PM then mutates the rule)
- Revoke race: two stored PCs, A active; A's session publishes `Revoked(A)`; before `forgetPc` runs the active PC becomes B
  (call `credentials.activate(B)` in the test at the right moment): result = A removed, B still stored AND active, state
  `Paired(B)`. Sequential cases for both orders (revoke handled before / after the switch).
- One PC revoked: identical to today (entry gone, `Unpaired`, Revoked notice) — existing tests stay green unchanged.
- Consumers: `UpdateTarget.of(Paired(B), Online(pcId=A, ...))` = null; same for `AlertPolicy.target` and the terminal/stocks
  reachability helper; with matching pcId = as today.
- LinkManager: every published state of a session carries its pcId; after a credentials switch A->B no state with pcId A is
  published once B's session started (drive with the existing `LinkManagerTest` fakes).
- Found: `useFound(B, x)` while A's session runs is ignored; `found` is empty at the start of every session.
- Existing tests that must change because of the new types: change only the type construction (e.g. `Revoked` -> `Revoked(pcId)`,
  `Online(e, g)` -> `Online(pcId, e, g)`); for each changed test say it still tests what its title says.
- Lint on every new file, 0 errors. Run your own classes and the touched consumers' tests; then ONE full
  `cd android && ./gradlew --no-daemon testDebugUnitTest` at the end (the PM runs the gate again).

## Files you may edit
`android/app/src/main/java/**` and `android/app/src/test/java/**` as needed for the above; `docs/multi-pc/runs/MP2b/**`.
Not `server/**`, `docs/design*`, `CHANGELOG.md`, strings. Nobody else is building now; the PM may start a review of committed
code in parallel (read-only).

## Hard rules
Never git checkout/restore/stash/reset/commit/push (restore from your own copy or `git show HEAD:<f> > <f>`). RED runs and
mutants in a scratch COPY under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp2b/` (copy CHANGELOG.md and
docs/quotes.json next to it; the build reads them). Shell: one simple command per call or a script with plain `bash`; no
`bash -c`, heredocs, `{ }` groups, chained `$(...)`; never retry a blocked command in the same form. One Gradle run at a time,
wait with the process tool; kill only PIDs you started (never `pkill`/`gradlew --stop`). No installs, no adb. ~3 GB RAM free.
Do not edit skills, memory or agent config.

## Stop and ask if
A consumer cannot know the PC it serves; making `Revoked` carry a pcId changes a user-visible behaviour with one PC; an existing
test's EXPECTED value (not just a constructor) must change.

## Report
`docs/multi-pc/runs/MP2b/build-report.md`: the shape you chose, consumers touched, tests (names) + RED evidence, changed
existing tests, assumptions.
