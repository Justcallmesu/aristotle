# MP4 build report: switch and forget per PC

Base HEAD 84fe6a9 (MP3). Nothing committed. No new screens (MP6 draws them). Server untouched. Strings: one key added (item 8).

## Result
- **Full `testDebugUnitTest`:** BUILD SUCCESSFUL. One Gradle run, at the end, covering 216 suites and 1685 tests, with 0 failures, 0 errors and 0 skipped.
  - MP3 had 1628 tests. MP4 adds 57: 50 in 7 new files and 7 added to existing classes.
- **RED:** shown for every fix by 20 mutants in a scratch copy, 5 Gradle runs. All 20 were killed (table below).
- **`lintDebug`:** 0 errors and 60 warnings. None of the warnings is in a new or edited Kotlin file. All are pre-existing `PluralsCandidate`, `UnusedResources` and `TypographyDashes` findings in `strings.xml`, none on the added line. Lint covers main sources only.

## API for MP6 (signatures)
Everything is reachable from `AppContainer`:
- `container.pcSwitcher`, which is `data/PcSwitcher.kt`.
- `container.pcNames` and `container.homeModes`.
- a few container entry points, listed at the end of this section.

### `PcSwitcher`
```kotlin
class PcSwitcher(scope, credentials: CredentialStore, names: PcNames, forget: suspend (pcId: String, reason: RemovalReason) -> Unit, effects: ActivePcEffects)
  val activePcId: StateFlow<String?>          // MPD2: the pointer's pc id, also while that PC is Unavailable
  val pcs: StateFlow<List<PcView>>            // most recently used first; never opens the Keystore
  suspend fun switchTo(pcId: String): SwitchResult         // Activated | Unavailable | Unreadable | Missing
  suspend fun remove(pcId: String, reason: RemovalReason)  // THAT pc goes, whichever is active
  fun nextAfterRemoving(pcId: String): String?             // Q164 Unpair confirm; null = pair screen follows
  val removed: StateFlow<PcRemoved?>; fun removedShown()   // Q157 Home banner; a 2nd removal replaces the 1st (Q164)
  val pairScreen: StateFlow<RemovalReason?>; fun pairScreenShown()  // set ONLY when no PC is left (MP2 NIT-2)
  val repairRequest: StateFlow<String?>; fun pairAgain(pcId: String); fun repairShown(pcId: String)  // Q160, M5 c
  suspend fun pairAgainUnavailable(): Boolean              // Keystore page (M5 d)
  suspend fun load()                                       // start + Keystore Retry; unreadable entries forgotten (D28)
  fun start(revokes: Flow<String>): Job                    // revoke events + active-PC changes
data class PcView(pcId, name, serverName: String?, userName: String?, address: String?, lastUsedAt: Long?, active: Boolean)
data class PcRemoved(pcId, name, reason: RemovalReason)
enum class RemovalReason { Revoked, Unreadable, Unpaired, PairAgain }
enum class SwitchResult { Activated, Unavailable, Unreadable, Missing }
interface ActivePcEffects { fun activeChanged(from: String?, to: String?); fun forgetting(pcId: String) }
class ActivePcGate { val current; fun change(pcId, clear); fun follow(pcId); fun postIf(pcId, post): Boolean }
object NotificationTaps { fun route(tapPc: String?, activePc: String?): TapRoute }   // Open | Home
```

**`PcView.name` fallback order:** the user's rename, else the server name, else the address, else the pc id (`PcNames.label`).

### `PcNames` (`data/PcNames.kt`)
- **Data:** `PcName(server, user)` with `.shown`.
- **Methods:**
  - `all: StateFlow<Map<String, PcName>>`
  - `of(pcId)`
  - `recordServer(pcId, name)`: written only while the PC is stored.
  - `rename(pcId, name?)`: for MP6. Null or blank goes back to the server's name.
  - `forget(pcId, durable)`
  - `clean(name)`: strips control and format characters, then caps at 64.
  - `label(...)`
