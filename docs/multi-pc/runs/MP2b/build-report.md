# MP2b build report — the link says which PC it belongs to (red-team B1)

Builder: deep worker, fresh context. Nothing committed. Scratch: `~/.hermes/profiles/pm/cache/scratch/mp2b/`
(logs, mutant copy under `copy/`, scripts `targeted.sh`, `loop.sh`, `prepare-copy.sh`).

## Shape chosen

### `LinkState` (`data/LinkState.kt`)
- `Online(pcId, endpoint, generation)`, `Offline(pcId, …)`, `HermesDown(pcId, details, address)`,
  `HermesUpdated(pcId, details, address)`, `Revoked(pcId)` (was an `object`, now a data class). `pcId` is the
  first, required parameter: the compiler makes every producer stamp it (no default that could be forgotten).
- `Idle`, `Connecting`, `Stopped` stay PC-less objects. `Connecting` is PC-less on purpose: it holds no address,
  ten UI states use it as the "link has not spoken yet" placeholder default, and `forPc` (below) shows another
  PC's state as `Connecting`. Making it carry a PC would need a fake PC for those defaults.
- Helpers, one place, so no consumer compares by hand:
  - `val LinkState.pcId: String?` (exhaustive `when`: a new state must be classified).
  - `fun LinkState.forPc(pcId): LinkState`: itself when it names `pcId` or no PC, else `Connecting`.
  - `fun LinkState.serverEndpointFor(pcId): ServerEndpoint?` = `forPc(pcId).serverEndpoint`: the PC-checked address.
  - `fun LinkState.onlineFor(pcId): Online?`: the live relay only when it is that PC's.
- `serverEndpoint` kept, documented as PC-less: its only remaining callers are the stocks UiStates' `reachable`
  getters, which read a state their ViewModel already passed through `forPc(pc.pcId)` (and `serverEndpointFor` itself).

### `LinkManager`
- `PcSession` stamps `paired.pcId` on every state and every history event it publishes.
- Cancelled sessions: `collectLatest` cancels **and joins** the running session before the next block starts
  (kotlinx `transformLatest`), so nothing an old session publishes can follow the next session's first state.
  I did not add an `ensureActive()` guard before writes: the only write a cancelled session can still make is in
  the non-suspending stretch after a socket end, i.e. before the join completes, and that write is a correctly
  stamped state (a `Revoked(A)` there is a real revoke of A that must not be dropped). The two
  `current.update` calls after a backoff sleep now change the state only if it is still this PC's `Offline`.
- Found addresses (M4 first half): `useFound(pcId, endpoint)` drops a find unless `pcId` is the running session's
  (`sessionPc`, null while idle/stopped). The slot holds `FoundAddress(pcId, endpoint)` and the session only uses
  its own PC's (`foundHere`/`takeFound`), so a find that races a switch is ignored even if it passed the first
  check. `found` is emptied when a `PcSession` starts (with `removed`).
- History (item 5): `ConnectionEvent.Connected/Switched/Offline/Demoted` gain a `pcId` field, filled with the
  session's pcId at `record`. `LogEntry` (stored format) is unchanged; `LogEntry.of` ignores the field (MP3).

### Revoke (`data/PcForget.kt`, new; `AppContainer`)
- `PcForget(credentials, clearLogs)`: `revoked(pcId)` = clear history + debug log, `credentials.remove(pcId)`,
  `ServerVersions.clearAll()`; `active()` = the same with `wipeActive()` (today's sequence, unchanged).
  `PcForget.revokes(link)` = the `Revoked` states' pcIds. Extracted so the sequence is unit-testable (AppContainer
  needs a Context).
- `AppContainer`: `PcForget.revokes(link.state).collect { forgetRevoked(it) }` → `forget(PairNotice.Revoked) {
  forgetting.revoked(pcId) }`. `forgetPc(reason)` (Home "Pair again", Keystore page) → `forgetting.active()`:
  unchanged behaviour. The screen clears (notice, epoch, alerts, stock state, before and after) are as before.
- One PC stored: `remove(A)` of the active and only PC clears the pointer and publishes `Unpaired`, the same
  storage and state as `wipeActive()` (asserted by a test). User-visible result unchanged: pair screen + Revoked notice.

