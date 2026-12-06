# Final batch review: MP6b `4421565` + MP6c `45e2a4d` (+ MP7 docs)

Reviewer: fresh context, read-only. Scope `git diff 0a52199 45e2a4d`. I read the code from a `git archive 45e2a4d` copy
(`~/.hermes/profiles/pm/cache/scratch/final-review/src`). `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.
Unless a line is marked otherwise, cites are at `45e2a4d`.

**One Gradle run** in that copy (`final-review/run.sh`, log `final-review/run.log`). It covered 10 classes: FinalReviewProbeTest
(new, 3), PcSwitcherTest (+1 probe), PairMatcherTest, Mp6bPairTest, Mp6bUiSourceTest, Mp6cSweepTest, PcSettingsUiTest,
PcStringsTest, SwitchSheetTest and PcChipTest. Result: **135 tests, 0 failures, 0 errors**, BUILD SUCCESSFUL. Each probe asserts
what the code does today, so a green probe confirms the behaviour described.

## Verdict

**APPROVE.** There is no BLOCKER and no MAJOR:
- I found no path where the wrong PC's data is touched, a draft is lost, or the app shows a false statement.
- MP6 review MINOR 1-8 are all closed.

Four MINORs remain:
- three are in `docs/multi-pc/qa-checklist.md`: one step is stale, one step cannot be done as written, and the P21-P23 steps are missing;
- one is in the P22 dialog: the title still asks "Replace X?" when no Replace is offered.

I recommend fixing all four before the user runs device QA. They are small: the docs plus 2 strings. The NITs can be deferred.

## Findings

### Real BLOCKER / MAJOR (wrong PC's data, lost drafts, false text to the user)

None.

### Fix before device QA (MINOR)

| # | Sev | Where | Evidence | Fix |
|---|---|---|---|---|
| 1 | MINOR | `docs/multi-pc/qa-checklist.md:75` | It says sheet focus on open and focus return to the chip "are NOT built (MP6 report)". MP6b item 8 built them: `A/ui/pcs/SwitchSheet.kt:79-85` (`activeFocus.requestFocus()` after one frame) and `A/ui/pcs/PcChip.kt:60-68,89-92` (`returnFocus` on every dismiss). MP7 wrote this line while MP6b was still running (`MP7/build-report.md:43`). | "Built, not verified: focus should start on the active row and return to the chip after the sheet closes; note where it lands." |
| 2 | MINOR | `qa-checklist.md:65` (step 19) | "re-add the same two PCs under 'Add as a separate PC'" cannot add rows. The same pin is the same PC (`A/data/PairMatch.kt:46-47`, Q153), so the pairing re-pairs that row silently, and the Replace / Add-separately dialog appears only for the same name with a **new** certificate. | Each extra row needs a new certificate (as in step 17), or "check only that the rule exists". |
| 3 | MINOR | `qa-checklist.md` (whole) | The brief asks for P18-P23. Missing steps: **P21** (Settings › Pair again on little-boy, pair at cachyos-asus-1's address/QR → "This is cachyos-asus-1, not little-boy", both rows intact); **P22** (two rows with the same server name, a third new certificate with that name → no Replace button, the "Several PCs are called …" line, Add as a separate PC works); **P23** (the last-PC Unpair dialog has no "other PCs stay paired" but has the log-cleared line; a progress line and a disabled Unpair before the next PC shows; Stocks offline says "Offline since" once, on the chip only); **P18** (the unreadable banner title cannot be produced on a device: say so). | Add these 4 steps (wording above). |
| 4 | MINOR | `A/ui/pair/PairScreen.kt:129,135,143` | With namesakes (P22) the Replace button is hidden. But the title is still `pc_replace_title` "Replace desk?" / "Ganti desk?", and the mono block still says "On this phone 0404 0404", which is the pin of the first (most recently used) namesake only. So the dialog asks a question it offers no answer for, and it singles out one of several rows. Nothing wrong is stored: `onReplace` is a no-op (`A/ui/pair/PairViewModel.kt:363-366`). | When `offer.several`: a title such as "Several PCs are called %1$s" (new key, EN + ID), and drop the "On this phone" row (keep "This PC"). P22 did not specify the title. |

### Deferrable (NIT)

| # | Where | Evidence | Fix |
|---|---|---|---|
| 5 | `A/ui/pair/PairViewModel.kt:299` | P21 asks `matcher.match(pin, null)`, which returns the most recently used row with that pin. **Probe 1**: with A and B sharing a pin (copied state dir, MP5 NIT 4 assumption), a re-pair of A answered by A is refused as "This is B, not A". Nothing is written, so it is safe. | Skip the refusal when `replacing`'s own stored pin equals the answer. |
| 6 | `A/data/PairMatch.kt:49` vs `A/ui/pcs/PcModel.kt` `PcLabels.of` (`groupBy { it.name.lowercase() }`) | The P22 count compares server names exactly. **Probe 2**: with "Desk" and "desk" stored, the result is `several=false` and Replace is offered for the exact match, while the list shows the two as namesakes (with a suffix). Host names are case-insensitive. | Count namesakes with `equals(ignoreCase = true)`. |
| 7 | `A/ui/AristotleApp.kt:494` | Settings › Pair again on another row drops `switchAndPairAgain`'s result. On Unavailable or Missing nothing happens and nothing is said. The sheet shows `pc_switch_unavailable` / `pc_switch_missing` for the same results. Unreadable is fine: B is forgotten with the P18 banner (**probe 4**). | Show the same message as the sheet. |
| 8 | `A/data/PcSwitcher.kt:176-178` | If `switchTo` throws, `repairAfterSwitch` stays set, and a later plain switch to that PC would open its re-pair form unasked. Only reachable through a storage exception, which already crashes the launch (`AristotleApp.kt:494`, composition scope). The value is in memory only. | Clear it in a `try/finally`. |
| 9 | `docs/design.md:197,232-235,284` | §5 matches the code for P17 (`:171`), P19 (`:285`) and P23 (`:183-184,203-204,224-229`). But §5 never got P18 (the banner title per reason, `pc_banner_title_unreadable`) or P22 (the Replace dialog's namesake variant). The name rule still says "else the address"; the code uses the host, with the port only when it is not 8760 (`A/data/PcNames.kt:101-108`). | Three short §5 edits. |
| 10 | `CHANGELOG.md` `[Unreleased]` | "…or its pairing can no longer be read, Aristotle moves to another PC": a non-active PC found unreadable at switch time leaves you where you are (`PcSwitcher.kt:246-252`, probe 4). "Replace <name>? You can replace it": not offered with namesakes (P22). Every other Phone bullet checks out (table below). | "…Aristotle stays on or moves to another PC…"; optionally add "(not when several PCs share the name)". |
| 11 | `qa-checklist.md:49`, `:40` | Step 12 quotes "Aristotle goes to little-boy"; the app says "Aristotle then switches to little-boy." (`pc_unpair_next`). Step 9 says that with the server stopped the notification reads "Reconnecting to <PC>…" or the Hermes-down line. Once the link is Offline it reads "Offline since …" with no name (`A/data/BackgroundRules.kt:57`). | Fix the wording. |
| 12 | `A/ui/pcs/PcModel.kt:199` | `UnpairRules.next` returns `Last` when `nextId` is non-null but has no label. Since MP6c that also drops "other PCs stay paired" and adds the log-cleared line. Both would be false, but it is reachable only if the Keystore picks an entry the list does not show (clear text that does not parse). This logic predates MP6c. | Name the next PC by id or host instead of `Last`. |
| 13 | `PairViewModel.kt:300` | After the P21 refusal the spent code stays in the field, so a retry answers "invalid code". `onReplaceCancelled` clears it (`:374`). | Clear `code` with `WrongPc`. |
| 14 | `SettingsPcs.kt:132`, `UnpairRules.next` | Left over from MINOR 1, and the sweep report says so: TalkBack reads the Settings scope line and the Unpair next-PC line with the cut name. | Accept. |
| 15 | `A/background/LinkService.kt:79` + `BackgroundRules.kt:55` | A nameless PC (old server) is now "Connected to 192.168.1.5 via Tailscale", using the display address host, while it is actually on its 100.x address. This is the same label the chip uses. | Accept. |

## Check 1: can anything get around P21 / P22?

- **Every explicit re-pair passes `replacing`**: Settings and Home (`RepairRoute`, `AristotleApp.kt:211-213`) and the Keystore page (`:196`, the pointer id). All of them hit the refusal at `PairViewModel.kt:297-301`. The matcher reads `credentials.pcs` (`AppContainer.kt:394`). That list comes from clear text, so other PCs are listed on the Keystore page too.
- **Rotation**: the ViewModel survives it. The `WrongPc` message, `replaceOffer` and `offered.several` live in the ViewModel. A stale Replace tap is a no-op (`:363-366`), and the button is not drawn (`PairScreen.kt:143`).
- **Stale single-namesake dialog**: if that namesake is removed while the dialog is open, Replace stores the pairing as a new PC (`CredentialStore.save` `adds`). No other PC is touched.
- **Banner Pair again → Add a PC** (`AristotleApp.kt:475-478`): `replacing` is null, so P21 does not apply. A stored PC's pin re-pairs that row (Q153, intended). The removed PC is no longer stored, so its row cannot be hit.
- **Gaps**: no bypass that touches the wrong PC. Only the shared-pin and case-only edges remain (#5, #6).

## Check 2: MINOR 3 fix (app-scope tail, `NonCancellable`, `recordName`)

- **Before the commit**: a Back sets `cancelled`, and `commitIf` refuses the commit. Because the store is now non-cancellable, the carry copy finishes instead of stopping half way. The copies sit under an id that is not stored and are swept at the next start, the same outcome MP5 accepted. A is intact.
- **After the commit**: the old PC's cleanup runs in `tail.async` (the app scope) and is awaited under `NonCancellable` (`A/data/PcRecords.kt:91-100`). `recordName` also runs under `NonCancellable` (`PairViewModel.kt:331-342`). The commit's own route change can no longer cut either. **No half state.**
- **UI thread**: `rest.await()` suspends and does not block. The disk work stays on `io`, and `clearHistory` switches to `io` itself (`ConnectionLog.kt:164`). `ServerVersions.clear` only updates memory. The app scope's `Main.immediate` only dispatches.
- **`recordName` deviation**: it is protected by `NonCancellable` instead of running in the app scope, which is equivalent for this cause. A process kill was never covered, and the dialer's first `/v1/me` records the name anyway (MP5 review).

## Check 3: `switchAndPairAgain`

- **Atomic with `followActive`**: `followActive` consumes the marker in the same step as the active change, guarded by `takeIf { it == now }` (`PcSwitcher.kt:325-326`). Both orders work:
  - the collector runs before `switchTo` returns: the request is set from the marker;
  - the collector runs after: the result is `Activated`, so the marker is kept.
- **Conflation or a third PC**: the guard makes a different PC clear the request. A revoke right after the switch is also harmless: the marker names a PC id that no longer exists.
- **Unavailable / Missing**: the marker is cleared and no request is made (existing test `PcSwitcherTest:562-578`).
- **Unreadable**: B is forgotten, a P18 banner names it, A stays active, and there is no request (**probe 4**, new test, green).
- **Gaps**: the exception path (#8) and the silent result (#7).

## Check 4: the ongoing notification's name after a switch

`noticeOf` looks the name up by the **active pc id**, never by the `active` flag (`LinkService.kt:79`). A stale or empty `pcSwitcher.pcs` therefore gives `null`, and `ConnectionNotice.of` falls back to `pcLabel` of the **same** credentials (`BackgroundRules.kt:53,64`):
- at service start;
- just after Add a PC or a re-pair (the new id is not listed yet).

`pcs` emits on every list, pointer or name change. Another PC's link state reads as "Reconnecting to <active PC>" (`forPc`). **No wrong-PC name is possible.** The worst case is the address for a moment.

## Check 5: MP6 review MINOR 1-8

| # | Status | Where |
|---|---|---|
| 1 Full name for TalkBack | closed (two lines are still read cut, #14) | `PcChip.kt:123-124` `spoken()`, used at `PcChip.kt:145`, `SwitchSheet.kt:152`, `SettingsPcs.kt:187-188,222-224`; banner `PcRemovedBanner.kt:44-46,65`; dialog `PcDialogs.kt:107-115`; `fullName` from `PcModel.kt:34` (`PcNameRules.clean`) |
| 2 Last-PC Unpair text | closed (M31 killed) | `PcModel.kt:214-217`, `PcDialogs.kt:115`, strings `pc_unpair_text_last` |
| 3 Sheet line cut at Large text | closed; §5 updated (P23) | `PcModel.kt:178` (3 lines), `SwitchSheet.kt:173`; measured in `Mp6cSweepTest` |
| 4 Unpair dialog scroll | closed (Rename too) | `PcDialogs.kt:65,114` |
| 5 "Offline since" twice in Stocks | closed; §5 updated | `StocksHome.kt:216-226` (Retry now + "Prices as of" only) |
| 6 One naming rule | closed (M32 killed) | `PcSwitcher.kt:78-96` `PcView.of/build` → `PcNames.label` (`PcNames.kt:101-108`); `PcModel.kt:34` only cuts; `AristotleApp.kt:172-175,465`; `LinkService.kt:79`. No other `.shown ?:` / `pcNames.of(` name rule is left in `main` (grep) |
| 7 Banner name cut | closed | `PcRemovedBanner.kt:45,62` |
| 8 Settings labels with the suffix | closed | `SettingsPcs.kt:187-188,222-224` |

The NITs (9, 10, 11, 12, 13, 14, 16) are also done as the sweep report says. Spot-checked:
- 12: `PcDialogs.kt:118` and the `?: pcId` fallback is gone;
- 13: `SettingsPcs.kt:90-96`, `PcDialogs.kt:139`;
- 14: `PcModel.kt:232`;
- 16: `RelativeTimes.kt:32`, `SwitchSheet.kt:217`.

## Check 6: docs

**CHANGELOG `[Unreleased]` Phone bullets.** Each claim checked against code or a report:
- **Several PCs, chip, Add a PC up to 8**: `MAX_PCS` (`data/StoredPc.kt:20`), `PcSwitcher.addPc` (`:197-201`).
- **Settings rename / pair again / unpair**: `SettingsPcs.kt:222-230`.
- **Per-PC data kept, same PC again keeps it**: MP3/MP5 reports, `PcRecords.replace`/`carry` (`:81-116`).
- **Name from the PC, own rename, short code**: `PcNames.label`, `PcLabels`.
- **Replace dialog**: `PairScreen.kt:126-150` (namesake caveat, #10).
- **Removal note**: `PcSwitcher.announce` (`:308-316`), `PcRemovedBanner` (wording caveat, #10).
- **Only the active PC notifies**: MP4/MP5 reports.
- **Notification names the PC**: `link_connected_tailscale` "Connected to %1$s via Tailscale" plus `LinkService.kt:79`.
- **Unpair one, next PC, revoke command**: `PcDialogs.kt`, `server/internal/app/app.go:23`.
- **Retry now in the offline notice; Home Pair again re-pairs**: `AristotleApp.kt:408-416` → `RepairRoute`.
- **Rollback**: spec §5 risks (not checkable in code).

**`qa-checklist.md`.**
- Correct: steps 1, 3-8, 10, 11, 13-18, 20-22 and 24-25 match the code as far as source can show.
- Step 15's notice is `pair_notice_revoked` ("…removed from the laptop. Pair it again."), which matches "Pair again" loosely.
- Problems: #1, #2, #3 and #11.

**design.md §5**: correct for P17, P19 and P23. P18, P22 and the name rule are missing (#9).

## Probes (scratch only, green)

| Id | Shows |
|---|---|
| 1 | Two rows sharing a pin: `match(pin, null)` = the most recently used row (#5) |
| 2 | "Desk" + "desk" stored, offer "desk": `SameName(dev_y, several=false)` (#6) |
| 3 | Name fallback: `https://192.168.1.61:8760` → `192.168.1.61`, `https://box:9000` → `box:9000`, `[fd7a::1]` kept, `""` → pc id |
| 4 | `switchAndPairAgain(B)` with B unreadable: `Unreadable`, no request, A active, banner B/Unreadable |

## Not verified here

- No device and no Compose runtime: sheet and chip focus, TalkBack output, the banner `onClick(label, action = null)` merge, dialog scrolling, the Stocks offline layout, Indonesian ICU relative times.
- No full `testDebugUnitTest` or lint run here; the PM gate logs say GREEN.
