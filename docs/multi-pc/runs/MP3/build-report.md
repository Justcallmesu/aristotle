# MP3 build report: drafts, connection history, stock alerts per PC

Base HEAD 2119b86. Nothing committed. UI unchanged. Server, docs and strings untouched.

## Result
- Full `testDebugUnitTest`: BUILD SUCCESSFUL, 209 suites, 1628 tests, 0 failures, 0 errors, 0 skipped (one Gradle run, at the end).
- `lintDebug`: 0 errors; no finding in any new or edited main file. Lint covers main sources only, so the new test files are not linted.
- RED for every new behaviour shown by mutants in a scratch copy (below). v2.3.0 decode: no crash (below).

## Where the start step runs
`PcDataMigration(...).run()` (new, `data/PcDataMigration.kt`) is the **first statement of `AppContainer`'s `init` block**, directly before `connectionLog.start()`.
Why that is before every reader:
- Everything before `init` in `AppContainer` is property construction only. None of those constructors reads drafts, history or alerts (I removed the one read there was: `StockAlertStore` used to read `alerts_seen` in its constructor).
- The link, `PcFinder`/`LanAutoFind`, the alert watcher, `reloadCredentials()` and the history writer all start after that line, in `init`.
- ViewModels (`ChatViewModel`, `SessionsViewModel`, `StockAlertsViewModel`, Settings) are built by the UI after the container exists.
- It reads the credentials file as clear-text keys (`pc.<id>`, `active_pc`, `used.<id>`) through the same `SharedPreferencesStore` that `CredentialStore` uses (now a shared `credentialsPrefs`). No Keystore, no wait for the async `credentials.load()`.
- `active_pc` is used as the owner only if its `pc.<id>` entry exists. A dangling pointer counts as "no active PC": `load()` repairs it and the next start migrates.
- Nothing needed to be moved or stopped on.

## Migrations (each: every start, no flag, one `edit()` per file, a second run writes nothing)
- **Drafts** (`ChatDrafts.migrate(pcId)`): `draft:<sid>` + `draft_time:<sid>` become `pcdraft:<pcId>:<sid>` + `pcdraft_time:<pcId>:<sid>`.
  - A legacy draft with no time gets now. Legacy plus new for the same session: the newer timestamp wins (tie: new). Empty or lonely legacy keys are dropped.
  - `get`/`put`/`clear` also migrate lazily on first access, under the lock, when the start step has not run, using the pcId the caller passes. With no active PC at start, nothing moves and the first access with a PC does it.
  - API: `get(pcId, sid)`, `put(pcId, sid, text)`, `clear(pcId, durable)`, `prune()` (all PCs). Callers: `ChatViewModel` (new `pcId` constructor param) and `ChatComposer`, `SessionsViewModel` (`pc.pcId`), `PcRecords.unpair` (clears only that PC's drafts, Q152). `ChatRoute` passes the active PC's id.
- **History** (`ConnectionLog.migrate(activePc)`): every line with no string `pc` field is re-encoded with `pc` on disk, once. Unparseable lines are left alone. With no active PC the lines stay.
  - `LogEntry.pc: String? = null`. Every `ConnectionEvent` now has `pcId`: `Found`/`NotFound`/`CantScan` carry `pc.pcId` of the search (`PcFinder`), `Saved`/`Deleted` the `pcId` argument of `CredentialStore.remember`/`forgetAddress` (the active PC for the Settings delete). `NotFound`/`CantScan` are now data classes.
  - `ConnectionHistory` is now `entries(pcId): Flow` + `clear(pcId)`. `clear(pcId)` reads the file under the mutex, removes that PC's lines, and bumps a per-PC generation, so only that PC's queued items are dropped. Reading from the file means a clear before `start()` finished cannot write an empty history over the other PCs.
  - The 200-line cap is per PC (`prune` counts per `pc`); the 7-day cap is by age, so it is per PC too.
  - `PcRecords.clearHistory` and `PcForget.clearLogs` now take the pcId (`PcForget.active()` takes the active one, null when the Keystore is unavailable). `SettingsViewModel` takes `activePc: StateFlow<String?>` (`AppContainer.activePcId`) for its history view and clear.
  - `ConnectionLog.entries` (all PCs) stays as a property for tests/diagnostics.
- **Stock alerts** (`StockAlertStore.migrate()`): the slot `alerts_pc`/`alerts_after`/`alerts_seen` moves to `alerts_after.<pcId>`/`alerts_seen.<pcId>` of the PC `alerts_pc` names. If the PC already has keys, the larger cursor and the larger seen are kept (non-numeric legacy values are ignored). A slot with no `alerts_pc` stays untouched.
  - `cursor(pcId)`, `take` writes only that PC's keys, `markSeen(pcId)`, `list(pcId, body)`, `clear(pcId)`, `clearAll()`. `generation` drop rule kept (both clears bump it). `feed` is rebound when a different PC takes an answer or lists (seen is read from that PC's own key).
  - `AppContainer`: Unpair and revoke call `clear(pcId)`; `forgetPc` passes the active pcId; `clearAll()` only when the PC is unknown.