## Consumers touched and why
| Consumer | Change | Why |
|---|---|---|
| `UpdateTarget.of` (`update/AppUpdate.kt`) | `link.serverEndpointFor(pc.pcId)` | pairs credentials with an address |
| `AlertPolicy.target` (`stocks/Alerts.kt`) | `pc?.let { link.serverEndpointFor(it.pcId) }` | same |
| `TerminalAccess` | target only when `online.onlineFor(pc.pcId) != null` | `/v1/me` + terminal target pair creds with relay address |
| Stocks VMs (Stocks, Screener, StockAlerts, Brief, TrackRecord, StockDetail) | UiState `link = l.forPc(pc.pcId)`; reachability and `api()` via `serverEndpointFor(pc.pcId)` | they call `/v1/stocks` with `pc` on the link's address; another PC's state now reads as Connecting (no Offline banner of the old PC either) |
| `PcStatusPoller` (+ its `SessionsViewModel` call) | new `pcId` param; polls only `link.onlineFor(pcId)` | not in the brief's list, but it calls `source.pcStatus(pc, endpoint)`: creds + link address |
| `ConnectionRows.addresses` (Settings) | in-use mark via `link.onlineFor(pc.pcId)` | not in the list; marks the PC's stored address against the link's |
| `LanAutoFind` / `PcFinder` (`LanDiscovery.kt`) | settle/skip rules read the link as the paired PC's (`forPc`); `onFound(pcId, endpoint)` passes the PC the search ran for | M4 first half; another PC's LAN relay no longer skips this PC's search |
| `DiscoveryRule` (`LanDiscovery.kt:372-377`), `BackgroundRules` (`:16`, `:34`), `SettingsConnection`, `SettingsPage`, `ChatScreen` | `LinkState.Revoked` → `is LinkState.Revoked` | compile only, same behaviour |
| `AppContainer` | revoke wiring above; `onFound = link::useFound` now 2-arg; `linkLogLine` unchanged (no address, no pcId in the log) | |
| `SessionRepository`, `RunningWork`, `SessionWatcher`, `ChatFeed`, `HomeLimits`, `CronViewModel`, chat VMs | none | read `(it as? Online)?.generation` and call over the relay; no credentials+address pairing; compile unchanged |
| `LinkService` ongoing notice, `ConnectionNotice` | none | labels only; notification changes are MP4 |

