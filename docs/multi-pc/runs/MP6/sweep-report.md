# MP6c sweep report: MP6 review minors and nits

Base HEAD `4421565`, working tree only (nothing committed). `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

## Result
- All 8 MINOR and NIT 9, 10, 11, 12, 13, 14, 16 are done. NIT 15 and NIT 17 left, as briefed.
- **Full `testDebugUnitTest`** (one run, after the last edit): BUILD SUCCESSFUL, 227 suites, **1844 tests, 0 failures, 0 errors, 0 skipped** (MP6b had 1826; +18 new tests in `Mp6cSweepTest`). Own classes were green first (`ui.pcs.*`, `PcSwitcherTest`, `BackgroundRulesTest`, `Mp6bPairTest`: 128 tests).
- **`lintDebug`**: BUILD SUCCESSFUL, 0 errors, 59 warnings (same as MP6b). A first lint run found 1 error (`NonObservableLocale` in my `lastUsedLine`); fixed by using `currentLocale()` (the configuration's locale).
- **RED**: 8 mutants in a scratch copy, all killed (table below).

## Items
1. **MINOR 1** TalkBack reads the full name. `PcEntry.fullName` and `PcLabel.fullName` / `fullText` keep the cleaned, uncut name (`PcNameRules.clean`); `name` stays the display cut. One composable `PcLabel.spoken()` (`PcChip.kt`) = full name, plus ", fingerprint 4F2A" for namesakes. Used by the chip, the sheet rows, the Settings rows, and the Unpair dialog title and text (`contentDescription`). Not done: the next-PC line of the Unpair dialog and the Settings scope line are still read as shown (cut).
2. **MINOR 2** `UnpairRules.textRes(next)`: "Your other PCs stay paired" only for `Switches` / `Stays`. For `Last` (and while the next PC is still unknown) the text has no such claim. The old `pc_unpair_text` was split (see Strings), EN + ID.
3. **MINOR 3** The sheet row's second line wraps: `maxLines = SwitchSheetRules.LINE_MAX_LINES` (3, was 1); the row grows past 64 dp. Measured in `Mp6cSweepTest` with the same path as `PcChipTest` (real Atkinson Next regular file, `aristotleTypography(appScale).bodyMedium`, `Density(2.75, fontScale)`; app scale 1 / 1.15 × font 1 / 1.3; text column 309 dp as the review measured it). EN and ID, active and inactive rows, Tailscale / Wi-Fi / IPv6. Worst case 429 dp (ID, IPv6, Large × 1.3) = 2 lines; the test requires lines + 1 ≤ cap. Several cases are > 309 dp, i.e. were cut before. **Deviation from §5** ("1 line"): needs PM to confirm; `docs/design.md` not edited.
4. **MINOR 4** Both dialog texts (`UnpairPcDialog`, `RenamePcDialog`) are `Column(Modifier.verticalScroll(rememberScrollState()))`.
5. **MINOR 5** Decision: the chip keeps "Offline since" (§5 Status text by state, polite live region); `MarketStatusLine` drops the text AND the cloud-off icon in the offline state and keeps Retry now + "Prices as of …" (`timeText` parameter removed from it; `LINE_ICON` removed). Chats was never doubled (its notice says the cause, not the time).
6. **MINOR 6** One rule in the data layer: `PcView.of` / `PcView.build` (`data/PcSwitcher.kt`) use `PcNames.label` (user rename > server name > host, port only if not 8760). `PcView` gained `host`, `fingerprint`, `deviceId`. `PcEntries.of(views)` only adds the display cut; the UI's own copy (`PcEntries.build`, `host`) is deleted. The app builds entries from `PcView.build` (no one-frame empty list), the pair form's `labelOf` too. The ongoing notification (`LinkService`) takes the name from `pcSwitcher.pcs` (`PcView.name`) instead of `pcNames.of(id).shown`; a nameless PC is now named by `host[:port]` of its display address (before: the live endpoint's host). `ConnectionNotice.of` unchanged.
7. **MINOR 7** Banner title shows `PcNameRules.display(removed.name)`; TalkBack gets the full name (title, "Pair again" label, body PC via `HomePcs.activeFullLabel`).
8. **MINOR 8** Settings: `pc_actions_show`, `pc_rename_for`, `pc_pair_again_for`, `pc_unpair_for` and the row's name text use `label.spoken()` (suffix included).
9. **NIT 9** Banner "Pair again": `semantics { onClick(label = pairAgain, action = null) }`; the visible label and the button's own click stay.
10. **NIT 10** ID `pc_state_connecting` = "menghubungkan".
11. **NIT 11** ID `settings_fingerprint_body` "saat menyandingkan"; `repair_note` "Penyandingan saat ini … hapus penyandingan lama" (P10 stem; PM may want to record it as an extension of P10).
12. **NIT 12** `UnpairPcDialog(deviceId: String?)`: no command block when null, and the "still knows this phone" sentence has the variant without the colon (`pc_unpair_knows_no_command`). The `?: pcId` fallback is gone.
13. **NIT 13** `unpairId` in `rememberSaveable`; the next PC is looked up in `LaunchedEffect(unpairId)`. The dialog opens at once, shows a thin tertiary progress line (static bar when motion is reduced) where the next-PC line goes, and Unpair is disabled until the answer is in. If the PC disappears meanwhile the dialog closes itself.
14. **NIT 14** `RenameRules.count` / `limit` count code points; the counter and its TalkBack text use `count`.
15. **NIT 16** `RelativeTimes` (new, `ui/pcs/RelativeTimes.kt`): `used` clamped to `now` ("now", never "in 2 minutes"), formatted with ICU `RelativeDateTimeFormatter` in the app's locale. The Settings address line (`SettingsConnection.kt:218`) still uses `DateUtils`; not touched.
16. **NIT 15, NIT 17**: left as briefed (action objects recreated on each recomposition; constant/source-text tests).

## Tests
New: `ui/pcs/Mp6cSweepTest` (18). Updated to the new shapes: `PcSettingsUiTest` (spoken labels, Unpair dialog source, code-point counter, banner), `SwitchSheetTest` (spoken name via `spoken()`), `PcStringsTest` (key table: `pc_unpair_text` now one placeholder, 3 new keys), `PcChipTest` and `PcUi` (entries via `PcView.build`).

### RED evidence
Scratch copy `~/.hermes/profiles/pm/cache/scratch/mp6c/copy` (`mutate.py`, `red.sh`, `red.log`, `mutate.log`): the finished tree with 8 mutants applied at once, classes `ui.pcs.*` + `PcSwitcherTest`: 114 tests, 9 failed, every mutant killed. (The mutants revert a fix inside the finished tree, they are not the pre-sweep code.)

| Mutant | Killed by |
|---|---|
| M1 `spoken()` uses the cut name (MINOR 1) | `Mp6cSweepTest.chipSheetSettingsAndBannerSpeakTheFullNameWithTheSuffix` |
| M2 "other PCs stay paired" for the last PC (MINOR 2) | `Mp6cSweepTest.otherPcsStayPairedIsSaidOnlyWhenAnotherPcStays` |
| M3 `LINE_MAX_LINES = 1` (MINOR 3) | `Mp6cSweepTest.theSheetRowLineMeasuredAtLargeText…` |
| M5 Stocks line says "Offline since" again (MINOR 5) | `Mp6cSweepTest.offlineSinceIsTheChipsAndTheStocksLineDoesNotRepeatIt` |
| M6a name rule without the port (MINOR 6) | `Mp6cSweepTest.theDataLayerNamesAPcBy…`, `PcStringsTest.everyNewKeyIsUsed` (side effect) |
| M6b notification reads the bare stored name (MINOR 6) | `Mp6cSweepTest.noScreenKeepsItsOwnCopyOfTheRule…` |
| M8 Settings rename label uses the cut name (MINOR 8) | `Mp6cSweepTest.chipSheetSettingsAndBannerSpeak…`, `PcSettingsUiTest.eachActionNamesItsPc…` |
| M16 future not clamped (NIT 16) | `Mp6cSweepTest.lastUsedIsNeverInTheFuture…` |

M1, M5, M6b and M8 are source-text tests (no Compose harness); M2, M3, M6a, M16 are behaviour or measurement tests.

## Strings changed (EN + ID, both files)
- Changed: `pc_unpair_text` (no longer holds the "still knows" sentence; one placeholder), ID `pc_state_connecting`, ID `settings_fingerprint_body`, ID `repair_note`.
- Added: `pc_unpair_text_last`, `pc_unpair_knows`, `pc_unpair_knows_no_command`.
- No key removed or renamed.

## Files
- Main: `A/data/PcSwitcher.kt`, `A/background/LinkService.kt`, `A/ui/AristotleApp.kt`, `A/ui/pcs/{PcModel,PcChip,SwitchSheet,PcDialogs,PcRemovedBanner,HomePcs}.kt`, `A/ui/pcs/RelativeTimes.kt` (new), `A/ui/settings/SettingsPcs.kt`, `A/ui/sessions/SessionsScreen.kt` (one argument), `A/ui/stocks/StocksHome.kt`, `res/values{,-in}/strings.xml`.
- Tests: `ui/pcs/Mp6cSweepTest.kt` (new); `PcSettingsUiTest`, `SwitchSheetTest`, `PcStringsTest`, `PcChipTest`, `PcUi` (edited).

## Mismatches with `docs/design.md` (not edited)
- §5 Switch sheet says the row line is 1 line; it now wraps up to 3 (MINOR 3). PM to confirm or give another layout.
- §5 Unpair one PC: `pc_unpair_text` is now split in two sentences and drops the "other PCs stay paired" part for the last PC; the doc's wording describes the old single text.
- §5 Banners, Offline: the Stocks market line no longer repeats "Offline since" (the chip says it).

## NOT verified (needs a device)
- Everything drawn: the sheet rows at Large text on 393 dp (wrapped line, row growth, the 2-line worst case), the Stocks offline line without the text/icon, the Unpair dialog scrolling at ~490 dp tall, the progress line and the disabled Unpair while the Keystore opens, the banner layout with a 64-character name.
- TalkBack output: the full name in the chip, sheet, Settings rows, banner and dialog; that the banner's `onClick(label, action = null)` yields "Pair again with …" as the action label while the click still works; that a `contentDescription` on the dialog title/text replaces the visible text as intended; the Rename counter reading.
- Unpair confirm surviving a real rotation (state saved by `rememberSaveable`; the lookup restarts).
- Relative time in Indonesian ("2 jam yang lalu", "kemarin", "sekarang") from ICU on a real device; the capitalisation of ICU output was only handled by lower-casing the first letter.
- The ongoing notification's new name rule (nameless PC now shows `host[:port]` of the display address instead of the live endpoint's host) and that `pcSwitcher.pcs` is filled when the service starts (empty first → falls back to the old address label until it fills).
- The wording of my Indonesian translations (the three new keys, the three changed ones).