- **Storage keys:** `pcname.server.<id>` and `pcname.user.<id>`.

### `HomeModes` (`data/HomeModes.kt`)
- **Methods:** `all`, `of(pcId)` (default Chats), `set(pcId, mode)`, `forget(pcId, durable)` and `migrate(activePc)`.
- **Storage key:** `homemode.<id>`.
- **Removed:** `AppSettings.homeMode`, `setHomeMode` and `HOME_MODE`.

### Container entry points
- `unpair(pcId)`
- `pairAgain(pcId)` for Home.
- `pairAgainUnavailable()` for the Keystore page.
- `openHome: MutableStateFlow<Boolean>`: a tap from another PC.
- `openTap(pcId, open)`: used by `MainActivity`.
- `activePcId`: Paired only, used by Settings and LAN.

## Items 1-9

### 1. Switch API
- **What it does:** wraps `credentials.activate`. When the entry is Unreadable, it forgets only that PC and raises the banner.
- **Names:**
  - `HttpLinkDialer(onPcName)`: `ServerClient.terminalAllowed` reads `/v1/me` `pc.name`.
  - `PcNames.recordServer`: written only while the pcId is stored (m3).
- **Pointer:** `CredentialStore.pointer` (MPD2) and `open(): LoadResult` (removed entries).
- **Files:** `PcSwitcher.kt`, `PcNames.kt`, `CredentialStore.kt`, `StoredPc.kt` (`LoadResult`) and `ServerClient.kt`.

### 2. Every active-PC change
`PcSwitcher` follows `credentials.state` and calls `ActivePcEffects.activeChanged(from, to)`. This covers a switch, the fallback after a removal, a revoke and the last PC going.
- **Q158, tray:** `AppContainer.SwitchEffects` clears the router, the session notifications and the stock tray *inside* `ActivePcGate.change`.
- **Q158, posting:** session alerts (`SessionWatcher.pcAlerts`) and stock alerts (`AlertWatcher.notifyFor` → `postStockAlerts`) post only through `gate.postIf(pcId)`. So a late alert of the PC left can never land after the clear.
- **Q156/M3, catch-up:** a change calls `StockAlertStore.switchedTo(to)`:
  - It bumps the epoch, so an answer still in flight for the old PC is dropped (M2).
  - It binds the feed to the new PC's own last look.
  - It marks the new PC as catching up. Its next long-poll asks with `wait=0` from its **kept** cursor and marks everything seen without notifying.
  - No `clear()` is involved, so cursors survive (M2).
- **Inactive PCs:** `take`, `list` and `markSeen` also drop any PC that is not active (`isActive`).
- **Taps:**
  - Session and stock intents carry `EXTRA_PC` (`Notifier(postedFor)`, `openIntent` and `openStockIntent`).
  - `OpenSession` and `OpenStock` reject an empty or over-long pc.
  - `MainActivity` routes both through `container.openTap`. Another PC's tap sets `openHome`, which the pages turn into Home only.
- **M1:**
  - `ProfileSelection.selection: StateFlow<PcProfile>` publishes the profile together with its PC.
  - `SessionWatcher(selection=)` watches only when `selection.pcId == socket pcId`, keyed `(pcId, generation, profile)`.
  - The profile follows credentials before the link starts (init order).
  - `fallBack(pcId, profile)` is ignored when it comes from another PC's socket.
  - `SessionRepository` and `SessionsViewModel` read only their own PC's state.
- **Route keys:** chat, cron and running now include the pcId (m6).
- **m8:** `AppUpdates.forgotten(pcId)` cancels a download or verification from that PC.
- **Files:** `AppContainer.kt`, `stocks/Alerts.kt`, `stocks/AlertWatcher.kt`, `SessionWatcher.kt`, `ProfileSelection.kt`, `SessionRepository.kt`, `SessionsViewModel.kt`, `Notifier.kt`, `OpenSession.kt`, `OpenStock.kt`, `MainActivity.kt`, `AristotleApp.kt` and `AppUpdates.kt`.