## Sweep (same start step, after the migrations; one `edit()` per file when anything is orphaned)
Deletes every per-PC key whose pcId has no `pc.<id>` entry:
- drafts file: `pcdraft:`/`pcdraft_time:`
- settings file: `profile.<id>`
- pins file: `pins.<id>.*`, including `pins.<id>.<p>#view`
- alerts file: `alerts_after.<id>`, `alerts_seen.<id>`
- history: lines whose `pc` is not stored
- credentials file: `used.<id>`

Never deleted: legacy un-migrated keys (`draft:`, the alert slot, lines with no `pc`), `pc.*`, `active_pc`, and the app's own settings.

## Tests (new files; names are the test methods)
- `ChatDraftsPerPcTest` (10): legacyDraftsMoveToTheActivePcInOneEdit, runningTheMigrationTwiceChangesNothing, withNoActivePcNothingMovesUntilOneExists, aDraftTypedBeforeTheMigrationIsNeverOverwrittenByIt, whenLegacyAndNewHoldTheSameSessionTheNewerTimestampWins, unpairOfOnePcKeepsTheOthersDrafts, theShapeAnOlderBuildWritesAfterTheMigrationMigratesAgainOnTheNextStart, anEmptyOrLonelyLegacyKeyIsDroppedNotMoved, theSweepRemovesDraftsOfPcsNoLongerStoredAndNeverLegacyKeys, pruneCoversEveryPcsDrafts.
- `ConnectionLogPerPcTest` (10): unstampedLinesAreStampedOnceOnDiskInOneEdit, withNoActivePcTheLinesStayAsTheyAre, aSwitchDoesNotMoveLinesBetweenPcs, everyKindOfEventNamesItsPc, clearOfOnePcKeepsTheOthersLinesAndTheirQueuedLines, aClearDropsTheClearedPcsQueuedLinesAndKeepsTheOthersQueuedLines (deterministic: unstarted log), clearBeforeTheFirstReadFinishedNeverWritesAnEmptyFileOverTheOthers, theCapsApplyPerPc, theSweepRemovesLinesOfPcsNoLongerStoredAndKeepsUnstampedOnes, theLineThisBuildWritesIsTheOneTheV230DecoderIsGiven.
- `StockAlertsPerPcTest` (9): theSlotMovesToItsPcInOneEdit, runningItTwiceChangesNothing, whenThePcAlreadyHasKeysTheLargerCursorAndTheLargerLookAreKept, theSlotAnOlderBuildWritesAfterTheMigrationMigratesAgain, aSlotThatNamesNoPcStaysAsItIs, takeForOnePcNeverTouchesAnotherPcsKeys, theFeedIsTheActivePcsAndResetsWhenAnotherPcTakesAnAnswer, clearOfOnePcKeepsTheOthersAndDropsAnAnswerOnItsWay, theSweepRemovesKeysOfPcsNoLongerStoredAndNeverTheOldSlot.
- `PcDataMigrationTest` (5): legacyDataMovesToTheActivePcAndTheKeysOfRemovedPcsGo (all six files), everyFileIsWrittenWithEditOnlyAndASecondRunWritesNothing, withNoActivePcDraftsAndHistoryStayWhileTheAlertSlotMovesToItsOwnPc, aPointerToAnEntryThatIsGoneIsNotAnOwner, legacyKeysAreNeverSweptEvenWhenNoPcIsStored.
- `PcRecordsPerPcTest` (3): unpair keeps the other PC's drafts and clears only its history; a revoke and "forget active" clear only that PC's history.
- Helper `EditCountingStore` counts `edit()` vs `put`/`remove`. "One edit per file" is asserted with it. The task named the `PcRecordsOrderTest`/`CredentialStorePcListTest` pattern; I used a smaller counting store instead.

