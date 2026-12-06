# MP6b — fix round: MP5 review minors + MP6 PM decisions (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP5/review-report.md` (MINOR 1-3, NIT 5-6),
`docs/multi-pc/runs/MP6/build-report.md` ("PM to confirm", mismatches), spec `docs/multi-pc/spec.md` P17-P22 (binding), and
`docs/design.md` §5 (PC chip, Switch sheet, banners). MP6 is committed just before you start. Code root
`android/app/src/main/java/io/github/justcallmesu/aristotle/`.

## Do
1. P21 / MP5 MINOR 1 (`ui/pair/PairViewModel.kt:287-288`): an explicit re-pair of PC A whose answer carries ANOTHER stored PC's
   pin (bytes compare, `data/PairMatch.kt`) is refused: nothing saved, A intact, message "This is %1$s, not %2$s" (EN + ID,
   "sandingkan" stem where pairing is named, P10). A new unknown pin = re-pair of A as today.
2. P22 / MP5 MINOR 2 (`data/PairMatch.kt:43`): when 2+ stored PCs share the offered name, return a match that the Replace dialog
   renders with Add as a separate PC + Cancel and the line from P22 (new string EN + ID); no Replace button.
3. MP5 MINOR 3 (`data/PcRecords.kt:82-90`, `PairViewModel.kt:316-317`): the post-commit steps (delete old keys, `clearHistory(old)`,
   `recordName`) must not run in the pair form's ViewModel scope (it is cleared by the commit's route-key change): run them in the
   app/container scope. Test with a scope that is cancelled right after the commit (not Unconfined).
4. MP5 NIT 5: the 8-PC cap counts the same thing in `addPc` and `save` (`pc.` entries). NIT 6: clear `addRequest` on a switch
   and when no PC is left, like `repairRequest`.
5. MP6 workaround: replace the 150 ms delay for "Pair again" on a non-active Settings row with one `PcSwitcher` call that switches
   and records the re-pair request atomically (so `followActive` cannot clear it). Test the order.
6. P18: Unreadable removal banner text (new string EN + ID); a user's own Unpair shows no banner (check MP6 already does).
7. MP6 mismatch: a PC without a name is labelled by host (and port only if not the default 8760), never the full base URL
   (`PcView.name` fallback). Test.
8. §5 sheet focus: the sheet opens with the active row focused for TalkBack and focus returns to the chip on close (as §5 says);
   if Compose cannot be tested here, implement and say NOT verified.
9. `docs/design.md` §5: apply P17 (head 100 dp, reason) and P19 (banner Pair again opens Add a PC). Only those two edits.

## Acceptance
RED first in a scratch COPY for 1, 2, 3, 5, 7. Own classes, then ONE full `testDebugUnitTest`; `lintDebug` 0 errors.

## Files you may edit
`android/app/src/main/**`, `android/app/src/test/**`, `docs/design.md` (item 9 only), `docs/multi-pc/runs/MP6/fix-report.md`.
A read-only reviewer reviews the MP6 commit in parallel.

## Hard rules
Never git checkout/restore/stash/reset/commit/push. RED runs in a scratch COPY under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp6b/` (copy CHANGELOG.md, docs/quotes.json, and a local.properties with
the SDK path). Shell: one simple command per call or a script with plain `bash`; no `bash -c`, heredocs, `{ }`, chained `$(...)`.
One Gradle run at a time, wait with the process tool; kill only PIDs you started. ~3 GB RAM. No installs, no adb. Do not edit
skills, memory or agent config.

## Report
`docs/multi-pc/runs/MP6/fix-report.md`: items 1-9, tests + RED evidence, strings added, full test result, NOT verified.
