# MP6 review: multi-PC screens (commit `0a52199`)

Reviewer: fresh context, read-only. Code read from a `git archive 0a52199` copy (scratch `mp6-review/src`). No Gradle run.
Checked against `docs/design.md` §5 (PC chip, Switch sheet, Settings › Connection & PCs, Unpair one PC, Replace dialog,
Rename PC, Ongoing notification, Banners, Error pages note), §6 `ic_computer`, spec Q149-Q164 and P10-P16. The antislop-ui checklist was applied too.
P17-P22 and the MP6b fix-brief items (150 ms re-pair delay, sheet focus, Unreadable banner text, `PcView.name` URL
fallback, Replace-dialog changes, MP5 minors) are **not** reported as findings.
`A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

## Verdict

**APPROVE with changes.** No BLOCKER, no MAJOR. The chip is on every Home state through one call site. All new keys exist in EN
and ID. Every data action goes through MP4/MP5. The P14 log line is correctly limited to the last PC. There are 8 MINOR and
9 NIT findings. The most relevant are three a11y and Large-text gaps: TalkBack reads the cut name, the sheet's state word
gets cut off, and the Unpair dialog has no scroll. There are also two copy issues and a name rule that now exists three times.

## Findings

| # | Sev | Where (`0a52199`) | Evidence | Fix |
|---|---|---|---|---|
| 1 | MINOR | `A/ui/pcs/PcModel.kt:40`, `PcChip.kt:118`, `SwitchSheet.kt:140` | §5 PC chip: "Long names are read in full." But `PcEntry.name` is already `PcNameRules.display(...)`, i.e. cut to 32 characters plus "…". The chip, the sheet rows and the Settings labels build their TalkBack text from that cut name. So a 40-character name is read as "…first 32…, ellipsis". | Keep the cleaned, uncut name on `PcEntry` (e.g. `fullName`). Use it in `pc_switch_description`, `pc_row_spoken`, `pc_actions_show`, `pc_*_for`. Show the cut name only on screen. |
| 2 | MINOR | `res/values/strings.xml:1592`, `values-in:1560`; `PcDialogs.kt:92` | `pc_unpair_text` always says "Your other PCs stay paired." That is also shown when unpairing the **last** PC (`UnpairNext.Last`), where there are no other PCs. The same dialog then says "Aristotle then opens the pair screen.", so the text contradicts itself. | Split it: drop the sentence for `Last` (a `pc_unpair_text_last` variant, or move the sentence into `pc_unpair_next` / `pc_unpair_stays`). EN + ID. |
| 3 | MINOR | `A/ui/pcs/SwitchSheet.kt:157-163` | Sheet row line is 1 line + ellipsis (as §5 says). I measured it (PIL + bundled Atkinson Next, 393 dp, text column 309 dp). The active row "100.74.61.96 · via Tailscale · connected" is 341 dp at Large × 1.3 and 311 dp at Default × 1.3, so the **state word gets cut**. ID "100.74.61.96 · lewat Tailscale · tersambung" is 342 dp at Default × 1.3. ID inactive "… · terakhir dipakai 2 jam yang lalu" is 360 dp at Default × 1.3, so "last used" is lost. The build report says this was not measured (PM-confirm 11). | Allow `maxLines = 2` for the line (row min stays 64 dp; it grows), or put the state word first. PM to confirm, because §5 says 1 line. |
| 4 | MINOR | `A/ui/pcs/PcDialogs.kt:90-107` | Unpair dialog `text` is a plain `Column`. M3 `AlertDialog` gives `text` a `weight(1f, fill = false)` box with no scroll, so overflow is clipped. MP6 made the content longer: per-PC text, mono command, next-PC line, log line. My rough estimate: at Large × 1.3 on a ~490 dp tall landscape window it is ~550 dp of content in ~440 dp. The cut part is the bottom, i.e. the Q164 next-PC line. | `Column(Modifier.verticalScroll(rememberScrollState()))`. Same for `RenamePcDialog` for safety. Check on device (QA 9). |
| 5 | MINOR | `A/ui/pcs/PcChip.kt:163` + `A/ui/stocks/StocksHome.kt:216-227` | Stocks mode, offline: the chip status says "Offline since 09:12" (polite live region). Right below, `MarketStatusLine` says "Offline since 09:12" + Retry now (another polite live region). So the same text is shown twice and TalkBack announces it twice. Before MP6, `showPcLine = !stocksShown` avoided this; MP6 removed that guard. | Drop "Offline since" from `MarketStatusLine` (keep Retry now + prices-as-of), or turn off the chip's live region in Stocks mode. PM to confirm which. |
| 6 | MINOR | `A/ui/pcs/PcModel.kt:35-49` vs `A/data/PcSwitcher.kt:224,295,300` and `A/data/BackgroundRules.kt:53` | Three different rules name a PC. The UI builds its own `PcEntry` from `credentials.pcs` + `pcNames.all` + `pointer` (user > server > **host** > pcId, cut at 32) instead of reading `pcSwitcher.pcs`. The banner uses `PcNames.label` (user > server > base URL), and the notification uses `name ?: host`. MP6b item 7 fixes the data-layer fallback, but `PcEntries.build` would stay a separate copy (brief check 5: name precedence is a business rule). | After MP6b item 7, build `PcEntry.name` from the data layer's label (`PcView.name` or one shared `PcNames.label`) and apply only the display cut in the UI. |
| 7 | MINOR | `A/ui/pcs/PcRemovedBanner.kt:42,56` | The banner shows `removed.name` raw (from `PcSwitcher.announce`). It is not passed through `PcNameRules.display`, so §5's "cap at 32, then …" does not apply. A 64-character server name prints in full in the title and in "Pair again with …". | `PcNameRules.display(removed.name)` (or fixed together with #6). |
| 8 | MINOR | `A/ui/settings/SettingsPcs.kt:181,209-211`; `PcRemovedBanner.kt:42` | The labels "Show actions for X", "Rename X", "Pair again with X" and "Unpair X" use `label.name` without the suffix. With two PCs both called "box", both rows read "Unpair box" to TalkBack, but §5 makes the suffix part of what TalkBack reads ("little-boy, fingerprint 4F2A"). | Use the spoken form (`pc_fingerprint_spoken` when `suffix != null`), the same as the chip and sheet. |
| 9 | NIT | `A/ui/pcs/PcRemovedBanner.kt:61-65` | §5 asks for `onClickLabel` "Pair again with <name>". The code sets `contentDescription` instead, which replaces the visible "Pair again" label. It still works, and the visible label is at the start of the description. | `Modifier.semantics { onClick(label = pairAgain) { onPairAgain(); true } }`, or accept it as is. |
| 10 | NIT | `res/values-in/strings.xml:1530` | ID `pc_state_connecting` = "menyambung", but the visible chip text is `pair_connecting` "Menghubungkan…". TalkBack and the screen use different verbs. | "menghubungkan". |
| 11 | NIT | `res/values-in/strings.xml:184,218` | Two "pasang" words are left on screens MP6 touches: `settings_fingerprint_body` ("saat memasangkan", the fingerprint block right under the PC list) and `repair_note` ("Pasangan … pasangan lama"). P10 named only three keys, but its reason is "one word for one action". | PM: extend P10 to these two, using the "sandingkan" stem. |
| 12 | NIT | `A/ui/settings/SettingsPcs.kt:150` | `deviceId = plan.entry.deviceId ?: plan.entry.pcId`: if the device id is missing, the dialog would show a **wrong** `devices revoke <pcId>` command. `PcSettingsUiTest:152` locks that fallback in. | Hide the command block when `deviceId == null`. |
| 13 | NIT | `A/ui/settings/SettingsPcs.kt:90,105-111` | `UnpairPlan` is held in `remember` (not saveable), so a rotation drops the open confirm. Also nothing visible happens between tapping Unpair and the dialog while `nextAfterRemoving` opens the Keystore. | Keep the planned pcId in `rememberSaveable` and recompute; optionally disable the button while it runs. |
| 14 | NIT | `A/ui/pcs/PcDialogs.kt:50-51,59` | The rename counter and limit count UTF-16 units (`text.length`), but `PcNameRules.display` counts code points. A name with emoji shows "2/32" per emoji. | Count code points in both places. |
| 15 | NIT | `A/ui/AristotleApp.kt:469-500` | `HomePcs` / `SettingsPcs` and their anonymous action objects are created again on every `PairedPages` recomposition (unstable params). As a result, `SessionsContentView` recomposes and `remember(actions) { PcPicker }` rebuilds each time. | `remember` the action objects; keep `HomePcs` stable. |
| 16 | NIT | `A/ui/pcs/SwitchSheet.kt:205` | `DateUtils.getRelativeTimeSpanString` gives "in 2 minutes" for a `lastUsed` in the future (clock change). Below Android 13 it formats in the system locale, not the app language. The existing Settings address line has the same pattern. | Clamp `used` to `now`. QA 12 checks the locale. |
| 17 | NIT | `src/test/.../SwitchSheetTest.kt:105-106`, most of `PcSettingsUiTest` | `assertTrue(8 * 64 + 56 + 48 > 490)` checks constants only. Most UI tests are source-text matches (they break on reformatting and do not prove runtime behaviour). This is accepted given that no Compose harness exists, but it is not evidence of layout. | No action; the device QA below covers it. |

Fixed in MP6 and checked: the old `PcLine` and `SettingsSheet.Unpair` are gone. The Replace dialog now has `ButtonShape` on Cancel
and an `extraLarge` shape (`ui/pair/PairScreen.kt:145-148`). The thin accessor `StoredPcInfo.deviceId` is read-only (`data/StoredPc.kt:15`, `CredentialCodec.kt:120`).

## §5 requirement table

met / not met / deviates / excluded (being fixed by MP6b).

| Element | Requirement | Status | Where |
|---|---|---|---|
| PC chip | Under `HomeModeSwitch` on every Home page (Chats, Stocks, offline, error pages); hidden only while searching | met | `ui/sessions/SessionsScreen.kt:259-265` (HomeHead is drawn before the Stocks/Chats branch, `SearchHead` replaces it), `:369` |
| | One shared composable | met | `HomePcChip` has a single call site (`SessionsScreen.kt:369`); `PcChipTest:142` |
| | Head 12+36+32+4 = 84 dp | deviates (P17: 100 dp) | `PcChip.kt:100-105` |
| | `FlowRow(center, spacedBy 8)`, status `bodySmall onSurfaceVariant` 1 line ellipsis | met | `PcChip.kt:121-125,157-164` |
| | `Surface(onClick, small, Transparent, 1 dp outline, onSurface)` | met | `PcChip.kt:126-131` |
| | Row `height(32)`, padding 10/6, gap 6; icon 18; name `labelLarge` 1 line ellipsis `weight(1f,false)`; caret 18 | met (`heightIn(min=32)` so it can grow at Large text) | `PcChip.kt:138-155` |
| | Icons `onSurfaceVariant`, no red, `ic_cloud_off` offline | met | `PcChip.kt:143,154`, `PcModel.kt:143` |
| | Touch 48 dp from `minimumInteractiveComponentSize` | met (Surface(onClick), theme 48) | `PcChip.kt:126`, `ui/theme/Theme.kt:49` |
| | Status: `via Tailscale/Wi-Fi` (no address), `Offline since` polite, `Connecting…` (`pair_connecting`), else bare address | met | `PcChip.kt:80-86,163`, `PcModel.kt:135-140` |
| | Retry now: trailing `TextButton` in `OfflineNotice` (`onRetry`) | met | `ui/sessions/OfflineBanner.kt` (Row + `TextButton(onClick = onRetry, shape = ButtonShape)`), `SessionsScreen.kt:298` |
| | Connecting: new name in chip, `sessions_connecting` + 14 dp spinner + 4 dp tertiary line, old rows hidden, profile mark 38 %, FAB hidden | met | `SessionsScreen.kt:335-346`, `ConnectingBody` (~:490-513), `:374` (avatar `enabled`), `:309` |
| | Error pages: layout unchanged, head stays, no extra action | met | `SessionsScreen.kt:303` (page inside the body box, head above) |
| | Large text: status wraps, name ellipsizes only when the chip alone is too wide | met (FlowRow + weight). The width model checks out (see check 2). | `PcChip.kt:121-150` |
| | Always shown, one PC too | met | `HomePcChip` has no condition; falls back to the host when there is no active entry (`PcChip.kt:56`) |
| | Home mode per PC | met (pre-existing) | `ui/AristotleApp.kt:362-364` |
| | A11y: one node, `Role.Button`, `pc_switch_description`, `onClickLabel`, `clearAndSetSemantics`, icons null | met | `PcChip.kt:118-136,143,154` |
| | Long names read in full | **not met** (#1) | `PcModel.kt:40` |
| | Name rules: strip Cc/Cf, cap 32 + "…", suffix 4 / 8 hex, TalkBack "…, fingerprint 4F2A" | met for chip/sheet/list; banner not capped (#7); Settings labels miss the suffix (#8) | `PcModel.kt:57-109`, `PcChip.kt:118,151-153` |
| Switch sheet | `ModalBottomSheet` extraLarge top (M3 default), `surfaceContainerLow`, default handle | met | `SwitchSheet.kt:75-79` |
| | Title `headlineSmall`, heading | met | `SwitchSheet.kt:81-85` |
| | `selectableGroup`, radio, name `titleMedium` / line `bodyMedium` 1 line, row ≥ 64 dp, `medium`, active `surfaceContainerHighest`, `Role.RadioButton` | met (the radio is 24 dp drawn; the 64 dp row is the target, not a "48 dp radio") | `SwitchSheet.kt:94-165` |
| | Active line `addr · via … · connected` / `Offline since`; others `addr · last used …`, never live state | met (line cut at Large text, #3) | `PcChip.kt:88-98`, `SwitchSheet.kt:200-207` |
| | Tap another = switch + close, no confirm; active row just closes | met (the close waits for `switchTo`'s answer; Unavailable/Missing keep the sheet open per P20) | `PcModel.kt:153-164`, `SwitchSheet.kt:109-119` |
| | Divider `outlineVariant`, Add a PC 56 dp, add icon, `titleMedium`; disabled "Up to 8 PCs" at 8; scrolls | met | `SwitchSheet.kt:123-132,169-198,80` |
| | TalkBack: "1 of 3" | met | `SwitchSheet.kt:98,149` |
| | Focus opens on active row / returns to chip | excluded (MP6b item 8) | — |
| | "Connecting to …" polite, read once | met | `ConnectingBody` live region |
| Settings › Connection & PCs | `LargeTopAppBar`, "PCs" `SubHeader`, `RowGroup`, name `titleMedium`, line `bodyMedium onSurfaceVariant` | met | `ui/settings/SettingsPcs.kt:92-115,194-200` |
| | Active tag `labelMedium` `secondaryContainer`, `extraSmall`; active row expanded | met | `SettingsPcs.kt:88,197,227-236` |
| | Tap expands; chevron `expand_more` ↔ `arrow_drop_up`; `stateDescription`; `onClickLabel` "Show actions for <name>" | met (label misses the suffix, #8) | `SettingsPcs.kt:181-205` |
| | Rename / Pair again / Unpair `TextButton`s, Unpair `error`, each names its PC; no Switch | met | `SettingsPcs.kt:207-221` |
| | Tonal Add a PC, `pc_settings_scope` `bodySmall`, existing sections unchanged for the active PC | met (Settings cap rule = PM-confirm 8) | `SettingsPcs.kt:116-136`, `SettingsConnection.kt:62-90` |
| Unpair one PC | `AlertDialog`, title/text name the PC, "other PCs stay paired", "PC knows this phone until revoked" | met; the text is wrong for the last PC (#2) | `PcDialogs.kt:86-92` |
| | Revoke command in `SelectionContainer`, mono 13/18, `surfaceContainerHighest` | met | `PcDialogs.kt:94-103` (`codeInline` 13/18) |
| | Next-PC line, computed before the dialog shows; last PC → `pc_unpair_last` | met (+ `Stays`, P20) | `SettingsPcs.kt:105-111`, `PcModel.kt:188-191`, `PcDialogs.kt:105,121-126` |
| | Log line only for the last PC (P14) | met | `PcModel.kt:196`, `PcDialogs.kt:106` |
| | Confirm `OutlinedButton` error, Cancel text, no auto-focus | met | `PcDialogs.kt:109-116` |
| Replace dialog | Title/text, mono block, Replace filled / Add tonal / Cancel text | met at this commit (P22 changes it in MP6b) | `ui/pair/PairScreen.kt:140-149` |
| Rename PC | `OutlinedTextField`, label "Name", 32 max, "6/32", TalkBack "6 of 32" | met (counter counts UTF-16, #14) | `PcDialogs.kt:57-72` |
| | Hint "The PC calls itself X. Empty uses that name."; Save disabled while unchanged; stored as user rename, server never overwrites | met | `PcDialogs.kt:49,48,74`; `AristotleApp.kt` `rename` → `pcNames.rename` |
| Ongoing notification | Names the PC (Connected / Reconnecting / Hermes down), EN + ID | met (pre-existing, not changed by MP6) | `background/LinkService.kt:72-79`, `data/BackgroundRules.kt:51-61`, `background/Notifier.kt:209-218` |
| Banner "PC removed this phone" | `Surface medium surfaceContainerHighest` under head above status card; `ic_error` 20 dp error | met | `PcRemovedBanner.kt:43-53`, `SessionsScreen.kt:262-264` |
| | Title `titleSmall onSurface`, body `bodyMedium onSurfaceVariant` naming the current PC | met | `PcRemovedBanner.kt:56-59`, `SessionsScreen.kt` `nowOn = pcs.activeLabel` |
| | Pair again `TextButton` (`onClickLabel`), 48 dp Dismiss | met; label via `contentDescription` (#9); Pair again → Add a PC (P19) | `PcRemovedBanner.kt:61-69` |
| | Polite, read once; stays until dismissed; one at a time (replaces) | met (replacement is in the data layer, `PcSwitcher.kt:264-272`) | `PcRemovedBanner.kt:55` |
| | Unreadable text / own Unpair no banner | excluded (P18, MP6b item 6); MP6 already filters `Unpaired`/`PairAgain` | `PcRemovedBanner.kt:79` |
| Error pages note | Home head with the chip stays on list error pages | met | `SessionsScreen.kt:259-265,303` |
| §6 icon | `ic_computer.xml` = `desktop_windows` w400 24 dp, tinted | met (path matches the Material Symbols outline; the `translateY=960` convention is the same as 14 other icons) | `res/drawable/ic_computer.xml` |

## Check 2: are the measured widths the screen's?

- **Chip width (`PcChipTest:216-238`)**: the model matches the real layout:
  - It uses `aristotleTypography(appScale).labelLarge` (W600 → the semibold file) and the theme applies the app text size the same way (`Theme.kt:42-43`, `Type.kt:94-112`). No density override is involved.
  - The chrome is 10+18+6 | name | 6+18+6.
  - The head padding is 16/8, and the profile button is 8 + 12 + name (≤ 120 dp, `ProfileAvatar.kt:94`) + 8 + 40 + 4.
  - The font scale goes through Compose's `Density(…, fontScale)`, the non-linear path, as on the device.
  - My independent PIL measurement (with kerning): 148 / 204 dp vs the report's 150 / 207 dp. AWT has no kerning, so the test slightly overestimates, which is the safe direction.
  - The duplicate suffix (`· 4F2A`, ~45 dp at Large) is not measured. The Row measures the suffix before the weighted name, so the name ellipsizes and the suffix stays. That is correct.
- **Head height (`PcChipTest:240-251`)**: it holds for the modelled case (landscape, so the status does not wrap: 12 + ~41 + 48 + 4 ≈ 105 dp). It covers head + bar + **one offline notice** only. It does not model the online case, where MP6 newly shows the chip next to `PcStatusCard` + `PlanLimitsRow` (before MP6, `showPcLine` hid the PC line there). So "≥ 200 dp left for the list" is unproven for the online landscape case → QA 3.
- **Line height ≤ 32 dp**: true at 1.3. The chip grows (heightIn) at higher phone scales, so there is no clipping.
- **Sheet rows**: not measured by the build. Measured here: the state word / last-used part gets cut (#3).
- **Unpair dialog**: not measured. It has no scroll (#4).

## Check 3: TalkBack, touch targets, Large text

- Labels: chip ✔ (cut name #1). Sheet rows ✔, "1 of N" ✔. Add row ✔ (disabled state comes from `clickable(enabled)`).
  Settings rows ✔ (suffix #8). Banner ✔ (#9). Rename counter: `contentDescription` inside `supportingText`, so how TalkBack reads it needs the device (QA 8).
- Touch targets: chip 48 (theme); sheet rows ≥ 64; Add 56; Settings rows 56; all buttons 48 from the theme; banner close `IconButton` 48. None are stretched visibly.
- Large text at 393 dp: chip ✔ (measured). Settings lines wrap ✔. Banner wraps ✔. Sheet lines get cut (#3). Unpair dialog at ~490 dp tall: risk (#4).

## Check 4: strings

42 new EN keys, all present in ID with matching placeholders, all used (script over the commit's diff). P10: `settings_repair`, `repair_title`,
`update_failed_certificate` → "Sandingkan lagi" ✔. No hardcoded user text in the new composables (only the separators "·" and the fallback "—").
Copy issues: #2, #10, #11.

## Check 5: business rules stay in MP4/MP5

- Switch → `pcSwitcher.switchTo` (NonCancellable) ✔.
- Remove → `container.unpair` → `PcSwitcher.remove` ✔.
- Next PC → `nextAfterRemoving` ✔. The UI only picks between the Switches and Stays wording from `entry.active`.
- Rename → `pcNames.rename` ✔.
- Add / cap → `addPc()` ✔. The disabled state recounts `credentials.pcs` (`PcModel.kt:168`), which is the same source `addPc` counts. If MP6b item 4 moves the cap to counting `pc.` keys, expose a data-layer flag instead.
- **Name precedence is reimplemented in the UI** (#6).
- Which removal reasons get a banner is decided in the UI (`PcRemovedRules`). P18 / MP6b item 6 owns that, so it is not a finding here.

## Device QA (for the user's phone)

1. Home in every state: Chats online, Chats offline, Stocks online, Stocks offline, connecting after a switch, the 4503 and changed-certificate error pages, and searching (chip hidden). The chip must be present in each and look the same (outlined, no fill, caret).
2. Chip at 393 dp with app text Large × phone font 130 %: name not cut for "little-boy" / "cachyos-asus-1"; status wraps under the chip; no overlap with the profile button; 48 dp tap area (tap just above/below the outline).
3. Landscape (~490 dp tall) at Large text, **online with the status card and the limits row**: how much list is left, and nothing overlaps.
4. Stocks offline: "Offline since" appears twice and TalkBack announces it twice (#5).
5. Switch sheet: one tap switches and closes. A tap on the active row just closes. 8 PCs: it scrolls and Add is disabled with "Up to 8 PCs". At Large text, is "connected" / "last used …" visible (#3)? Is there any lag before the sheet closes while the Keystore opens?
6. Switch sheet TalkBack: row reads "name, line, selected, radio button, 1 of N". After a tap, "Connecting to …" is read once. Focus start/return (MP6b item 8).
7. Chip TalkBack: "Switch PC. Current: X, connected", double-tap opens the sheet. Try a > 32-character rename: is the full name read (#1)?
8. Rename dialog: counter "6/32" and TalkBack "6 of 32"; Save disabled while unchanged; empty → server name; the name shows in the chip, sheet and list right away.
9. Unpair dialog for (a) the active PC, (b) another PC, (c) the last PC: the next-PC line is right, and the log line appears only in (c). In landscape at Large text, are the bottom lines visible (#4)? Does "Your other PCs stay paired" show in (c) (#2)? Is the revoke command selectable and is it that PC's device id?
10. Revoke this phone on one PC while two are stored: banner under the head (Chats and Stocks); Pair again opens Add a PC; Dismiss works; a second removal replaces the banner; TalkBack reads it once.
11. Settings › Connection & PCs: the active row is expanded with the Active tag; a tap expands another row; TalkBack reads Expanded/Collapsed and "Show actions for X"; Pair again on a non-active row lands on that PC's re-pair form (after MP6b item 5).
12. Indonesian: all new strings, the "Sandingkan lagi" labels, and the "terakhir dipakai …" relative time in Indonesian (DateUtils locale).
13. `ic_computer` renders as a desktop monitor, tinted `onSurfaceVariant`, in light and dark themes.
14. Ongoing notification names the PC ("Connected to little-boy via Tailscale"), and the name changes after a switch and after a rename.

## Not verified here

No Gradle or test run (the PM gate log says GREEN). No Compose runtime: layout, sheet dismissal, dialogs and TalkBack were checked only from the source. Width figures are PIL estimates with an approximate 1.3 non-linear table (within ~2 % of the build's AWT numbers for the chip).
