# MP6 build report: multi-PC screens

Base HEAD `c41bb39`, working tree only (nothing committed). `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`. Server untouched.

## Result
- **Full `testDebugUnitTest`** (one run, at the end): BUILD SUCCESSFUL, 224 suites, **1805 tests, 0 failures, 0 errors, 0 skipped**. MP5 had 1749; MP6 adds 56 (4 new classes).
- **Own classes** (`ui.pcs.*`, 56 tests) green before the full run.
- **`lintDebug`**: 0 errors, 59 warnings, 1 hint. This equals MP5's count; none in a new or edited file or on a new string.
- **RED**: 14 mutants in a scratch copy (`~/.hermes/profiles/pm/cache/scratch/mp6/`, `mp6_mutate.py`, `red.log`). All 14 killed (table below). A first run did not compile because mutant M12 used an import that was not there; it was fixed and rerun.
- An earlier full run had 1 failure, `TouchTargetTest.theThemeKeepsMaterialsFortyEightDpMinimum` (only the theme may set `LocalMinimumInteractiveComponentSize`). My first chip override broke it; I removed the override (see PM to confirm 1).

## Built, per brief item
1. **PC chip** (`ui/pcs/PcChip.kt`, `HomePcChip`). Under `HomeModeSwitch` in `HomeHead`; the head is drawn on every Home state (Chats, Stocks, offline, style-B error pages) and replaced only by the search head. It is a `FlowRow` of the chip, then the status text. The chip is `Surface(onClick)`: small shape, transparent, 1 dp `outline` border, 32 dp, `ic_computer` (`ic_cloud_off` offline), name `labelLarge` (1 line, ellipsis, `weight(1f, fill = false)`), caret. Status: `via Tailscale` / `via Wi-Fi` (no address), `Offline since 09:12` (polite live region), `Connecting…` for `Idle`/`Connecting`, else the bare address. One semantic node: `Role.Button`, `pc_switch_description`, `onClickLabel` "Switch PC". Icons have no description. The old `PcLine` is gone. **"Retry now" moved into `OfflineNotice`** (`onRetry`, trailing `TextButton`). The connecting list area shows spinner, `sessions_connecting` with the PC's name (polite live region) and a 4 dp indeterminate `tertiary` line (static at 40 % with reduced motion), only while the link is `Idle`/`Connecting`/`Online`.
2. **Switch sheet** (`ui/pcs/SwitchSheet.kt`). `ModalBottomSheet` on `surfaceContainerLow`, title `headlineSmall` (heading), `selectableGroup` of `Role.RadioButton` rows (min 64 dp, `medium`, active on `surfaceContainerHighest`, `collectionInfo`/`collectionItemInfo` for "1 of 3"), divider, "Add a PC" row (56 dp; disabled with "Up to 8 PCs" at `MAX_PCS`). The active row line is `address · via … · connected` or `Offline since …`; other rows `address · last used …` (`DateUtils` relative). One tap calls `switchTo(tappedId)` through `PcPicker`. Active row: just closes. `Activated` and `Unreadable` close the sheet (the banner names an unreadable one). `Unavailable` and `Missing` keep it open with a polite line. A switch is wrapped in `NonCancellable`, so a dismissed sheet cannot cut an activation. Add a PC calls `container.addPc()`; `LimitReached` shows `pc_limit_reached`.
3. **Settings › Connection & PCs** (`ui/settings/SettingsPcs.kt`, `SettingsConnection.kt`). "PCs" header, a grouped row per PC (name `titleMedium`, line, "Active" tag on the active one, chevron expand/collapse with `stateDescription` and `onClickLabel`). The expanded row holds Rename, Pair again, Unpair (error colour); each button names its PC. Then a tonal "Add a PC" and the `pc_settings_scope` line. Below, unchanged and acting on the active PC: fingerprint, saved addresses, Find PC, History (MP3 `entries(pcId)`), Keep connected. The old "Pair again" / "Unpair this PC" rows and `SettingsSheet.Unpair` are removed; `SettingsActions.onRepair` / `onUnpair` are gone (the list's `PcListActions` replaces them).
4. **Unpair one PC** (`UnpairPcDialog`). Title and text name the PC; revoke command in a `SelectionContainer` block (that PC's `deviceId`); one line for what comes next, computed with `nextAfterRemoving` in a coroutine **before** the dialog shows. The debug-log line appears only when no PC is left (P14).
5. **Removal banner** (`PcRemovedBanner`). Under the head above the status card, Chats and Stocks both. A second removal replaces the first (it reads `PcSwitcher.removed`). Body names the active PC. Pair again + 48 dp dismiss (`removedShown`).
6. **Rename dialog** (`RenamePcDialog`). 32 max, "6/32" counter (TalkBack "6 of 32"), the PC's own name as the hint, Save disabled while unchanged, empty stores `null` (own name), stored with `pcNames.rename`. Duplicate display names get `· 4F2A` (8 hex if those still collide) in the chip, the sheet, the list and the Unpair next-PC line.
7. **Indonesian**: `settings_repair`, `repair_title` → "Sandingkan lagi"; `update_failed_certificate` → "…Sandingkan lagi, lalu perbarui." All new strings are EN + ID.
8. **A11y and sizes**: labels as above; touch targets come from the theme's 48 dp minimum. TalkBack order not verified (see below).
- **Replace dialog (MP5) checked against §5.** Two fixes: the Cancel `TextButton` had no `shape = ButtonShape` (§3), and the dialog had no explicit `extraLarge` shape. The rest matches (mono two-row block, Button / tonal / text).

## Thin data accessor added (the only non-UI change)
`StoredPcInfo.deviceId: String? = null` (last parameter, default null) and `CredentialCodec.peek` fills it. The Unpair confirm for a PC that is not active needs that PC's `devices revoke <id>`. Read only; no behaviour change.

## Files
- **New main**: `A/ui/pcs/{PcModel,PcChip,SwitchSheet,PcDialogs,PcRemovedBanner,HomePcs}.kt`, `A/ui/settings/SettingsPcs.kt`, `res/drawable/ic_computer.xml`.
- **Edited main**: `A/ui/AristotleApp.kt`, `A/ui/sessions/{SessionsScreen,OfflineBanner}.kt`, `A/ui/settings/{SettingsScreen,SettingsConnection,SettingsViewModel}.kt`, `A/ui/pair/PairScreen.kt`, `A/data/{StoredPc,CredentialCodec}.kt`, `res/values{,-in}/strings.xml`.
- **New tests** (`src/test/.../ui/pcs/`): `PcUi.kt` (helpers), `PcChipTest` (15), `SwitchSheetTest` (12), `PcSettingsUiTest` (22), `PcStringsTest` (7).

## Tests
The project has no Compose UI test harness (no `createComposeRule`, no Robolectric; `ErrorPageTest` and the others are pure-logic plus source checks). I followed that style and did **not** add one. Composable code is covered by the pure rules it uses (`PcModel.kt`) plus source assertions, so a composable's runtime behaviour is only compile-checked.
- **Chip**: name order (rename > server > host > pc id, never the base URL); control/bidi strip; 32 cut + "…" (and exactly 32 unchanged); suffix 4 / 8 hex / none; status and state per link state; icon swap; the chip's place in the head (before the Stocks branch, one `HomePcChip` call, no `PcLine`); Retry now in the offline notice only; shape and semantics source checks; chip is a `Surface(onClick)`, no touch override.
- **Layout at Large text** (the project's way: the real Atkinson Next font files through AWT, the real `aristotleTypography(appScale)` styles, a real `Density(2.75, fontScale)` with the non-linear 1.3 scale; Compose's `TextMeasurer` does not run on the JVM):
  - Label line height ≤ 32 dp for app 1.0 / 1.15 × font 1.0 / 1.3 (the chip also uses `heightIn`, so it can only grow).
  - At 393 dp, app Large × font 1.3, with a typical profile name: "little-boy" is 150 dp and "cachyos-asus-1" 207 dp, in a 230 dp column (no ellipsis). With the longest profile name (120 dp) the column is 177 dp and the name keeps 113 dp (assert ≥ 64 dp).
  - Head on a 490 dp tall window (head + 80 bottom bar + 48 notice): ≤ 130 dp, ≥ 200 dp left for the list.
- **Sheet**: `PcPicker` with a fake `switchTo` (tapped id passed; active row calls nothing; each `SwitchResult`), cap rule, source checks (radio, group, 64 dp, scroll, no fixed row height, polite answer, disabled while busy). For 8 rows the content exceeds 490 dp, so scrolling is required, and it is there.
- **Settings and dialogs**: row actions (Rename / Pair again / Unpair, no switch, PC-naming labels, Expanded/Collapsed, Active tag, order of blocks); Unpair next-PC naming (`Switches` / `Stays` / `Last`, suffix when names collide); the log line only for the last PC (rule, source guard, and no EN/ID unpair text mentions "debug"/"log"); rename limits (32, surrogate-safe, counter, unchanged = no save, empty/blank = server name, bidi stripped); banner shown only for Revoked/Unreadable and the latest removal wins; banner position (after the head, before the Stocks body and the status card); Replace dialog.
- **Strings**: all 43 new keys exist in both files with the same placeholders, are translated, and are used; the `sandingkan` stem; the 5 replaced keys are gone.

### RED evidence (mutants)
| Mutant | Killed by |
|---|---|
| M1 picker switches for the active row | `aTapOnTheActiveRowJustClosesAndSwitchesNothing` |
| M2 `Unavailable` closes the sheet | `anUnavailablePcKeepsTheSheetOpenWithALine`, `PcStringsTest.everyNewKeyIsUsed` |
| M3 log line shown with another PC | `theLastPcOpensThePairScreenAndIsTheOnlyCaseThatMentionsTheDebugLog` |
| M4 no duplicate suffix | `twoPcsWithTheSameName…`, `theSuffixGrowsToEight…`, `aPcWithoutAStoredPin…` |
| M5 rename not limited | `theRenameFieldIsLimitedTo32CharactersWithACounter` |
| M6 every removal is news | `onlyARevokeOrAnUnreadablePairingIsNews…` |
| M7 name cap 40 | `controlAndBidiCharactersAreStripped…` |
| M8 chip missing from head | `theChipIsInTheHeadWhichEveryHomePageDraws…` |
| M9 ID "Pasangkan lagi" back | `theIndonesianPairAgainStringsUseTheSandingkanStem` |
| M10 no Retry now in notice | `retryNowMovedFromTheHeadIntoTheOfflineNotice` |
| M11 a Switch action in Settings | `eachPcRowOffersRenamePairAgainAndUnpairAndNoSwitch` |
| M12 chip height stretched to 48 dp | `theChipIsAThirtyTwoDpSurface…` |
| M13 Unpair always says "switches" | `anotherPcsUnpairSaysTheActivePcStays…`, `theNextPcIsNamedLikeItsRow…` |
| M14 Save allowed when unchanged | `saveNeedsAChange…`, `anEmptyFieldOnAPcWithNoNameYetIsNotAChange` |

## Strings
- **Added (EN / ID)**: `pc_switch_title`, `pc_switch_description`, `pc_state_{connected,offline,connecting}`, `pc_status_via_{tailscale,wifi}`, `pc_fingerprint_spoken`, `pc_row_{active,used,never,spoken}`, `pc_switch_add`, `pc_max`, `pc_switch_{unavailable,missing}`, `settings_pcs_header`, `pc_tag_active`, `pc_actions_show`, `pc_state_{expanded,collapsed}`, `pc_rename`, `pc_{rename,pair_again,unpair}_for`, `pc_settings_scope`, `pc_rename_{title,field,hint,hint_address,counter,counter_description,save}`, `pc_unpair_{title,text,next,stays,last,log_cleared}`, `pc_banner_{title,body,dismiss}`.
- **Renamed (ID value)**: `settings_repair`, `repair_title`, `update_failed_certificate` → "sandingkan" stem. Keys unchanged.
- **Removed (both files)**: `settings_repair_body`, `settings_unpair`, `settings_unpair_body`, `settings_unpair_title`, `settings_unpair_text`. `settings_unpair_confirm` is reused as the "Unpair" button label and `settings_repair` as the "Pair again" button label.
- **Left as is**: `repair_note` (ID) still says "Pasangan saat ini… pasangan lama". P10 named three keys only.

## PM to confirm
1. **Head height 100 dp, not §5's 84.** §5 draws the chip 32 dp and counts 12 + 36 + 32 + 4 = 84, but also demands the 48 dp touch area from `minimumInteractiveComponentSize`, which makes the layout 48 dp (and `TouchTargetTest` bans any other override). I took the §4 / Q67 rule: head = 100 dp. Getting 84 needs a touch-slop trick (not verifiable here).
2. The chip also shows the `· 4F2A` suffix (§5 names it for the sheet / list / TalkBack).
3. Chip status `via Tailscale` has no address (§5), so new strings `pc_status_via_*`; the sheet's active row keeps the address.
4. New copy §5 does not give: `pc_switch_unavailable`, `pc_switch_missing` (sheet lines for those results); `pc_unpair_stays` ("Aristotle stays on X", used when the PC being unpaired is not the active one, where "switches to" would be false); `pc_unpair_log_cleared` (last PC only); `pc_rename_hint_address` (PC with no server name yet); `pc_row_never` ("not used yet").
5. **Unreadable switch** closes the sheet and Home shows "X removed this phone" (MP5's `Unreadable` reason uses Q157 wording). That wording is not quite true for a pairing that cannot be read.
6. **Banner reasons**: shown only for `Revoked` and `Unreadable`; the user's own `Unpaired` and the Keystore page's `PairAgain` are cleared silently (no "removed this phone" after the user did it).
7. **Banner "Pair again"** opens the Add a PC form (`container.addPc()`) and dismisses the banner. §5 says it "keeps its settings", but MP4 forgets the removed PC's data, so there is nothing to re-pair in place.
8. Settings: one row expanded at a time (the active one at start); **Add a PC** disabled with "Up to 8 PCs" at the cap, as the sheet does (§5 gives the Settings cap no rule); the active row's line is the existing link status ("Connected to host:port via …"), the others "address · last used …".
9. **Pair again on a non-active row** switches first, so you land on that PC's Home; the re-pair form opens there (Back returns to Home), after a 150 ms settle (`REPAIR_AFTER_SWITCH_MS`). Reason: `PcSwitcher.followActive` clears a pending re-pair request on every active change, so asking immediately can be lost. A cleaner fix is in MP4's `PcSwitcher` (not touched); the delay is a UI workaround.
10. Rename dialog prefill is the user's rename, else the PC's own name; Save is "disabled while unchanged" on that basis.
11. Sheet rows are 1 + 1 lines with ellipsis (§5). At Large text the "last used" part may be cut. Not measured (only chips were); allow two lines above scale 1.15 if wanted.

## Mismatches to report (not fixed; data layer or `docs/design.md`)
- `PcView.name` (MP4) falls back to `displayAddress`, which is the base URL (`https://192.168.1.5:8760`). The UI builds its own names (`PcEntries.build`), but `PcSwitcher.announce` also uses that label, so the **removal banner for a PC with no name would show the URL**. Fix belongs in MP4 (`PcNames.label` callers).
- §5 chip: 84 dp vs 100 dp (item 1).
- §5 Switch sheet "focus opens on the active row; closing returns focus to the chip" is **not built** (no `FocusRequester`); it needs a device to get right.

## NOT verified
- On-device look of the chip, sheet, Settings list, banner and the 100 dp head; the 393 dp and landscape layouts as actually laid out (only AWT font measurements and source checks; no Compose layout ran).
- TalkBack: focus order, the sheet's initial and return focus, "1 of 3" reading, the live regions' read-once behaviour.
- A real switch on the phone, Keystore `Unavailable`/`Unreadable` paths, the Pair again after-switch ordering (item 9), and the `Surface(onClick)` touch area at 48 dp.
- That `ic_computer.xml` (desktop_windows path written from memory of the Material Symbols outline) draws as intended.
- The relative "last used" text (`DateUtils`, Android only) and its Indonesian output.
- No Compose UI harness exists, so composable runtime behaviour (sheet closing after a tap, dialogs, expansion) is compile-checked and source-checked only.
