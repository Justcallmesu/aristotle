# MP5 build report: "Add a PC", the full carry-over on re-pair, and the MP4 review follow-ups

Base `b0adce0`, working tree only (nothing committed). `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

## Result
- Full `./gradlew lintDebug testDebugUnitTest`: **BUILD SUCCESSFUL**, 220 classes, **1749 tests, 0 failures, 0 skipped**. `lintDebug`: 0 errors, 59 warnings, 1 hint, none in a new or edited Kotlin file or on an added string (lint found 1 error, `StateFlowValueCalledInComposition` in my first `UnavailableRoute`; fixed, rerun clean).
- Own classes run first (12 classes, all green), then the one full run above. The full run's first pass had 4 failures in two existing classes, all caused by A1 (see "Existing tests edited").

## Entry points for MP6 (signatures)
| Call | Where | What it does |
|---|---|---|
| `AppContainer.addPc(): AddPcResult` (`Started`, `LimitReached`) | `A/AppContainer.kt`, delegates to `PcSwitcher.addPc()` | Opens the pair form over the stored PCs. At 8 PCs it starts nothing and answers `LimitReached`; the caller shows `R.string.pc_limit_reached` (`%1$d` = `MAX_PCS`). |
| `PcSwitcher.addRequest: StateFlow<Boolean>`, `addShown()` | `A/data/PcSwitcher.kt` | The request `PairedPages` consumes (`PairedPage.AddPc`; Back returns to the page it was asked from). MP6 does not call these. |
| `const val MAX_PCS = 8` | `A/data/StoredPc.kt` | The cap. The sheet's disabled row ("Up to 8 PCs") can test `pcs.size >= MAX_PCS`. |
| `AppContainer.pairAgain(pcId)` / `PcSwitcher.pairAgain(pcId)` | unchanged | Re-pair form of the ACTIVE PC (MP4 review item 6b still stands: a non-active Settings row must switch first). |
| `suspend PcSwitcher.nextAfterRemoving(pcId): String?` | `A/data/PcSwitcher.kt` | Now suspends (opens the Keystore); returns the PC `remove` will land on. MP6's Unpair dialog calls it inside a coroutine before showing. |
| `suspend AppContainer.savePairing(paired, replacing, wanted): SaveResult` | `A/AppContainer.kt` | Plain save, or `PcRecords.replace` when `replacing` is set. The pair form uses it; MP6 does not need it. |

## Part A: MP4 review follow-ups
- **A1 (finding 1).** `StockAlertStore` persists one key, `alerts_active` = the PC whose alerts were last read as the active one, written in the same commit as the cursor in `take`. `catchingUp(pcId)` is now `catchUpPc == pcId || (key exists && key != pcId)`, so the first answer for a PC that differs from it catches up (backlog seen, nothing notified, asked without waiting). `switchedTo` persists nothing on purpose: it leaves the key at the PC left, so a process death before the new PC's first answer still catches up. The same PC after a restart still notifies; a store with no key (older build) counts as the same PC. Tests (`StockAlertsLastReadTest`, 7): (a) unreadable entry at start lands on B, (b) Keystore page "Pair again" with two PCs, (c) process death between a switch and the first answer, (d) empty pointer start (Q159), (e) same PC after a restart still notifies, (f) key-less store, (g) switch away and back inside one process.
- **A2 (finding 2).** `SwitchEffects`, the gate calls and the tap routing moved out of `AppContainer` into `A/PcSwitchWiring.kt` (`activeChanged`, `forgetting`, `postFor`, `postedFor`, `tap`). The container only builds it. `PcSwitchWiringTest` (9) covers the first-PC case, the tray clear with the gate change (gate already names the new PC during the clear), the stock catch-up, pending taps dropped, forget scope, posting gate, tap routes, and a source check that the container posts and taps only through the wiring. `StockAlertsSwitchTest.onPc1()` no longer calls `switchedTo` for the first PC.
- **A3 (finding 3).** `PcSwitcher.remove` checks "still stored" (listed, or the pointer names it) inside `removals.withLock` and returns early when gone, for every caller. No Revoked notice after the user's own Unpair, no banner named by a raw pc id, one forget. `revoked()` keeps its cheap outer check.
- **A4 (finding 4).** `remove` snapshots the list and names, and after the removal forgets (data, history, effects) and announces every PC that vanished with it (Q157 wording, reason `Unreadable`, after the first notice, so the banner names the lost PC). `nextAfterRemoving` is now `CredentialStore.nextAfter`, which runs the same `pickReadable` as the removal and skips unreadable entries.
- **Finding 5** (re-pair reset Home mode): closed by item 4 below.

## Part B items
1. **Add a PC.** `AddPcRoute` in `ui/AristotleApp.kt` (`PairedPage.AddPc`, title `pc_add_title`, note `pc_add_note`). A plain save stores the new PC beside the others and makes it active. Back/cancel returns to the page it was opened from with nothing stored (`AddPcTest`: add keeps the old PC and all its data, becomes active; first pairing; Back during the request).
2. **Same PC again.** `StoredPairMatcher` (`A/data/PairMatch.kt`) compares PARSED pin bytes (`Fingerprint.parse(...).contentEquals`), before the name. `SamePc(oldPcId)` re-pairs that row via `PcRecords.replace`, no second row, no dialog.
3. **Same name, new certificate.** The 201 reply's `pc.name` is read (`PairResult.Paired.pcName`, cleaned with `PcNames.clean`). If it equals a stored PC's SERVER name (never the user rename, never the mDNS name) and the pin differs, `ReplaceOffer` shows the dialog (`ReplaceDialog` in `PairScreen.kt`): Replace (`Button`) = re-pair that row with carry-over; Add as a separate PC (`FilledTonalButton`) = plain save; Cancel (`TextButton`) = nothing stored (the code is spent, so the form returns to the entry step with the code cleared). Back while it shows also stores nothing. Tests: all three choices, Back, no name, name/rename/mDNS rules (`PairMatcherTest`, 8).
4. **Full carry-over.** `PcRecords.replace` order: copy (each file one durable `edit()`: drafts, pins + Home views, settings = profile + `pcname.user.` + `homemode.`, history) -> `credentials.save(replacing, commitIf)` -> delete old. `ProfileSelection.carryKeys`, `PcNames.carryKeys`/`reload`, `HomeModes.carryKeys`/`reload`, `SessionPins.copy` (prefix `pins.<old>.` carries Home views too). Nothing is copied when the new pcId is a PC stored already. The server name is not carried; the pair reply's name is recorded after the save. Tests: all 7 kinds on same-fingerprint and on Replace and on explicit pair again; Cancel between copy and save (old intact, copies swept by `PcDataMigration` at next start); a failed credential commit as the kill stand-in (old intact, copies swept); order assertion (copies exist at the commit, old data still there, old data gone after).
5. **Save result type.** `sealed SaveResult { Saved, Cancelled, Refused(SaveRefusal.Collision | Full) }`; `CredentialStore.save` and `PcRecords.replace` return it. The form is never left busy: Cancelled and Refused end with `busy=false`; refusals show `PairMessage.Collision` / `Full` and return to the entry step. Tests: collision refusal, cancelled save, cap refusal.
6. **PC cap.** `MAX_PCS = 8`. `CredentialStore.save` refuses a save that would add a ninth row (`Full`) under the lock; `PcSwitcher.addPc()` answers `LimitReached` and starts nothing. A re-pair of a stored PC at 8 is not refused. Tests in `PcSwitcherTest` and `AddPcTest`.
7. **Keystore-page "Pair again" (MPD8).** The page's button now opens the pair form for the pointer's PC (`UnavailableRoute`, `replacing = pointer`) instead of forgetting it first: the PC stays stored until the new pairing replaces it and carries drafts/settings/history. Back returns to the page, nothing changed. With no pointer, the old `pairAgainUnavailable()` path remains (also what `PcSwitcherTest` caller d still tests). Tests: carry-over from an Unavailable store, Back changes nothing.

## Tests and RED evidence
New classes: `StockAlertsLastReadTest` 7, `PcSwitchWiringTest` 9, `PairMatcherTest` 8, `AddPcTest` 21, plus 7 new tests in `PcSwitcherTest` (A3 x3, A4 x3, cap).

RED: in a scratch copy `~/.hermes/profiles/pm/cache/scratch/mp5/` (CHANGELOG.md and docs/quotes.json beside it), 17 mutants undoing each fix were applied in one pass (`mp5-mutate.py`); 73 tests ran, **32 failed** (`mp5-red.log`):
- A1 (`catchingUp` back to in-memory only): 4 of `StockAlertsLastReadTest` (unreadable start, Keystore page, Q159, process death).
- A2 (no `switchedTo`, `postFor` always posts, tap route ignores the active PC, empty tray clear): 5 of `PcSwitchWiringTest`.
- A3 (check removed): 3 of `PcSwitcherTest` (R1 x2, R2). A4 (dead PCs not forgotten; `nextAfter` without the Keystore): 3 of `PcSwitcherTest`.
- Pin compared as text instead of bytes, name match removed: 4 of `PairMatcherTest` plus `AddPcTest` same-fingerprint / dialog tests.
- Cap check removed, `Refused` ignored, copy step removed, explicit repair ignored: matching `AddPcTest` tests.
- Isolated runs of the three carry mutants alone (`mp5-red-carry-pins/-settings/-reload.log`): pins removed fails 7 `AddPcTest` tests, settings write removed fails 7, `names/homeModes.reload()` removed fails 4.
- Not RED-able as a type change (new types): `SaveResult` itself; its behaviour is covered through the refusal/cancel tests above.

## Existing tests edited (and why each still tests its title)
- Constructor/return-type only: `RepairTest` (3 `savePairing` lambdas gain the `replacing` argument), `PcRecordsPerPcTest`, `PcRecordsOrderTest`, `CredentialStorePcListTest` (`Boolean` asserts become `SaveResult` asserts), `PcSwitcherTest` (3 `nextAfterRemoving` calls wrapped in `runBlocking`, it now suspends).
- Expected values changed, each for a reason in the brief:
  - `PcRecordsOrderTest.aReplaceWritesTheNewEntry...`: the writes before the credential commit are now drafts then `pins edit durable pins.dev_new.\u0000` (item 4: pins are copied before the commit).
  - `AlertsTest` x2, `StockAlertsPerPcTest` x2 (A1): after `clear(pc1)` the file holds `alerts_active` (it must survive the removal so the next PC still catches up, case b); `takeForOnePc...` key set gains `alerts_active`; in `AlertsTest."an answer read before Unpair and taken after it is dropped"` the file holds only `alerts_active` afterwards and the follow-up take uses the same PC (a different PC is now a catch-up, so nothing would be notified); `theFeedIsTheActivePcs...` now expects B's answer after A's to be a catch-up (seen 8, unseen 0), and a new test `theFeedStartsFromAnotherPcsOwnLastLookWhenItIsBound` keeps the original "B's own last look 6, unseen 1" check through `list(b, ...)`.
  - `StockAlertsSwitchTest`: setup only (A2).

## Strings added (EN / ID)
`pc_add_title` Add a PC / Tambah PC; `pc_add_note`; `pc_replace_title` "Replace %1$s?" / "Ganti %1$s?"; `pc_replace_text`; `pc_replace_on_phone` / `pc_replace_this_pc`; `pc_replace_action` Replace / Ganti; `pc_replace_add` Add as a separate PC / Tambahkan sebagai PC terpisah; `pc_replace_cancel` Cancel / Batal; `pair_message_collision` "This PC is already paired differently; pair again from Settings." / "PC ini sudah disandingkan dengan cara berbeda; sandingkan lagi dari Pengaturan." (**design.md has no line for a refusal: this is the plain fallback, marked here**); `pc_limit_reached` "You can pair up to %1$d PCs. Unpair one to add another." / "Anda bisa menyandingkan sampai %1$d PC. Lepaskan satu untuk menambah yang lain." (design.md's sheet row "Up to 8 PCs", `pc_max`, stays MP6's.) ID uses the "sandingkan" stem for pairing (P10).

## Technical calls
1. `alerts_active` stays after the PC it names is removed, and is not swept: a stale id differs from every other PC, so the next PC still catches up. `clearAll` removes it.
2. `switchedTo` persists nothing (see A1); persisting the new PC there would make a death before its first answer look like "same PC".
3. A4 is done in `PcSwitcher` by diffing the PC list around the removal, not by changing `CredentialStore.remove`'s return type: no signature change for the five forget callers. `activate` finding its OWN target unreadable still goes through `removeLocked`; a dead entry met there is not announced (only possible when activating the active PC).
4. `nextAfterRemoving` became `suspend` (it must open the Keystore to be the PC `remove` picks); no UI calls it yet.
5. `PcRecords` takes an optional `settings: KeyValueStore` so the three settings kinds are ONE write; it is wired in `AppContainer`. Without it (old test setups) those three kinds are not carried; the container passes it, and `AddPcTest` builds it.
6. The delete step after the save still runs `selection.forget`, `names.forget`, `homeModes.forget` (up to three edits on the settings file). The carry step is one edit per file; merging the delete step would need those three stores' in-memory state handled together, and a kill there only leaves orphans for the sweep.
7. Copies are skipped when the new pcId is already a stored PC (collision or same-pin overwrite), so a refused or odd pairing can never overwrite another PC's data.
8. Replace dialog's third button sits in the `confirmButton` slot as a right-aligned column (Material `AlertDialog` has two slots only).
9. Explicit re-pair (`replacing`) never asks and never matches by name: Home/Settings/Keystore "Pair again" is the user's own choice of row (Q160).
10. A double Cancel: the dialog's Cancel does not set the form's `cancelled` flag (the form stays usable); Back does.
11. `RepairMode` gained a `title` (default `repair_title`) so Add a PC reuses the form chrome.

## Assumptions and not done
- Compose changes (Add a PC page, Replace dialog layout, Keystore-page pair form) are compile- and lint-checked only; no emulator/adb, so not looked at on a device.
- Home's "Pair again" for a non-active PC row (MP4 review 6b) is MP6's.
- MPD8's NIT-3 (`PcForget.active()` history with Keystore unavailable) and NIT-5 (`ChatDrafts.clear` writing under the lock) are not touched.
- The Replace dialog shows the stored pin from the entry's clear text; an entry with no stored pin cannot match by pin and, with a name match, shows an empty "On this phone" value.
- `docs/multi-pc/tickets.md` and `docs/multi-pc/runs/MP6/` show as modified/untracked in `git status`; those are not mine.

## Files
Main: `AppContainer.kt`, `PcSwitchWiring.kt` (new), `data/{CredentialStore,HomeModes,PairMatch (new),PcNames,PcRecords,PcSwitcher,ProfileSelection,ServerClient,StoredPc}.kt`, `data/stocks/Alerts.kt`, `ui/AristotleApp.kt`, `ui/pair/{PairScreen,PairViewModel}.kt`, `res/values/strings.xml`, `res/values-in/strings.xml`.
Tests: new `PcSwitchWiringTest`, `PairMatcherTest`, `StockAlertsLastReadTest`, `ui/pair/AddPcTest`; edited `PcSwitcherTest`, `RepairTest`, `PcRecordsOrderTest`, `PcRecordsPerPcTest`, `CredentialStorePcListTest`, `AlertsTest`, `StockAlertsPerPcTest`, `StockAlertsSwitchTest`.
