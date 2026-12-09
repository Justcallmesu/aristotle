# RD4 build report — Home restyle (v3, option B) + Home approval read

Base `4dc778d`. No commits. Snapshots of every edited file are in `pre/`; `RD4.diff` is pre/ vs tree (my files only, new files against /dev/null).

## Result
- Home Chats mode = head (`displaySmall` mode name, filled search `SquareIconButton`, avatar) + three `Block`s (PC block with New chat → Live now → History) + `FloatingBar` (Chats / Stocks modes, Scheduled / More actions).
- Stocks mode: bar with Stocks active, head `displaySmall` "Stocks" + the v2 PC chip line, content unchanged (see open question 1).
- Live now rows read "Needs your approval" from `session.active_list` (approval > running > messages).
- Gates run: `ui.sessions.*`, `ui.pcs.*`, `ui.theme.*`, `ui.components.*`, `HomeApprovalTest`, `SessionRepositoryTest`, `AppLogSourceGuardTest`, `IcuRegexGuardTest` all green; `lintDebug assembleDebug` green (no lint findings, no compiler warnings in my files). The full gate is the PM's.

## Files
Created (main): `data/HomeApproval.kt`; `ui/sessions/HomeStatus.kt`, `HomeBlocks.kt`, `HomeBar.kt`, `PcBlock.kt`, `PcMeters.kt`; `ui/pcs/PcNameButton.kt`; `res/drawable/ic_chat.xml`, `ic_chat_filled.xml`.
Edited (main): `ui/sessions/SessionsScreen.kt` (rewritten), `PlanLimitsRow.kt` (text row), `ProfileAvatar.kt`, `HistoryViewRows.kt` (20 dp block gutter), `SessionRows.kt`, `SessionsViewModel.kt`; `ui/pcs/PcChip.kt` (sheet host extracted).
Deleted: `ui/sessions/PcStatusCard.kt` (old card, tiles, bars), `ui/sessions/HomeModeSwitch.kt` (title words), the live cards, `BottomAppBar` + FAB, `NewChatButton`, `OverflowMenu` (moved to `HomeBar.kt`).
Not touched: `res/values*/strings.xml`, `ui/theme/*`, `ui/components/*`, `docs/*`, `ui/chat/*`, `ui/stocks/*`, `AristotleApp.kt`, `SessionRepository.kt`. No new strings were needed (all keys reused: `chat_needs_approval`, `plan_title`, `pc_disk_value`, …).

## Data (Q175, P10)
- `HomeApproval.read(link, profile)` = one `session.active_list` (same frame as the Running page); keeps ids of `waiting` sessions. Any failure (RPC error, closed link, bad shape, > 5 s) = empty set: list untouched, no UI, next load asks again.
- `SessionsViewModel.readWaiting` runs after each `SessionFeedEvent.Sessions` (every load / refresh / pull-to-refresh / sessions.changed refetch; no new poll loop). The list is shown first; the rows are rebuilt only if the waiting set changed. Offline nothing is read (the feed only runs online; a read under way is cancelled when the link leaves Online). Profile switch clears it.
- Match: `SessionSummary.ids` ∩ `ActiveSession.ids` (`session_id`/`id`/`resolved_id` vs `id`/`session_key`/`resolved_id`) — exact id sets, no stop condition hit. Stray ids in `active_list` are ignored.
- Offline/stale list: `liveLead(row, stale)` shows "Was running at HH:MM" for running rows and never an approval read earlier.
- I did not edit `SessionRepository` (its tests count the exact `session.list` calls and events); the read lives in the ViewModel.

