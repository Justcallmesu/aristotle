# MP2 build report

**Status: BLOCKED on a stop-and-ask condition.** Implemented and green for the new tests, but three existing
`PcRecordsOrderTest` tests fail because their expected commit key sets change (see "Decision needed"). I did not edit that test.

## API added (`CredentialStore`)
```kotlin
val pcs: StateFlow<List<StoredPcInfo>>            // clear text only, no Keystore; recency desc, then pcId; empty until load()
suspend fun activate(pcId: String): ActivateResult  // Activated | Unavailable | Unreadable | Missing
suspend fun remove(pcId: String)
// StoredPc.kt (new)
data class StoredPcInfo(pcId, fingerprint: String?, addresses: List<ServerEndpoint>, displayAddress: String?, lastUsedAt: Long?)
enum class ActivateResult { Activated, Unavailable, Unreadable, Missing }
// CredentialCodec.kt: fun peek(text: String): StoredPcInfo?   (read-only, clear fields)
```
Changed behaviour: `save` stamps `used.<pcId>` and refuses (false, nothing written) an id collision with a different pin when
`replacing == null`; `load()` falls back to the most recently used readable entry (else first by pcId) when the pointer is empty,
and writes the pointer. `wipeActive()` kept as is (pointer cleared, `Unpaired`), plus it removes `used.<id>`.
Every multi-key operation is one `storage.edit()`.

## Files
- `android/.../data/CredentialStore.kt` (edited), `StoredPc.kt` (new), `CredentialCodec.kt` (+`peek` only)
- `android/.../data/CredentialStorePcListTest.kt` (new)

## Tests (`CredentialStorePcListTest`, 11, all pass in the shared tree)
pcsListsTwoSavedPcsFromClearTextWithoutTheKeystore, pcsFollowsRememberAndRemoveAndLoad, activateSwitchesTheActivePcAndStampsLastUsed,
activateWhileTheKeystoreIsUnavailableChangesNothing, activateAnUnreadableEntryRemovesOnlyThatEntry, activateAnUnknownPcIsMissing,
removingAnInactivePcKeepsThePointer, removingTheActivePcMovesToTheMostRecentlyUsedRemaining, removingTheLastPcLeavesUnpairedAndNoPointer,
anEmptyPointerWithEntriesLoadsTheMostRecentlyUsed, anEmptyPointerWithoutUsedKeysLoadsTheFirstByPcId, saveRefusesAnIdCollisionWithADifferentFingerprint,
eachOperationEndsInOneCommit (recording store: one `edit`, zero put/remove, per save/activate/remove/replace).

Run: `testDebugUnitTest --tests '*CredentialStore*' --tests '*PcRecords*' --tests '*TokenCipher*' --tests '*MissingKeyPolicy*'` -> 53 tests, 3 failed
(all `PcRecordsOrderTest`); every `CredentialStoreTest`, `TokenCipherTest`, `MissingKeyPolicyTest`, `PcRecordsTest` and the new class pass.
AppContainer/other classes were not run (PM full gate).

## RED evidence
Scratch copy `.../scratch/mp2/red/` with `CredentialStore.kt`/`CredentialCodec.kt` from `HEAD` and the new test: `compileDebugUnitTestKotlin FAILED`,
`Unresolved reference 'pcs'` / `'remove'` (and `activate`, `StoredPcInfo`, `ActivateResult`). Compilation failure, not assertion failures.

## Old-codec result
Scratch only: `git show v2.3.0:.../CredentialCodec.kt` copied into package `old230`. Entries written by the new store (2 PCs, after
save/activate/remember, with `used.*` keys and pointer present) decode with `DecodeResult.Ok` and the right pcId and token for both. PASS.
`used.<id>` is a separate key, and no entry field was added.

## Decision needed (stop-and-ask: an existing test's expected value changes)
Putting `used.<pcId>` in the same commit (brief items 4 + "one commit") changes the commit key sets that `PcRecordsOrderTest` pins:
- `aSaveIsOneCommit` line 69: `active_pc,pc.dev_a` -> now also `used.dev_a`
- `aReplaceWritesTheNewEntry...` line 76: `active_pc,pc.dev_new,pc.dev_old` -> also `used.dev_new,used.dev_old`
- `unpairClears...` line 95: `active_pc,pc.dev_a` -> also `used.dev_a`

The invariant (one commit, in the right order) holds; only the literal strings differ. Options: (a) PM approves updating those three literals
(my recommendation); (b) put last-used in a separate commit, which breaks the kill-safe single commit the brief requires. I changed nothing in that file.

## Assumptions
- Name is `StoredPcInfo`: a private `StoredPc` already exists in `CredentialCodec.kt` (same package).
- An entry that does not parse is left out of `pcs`; a stored entry without a pin is listed with `fingerprint = null`.
- Collision check refuses only when the held entry has a pin that differs; an unparseable or pin-less held entry may be overwritten.
- `activate` of an unreadable entry goes through `remove`, so if it was the active one the pointer falls back like `remove` does (never dangles).
- `remove` of the active PC: unreadable candidates met before the next readable one are removed in the same commit; if the next candidate is
  `Unavailable` the pointer is cleared and state is `CredentialState.Unavailable` (`load()` retries and picks it up).
- `load()` also falls back to another PC when the pointer's entry is missing or unreadable (identical for a single PC: `Unpaired`, same wiped flag).
- The fallback pick does not stamp `used.`; only save/activate do.
- `remember`/`forgetAddress` refresh `pcs` only when something was written.
- Gradle needed network (`--offline` failed on the AGP plugin); scratch copy needed `../docs/quotes.json` and `../CHANGELOG.md`.