### 3. Revoke as an event
- **Link side:** `LinkManager.revokes: Flow<String>` uses `Channel.UNLIMITED` and `receiveAsFlow`. The pcId is sent *before* `LinkState.Revoked` is published.
- **Consumer:** `PcSwitcher.start(link.revokes)` consumes it. The collector moved out of `AppContainer` (MP2b MINOR 1).
- **Stored-PC check:** a revoke of a PC that is no longer stored changes nothing.
- **Files:** `LinkManager.kt` and `PcSwitcher.kt`.

### 4. Forget one PC, every caller
One `forget(pcId, reason)` serves them all:
- Unpair goes to `PcRecords.unpair(pcId)`, which now removes THAT pc rather than the active one.
- The other callers go to `PcForget.forget(pcId)`, which clears data, then history, then the entry, then `ServerVersions.clear(pcId)`.
- **Per-PC clears:**
  - profile, pins and Home views
  - `pcname.*` and `homemode.*`
  - drafts and alert keys
  - history lines and queued items
  - server version
- **Debug log:** cleared only when the LAST PC goes (m9). It is kept even then for an entry found unreadable (see the calls below).
- **With another PC stored:** the store moves to the most recently used one and `removed` is set. The pair-screen notice is never set.
- **With none left:** the pair screen shows with today's notice: Revoked, Unreadable → "Pair again", and none for Unpair or the Keystore page.
- **Rows:**
  - a. Revoke: event, as in item 3.
  - b. Unreadable: at start (`load`) or on `switchTo`.
  - c. Home "Pair again" → `repairRequest` → `AristotleApp` opens that PC's re-pair form. Nothing is forgotten, and Back returns to Home.
  - d. Keystore page → `pairAgainUnavailable` forgets the pointed PC.
  - e. Unpair.
- **Files:** `PcRecords.kt`, `PcForget.kt`, `PcSwitcher.kt`, `AppContainer.kt`, `AristotleApp.kt`, `ConnectionLog.kt` (`keeps`, m7) and `PcDataMigration.kt` (sweeps `pcname.*` and `homemode.*` of PCs that are gone).

### 5. LAN (M4)
- **Auto search:** `LanAutoFind(activePc=)` combines the Wi-Fi with the active PC.
  - A switch cancels a running search through `collectLatest`.
  - The new PC gets one search when its link does not work on this LAN.
  - A null blip (Loading or the Keystore page) is not a switch.
- **"Find PC" button:** `SettingsViewModel` cancels a running search on a switch, and its result never shows (`findRun` token).
- **Late finds:** a find for the PC left is already dropped by `LinkManager.useFound` (MP2b).
- **Files:** `LanDiscovery.kt` and `SettingsViewModel.kt`.

### 6. Background service (m5, MPD5)
- `BackgroundPolicy.keepRunning(..., anotherPcStored)` reads `link.forPc(activePc)`. Another PC's `Revoked` or `HermesUpdated` stops nothing.
- A revoke of the active PC with another PC stored keeps the service.
- `BackgroundPolicy.anotherPcStored`, together with `BackgroundController(stored = credentials.pcs)`.
- **Files:** `BackgroundRules.kt` and `BackgroundController.kt`.

### 7. Home mode per PC (Q162)
- `HomeModes` is used by `AristotleApp`.
- The old global `home_mode` moves to the active PC in the start step, in one write.
- It is forgotten with the PC.

### 8. Ongoing notification (Q164, P11)
- `ConnectionNotice.of(state, address, pcId, name)` covers Connected, Reconnecting and Hermes-down.
  - It uses the PC name, falling back to the address.
  - Another PC's state reads as "Reconnecting to <active>" (MP2b MINOR 4).