## Tests added (31)
- `data/HomeApprovalTest` (5): `onlyTheWaitingStatusCountsAndEveryIdOfARowIsKept`, `aFailedReadNamesNobodyWaiting`, `aListedRowIsWaitingWhenAnyOfItsIdsIsInTheSet`, `theReadAsksOnlyForTheProfileAndReturnsTheWaitingIds`, `aRefusedOrUnreadableAnswerReadsAsNobodyWaiting`.
- `ui/sessions/HomeStatusTest` (8): `aChatThatIsWaitingAndRunningReadsAsApproval`, `aChatThatOnlyRunsReadsAsRunningAndAnIdleOneHasNoLead`, `aFailedActiveListLeavesRunningOnly`, `anIdInTheActiveListThatTheListDoesNotHaveIsIgnored`, `aRowMatchesByAnyOfItsIds`, `whenTheListIsStaleNothingReadsAsLiveAndNoApprovalIsShown`, `newChatIsEnabledOnlyOnALiveLinkWithTheListShownAndNothingBeingCreated`, `aLimitValueTurnsErrorFromNinetyPercentAsShown`.
- `ui/sessions/HomeApprovalViewModelTest` (3): `aListedChatThatWaitsIsMarkedAfterTheListingAndTheListIsNotHeldBackByTheRead`, `aFailedReadShowsNoApprovalAndTheNextRefreshAsksAgain`, `theReadAsksForTheListedProfileAndNothingIsReadBeforeTheLinkIsOnline`.
- `ui/sessions/HomeV3SourceTest` (13): structure scans (v2 pieces gone, block order / gutters / gaps / `barClearance`, `Block` + slices, head, avatar, name-button a11y contract, New chat, meters, limits row, Live now, History rows, bar, Stocks mode).
- `ui/sessions/HomeLargeTextTest` (2): real Atkinson font at app 1 / 1.15 × font 1 / 1.15 / 1.3 on a 393 dp phone (RAM value 121 of 133 dp worst case while the row is shared; stacked above effective 1.15).

RED first (scratch copies of `android/`, not the shared tree):
- A (logic): new sources with the approval merge neutered (`waiting = false`, no `readWaiting`, `isWaiting = false`): `HomeStatusTest` 2, `HomeApprovalTest` 1, `HomeApprovalViewModelTest` 3 failed (6 of 16). The other tests pin non-regressions (running only, failed read, stale, stray ids) and are green on both sides by design.
- B (structure): v2 Home sources restored from `4dc778d`: `HomeV3SourceTest` 13/13 and the two updated pcs tests (`PcChipTest`, `PcSettingsUiTest`) failed (14 of 51 in the first run; `PcSettingsUiTest` was green by accident because `indexOf` returned -1, so I added `head >= 0` and re-ran it red).
- Scratch note for the PM: a scratch copy needs `CHANGELOG.md` and `docs/quotes.json` next to `android/`, and a foreground tool call over ~7 min kills Gradle (use a background process + wait).

## Existing tests changed (layout only, no behaviour pin touched)
| Test | Old assertion | New assertion | design.md |
|---|---|---|---|
| `PcChipTest.theChipIsInTheHeadWhichEveryHomePageDrawsAndNoPcLineIsLeft` → `theChipIsUnderTheTitleOnStocksAndTheErrorPagesOnlyAndNoPcLineIsLeft` | head `HomeHead(…, switch = stocks)` always drawn the chip: `HomePcChip(pcs, state.link, address, timeText)` once | head call `HomeHead(…, stocksMode = stocksShown, chipLine = stocksShown \|\| page != null)`, chip only `if (chipLine)`, still one `HomePcChip(` | §5 PC name button: "The chip itself no longer appears on Home; it stays in the head of the error pages" + Stocks (P3) |
| `PcChipTest.at393Dp…` (renamed `…FitsUnderTheTitle…`) | chip column = screen − 16/8 padding − profile button | column = screen − 28 − 8 (chip line is under the whole head); no profile-name term | §5 Home head |
| `PcChipTest.theHeadStaysSmallEnough…` | head = 12 + 36/28 title + 48 + 4 ≤ 130, bottom bar 80 | head = 8 + `displaySmall` line + 48 + 4 ≤ 140, bar clearance 84, list ≥ 200 in 490 dp | §4 `barClearance`, §5 Home |
| `PcSettingsUiTest.theBannerSitsUnder…` | `HomeHead(…, switch = stocks)` < `RemovedBanner(pcs)` < `if (stocksShown)` < `PcStatusCard(` | new head call < banner < stocks branch < `ListBody(state` (and `head >= 0`) | §5 banners (Q157) unchanged: still under the head |
| `SessionsViewModelTest` fake `hermes()` | no `session.active_list` | answers `{"sessions":[]}` (the VM now reads it; behaviour tests unchanged) | Q175 |
| `ProjectsViewModelTest.viewModel()` | — | passes `waitingSource = { emptySet() }` | Q175 |