## Tests (new) and RED evidence
RED: the new types cannot compile against the old code (constructors gain `pcId`, `useFound` gains a parameter,
`PcForget` is new), so RED was taken with mutants that put the OLD behaviour back into the new shape, in a scratch
copy (`copy/`, CHANGELOG.md + docs/quotes.json beside it), one targeted run with all four mutants (each target
test depends on one mutant only). Log: `scratch/mp2b/red-mutants.log`: **213 run, 12 failed = exactly the new
tests below marked K**; every other targeted test passed under the mutants.
- M1 `PcForget.revoked` → `wipeActive()` (today's revoke). M2 `forPc` → `this`, `onlineFor` ignores pcId
  (consumers pair by hand, as today). M3 `useFound` without the pcId check, `foundHere` ignores pcId.
  M4 no `found = null` at session start (today).

| Test | File | Guards | RED |
|---|---|---|---|
| `aRevokeHandledAfterTheUserSwitchedRemovesTheRevokedPcNotTheActiveOne` | `PcForgetTest` | race: real LinkManager publishes `Revoked(A)` (401); `activate(B)` runs inside the forget's window; A removed, B stored+active, `Paired(B)`, link online on B | K (M1: B wiped, timeout waiting for A gone) |
| `aRevokeHandledAfterTheSwitchRemovesOnlyTheRevokedPc` | `PcForgetTest` | sequential, switch first | K (M1, line 88) |
| `aRevokeHandledBeforeTheSwitchLeavesTheOtherPcToSwitchTo` | `PcForgetTest` | sequential, revoke first | guard (old code was right in this order) |
| `withOnePcARevokeEndsAsTheActiveForgetDoesUnpairedAndNothingStored` | `PcForgetTest` | one PC: same state/storage as today's wipe, logs cleared | guard |
| `theRevokesAreTheRevokedStatesOwnPcs` | `PcForgetTest` | `revokes` yields each `Revoked`'s own pcId | guard |
| `everyPcStateNamesItsPcAndThePcLessOnesNone` | `LinkPcIdentityTest` | `pcId` extension | guard |
| `anotherPcsStateReadsAsConnectingAndGivesNoAddress` | `LinkPcIdentityTest` | `forPc`/`serverEndpointFor`/`onlineFor` | K (M2) |
| `theUpdaterNeverAsksAnotherPcsAddressWithThisPcsToken` | `LinkPcIdentityTest` | `UpdateTarget.of(Paired(B), Online(A))` = null; same PC = as today | K (M2) |
| `theAlertsLongPollNeverGoesToAnotherPcsAddress` | `LinkPcIdentityTest` | `AlertPolicy.target` likewise | K (M2) |
| `anotherPcsRelayGivesNoTerminalAndAsksNothing` | `TerminalAccessTest` | no `/v1/me` with B's token at A's address | K (M2) |
| `anotherPcsLinkIsNotReachableAndShowsAsConnecting` | `StocksViewModelTest` | stocks reachability helper; matching pcId loads as today | K (M2) |
| `anotherPcsRelayIsNotRead` | `PcStatusPollerTest` | | K (M2) |
| `anotherPcsRelayMarksNoAddressInUse` | `ConnectionRowsTest` | | K (M2) |
| `anotherPcsLinkOnThisLanDoesNotSkipDiscovery` | `LanAutoFindTest` | | K (M2) |
| `eachFindNamesThePcTheSearchRanFor` | `PcFinderTest` | discover and scan hand over `pc.pcId` | guard |
| `everyStateASessionPublishesNamesItsPc` | `LinkManagerTest` | HermesDown, Online, Offline, HermesUpdated, Revoked all carry the session's pcId | not killable by a behavioural mutant: the required constructor parameter is the guard; a wrong value would need a contrived mutant |
| `afterASwitchToAnotherPcNoStateOfTheOldPcFollowsOnceTheNewSessionRuns` | `LinkManagerTest` | A's relay ends as credentials switch to B; no A state after B's first dial; connect lines name A then B | not shown RED: no code path a fake can reach publishes after a cancel (join); it is a regression guard for the collectLatest/join structure |
| `aFindForAnotherPcThanTheRunningSessionsIsIgnored` | `LinkManagerTest` | `useFound(other, x)` ignored, own PC's used | K (M3) |
| `aFindIsEmptiedWhenASessionStarts` | `LinkManagerTest` | find left pending (not LAN-first), stop → foreground: new session never tries it | K (M4) |

## Existing tests changed (construction only; no expected value changed)
39 test files, mechanical, via one script (backup of the originals: `scratch/mp2b/test-backup/`):
`LinkState.Online/Offline/HermesDown/HermesUpdated(` gain a leading pcId; `LinkState.Revoked` → `Revoked(pcId)`;
`ConnectionEvent.Connected/Switched/Offline/Demoted(` gain a leading pcId; `useFound(found)` →
`useFound(pc.pcId, found)` (7, LinkManagerTest); `PcFinder(onFound = …)` lambdas take `(pcId, endpoint)`
(LanDiscoveryTest, plus a `usedFor` list in `PcFinderTest`); `PcStatusPoller(scope, link, "pc", visible, …)`.
The pcId is the class's own fixture PC where the class pairs credentials with the link (stocks `pc1`, Sessions/
Projects `pc-1`, Terminal `pc`, ConnectionRows and LanDiscovery `dev_0123456789ab`, LinkManager and
BackgroundRules `dev_1`, Alerts `pc1`), else `"pc"`. Every changed test therefore feeds the same PC's state it fed
before and still tests what its title says (same assertions, same expected values).
Files: BackgroundRules, ConnectionLog, HomeLimits, LanDiscovery, LinkEnds, LinkManager, PcStatusPoller,
SessionRepository, SessionWatcher, chat/ChatFeed, chat/ChatWatcherRace, stocks/Alerts, terminal/TerminalAccess,
ui/chat/* (ChatBusyRetry, ChatText, ChatViewModelAttach/Background/BusyRetry/Composer/Controls/Lock/Prompt/Subagent,
StatusStackLogic), ui/cron/CronViewModel, ui/running/RunningViewModel, ui/sessions/(ConnectionNotice, Projects-
ViewModel, SessionsUiState, SessionsViewModel), ui/settings/(ConnectionRows, SettingsSummaries), ui/stocks/
(BriefPick, ScreenerViewModel, StockDetailAnalysis, StockDetailTrack, StockDetailViewModel, StocksViewModel,
Tba2ViewModels, TrackRecordViewModel).

## Runs
- `compileDebugKotlin`: clean.
- Targeted (own classes + touched consumers, 20 classes, `targeted.sh`): 213 tests, 212 passed, 1 failed:
  `PcStatusPollerTest.nothingIsReadUntilBothHold` (expected 0 reads, got 1). Then 4/4 solo reruns green
  (`loop-poller-new.log`), and green again in the mutant run. Read: the test sets `visible = false` then
  `link = Online` back to back, and `combine` on `Dispatchers.Default` may take the link update before the
  visibility one (a test race; my change keeps the same mapping, `onlineFor` instead of the cast). No earlier
  record of it in docs/. Not fixed (the brief allows only construction changes to existing tests); flagged for the PM.
- `lintDebug`: 0 errors (59 warnings, 1 hint), none in the new or edited files.
- Full `./gradlew --no-daemon testDebugUnitTest`: BUILD SUCCESSFUL, task executed (not up-to-date), 204 result
  files, **1591 tests, 0 failures, 0 errors, 0 skipped** (`full-tests.log`). The Poller flake above did not fire.

## Assumptions / notes for the PM
- `Connecting` stays PC-less (reason above). A consumer that needs "is B's session up" uses `onlineFor`/`serverEndpointFor`.
- `PcStatusPoller` and `ConnectionRows` were added beyond the brief's list under its "every consumer that pairs" goal.
- Residual, not in scope: `link.state` is a conflated `StateFlow`; if B's session overwrote `Revoked(A)` before the
  AppContainer collector saw it (switch at exactly that moment), A stays stored with a dead token until it is used
  again (then it is revoked again and removed). It never removes the wrong PC. MP4 (first `activate` caller) may
  want a non-conflated revoke event.
- `BackgroundPolicy.keepRunning` treats any `Revoked` as "stop" regardless of PC (unchanged); with a switch in
  flight it could stop the service for a moment. MP4 territory.
- `SessionsViewModel`'s displayed address and its session list still follow `link.state` unfiltered (M1 is MP4).
- `ConnectionEvent.Found/Saved/Deleted` carry no pcId yet (the brief limited item 5 to the link's events; MP3).