- `LinkService` passes `pcNames.of(pcId).shown`.
- **New string:** `link_reconnecting_to`, EN "Reconnecting to %1$s…" and ID "Menyambung ulang ke %1$s…".
  - `link_connected_*` and `link_hermes_down` already took `%1$s`.

### 9. Stocks VMs and Terminal
- **Stocks VMs (MP2b MINOR 2):** wrong-PC tests were added for Screener, TrackRecord, Brief, StockAlerts (both in `Tba2ViewModelsTest`) and StockDetail. No main change was needed: they already use `forPc`.
- **Terminal (NIT 8):** `TerminalAccess` is keyed on link + active PC, so a switch hides A's Terminal while A's relay is still up.

## Tests
New files (50 tests):
- **`PcSwitcherTest` (21)**, which uses the container's real wiring over memory stores.
  - Item 4 rows a–e, asserting which keys go and which stay, the active PC, the notice and the debug log:
    - `a - a revoke of the active PC forgets it alone and moves to the other with the banner`
    - `a - a revoke of the last PC ends on the pair screen with today's notice and empties the debug log`
    - `a - a revoke of a PC no longer stored changes nothing`
    - `b - an entry found unreadable at start is forgotten alone, …keeps the debug log`
    - `b - switching to an unreadable PC forgets it alone and keeps the current one`
    - `b - the last PC found unreadable at start goes to the pair screen with the Pair again notice`
    - `c - Home's Pair again asks for that PC's re-pair form and forgets nothing`
    - `d - the Keystore page's Pair again forgets the PC the pointer names and moves to the other`
    - `d - with one PC the Keystore page's Pair again ends on the pair screen as before`
    - `e - Unpair of a PC that is not active removes THAT PC and keeps the active one`
    - `e - Unpair of the active PC moves to the one nextAfterRemoving named`
    - `e - Unpair of the last PC ends on the pair screen, empties the debug log and names nothing next`
  - Other tests:
    - `Q164 - a second removal replaces the first banner`
    - `Q159 - with PCs stored and none active the start opens the one used last`
    - `switchTo answers each outcome and pcs shows names, addresses, last use and the active flag`
    - `a PC with no name yet shows its address, the user's rename wins over the server's name`
    - `m3 - a server name that arrives after its PC was forgotten writes nothing`
    - `every active-PC change is reported once - first PC, switch, removal fallback, last removal`
    - `Q158 - the gate posts only the active PC's notifications and clears the tray with the change`
    - `Q158 m6 - a tap opens only for the active PC, another PC's tap opens Home`
    - `a revoke of A followed at once by a switch to B still removes A, and A is dialled at most twice`. This is the item 3 race over a real `LinkManager`, and includes the reviewer's no-loop probe.
- **`StockAlertsSwitchTest` (5):**
  - `Q156 - switching to a PC with a backlog notifies nothing and its list shows them seen`
  - `M2 - the old PC's answer that lands after the switch, before the target moves, writes and posts nothing`
  - `M2 - the target moving first cancels the old PC's call and its late answer is dropped` (the other order)
  - `M2 - every PC's cursor survives switching away and back`
  - `a list read or a look of a PC that is not active changes nothing`
- **`LanAutoFindSwitchTest` (6):**
  - `theFirstPcAtStartIsOneSearchNotASwitch`
  - `aSwitchCancelsTheOldPcsSearchAndTheNewPcGetsOneOfItsOwn`
  - `theLinkMovingFirstThenTheSwitchStillGivesOneSearch`
  - `aSwitchToAPcWhoseLinkWorksOnThisLanSearchesNothing`
  - `noWifiNoSearchAfterASwitch`
  - `theSamePcComingBackAfterTheKeystorePageIsNoSwitch`
