# MP3b fix report: a re-pair keeps the PC's drafts and history

## Changes
- `ChatDrafts.copy(from, to, durable)`: one edit, copies text + time; if `to` holds a draft for the session the newer time wins (tie keeps `to`'s).
- `ConnectionLog.copy(from, to)`: one durable edit, `from`'s lines re-stamped to `to`, read from the file under the mutex; source lines stay.
- `PcRecords.replace`: copies drafts then history (new ctor param `copyHistory`) BEFORE `credentials.save(replacing = old, commitIf)` (only when `wanted()` and the id changes); after a successful save clears the old id's drafts and history. A cancelled/failed/killed pairing leaves copies under an id with no `pc.<id>`; the existing MP3 start sweep removes them (no new code, tested).
- NIT-1: `ChatDrafts.migrateLocked`: a legacy draft with no timestamp never beats a held per-PC draft.
- NIT-4: `PcDataMigrationTest` asserts exact edit counts `[1,1,1,2,2,2]` (credentials, settings, pins, drafts, history, alerts) instead of `<= 2`. Migration and sweep are one edit each, so drafts/history/alerts get two: one edit per file is not reachable without merging the two steps.
- Wiring (outside the listed files, required): `AppContainer.records` passes `copyHistory = connectionLog::copy`.
- `PcRecordsOrderTest.aReplaceWrites...` (outside the listed files) updated: the durable drafts copy now precedes the single credentials commit; old drafts removed after.

## Tests
- `RepairTest`: last check of the success test now reads the NEW pcId (and old is empty); new: history moves to new id, Home "Pair again" case, cancel between copy and commit (old drafts intact, copies swept), kill between copy and save (simulated).
- Home "Pair again" uses the same `RepairRoute` and `records.replace` (AristotleApp:168/473), so that test drives the same call; only the Back target differs (UI).
- `ChatDraftsPerPcTest`: legacy-no-time vs held, copy one durable edit + source kept, newer wins, nothing-to-copy no write.
- `ConnectionLogPerPcTest`: copy re-stamps in one edit, source kept, no-op without lines.
- `PcRecordsPerPcTest`: re-pair copy/clear calls, not-wanted keeps old.

## RED evidence
Scratch copy `.hermes/profiles/pm/cache/scratch/mp3b/` with the new tests and the fixes reverted in `PcRecords.replace` and `ChatDrafts` legacy rule: 67 tests, 7 failed:
RepairTest (success..., homePairAgain..., successMovesTheHistory..., aCancelKeeps...), PcRecordsPerPcTest.aRePairCopies..., ChatDraftsPerPcTest.aLegacyDraftWithoutATime..., PcDataMigrationTest.everyFileIsWritten... (old `<= 2` replaced by exact counts; that one failed on my first guess of counts, then fixed and green).

## Results
- Targeted (`*Drafts* *Repair* *PcRecords* *ConnectionLog* *PcDataMigration*`): green.
- Full `testDebugUnitTest`: BUILD SUCCESSFUL, 1696 tests, 0 failures.
