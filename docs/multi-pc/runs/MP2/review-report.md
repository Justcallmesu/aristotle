# MP2 review (deep, fresh context)

**Verdict: APPROVE with MINOR findings.** No BLOCKER and no MAJOR. Every operation is one commit under `locked { }`, `activate` decodes
before it writes, `peek` never opens the Keystore, and the v2.3.0 store reads what this build writes. The findings are about what
MP4 and MP5 will need from this API, plus test gaps (6 surviving mutants).

Scope: `git diff -- android` (`CredentialStore.kt`, `CredentialCodec.kt` + `peek`, `PcRecordsOrderTest.kt` PM literals), new
`StoredPc.kt` and `CredentialStorePcListTest.kt`. `server/` ignored.

## Evidence (scratch copy only: `~/.hermes/profiles/pm/cache/scratch/mp2-review/`)
- Copy of `android/` (sha256 of `CredentialStore.kt` matches the tree, `3a66b4b6…`). Reviewer probes are in
  `proj/.../data/Mp2ReviewProbeTest.kt` (12). The rollback test `proj/.../old230/Old230RollbackTest.kt` (3) runs against the
  v2.3.0 `CredentialStore.kt` and `CredentialCodec.kt` from `git show v2.3.0:`, moved into package `old230`.
- Run `run-clean.out`: CredentialStorePcListTest 13/0, CredentialStoreTest 21/0, PcRecordsOrderTest 6/0, PcRecordsTest 6/0,
  PairViewModelTest 11/0, RepairTest 6/0, LinkManagerTest 42/0, probes 12/0, rollback 3/0.
- Mutants (`mutate.py`, `mutants-1.out`, `mutants-2.out`). After each run the scratch file was restored and its sha checked
  against the shared tree.

| Mutant | Change | Result |
|---|---|---|
| MA | `activate` writes the pointer on `Unavailable` (not decode-first) | KILLED `activateWhileTheKeystoreIsUnavailableChangesNothing` |
| MB | `activate` on `Unreadable` removes the ACTIVE PC instead of the target | KILLED `activateAnUnreadableEntryRemovesOnlyThatEntry` |
| MC | `remove` of the active PC in two commits | KILLED `eachOperationEndsInOneCommit` |
| ML | replace leaves `used.<old>` behind | KILLED `PcRecordsOrderTest.aReplaceWrites…InOneCommit` (PM literal `:77`) |
| MM | `wipeActive` leaves `used.<id>` behind | KILLED `wipeActiveForgetsThePc`, `PcRecordsOrderTest.unpairClears…` (`:103`), 2 more |
| MD | `load()` fallback in two commits | **survived** |
| ME | `load()` does NOT fall back when the pointer's entry is missing/unreadable (today's behaviour) | **survived** |
| MF | `load()` does not remove dead entries met during the pick | **survived** |
| MG | `remove` (next candidate Unavailable) leaves the pointer on the removed id | survived (equivalent: next `load()` treats it as missing and falls back) |
| MN | `forgetAddress` does not refresh `pcs` | **survived** |
| MP | `remove`'s pick does not write the upgraded entry text | survived (near-equivalent: the next `load()` upgrades it) |

## Findings

**MINOR-1. The collision guard is skipped whenever `replacing != null`. MP5's re-pairs always pass `replacing`.**
`CredentialStore.kt:105-108`. Probe p12: a stored PC B (pin B) and an active A. `save(newCreds(id = B's id, pin A), replacing = A)`
returns `true`, and **B's entry is overwritten** with A's pairing. This is red-team m2's catastrophic case. MP5 (Q153/Q160 re-pair
by row) reaches it through `PcRecords.replace`, and nothing guards it. The odds are negligible (48-bit ids) but the fix costs one line.
Fix: guard when `credentials.pcId != replacing` instead of `replacing == null`. A re-pair that keeps its id (Q160 new certificate)
stays allowed. Add a test.

**MINOR-2. `save` returns the same `false` for "refused (collision)" and "cancelled". PairViewModel then never leaves busy.**
`CredentialStore.kt:104-110`, `PairViewModel.kt:270-281` ("the form stays busy until then"). On a refusal the pair form spins
forever with no message. It can't happen today: pairing runs only while Unpaired, and every pairing gets a fresh id.
MP5 must change this API anyway: return e.g. `SaveResult { Saved, Cancelled, IdCollision }`, and map it to a message.