- **`SessionWatcherPerPcTest` (6):**
  - `theProfileFollowingFirstIsNeverListedOnTheOldPcsSocket`
  - `theLinkMovingFirstNeverListsTheOldPcsProfileOnTheNewSocket`
  - `staggeredSwitchesBackAndForthNeverCross`
  - `aProfileMismatchIsReportedWithItsPc`
  - `aMismatchFromAnotherPcsSocketForgetsNothing`
  - `theSelectionNamesItsPcTogetherWithTheProfile`
- **`BackgroundPerPcTest` (4):**
  - `aDeadEndOfAPcNoLongerActiveStopsNothing`
  - `aRevokeOfTheActivePcWithAnotherStoredKeepsTheService` (m5, both cases)
  - `theOngoingNotificationNamesTheActivePc`
  - `anotherPcsStateReadsAsReconnectingToTheActiveOne`
- **`PcSettingsTest` (5):**
  - `q162TheHomeViewIsEachPcsOwnAndChatsByDefault`
  - `q162TheOldGlobalViewBecomesTheActivePcsInOneWriteOnce`
  - `q154ThePcsNameIsCleanedAndTheUsersRenameWins`
  - `theStartSweepRemovesNamesAndHomeViewsOfPcsNoLongerStoredAndMigratesTheView`
  - `m7ALateHistoryLineOfAForgottenPcIsDropped`
- **`NotificationTapPcTest` (3):**
  - `aSessionTapCarriesItsPc`
  - `aStockTapWithABadPcOpensNothing`
  - `everyTapGoesThroughThePcCheckAndEveryIntentNamesItsPc` (source check of `MainActivity` and `Notifier`)

Added to existing classes (7):
- `TerminalAccessTest.aSwitchHidesTheOldPcsTerminalWhileItsRelayIsStillUp`
- `AppUpdatesTest.forgetting the PC the download comes from stops it, another PC's forget does not`
- `FindPcTest.aSwitchCancelsTheSearchAndItsResultNeverShows`
- `ScreenerViewModelTest`, `TrackRecordViewModelTest` and `StockDetailViewModelTest`: one `another PC's link is not reachable and shows as connecting` test each.
- `Tba2ViewModelsTest.the brief and the alerts pages treat another PC's link as not reachable and connecting`

### RED evidence (mutants)
**Method:** each mutant puts back the pre-MP4 behaviour of one fix.
- **Copy:** `~/.hermes/profiles/pm/cache/scratch/mp4/copy/` (android, CHANGELOG.md, docs/quotes.json).
- **Scripts:** `mutate.py` and `run_copy.sh`.
- **Results:** `red_run1..5.txt`, all in `scratch/mp4/`.
- **Runs:**
  - Run 1: R3, M1, M4a, M4b, m5, NIT8, m8, MINOR2 and Q162.
  - Run 2: M2, item8, m9, M5e and m3.
  - Run 3: Q156.
  - Run 4: Q158a, Q158b, Q157 and item 4c, plus the first null-blip attempt (it survived, see the table).
  - Run 5: the null-blip mutant alone, after the test was strengthened.
- **Attribution:** each mutant hits different test methods, so it is by test.

