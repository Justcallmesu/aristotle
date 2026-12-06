# MPF report: final polish before device QA

Repo HEAD `45e2a4d` (not committed). Source: `docs/multi-pc/runs/final-review-report.md` items 1-15. `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

## Items

| # | Status | What |
|---|---|---|
| 1 | done | `qa-checklist.md` step 23: focus is built (MP6b); now a check with the expected result (active row on open, chip on close). |
| 2 | done | Step 19 rewritten: the same certificate is the same PC, so re-adding never adds a row. Each row needs its own certificate (more PCs/VMs, or reinstall a same-named PC with data removed + "Add as a separate PC"; about six reinstalls from two PCs). With fewer PCs: skip, mark "not tried on a device" (cap is unit-tested only). |
| 3 | done | New section I, steps 26-29: P21 (26), P22 (27), P23 (28 a/b/c: last-PC Unpair text, progress line, Stocks "Offline since" once), P18 (29, marked not producible on a device). |
| 4 | done, RED | `PairScreen.kt` ReplaceDialog: with `offer.several` the title is `pc_replace_title_several` and the "On this phone" row is dropped ("This PC" stays). The body `pc_replace_several` is unchanged, so it repeats the "Several PCs are called …" words after the title; I left it because tests pin it. |
| 5 | left | NIT (shared-pin P21 edge). |
| 6 | done, RED | `A/data/PairMatch.kt`: namesakes counted with `equals(ignoreCase = true)`, like `PcLabels`. |
| 7 | done | `PcPicker.messageFor(SwitchResult)` is shared by the sheet and Settings › Pair again on another row. The Settings row shows the message as a Toast (`pc_switch_unavailable` / `pc_switch_missing`); Unreadable stays silent (Home's banner). Not verified on a device. |
| 8 | done, RED | `PcSwitcher.switchAndPairAgain`: `try/finally` clears the marker when the switch did not land (pointer is not the PC). On success the marker stays for `followActive`. |
| 9 | done | `design.md` §5: name rule (rename > server name > host, `:port` only when not 8760), P18 banner variant, P22 dialog variant (plus P21 refusal note). |
| 10 | done | CHANGELOG Unreleased: unreadable pairing "forgets that PC, stays on or moves to another PC"; Replace line says several namesakes only offer "add as a separate PC". |
| 11 | done | Step 12 quotes `pc_unpair_next` / `pc_unpair_stays` exactly; step 9 now says "PC offline since HH:MM" (no name) once offline; step 15 quotes `pair_notice_revoked`. |
| 12, 14, 15 | left | Per the brief. |
| 13 | done | `PairViewModel`: the spent code is cleared after the P21 `WrongPc` refusal (asserted in the existing P21 test; no separate RED). |

## Tests and RED

RED was a scratch copy (`~/.hermes/profiles/pm/cache/scratch/mpf/copy`, with CHANGELOG.md, docs/quotes.json, local.properties) holding the new tests over unchanged `main`. It ran 5 classes: 66 tests, 7 failed (`mpf/red.log`).

| Item | Test | RED |
|---|---|---|
| 4 | `Mp6bUiSourceTest.theNamesakeDialogDoesNotAskToReplaceAndDropsTheOnThisPhonePin` (source + string values); `PcStringsTest` (3 tests, new key `pc_replace_title_several` in both languages with the same placeholders, not an English copy, used) | failed at `Mp6bUiSourceTest.kt:28`; `PcStringsTest` 3 failed |
| 6 | `PairMatcherTest.namesakesAreCountedWithoutRegardToCaseLikeThePcList` | failed (`several` false for "Desk" + "desk") |
| 8 | `PcSwitcherTest` "MPF item 8 - a switch that throws…" (storage `edit` throws once, then a plain `switchTo(B)` must give no `repairRequest`) | failed at the `repairRequest` assertion |
| 13 | assertion added to `Mp6bPairTest.anExplicitPairAgainOfAAnsweredByAnotherStoredPcIsRefused…` | failed (`code` not empty) |
| 7 | `PcSettingsUiTest` (source asserts `PcPicker.messageFor(result)`; `messageFor` mapping for all 4 results) | written after the helper existed, no RED |

GREEN after the fix: own classes (`ui.pair.*`, `ui.pcs.*`, `PcSwitcherTest`, `PairMatcherTest`): BUILD SUCCESSFUL.

## Strings added

- `pc_replace_title_several`: EN "Several PCs are called %1$s"; ID "Beberapa PC bernama %1$s".

## Full result

ONE `:app:testDebugUnitTest :app:lintDebug` run (`mpf/full.log`): **BUILD SUCCESSFUL**. 227 result files, **1847 tests, 0 failures, 0 errors, 0 skipped**. `lintDebug` ran inside the same build and passed. I did not read an error count from the report: the xml/sarif had no error entries.

## Files changed

- main: `A/data/PairMatch.kt`, `A/data/PcSwitcher.kt`, `A/ui/pair/PairViewModel.kt`, `A/ui/pair/PairScreen.kt`, `A/ui/pcs/PcModel.kt`, `A/ui/AristotleApp.kt`, `res/values/strings.xml`, `res/values-in/strings.xml`.
- tests: `PairMatcherTest`, `PcSwitcherTest`, `Mp6bPairTest`, `Mp6bUiSourceTest`, `PcStringsTest`, `PcSettingsUiTest`.
- docs: `docs/design.md`, `CHANGELOG.md`, `docs/multi-pc/qa-checklist.md`, this report.

## Not verified

No device and no Compose runtime: the Toast in item 7 and the dialog layout in item 4 are checked by source/pure rules only.
