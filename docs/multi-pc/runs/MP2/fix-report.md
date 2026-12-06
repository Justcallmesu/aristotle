# MP2f — fix report

## Changes
`CredentialStore.kt`
- MINOR-1: the id-collision refusal in `save` now applies when `replacing != null && credentials.pcId != replacing` too (third stored PC, other pin: false, nothing written). `replacing == pcId` is still not refused. KDoc updated.
- MINOR-4: `Pick` now carries the candidate's `pcId` on `Unavailable`; `removeLocked` writes `active_pc = pick.pcId` (not null) in the same commit, state `Unavailable`. `load()` then retries that PC. KDoc updated.
- `save` / `load()` signatures unchanged.

`CredentialStorePcListTest.kt`: 6 new tests (below). `PcRecordsOrderTest` untouched; no key set changed.

## RED (scratch copy `scratch/mp2f/android`, new tests on the old code)
`--tests '*CredentialStorePcListTest*'`: 19 run, 2 failed, exactly the two new MINOR-1/MINOR-4 tests:
- `aRePairWhoseNewIdMatchesAThirdPcWithAnotherPinIsRefused` (CredentialStorePcListTest.kt:249)
- `removingTheActivePcWhenTheNextKeystoreIsUnavailablePointsAtItAndLoadRetries` (:267)

The other 4 new tests pass on the old code (they cover existing behaviour).

## Mutants (scratch copy, on the fixed code; each run fails the named test)
- MINOR-1 test: mutant = old condition `replacing == null` (the RED run above).
- MINOR-4 test: mutant = old `changes[ACTIVE_KEY] = null` (the RED run above).
- `loadWithAMissingPointerEntryFallsBack…InOneCommit`:
  - A: `readActive` writes per-key put/remove instead of one `edit`. Fails.
  - B: drop `usedKey(pointer)` removal. Fails.
  - F: candidates sorted by id, not recency. Fails.
- `loadWithAnUnreadablePointerEntryRemovesItAndFallsBack…InOneCommit`:
  - A, B: as above. Fail.
  - G: `wiped = false`. Fails.
  - H: pointer entry not removed. Fails.
- `deadEntriesMetWhileLoadingAndRemovingAreRemoved`:
  - C: `load()` ignores `pick.dead`. Fails.
  - D: `removeLocked` ignores `pick.dead`. Fails.
  - F: also fails.
- `forgetAddressRefreshesPcs`: E, `forgetAddress` without `refreshPcs()`. Fails.

## Result
Real tree: `cd android && ./gradlew --no-daemon testDebugUnitTest --tests '*CredentialStore*' --tests '*PcRecords*'` → BUILD SUCCESSFUL (all pass, incl. `PcRecordsOrderTest`).

## Notes
- Scratch copy needed `../CHANGELOG.md` and `../docs/quotes.json` beside it (Gradle inputs); copied under `scratch/mp2f/`.
- Not done (per brief): `save` Boolean type, `load()` return type (MINOR-2/3). `readActive` with an empty pointer and an Unavailable candidate still leaves the pointer empty; the brief covered only `remove`.