### RED evidence
A new API cannot compile against old code, so RED is by mutant: copy at `~/.hermes/profiles/pm/cache/scratch/mp3/red/`, one mutant per Gradle run (`mutants.py`, `redloop.sh`, results in `results.txt` and `red_*.log` there). All 20 mutants are killed:

| Mutant | Failing tests |
|---|---|
| D1 no lazy migration + legacy always wins | aDraftTypedBeforeTheMigrationIsNeverOverwrittenByIt, withNoActivePcNothingMovesUntilOneExists, whenLegacyAndNew… |
| D2 legacy always wins | whenLegacyAndNewHoldTheSameSessionTheNewerTimestampWins |
| D3 no time for a legacy draft without one | legacyDraftsMoveToTheActivePcInOneEdit |
| D4 clear drops every PC | unpairOfOnePcKeepsTheOthersDrafts, PcRecordsPerPcTest.unpairOfThePcInUse… |
| D5 one-time flag (drafts) | theShapeAnOlderBuildWrites…, legacyDraftsMove…, anEmptyOrLonely…, whenLegacyAndNew…, PcDataMigrationTest.legacyDataMoves… |
| D6 sweep takes legacy keys | theSweepRemovesDrafts…, 3 × PcDataMigrationTest |
| L1 history migrate no-op | unstampedLinesAreStamped…, aSwitchDoesNotMove…, PcDataMigrationTest.legacyDataMoves… |
| L2 clear removes every PC | clearOfOnePcKeepsTheOthersLines…, clearBeforeTheFirstReadFinished… |
| L3 caps global | theCapsApplyPerPc |
| L4 one global generation | first run survived (the queue drained too fast). I added the deterministic test; it and clearOfOnePcKeepsTheOthersLinesAndTheirQueuedLines now fail (`red_L4b.log`) |
| L5 history sweep leaves orphans | theSweepRemovesLines…, PcDataMigrationTest.legacyDataMoves… |
| S1 legacy always replaces | whenThePcAlreadyHasKeys…, theSlotAnOlderBuildWrites… |
| S2 take writes every PC's seen | takeForOnePcNeverTouches…, theFeedIsTheActivePcs… |
| S3 one-time flag (alerts) | whenThePcAlreadyHasKeys…, theSlotAnOlderBuildWrites…, theSlotMovesToItsPc…, 2 × PcDataMigrationTest |
| S4 clear(pcId) clears every PC | clearOfOnePcKeepsTheOthers… |
| S5 alert sweep takes the old slot | theSweepRemovesKeysOfPcs… |
| P1 dangling pointer trusted | aPointerToAnEntryThatIsGoneIsNotAnOwner |
| P2 / P3 / P4 no used.<id> / pins / profile sweep | PcDataMigrationTest (1 / 3 / 2 tests) |

## v2.3.0 decode result
v2.3.0's `ConnectionLog` uses `Json { ignoreUnknownKeys = true }` and `read()` wraps each line in `runCatching`. So a line with `pc` is **read** (the field ignored), a line with any other unknown field is read, and garbage is skipped. No crash.
- Verified with the real v2.3.0 class: `git archive v2.3.0` into `scratch/mp3/v230/` plus a test (copy: `docs/multi-pc/runs/MP3/V230DecodesMp3LinesTest.kt.txt`). The input is the byte-for-byte line this build writes (pinned by `ConnectionLogPerPcTest.theLineThisBuildWritesIsTheOneTheV230DecoderIsGiven`), a second PC's line, an old line, a line with an unknown object field and a garbage line.
- Result: 1 test, 0 failures. 4 lines read newest first, garbage skipped; after v2.3.0 records an event it writes 5 lines with no `pc`. The stop condition did not trigger.