## Behaviours kept (design.md §5)
Avatar disabled at 38 % offline; pull-to-refresh, paging at the end, long press on every row (Live and History), search replacing the head (and the bar), error pages keeping the head + chip, notices / What's new / removal banner positions, offline no spinners and "Was running at", Q162 mode per PC (the bar calls the same `onMode`, a tap on the active mode does nothing as before), PC switch node (one `Role.Button`, `pc_switch_description`, `onClickLabel`, `clearAndSetSemantics`, focus returns to the control after the sheet), New chat same action (`newSession`), Scheduled → Cron for the listed profile, More = Running (badge) / Terminal when shown / Settings.

## Text size 1.15 / font scale 1.3 — how I checked (no device)
- Meters: stack one per line above effective scale 1.15 (`LinkPathRules`), otherwise measured with the real font (`HomeLargeTextTest`).
- Limits row: `FlowRow`, one group per item, wraps by group; touch row `heightIn(min = 48)`, never a fixed height.
- Name button 1 line + ellipsis (full name read by TalkBack); chip line `FlowRow` (unchanged); live status line `FlowRow`; titles 1 line ellipsis; rows `heightIn(min)` only; History time column `widthIn(min = 52.dp)`; head height arithmetic test (PcChipTest) at 490 dp tall.
- Not checked: Literata is a downloadable font, so the `displaySmall` title width at 1.3× is arithmetic only (≈ 160 dp of 245 dp free beside search + avatar). Needs an on-device pass.

## Deviations
1. Limits row keeps the tap-to-expand "resets in …" lines (as one text line per window, no `LimitMeter`) and has a "Claude limits" label above the groups (as the board shows); design.md says only "one labelled text row". Removing the expand would drop v2 behaviour.
2. Head title starts at 28 dp (8 gutter + 20 padding, from `home-b-light.png`); search button hidden in Stocks mode (it searches chats).
3. New chat reads "Creating…" and is disabled while `session.create` runs (the FAB showed a spinner; `LargePrimaryButton` has none).
4. Added `ic_chat` / `ic_chat_filled` (Material Symbols chat_bubble, hand-typed path data) for the Chats bar item; Stocks uses `ic_candlestick_chart` for both states, `ic_edit` on New chat (as the board). Please eyeball them.
5. More menu is anchored by a zero-size `Box` at the bar's top end (the bar's `BarAction` has only `onClick`); position on device unverified.
6. `PcChip.kt` now hosts `HomePcSwitcher` / `PcControl` (sheet + focus rule shared by the chip and the new `PcNameButton`); `HomePcChip` unchanged for callers.
7. Visible detail lines (disk, uptime, Hermes, Tailscale, address) are text lines opened by the ghost chevron, not the v2 tile grid; RAM meter keeps weight 1.55.

## Open questions for the PM
1. **Stocks mode has two bars.** `StocksHomeBody` (ui/stocks, not mine, "content unchanged") still draws its own v2 `BottomAppBar` (News, Holdings, ⋮, +). I padded the body to clear the floating bar, so the v2 bar sits directly above it. Either accept until wave 2 or move those entries (a ui/stocks change) — I did not touch ui/stocks.
2. Is dropping nothing from the limits row (deviation 1) right, or should the reset times go?
3. `SessionsViewModel` has a new constructor parameter `waitingSource` (default = the real read), so `AristotleApp.kt` needed no edit.

## Tips (for skills, not edited)
- `git rm --cached` touches the shared index; I undid it with `git add` of the unchanged file. Delete files with `rm` instead.
- A transient `FileNotFoundException … QueuedPrompt.class` from RD5's concurrent compile appeared once in the shared build dir; a rerun passed.