| Mutant | Killed by |
|---|---|
| R3 revokes derived from the state (old `PcForget.revokes(link.state)`) | `a revoke of A followed at once by a switch to B…` (times out: A never removed) |
| M1 watcher lists on any socket | both `SessionWatcherPerPcTest` order tests (`profile=pm, pcId=A` / `profile=work, pcId=B`) |
| M2 `take` ignores `isActive` + `switchedTo` keeps the epoch | `M2 - the old PC's answer that lands after the switch…` |
| Q156 no catch-up on switch | `Q156 - switching to a PC with a backlog…`, `M2 - every PC's cursor survives…` |
| M4a auto search ignores the active PC | 3 × `LanAutoFindSwitchTest` |
| M4b Find PC button ignores a switch | `FindPcTest.aSwitchCancelsTheSearch…` |
| M4c a null blip counts (no `scan`) | `theSamePcComingBackAfterTheKeystorePageIsNoSwitch` (after I strengthened it: the first version survived, StateFlow conflated the blip) |
| m5 revoke always stops + link not `forPc` | both `BackgroundPerPcTest` policy tests |
| item 8 notice reads any PC's state | `anotherPcsStateReadsAsReconnectingToTheActiveOne` |
| NIT 8 Terminal keyed on the link only | `TerminalAccessTest.aSwitchHidesTheOldPcsTerminal…` |
| m8 forget leaves the download | `AppUpdatesTest.forgetting the PC the download comes from…` |
| m9 debug log cleared on every forget | rows a (revoke, other stays), b (both), d (two PCs) |
| M5e Unpair wipes the ACTIVE pc (pre-MP4 `PcRecords.unpair`) | both `e -` two-PC rows, `a - a revoke of a PC no longer stored…` |
| Q162 Home mode not forgotten | rows a, b ×2, d, e ×2, m3 (key `homemode.<id>` left) |
| m3 name written for a PC not stored | `q154ThePcsNameIsCleaned…`, `m3 - a server name that arrives after…` |
| MINOR 2 / R1 five stocks VMs PC-less | the 4 new wrong-PC tests (Screener, TrackRecord, Tba2 brief+alerts, StockDetail) |
| Q158a gate posts any PC | `Q158 - the gate posts only the active PC's…` |
| Q158b tap opens for any PC | `Q158 m6 - a tap opens only for the active PC…` |
| Q157 banner even with no PC left | 4 last-PC rows (a, b, d, e) |
| 4c Home "Pair again" forgets (pre-MP4 behaviour) | `c - Home's Pair again asks…` |

All 20 mutants are killed. M4c needed one fix first: its first test version survived because StateFlow conflated the null blip, so I added a pause between the two writes.

## Existing tests changed
- **`StockListsTest.HomeModeSettingTest`:** both tests were rewritten against `HomeModes`.
  - `chatsFirstThenWhatTheUserPicked` and `aDamagedValueFallsBackToChats` still test Chats first, the pick remembered, and a damaged value giving Chats.
  - **The expected stored key changed** from `home_mode` to `homemode.pc1`. This is the Q162 decision (one key per pcId), so I did not stop for it.
- **`PcRecordsPerPcTest`:** `PcForget(credentials) { … }` became `PcForget(credentials, clearLogs = { … })`.
  - The new optional parameters would otherwise bind the trailing lambda to `clearDebugLog`.
  - This was a compile fix only. Same assertions.
- **The other edited test files only gain tests:** `TerminalAccessTest`, `AppUpdatesTest`, `FindPcTest`, `ScreenerViewModelTest`, `TrackRecordViewModelTest`, `Tba2ViewModelsTest` and `StockDetailViewModelTest`.
  - No existing expected value changed.
  - `PcForgetTest`, `AlertWatcherTest`, `StockAlertsPerPcTest`, `SessionWatcherTest`, `SessionsViewModelTest`, `BackgroundRulesTest`, `OpenSessionTest`, `LanAutoFindTest` and `CredentialStorePcListTest` are unchanged and green, because the new parameters have defaults.

## One-PC behaviour: what changes (each by a listed decision)
1. **Ongoing notification:**
   - It shows the PC's `/v1/me` name when the server sends one.
   - "Reconnecting…" became "Reconnecting to <name or address>…".
   - Decisions: Q164, P11, item 8.
2. **Home mode:** the global key migrates once to the PC (Q162). The view the user sees is the same.
3. **Debug log with TWO PCs:** a revoke, the Keystore page or an unreadable entry with another PC left now keeps the debug log (m9). Before MP4 every forget emptied it.
   - With one PC: revoke, Unpair and the Keystore page still empty it, as before.
   - An entry found unreadable at start still keeps it, as before: the old `load()` path never cleared it.