**MINOR-3. `load()` returns only a Boolean, and nothing exposes the active pcId. MP4 and MP6 will change this file again.**
`CredentialStore.kt:88-93`, `StoredPc.kt:9-15`. MP4's Q157 banner for forget path (4) (unreadable at load, another PC stored)
must name the PC that was removed and know that a switch happened. `wiped: Boolean` carries neither. Also, when the state is
`Unavailable` (Keystore page) or the pointer is empty, nothing tells the caller which PC is active. MP4's Keystore page ("use
another PC", red-team M5 (3)) and MP6's active badge need that. The pointer is clear text.
Fix, now or as an explicit MP4 brief line: `load(): LoadResult(removed: List<String>, active: String?)` and
`activePcId: StateFlow<String?>` (or `active` on `StoredPcInfo`).

**MINOR-4. `remove` of the active PC, with the next candidate Keystore-unavailable, clears the pointer.** `CredentialStore.kt:335-338`.
- Restart: correct. Probe p1 (b > c > a, active b, Keystore busy) gives `remove(b)` → `Unavailable`, pointer gone, a and c kept.
  The restart `load()` → `Paired(c)`, the most recently used. The in-process Retry gives the same.
- Problem: the Keystore page's "Pair again" (`AristotleApp.kt:136-139` → `forgetPc` → `wipeActive`) finds no pointer. It removes
  nothing and publishes `Unpaired`. **The user lands on the pair screen with 2 PCs stored** (probe p2).
- Second problem: it leaves `active_pc` empty while entries exist. MP3's migration targets "the pcId in `active_pc`"
  (red-team M6 plan, item 1).
- No caller reaches this today (`remove` has none). Fix: point the pointer at the unavailable candidate in the same commit. The
  pointer is then empty only when no entry is left (or an old app wrote it). MP4's Keystore-page row decides what "Pair again"
  means with PCs stored.

**MINOR-5. Rollback orphans `used.<id>`, and no sweep removes it.** `Old230RollbackTest`:
- v2.3.0 Unpair leaves `used.<a>` (keys `[pc.b, used.a, used.b]`).
- v2.3.0 re-pair leaves `used.<old>` and writes no `used.` for the new PC.
- v2.3.0 D28 wipe leaves `[used.a]`.

They are harmless: `candidates()` (`:255-259`) and `refreshPcs()` (`:350-357`) read only `pc.*` keys. But MP3's orphan sweep list
(red-team M6 item 6) does not name `used.`. Fix: `load()` drops `used.*` without a `pc.*` in its existing commit, or add `used.`
to MP3's sweep. Minor rollback detail: a PC that v2.3.0 re-paired has `lastUsedAt = null`, so a Q159 pick ranks it last
(debug-only rollback).

**MINOR-6. The new load paths have no tests (MD, ME, MF and MN survived).**
- Nothing tests "fall back when the pointer's entry is missing or unreadable" (ME), even though the build report states it as
  behaviour.
- Nothing tests that load's removals and pointer are one commit (MD). Probe p7 shows they are: 1 edit, 0 single put/remove,
  across 2 dead entries plus an upgraded pick.
- Nothing tests that dead entries met during the pick are removed (MF), or that `forgetAddress` refreshes `pcs` (MN).

Fix: add tests shaped like p4, p7 and p8 (activate with an upgrade: 1 edit), plus a `forgetAddress` → `pcs` assertion.

**NIT-1. Single-PC changes, only in states v2.3.0 never writes.**
- p5: empty pointer with one unreadable entry. HEAD keeps the orphan and shows the plain pair screen. Now it is removed and the
  D28 notice shows.
- p6: empty pointer, Keystore busy. HEAD showed the pair screen. Now the Keystore page.

Both follow from brief item 5 (Q159), not from the item-3 fallback. Acceptable.

**NIT-2. A stale `PairNotice.PairAgain` after a fallback.** `AppContainer.kt:358` sets the notice after `load()` has already
published `Paired(other)`. `AristotleApp.kt:148`'s `clearPairNotice()` can run before that, so the notice outlives the switch.
Every path to the pair screen today overwrites it (`forgetPc`, `unpair`), so nothing shows it. MP4: don't set it when the state
is `Paired`.

**NIT-3.** A held entry whose stored pin doesn't parse makes `save` (without `replacing`) refuse any other pin (p9), although
`decode` calls that entry Unreadable. The app always writes `Fingerprint.format`, so this is not reachable.

