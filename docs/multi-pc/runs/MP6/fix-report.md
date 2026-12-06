# MP6b fix report: MP5 review minors + MP6 PM decisions (P17-P22)

Base HEAD `0a52199` (MP6), working tree only (nothing committed). `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

## Result
- Items 1-9 done. Item 8 is implemented but **not verified** (no Compose harness, no device).
- **Full `testDebugUnitTest`** (one run): BUILD SUCCESSFUL, 226 suites, **1826 tests, 0 failures, 0 errors, 0 skipped** (MP6 had 1805; +21 new tests). Own classes were green first (15 suites).
- **`lintDebug`**: BUILD SUCCESSFUL, 0 errors, 59 warnings (same count as MP6).
- **RED**: 10 mutants in a scratch copy, all killed (table below).

## Items
1. **P21 / MINOR 1** (`A/ui/pair/PairViewModel.kt`). An explicit re-pair of A whose answer carries another stored PC's pin (`matcher.match(pin, null)` is `SamePc(B)`, B != A) stores nothing and answers `PairMessage.WrongPc(thisName, expectedName)`: "This is %1$s, not %2$s" / "Ini %1$s, bukan %2$s". A and B stay as they were (credentials map unchanged, drafts, history, settings intact). The pair form gets a `labelOf` (the app passes `PcLabels` text, so namesakes show their `· 4F2A` suffix). The same pin as A, or an unknown pin, is still a re-pair of A. There is no "pairing" word in the line, so the P10 stem does not come up.
2. **P22 / MINOR 2** (`A/data/PairMatch.kt`, `PairViewModel`, `PairScreen`). `SameName.several` is true when 2+ stored PCs carry the offered server name. `ReplaceOffer.several` hides the Replace button; the dialog shows `pc_replace_several` ("Several PCs are called %1$s; replace one from Settings › Connection & PCs") instead of the Replace text, with Add as a separate PC (tonal) + Cancel. `onReplace()` is a no-op for namesakes (a stale tap stores nothing). One namesake still gets the full dialog; the same pin still wins over names.
3. **MINOR 3** (`A/data/PcRecords.kt`, `PairViewModel.store`, `AppContainer`). `PcRecords` takes a `tail: CoroutineScope` (the container passes its app `scope`). After the commit, deleting old keys, `clearHistory(old)` and `ServerVersions.clear(old)` run in `tail.async` and are awaited inside `withContext(NonCancellable)`; a failure still reaches the caller as before. The VM's `store` wraps save + `recordName` in `withContext(NonCancellable)`, so `recordName` is not cut either. Deviation from the brief: `recordName` stays a VM callback (so the 7 existing `savePairing` test lambdas are unchanged) and is protected by `NonCancellable`, not run in the app scope. Not verified on a device.
4. **NIT 5 / 6**. New `CredentialStore.entryCount()` (the `pc.` keys); `save` and `PcSwitcher.addPc` both use it. `followActive` clears `addRequest` on a switch and when no PC is left (as `repairRequest`).
5. **MP6 workaround**. `PcSwitcher.switchAndPairAgain(pcId)` sets a `repairAfterSwitch` marker, switches, and `followActive` turns it into `repairRequest` in the same step as the active change (a plain switch still clears it). The active PC just asks; a failed switch leaves no marker. `AristotleApp` calls it from the Settings row; `pendingRepair`, its `LaunchedEffect` and `REPAIR_AFTER_SWITCH_MS` (the 150 ms delay) are gone.
6. **P18**. `pc_banner_title_unreadable` ("%1$s's pairing couldn't be read" / "Penyandingan %1$s tidak bisa dibaca"), chosen by `PcRemovedRules.title(reason)`. A user's own Unpair (and `PairAgain`) already gave no banner in MP6 (`PcRemovedRules.shown`); a test now pins it.
7. **MP6 mismatch**. `PcNames.label` (used by `PcView.name`, the removal banner and the switch labels) builds the fallback from the host, with the port only if it is not 8760 (`https://192.168.1.5:8760` → `192.168.1.5`, `:9000` kept, IPv6 brackets kept); never the base URL.
8. **§5 sheet focus** (`ui/pcs/SwitchSheet.kt`, `PcChip.kt`). The sheet requests focus on the active row after one frame (`FocusRequester`, `withFrameNanos`); every way out of the sheet goes through `onDismiss`, which asks the chip to take focus back. **NOT verified**: only source checks (see below); whether TalkBack follows input focus is unknown here.
9. **`docs/design.md` §5**: head 12 + 36 + 48 + 4 = 100 dp (P17, with the reason); banner "Pair again" opens Add a PC (P19). Only those two lines.

