# RD4b build report (fix round for RD4, from the RD45 review)

Base `52cbb69`. No commits. `ui/chat/` untouched (RD5b's).

## Per item

### 1. MAJOR-3: one Switch PC sheet host
- **Change.** `SessionsContentView` now wraps its `Surface` in a single `HomePcSwitcher(pcs, state.link, address, timeText) { control -> … }`. `HomeHead` and `PcBlockHost` take the `PcControl` they are handed. `HomePcChip(control, modifier)` only draws the chip; it no longer opens a sheet of its own. The sheet's `sheetOpen` state and focus rule live once in `HomePcSwitcher` (`ui/pcs/PcChip.kt`), above the head and the list, so a list ↔ error-page flip no longer disposes it. The name button's and chip's a11y contract is unchanged.
- **Test.** `HomeV3SourceTest.oneSwitchPcSheetHostServesTheNameButtonAndTheChipLineAndSitsAboveTheHead`: exactly one `HomePcSwitcher(` call in all of `ui/` (in `SessionsScreen.kt`), exactly one `var sheetOpen`, the host opens before `HomeHead(` and `PcBlockHost(`, and neither `PcBlockHost` nor `HomePcChip` hosts a sheet.
- **RED** (old main): fails at `HomeV3SourceTest.kt:188` (two hosts).
- Existing source scans that pinned the old call strings (`HomeV3SourceTest`, `PcChipTest`, `PcSettingsUiTest`) now pin the new ones. They still assert the same rule.

### 2. MINOR-4: approval read before a disconnect
- **Change.** `onLink`, when leaving `Online`, cancels the read, clears the coalescing flag, sets `waiting = emptySet()` and rebuilds.
- **Test.** `anApprovalReadBeforeADisconnectIsNotShownAfterReconnectingUntilAFreshReadAnswers`.
- **RED.** `the old reading is gone expected:<false> but was:<true>`.

### 3. MINOR-6: read starvation
- **Change.** `readWaiting`: a read in flight for the same profile is not cancelled. The newer listing sets `waitingReadAgain`, and the running job loops once more after applying its answer. So the last listing of a burst always gets one completed read. A different profile still cancels.
- **Test.** `aReadInFlightIsNotCancelledByAnotherListingAndTheLastListingStillGetsAReadThatCompletes`.
- **RED.** `the first read landed although a listing came in` (timeout).

### 4. MINOR-5: "list not held back by the read"
- **Test.** `theListShowsWhileTheReadIsStillWaitingForItsAnswer`: the fake read suspends on a `CompletableDeferred`. The test asserts items are listed and the row is unmarked while it is pending, then completes it and asserts the row is marked.
- The old test was retitled `aListedChatThatWaitsIsMarkedAfterTheListing` (it no longer claims the list-first property).
- It passes on old code, as it should: it pins behaviour that already held, and it can now fail if the list waited.

### 5. Survivors 7–10 (mutants applied to the fixed code in the scratch copy; each killed)
| # | Mutant | Test | Result |
|---|---|---|---|
| 7 | drop the profile check in `readWaiting` | `aReadForTheOldProfileThatAnswersAfterTheSwitchIsDropped` (source uses `suspendCoroutine`, so only the ViewModel's own check can drop the answer) | FAILED at `:216` |
| 8 | drop cancel on leaving Online | `aReadAnsweringAfterTheLinkWentOfflineIsDropped` | FAILED (`expected:<false> but was:<true>`) |
| 9 | drop `withTimeoutOrNull` in `HomeApproval.read` | `HomeApprovalTest.aReadThatNeverAnswersEndsAtTheTimeoutAsNobodyWaiting` (link whose `call` never returns; real 5 s wait, outer 8 s cap) | FAILED |
| 10 | drop `waiting = emptySet()` in `applyProfile` | `switchingProfileClearsTheWaitingSetBeforeTheNewProfilesReadAnswers` | FAILED (`an id read for the old profile is not carried over`) |

### 6. NITs
- `newChatEnabled`: the `listShown` parameter is removed (the PC block only draws with the list). `HomeStatusTest` updated; its "an error page" assertion is gone with the parameter.
- `HomeBar.kt` KDoc: the sentence about the bar having no modes is reworded to start in sentence case ("Without Stocks the bar has no modes."). In the base file the line already began with "The", so the review's line-34 quote did not match.
- Locale: `PcBlock.kt` now reads `LocalConfiguration.current.locales[0]`, like `PlanLimitsRow.kt`, Cron and Stocks.
- **Not done: See-all duplication.** The twin is `SeeAllButton` in `ui/chat/StatusStack.kt` (RD5b's), so a shared composable in `ui/sessions/` can't remove it. `HomeBlocks.kt` has only one See-all.

## Tests added
- `HomeApprovalViewModelTest`: 6 new (the suspended read, MINOR-4, MINOR-6, survivors 7, 8 and 10) and 1 retitled.
- `HomeApprovalTest`: 1 new (survivor 9).
- `HomeV3SourceTest`: 1 new (single sheet host).

## Gate
- `ui.sessions.*`, `ui.pcs.*` and `*HomeApprovalTest`: all green.
- `lintDebug assembleDebug`: exit 0, no new lint output.
- **Both ran in a scratch copy** (`cache/scratch/rd4b-red/android`: my changed files over the base tree), not in the working tree. RD5b's in-progress `ui/chat/ChatScreen.kt:328` (`Unresolved reference 'raise'`) stops the working tree compiling. The PM must re-run the gate once RD5b lands.

## Deviations
- Gradle ran in a scratch copy because of the RD5b compile break above.
- See-all duplication left as above.
- Existing tests with exact source-string checks were adjusted to the new call shapes: `PcSettingsUiTest`, `PcChipTest`, `HomeV3SourceTest` (the searching-head scan now ignores indentation).
- No strings, theme, components, stocks or docs touched.