## Checks asked by the brief
1. **Foundation fit.** It carries:
   - the list without the Keystore (`pcs`, from clear text, updated on every write);
   - activate decode-first (MA killed);
   - remove with the pointer moving by recency (M14 killed);
   - last used (`used.` stamped on save and activate, in the same commit);
   - collision refusal (plain save only).

   They will change it again: `load()`'s return and the active pcId (MP4, MINOR-3), `save`'s result type (MP5, MINOR-2), the
   collision guard on replace (MP5, MINOR-1). Also expected and not defects: MP2b moves `forgetPc`/revoke to `remove(pcId)`, which
   is identical to `wipeActive` for one PC. Q152's per-PC Unpair moves `PcRecords.unpair` off `wipeActive`.
2. **Kill safety.** OK.
   - Every multi-key write is one `storage.edit` inside `locked`: save, activate, remove, wipeActive and the load fallback
     (p7, p8, MC killed).
   - The only single-key `put`s are pre-existing one-key writes: the load upgrade `:281`, `remember` `:187`, `forgetAddress` `:201`.
   - Remove-with-Unavailable: see MINOR-4. The restart recovers the right PC. The in-session Keystore-page "Pair again" can land
     on the pair screen with PCs stored.
3. **See the next section.**
4. **Rollback.** The v2.3.0 store loads the new file with the right pointer (`Paired(a)` after `activate(a)`, `wiped=false`), and its
   `remember` works on new entries. Its Unpair, re-pair and D28 wipe each leave a `used.<id>` orphan. Back on this build, the
   orphan is ignored, and the empty pointer picks the remaining PC (`Paired(b)`, Q159). MINOR-5.
5. **`peek`.** No Keystore: a cipher that throws on encrypt and decrypt still peeks (p11), and the list test uses a failing decrypt.
   It reads only the JSON parse, the legacy URL parse and the address view (`CredentialCodec.kt:115-121`). `StoredPcInfo` has no
   token field. Neither file has any logging call.
6. **Concurrency.** Every mutator and `refreshPcs` runs under the one mutex. Probe p10 ran 60 rounds of concurrent
   `activate(a|b)` + `remember(a)` + `remember(b)` + `forgetAddress(a|b)` on `Dispatchers.IO`. After each round the state equalled
   the pointer, the state's addresses equalled the decoded disk entry, and `pcs` equalled the peek of disk. A late `remember(A)`
   after `activate(B)` updates A's entry and leaves `Paired(B)` alone (`publish`, `:208-225`).
   Outside MP2, for MP2b/MP4: `AppContainer.deleteAddress` (`:398-401`) reads the active pc and then calls
   `link.addressRemoved(endpoint)`. A switch in between applies it to the new PC's link.

**PM literal edit.** All four still test what their titles say:
- `:69` and `:95`: whole-list equality, so exactly one credentials commit.
- `:76`: `log.first()` is the single credentials commit, and `drop(1)` holds only settings/pins.
- `:77` and `:103`: the full key set and an empty file, so nothing is orphaned. ML and MM are killed by exactly these.

## Item 3: the load() fallback to another stored PC
- **Today's single-PC behaviour and the D28 notice: unchanged.** Pointer plus unreadable entry gives `wiped=true`, `Unpaired`
  and an empty file (p3). All D28 tests in `CredentialStoreTest` pass. The only single-PC differences are the NIT-1 states,
  which come from item 5.
- **With 2 PCs: yes, it switches silently.** Active b unreadable gives `Paired(a)` and `wiped=true` (p4). `AppContainer` sets
  `PairAgain`, but that notice renders only on the pair screen, so the user sees nothing (NIT-2). There is no Q157 banner.
- **Reachability before MP4.** A second entry needs a plain `save` while `Unpaired` with entries stored:
  - after this build that needs `remove()` (no caller), or an empty pointer that only an older app writes (debug rollback);
  - v2.3.0 data on the users' phones has one PC and a consistent pointer;
  - "Add a PC" is MP5, which depends on MP4, which brings the banner.

  So no release user can reach the silent switch in the interim.

**Recommendation: keep the fallback in MP2 (accept it as an interim state). Do not revert to today's behaviour until MP4.**
- Reverting would leave a worse interim with 2 PCs: the pair screen while a readable PC is stored, which the next start's Q159
  pick would then open anyway.
- MP4 would rewrite the same code again.

Conditions:
- (a) Add tests that kill ME, MD and MF (MINOR-6), so MP4 builds on tested behaviour.
- (b) The MP4 brief must state that `load()` returns the removed pcId(s) and the new active PC for the Q157 banner (MINOR-3),
  and that `PairAgain` is not set when the result is `Paired`.