## Tests (new unless noted)
- `ui/pair/Mp6bPairTest` (8): P21 refused with nothing written; own pin and unknown pin still re-pair; P22 no Replace + stale Replace stores nothing + Add separately keeps both + one namesake still offers Replace; re-pair cleanup survives a form scope cancelled at the commit; plain add records the name when the scope is cancelled at the commit.
- `data/PairMatcherTest` +1 (several flag); `data/PcSwitcherTest` +7 (cap counts entries, addRequest cleared on switch and on last removal, `switchAndPairAgain` order and failure paths, label by host, nameless banner/list); `ui/pcs/PcSettingsUiTest` +1 and 1 changed (banner title per reason, own Unpair no banner; the Settings Pair again source check now expects `switchAndPairAgain` and no delay); `ui/pcs/Mp6bUiSourceTest` (4: dialog source, sheet focus, chip focus, new strings); `PcStringsTest` key table +3.

### RED evidence
Scratch copy `~/.hermes/profiles/pm/cache/scratch/mp6b/copy` (`mp6b_mutate.py`, `red.log`): 10 mutants applied at once, same classes run: 155 tests, 13 failed, every mutant killed.

| Mutant | Killed by |
|---|---|
| M1 no P21 refusal | `Mp6bPairTest.anExplicitPairAgainOfAAnsweredByAnotherStoredPcIsRefusedAndNothingChanges` |
| M2 `several` always false | `PairMatcherTest.twoStoredPcsWithTheOfferedNameAreFlagged…`, `Mp6bPairTest.withTwoNamesakesTheOfferHasNoReplace…` |
| M3a cleanup inline in the caller (old code) | `Mp6bPairTest.theCleanupAfterARePairCommitSurvivesTheFormsScope…` |
| M3b `store` cancellable (old code) | `Mp6bPairTest.theNameOfAPlainAddedPcIsRecordedEvenWhenTheCommit…` |
| M4a `addPc` counts listed PCs | `PcSwitcherTest … the 8 PC cap counts the pc entries…` |
| M4b / M4c addRequest kept on switch / last removal | `… an Add a PC request is cleared by a switch`, `… cleared when no PC is left` |
| M5 follow-up clears the request after the switch | `… Pair again on another PC switches and records the request in one call…` |
| M7 label = base URL | `… a PC without a name is called by its host…`, `… the banner and the list call a nameless PC by host` |
| M6 banner always "removed this phone" | `PcSettingsUiTest.theBannerTitleSaysWhatHappenedPerReason…`, `PcStringsTest.everyNewKeyIsUsed` |

## Strings added (EN + ID, both files)
`pair_message_wrong_pc`, `pc_replace_several`, `pc_banner_title_unreadable`. No key removed or renamed.

## Files
- Main: `A/data/{PairMatch,PcRecords,PcNames,PcSwitcher,CredentialStore}.kt`, `A/AppContainer.kt`, `A/ui/pair/{PairViewModel,PairScreen}.kt`, `A/ui/pcs/{PcChip,SwitchSheet,PcRemovedBanner}.kt`, `A/ui/AristotleApp.kt`, `res/values{,-in}/strings.xml`.
- Tests: `ui/pair/Mp6bPairTest.kt`, `ui/pcs/Mp6bUiSourceTest.kt` (new); `data/{PairMatcherTest,PcSwitcherTest}.kt`, `ui/pcs/{PcSettingsUiTest,PcStringsTest}.kt` (edited).
- Docs: `docs/design.md` (two lines), this report.

## NOT verified
- Item 8 on a device: that the sheet opens on the active row, that TalkBack follows input focus, and that focus returns to the chip (also after a switch, when Home's route changes).
- Item 3 on a device: the real route-key change that clears the form's scope (tests cancel the scope inside the commit instead).
- Item 5 on a device: the form opening on the other PC's Home after the switch (the order is tested at `PcSwitcher` level, the Compose `LaunchedEffect` that opens the form is unchanged).
- The Replace dialog's namesake layout and the new banner and error texts as drawn; Indonesian wording (my translations).
- `recordName` is protected by `NonCancellable`, not run in the app scope (item 3 note).