## Existing tests changed (all still test their titles; no assertion's meaning changed)
Argument or signature changes only, unless noted:
- `ChatViewModel{Background,Composer,Controls,Attach,Subagent,BusyRetry,Lock,Prompt}Test`: constructor call gets the `pcId` argument. In `ChatViewModelComposerTest` also `drafts.get(pc, …)`. `draftsArePerSessionAndSurviveANewViewModel` still checks per-session drafts that survive a new ViewModel.
- `ChatDraftsTest` (both tests): `put`/`get` take a pcId; still checks the 30-day prune.
- `PcRecordsTest`, `PcRecordsOrderTest`, `RepairTest`: `drafts.put/get(pcId, …)`. `RepairTest.successReplaces…ButKeepsDrafts` reads the old PC's key; it still asserts re-pair does not clear drafts (but see assumption 4).
- `ConnectionLogTest`: events carry a pcId (`Found("pc", …)`), `clear("pc")`. **Expected values do change here:** the expected `LogEntry`s now carry `pc = "pc"`, because every line is now stamped from its event. This is the new field, not a behaviour change.
- `LanDiscoveryTest.findsAndSearchResultsGoToTheHistory`, `CredentialStoreTest` (two asserts): the expected events carry `pc.pcId`/`creds.pcId`.
- `SavedAddressesTest`: the fake `ConnectionHistory` implements `entries(pcId)`/`clear(pcId)` and the ViewModel gets `activePc`. It still checks delete confirmation and "clear history empties it".
- `AlertsTest`: `markSeen("pc1")`, `list("pc1", …)`, `clear("pc1")`. **One expected string changed:** the stored key `alerts_seen` → `alerts_seen.pc1`. This is the key layout rule 4 prescribes, so I did not stop for it; same test, same assertion that the last look is persisted.
- `AlertWatcherTest`: `store.clear("pc1")` (two places).
- Unchanged and green: `PcForgetTest`, `Tba2ViewModelsTest`, `CredentialStorePcListTest`.

## Assumptions and things to know
1. A rollback round trip is lossy for history: v2.3.0 decodes `pc` away and rewrites every line without it, so the next MP3 start stamps all of them to the then-active PC. Lines of other PCs get misattributed in that case. Unavoidable without changing the old build; the user has one PC today.
2. A rolled-back build never reads the migrated stock keys (it sees no slot) and does a first read, which notifies nothing. No flood.
3. Lines still unstamped (no active PC at start) are invisible in the per-PC views and are never swept, until a start with an active PC stamps them.
4. `PcRecords.replace` (re-pair to a different pcId) still does not carry drafts over (MP5, non-goal). Since drafts are now keyed by pcId, the old PC's drafts are swept at the next start where they were previously visible after a re-pair. Same-pcId re-pair is unaffected.
5. `ChatViewModel`'s `RouteScope` key still has no pcId (switch UI is MP4). The ViewModel keeps the pcId it was built with.
6. `StockAlertsViewModel` binds the shared feed to its PC on `markSeen`/`list`, so a ViewModel for a PC other than the feed's resets the feed to its own. Matches "feed = active PC's" until MP4.
7. `AppContainer.activePcId` is null while the Keystore is unavailable: the history view is empty and "Clear history" does nothing then.
8. The start step does its writes on the main thread. `SharedPreferencesStore` commits; this only happens when something actually changes, so a normal start does no write.
9. Test PC ids in the new tests follow the real shape (`dev_<12 hex>`); `PcDataMigration` assumes a pcId holds no `.` or `:`.
10. `PcFinder`: `Found(auto)` is recorded with the PC the search ran for, even if the user switched meanwhile; `onFound` already names that PC.

## Files
- New main: `data/PcDataMigration.kt`.
- Edited main: `data/chat/ChatDrafts.kt`, `data/ConnectionLog.kt`, `data/stocks/Alerts.kt`, `data/PcRecords.kt`, `data/PcForget.kt`, `data/CredentialStore.kt` (events only), `data/LanDiscovery.kt` (events only), `AppContainer.kt`, `ui/chat/ChatViewModel.kt`, `ui/chat/ChatComposer.kt`, `ui/sessions/SessionsViewModel.kt`, `ui/stocks/StockAlertsViewModel.kt`, `ui/settings/SettingsViewModel.kt`, `ui/AristotleApp.kt`.
- New tests: `ChatDraftsPerPcTest`, `ConnectionLogPerPcTest`, `StockAlertsPerPcTest`, `PcDataMigrationTest`, `PcRecordsPerPcTest`, `EditCountingStore` (helper).
- Edited tests: see above.
- Artifacts: this report, `docs/multi-pc/runs/MP3/V230DecodesMp3LinesTest.kt.txt`. Scratch: `~/.hermes/profiles/pm/cache/scratch/mp3/`.