4. **Home error page "Pair again":** now opens the re-pair form for that PC (Q160, M5 c). Before, it forgot the PC and went to the pair screen.
   - **This is a one-PC visible change.** The brief's item 4c requires it.
5. **Late events:** a late history line or stock answer from a PC no longer active or stored is dropped. With one PC this only matters during Unpair, where it was already dropped.

## Technical calls
1. **Catch-up trigger:** only via `switchedTo` on an active-PC *change* (`from != null`).
   - The first PC after process start does **not** catch up. Its cursor continues as before, so alerts raised while the app was closed still notify.
   - This keeps one-PC TBA2 behaviour.
2. **One tray owner:** `ActivePcGate` (synchronized). The tray clear runs inside the gate change, so no alert of the PC left can land after it (M2 race).
3. **`PcSwitcher.removals` mutex:** one removal at a time. A label is taken *before* the forget, so the banner can name a PC whose names are already gone.
4. **Stock keys cleared twice:** the alert keys of a forgotten PC are cleared again after its entry is gone, as TBA2 MINOR-3 did before. `isActive` blocks any later write.
5. **Activity of the active PC:** `AppContainer.activePcId` stays Paired-only. It drives Settings, LAN and history; `PcSwitcher.activePcId` is the pointer that MP6 needs (MPD2). `LanAutoFind` keeps the last non-null PC, so a Loading blip cancels nothing.
6. **Unpair banner:** `RemovalReason.Unpaired` also sets `removed`, for the banner, when another PC stays. Whether MP6 shows a banner for a user-initiated Unpair is MP6's choice; the data is there.
7. **`BackgroundPolicy.anotherPcStored`:** moved from `BackgroundController` (private) to the pure policy object, so it can be tested.
8. **`SettingsViewModel.findRun` token:** stops a cancelled search's late phase or result callback from overwriting a new search. The pre-existing `catch CancellationException → Idle` could race.
9. **`HomeModes` and `PcNames` read lazily.** The start step's migration runs first, and the `StateFlow` instances are stable for Compose.
10. **`ResumedSessions` keying:** not given an explicit pcId. `LinkManager.generation` is one global counter, so a generation names exactly one socket of one PC, which makes `(generation, profile)` per PC. `SessionWatcher.Watch` carries the pcId too.

## Assumptions
1. "Pair again" for one PC (M5 c) only routes to the existing re-pair form for that pcId. MP5 builds the settings carry-over.
2. `PcNames.MAX_LENGTH = 64` for storage. MP6 cuts the display shorter.
3. The ongoing-notification "Connected" line uses the name when known, and otherwise the endpoint host, as before.
4. An Unreadable entry found during `switchTo` keeps the current PC: it was never switched to.
5. The `pcname.user.*` rename is written only by `PcNames.rename`, which nothing calls yet (MP6).

## Files
- **New main:** `data/PcSwitcher.kt`, `data/PcNames.kt` and `data/HomeModes.kt`.
- **Edited main:**
  - `AppContainer.kt`, `MainActivity.kt`, `OpenSession.kt` and `OpenStock.kt`
  - `background/{BackgroundController,LinkService,Notifier}.kt`
  - `data/{AppSettings,BackgroundRules,ConnectionLog,CredentialStore,LanDiscovery,LinkManager,PcDataMigration,PcForget,PcRecords,ProfileSelection,ServerClient,SessionRepository,SessionWatcher,StoredPc}.kt`
  - `data/stocks/{Alerts,AlertWatcher}.kt`, `data/terminal/TerminalAccess.kt` and `data/update/AppUpdates.kt`
  - `ui/AristotleApp.kt`, `ui/sessions/SessionsViewModel.kt` and `ui/settings/SettingsViewModel.kt`
  - `res/values{,-in}/strings.xml`
- **New tests:** the 7 files listed above.
- **Edited tests:** listed under "Existing tests changed".
- **Scratch:** `~/.hermes/profiles/pm/cache/scratch/mp4/`.
