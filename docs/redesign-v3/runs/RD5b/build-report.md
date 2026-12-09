# RD5b — Chat fix round (RD45 review): build report

Status: **built; ui.chat tests GREEN (29 classes, 299 tests, 0 failures); lintDebug + assembleDebug GREEN.** No commit. Base `52cbb69`.
All Gradle runs were in scratch trees, never in the shared tree (RD4b builds there):
- RED: `~/.hermes/profiles/pm/cache/scratch/rd5b-red/` = `git archive 52cbb69` + the new tests (`rd5b-red.sh`); logs `rd5b-red1.log`, `rd5b-red2.log`, `rd5b-red3.log`.
- GREEN: `~/.hermes/profiles/pm/cache/scratch/rd5b-green/` = `git archive 52cbb69` + this tree's `ui/chat` main and test dirs (`rd5b-green.sh`).
  Logs `rd5b-green3.log` (tests, final tree) and `rd5b-lint.log` (lint + assemble).
- Mutation check: `rd5b-mutate.py`, results in `rd5b-mutants.txt`. 17 mutants, 17 KILLED (table at the end).

`PromptSheetState` / `PromptSheetLogic` are byte-identical to base, and so is `ChatViewModel.kt`. No strings, theme, components or docs changed.

## Files
Main (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/`): `ChatDock.kt`, `ChatScreen.kt`, `ApprovalDock.kt`,
`Composer.kt`, `ComposerState.kt`, `AttachmentViews.kt`, `PromptSheet.kt`, `ChatText.kt` (renames only).
Tests (`android/app/src/test/.../ui/chat/`):
- New: `ChatDockRd5bTest.kt` (27), `ComposerDuringApprovalTest.kt` (5), `ChatRd5bSourceTest.kt` (10).
- Changed: `ChatDockTest.kt`, `ChatV3LayoutTest.kt`, `ChatViewModelComposerTest.kt`; plus the rename-only edits in `ChatSubtitleTest.kt`, `TrMinorsTest.kt` and `ComposerTr4Test.kt`.

## Covering-window list
Found by grepping `ui/chat` for `ModalBottomSheet(`, `AlertDialog(`, `Dialog(`, `Popup(`, `DropdownMenu(`, `startActivity` and
`rememberLauncherForActivityResult`. Every window gets its own argument in `ChatDock.covered(...)`. The arguments have no defaults, so a caller cannot leave one out.

| Window | Where | Fed as |
|---|---|---|
| Model sheet (`ModalBottomSheet`) | `ModelSheet.kt:124` | `modelSheet = state.model.open` |
| Model-confirm dialog (`AlertDialog`) | `ModelSheet.kt:382` | `modelConfirm = state.model.confirm != null` |
| Message long-press sheet (`ModalBottomSheet`) | `MessageActions.kt:255` | `messageSheet = sheetFor != null` |
| Select-text screen (`Dialog`) | `MessageActions.kt:287` | `selectText = selecting != null` |
| Stop-process dialog (`AlertDialog`) | `StatusStack.kt:325` | `stopDialog = background != null && state.background.confirm != null` |
| Clarify / sudo / secret / on-PC sheet and its withdrawn state (`ModalBottomSheet`) | `PromptSheet.kt:107` | `promptSheet = ChatDock.sheetShows(current, withdrawn, open)` |
| Attach menu (`DropdownMenu`, a popup window above the composer) | `AttachmentViews.kt` | `attachMenu`, reported by `AttachButton(onMenu)` through `Composer(onAttachMenu)` |

Not fed, and why:
- **Other activities.** These are the photo picker, document picker and camera (`AttachmentViews.kt` launchers), the share chooser (`MessageActions.kt:188`) and opening a link (`ChatMarkdown.kt:132`). The chat activity stops while they show, and `ChatViewModel.onResume` (D38) restarts every arming time when it comes back.
- **App-lock check (Q61).** All buttons stay off during the check (`authorizing` → `promptBusy`).
- **Text-selection toolbars** (the `SelectionContainer` floating toolbar and the `SecretEditText` action mode). These are small floating bars near the selection and do not hide the dock.
- **Subagent page.** It is not a window. The dock is drawn over it (`DockHost.OverSubagent`).

## Per item

### 1. BLOCKER-1: the approval is not armed under another window
**Change.**
- `ChatDock.covered(...)` is the pure "is the chat covered" rule (table above).
- `ChatDock.step(memory, current, waiting, open, loaded, covered): DockStep(move, memory)` decides the dock's move, and the chat screen's one effect `LaunchedEffect(dockStep)` applies it with existing actions only:
  - `Hide` / `Lower` → `actions.hide()`
  - `Raise` → `onOpenSheet()` (`ViewModel.openSheet`)
- If the approval is current and something covers it while it is open, the move is **Hide**. `track` then sets `shown = null`, so the dock is disarmed, and the buttons draw off.
- While it is covered, nothing moves. Once nothing covers it, the move is **Raise**. `track` starts a fresh `Shown(at = now)`, so the 600 ms arm restarts from zero.
- The P12 raise happens only while nothing covers the chat.
- No second timer. No `PromptSheetState` transition changed.

`DockMemory` (kept with `rememberSaveable`) records two things:
- whether the dock itself hid the approval, so the raise counts as a restore;
- which sheets the user had lowered (used by item 5).

**Tests** (`ChatDockRd5bTest`):
- One per window: `theModelSheetCoversTheChat`, `theModelConfirmDialogCoversTheChat`, `theMessageLongPressSheetCoversTheChat`, `theSelectTextScreenCoversTheChat`, `theStopProcessDialogCoversTheChat`, `aClarifyOrSecretSheetCoversTheChat`, `theAttachMenuCoversTheChat`, plus `nothingOpenLeavesTheChatUncovered`.
- The step: `aCoveredApprovalIsHiddenAndRaisedOnlyOnceNothingCoversIt`, `anApprovalArrivingUnderAWindowIsHiddenAtOnce`, `nothingMovesBeforeTheFirstSnapshot`.
- The arm restart: `aCoveredToUncoveredTransitionRestartsTheArmTime` on the real `PromptSheetLogic.track` / `armed`, and `anApprovalUnderAWindowCannotBeAnsweredAndArmsAfreshWhenTheWindowCloses` on the real `ChatViewModel`. In the ViewModel test, a tap under the window is dropped, taps at +0 and +599 ms after close are dropped, and the tap at +600 ms is sent.
- Wiring: `ChatRd5bSourceTest.everyWindowTheChatOpensFeedsTheCoverRule` and `theDockMovesThePromptStateOnlyThroughItsStep`.

**RED.**
- Source tests: 9/9 failed at base by assertion (`rd5b-red1.log`), plus `theLeftoverSubtitleAndChipNamesAreGone` (`rd5b-red3.log`, 10/10).
- `ChatDockRd5bTest` did not compile at base (`Unresolved reference 'covered' / 'DockMemory' / 'step' …`, `rd5b-red2.log`).

### 2. MAJOR-1: the composer works while an approval is docked
**Change.**
- In `ComposerLogic.key`, `sheet.visible(chat) -> Covered` is now `ChatDock.sheetShows(current, withdrawn, open) -> Covered`, so only a modal sheet covers the composer.
- `blocked = current != null` is unchanged, so Send (messages) and Steer stay off. Stop, Queue and `/` commands work.
- The hint choice moved into pure `ComposerLogic.busyHint` / `ComposerLogic.hint` (`ComposerHint` → the same existing strings).
- With the approval docked, the hints now read:
  - Busy with text: "Hermes is waiting for your answer, so Steer is off. Queue sends this after the turn." This is now true, because Queue is on.
  - A command: "A command runs now, beside the running turn." This is true, because Send runs commands in Busy.
  - Empty field: "Answer Hermes first; then you can send."

**Tests.**
- `ComposerDuringApprovalTest`: `aDockedApprovalLeavesTheComposerBusyAndBlocked`, `anApprovalAnsweredElsewhereInTheDockDoesNotCoverTheComposer`, `aModalPromptSheetStillCoversTheComposer` (guard, passes at base). On the ViewModel: `anApprovalInTheDockLeavesStopAndQueueOnAndSteerAndSendOff` and `aSlashCommandCanRunWhileAnApprovalIsDocked`.
- `ChatDockRd5bTest`: `theHintIsTrueWhileAnApprovalIsDocked`, `theOtherHintsAreUnchanged`.
- `ChatRd5bSourceTest.theComposerIsCoveredOnlyByAModalSheet`.

**RED.** 4 of 5 in `ComposerDuringApprovalTest` failed at base. Queue was dropped (`:116`) and the mode was Covered. The fifth is the guard.

### 3. MAJOR-2: the model line is a 48 dp target
**Change.**
- `ModelLine` is now the whole title + model column. A single `Column` has `.heightIn(min = Sizes.minTouchTarget).clip(...).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description }`.
- The P14 description and its `composer_model_chip` fallback are unchanged and stay in `ModelLine`.
- The title is passed in as `content`, keeping `chatTitle`. It is `Modifier.semantics(mergeDescendants = true) { heading() }`, so it stays its own heading node inside the button. Without that, the button's description would hide it.
- The line `Row` itself no longer has `clickable`.

**Test.** `ChatRd5bSourceTest.theTitleAndModelColumnIsOneFortyEightDpButton`: the column's modifier holds min touch height, the clickable and the description, in order. There is exactly one `clickable(` in `ModelLine`, none in `ChatTopBar`, and the title is a merging heading.

**RED.** Failed at base (`:28`, the column is missing).

### 4. MINOR-2: the dock no longer squeezes the status stack
**Change.**
- A new `DockArea` (multi-content `Layout`) holds the approval and the stack. It measures the **stack first** against the whole dock area.
- The stack keeps its own cap: at most 40 % of that area, or folded to headers while the keyboard is up.
- The approval then gets `ChatDock.approvalRoom(area, stackHeight) = area − stack` and scrolls inside its block (`verticalScroll` was already there).
- The order on screen is unchanged: approval, then stack, then composer.

**How it was verified.**
- Pure test `ChatDockRd5bTest.theApprovalTakesOnlyTheRoomTheStackLeaves`: the approval always keeps at least 60 % of the area and the stack keeps what it measured.
- Source test `ChatRd5bSourceTest.theStackIsMeasuredBeforeTheApproval`: measure order and the cap passed to the approval.
- Mutant MN2 (approval measured uncapped) was KILLED.
- **Not verified on a device or emulator.** The project has no instrumented or Compose UI tests, and adding one is an install.
- Reasoning, assuming 393 × 873 dp at font scale 1.3 with the keyboard up: the stack folds to its headers (one ~48 dp row for each of the live line, Subagents and Background) and is measured first. That row, with Background's Stop behind its header as before, stays on screen. The approval block takes the rest and scrolls to Deny / Allow once.

### 5. MINOR-3: a sheet the user lowered stays lowered
**Change.** This is in `ChatDock.step`:
- When the dock raises an approval from a user-lowered state, it records the other waiting keys in `DockMemory.lowered`.
- When that approval leaves and the current prompt is one of those, it moves **Lower** (`hide()`) — but only if nothing new arrived since the raise. A fresh prompt raises the sheets, as it always did.
- The sheet is not drawn for the one frame before the lower lands (`sheetShows && dockStep.move != Lower`).
- Sheets that were hidden only because a window hid the approval come back once the window closes (restore). The v2 order is unchanged.

**Tests.** `aSheetTheUserLoweredStaysLoweredAfterTheRaisedApprovalIsAnswered`, `aPromptThatArrivedAfterTheRaiseIsNotLowered`, `aSecondApprovalAfterTheRaisedOneStaysRaised`, `sheetsHiddenOnlyBecauseAWindowCoveredTheApprovalComeBack`, `aRestoredApprovalKeepsTheSheetsTheUserLowered`.

**RED.** Compile failure at base (above).

### 6. MINOR-1 and the predicted survivors
| # | Survivor | Now | Killing tests |
|---|---|---|---|
| 1 | Overlay over the subagent page deleted | `ChatDock.host(subagentPage)` → `DockHost`; the overlay is under `if (host == DockHost.OverSubagent)` | `theApprovalIsDrawnOverAnOpenSubagentPage`, `ChatRd5bSourceTest.theApprovalIsDrawnOverTheSubagentPage` (`SubagentPage(` → `OverSubagent` → `ApprovalDock(`) |
| 2 | Raise effect: `onOpenSheet()` → `Unit`, or `feed.loaded` dropped | `loaded` is an argument of the pure step; the effect is pinned | `nothingMovesBeforeTheFirstSnapshot`, `theDockMovesThePromptStateOnlyThroughItsStep` |
| 3 | `busy \|\| !armed` → `&&` | `ChatDock.buttons(...).off` | `theButtonsAreOnOnlyWhenArmedAnswerableAndNotBusy` (+ source pin) |
| 4 | `confirming = false` | `ApprovalButtons.confirming`; `if (buttons.confirming) AlwaysConfirm(...)` | `alwaysAllowsSecondStepShowsOnlyConfirm`, `theDockDrawsWhatItsButtonsSay` |
| 5 | Deny guard removed | The row draws exactly `buttons.main` (offered ones, in Q41 order); the composable has no guard left | `onlyOfferedChoicesShowInQ41sOrder`, `alwaysAllowsSecondStepShowsOnlyConfirm` |
| 6 | `if (online && waitingChip)` → `if (online)` | `ComposerLogic.showsWaitingChip(state, waitingFor)` | `theWaitingChipShowsOnlyForSheetPromptsAndOnline`, `theWaitingChipFollowsItsRule` |

### 7. NITs
- **`ApprovalDock` empty block.** `Dock.approval` and `ChatDock.docked` are typed `Prompt.Approval?`, and `ApprovalDock(prompt: Prompt.Approval, …)` has only the withdrawn branch and the approval branch. Tests: `onlyAnApprovalIsEverDocked` and a source pin.
- **"Answered elsewhere" timer.** The docked `Withdrawn` no longer runs its own 3 s timer (`if (!docked) CloseWithdrawnLater(...)`). `ChatContentView` runs one `CloseWithdrawnLater(dock.approval?.takeIf { it == withdrawn }?.key, actions)` outside both dock call sites, so opening or closing the subagent page does not restart it. Test: `answeredElsewhereHasOneTimerWhereverTheDockIsDrawn`.
- **Leftover names** (all inside `ui/chat` and its tests): `SubtitleLead` → `StatusLead`, `ChatSubtitle` → `ChatStatus`, `ComposerLogic.chipLabel` → `modelLabel`. Test: `theLeftoverSubtitleAndChipNamesAreGone`. Test class and method names were kept (`ChatSubtitleTest`, `chipLabelJoinsModelAndEffort`).

## Existing tests changed
- `ChatV3LayoutTest.theApprovalLeftTheSheetForTheDock`: the sheet gate is now `val sheetShows = …` plus `if (sheetShows && dockStep.move != DockMove.Lower)`, and `ChatDock.raise(` became `ChatDock.step(…)`. Same intent, stronger pins.
- `ChatV3LayoutTest.theApprovalDockFollowsQ41sOrderOnABlock`: `promptArmed(sheet, prompt.key, answerable)` moved into `ChatDock.buttons`. The test now asserts that the dock calls `ChatDock.buttons(prompt, sheet, answerable)` and that `ChatDock.kt` holds `promptArmed(…)`. The Q41 order assertions are unchanged and pass.
- `ChatDockTest.theDockRaisesALoweredApprovalOnly`: the same four cases, through `ChatDock.step` (`raise()` was removed).
- `ChatViewModelComposerTest.aClosingPromptSheetArmsTheComposerAgain`: the covering prompt is now a clarify instead of an approval. An approval no longer covers the composer; that is MAJOR-1 itself. Assertions unchanged.
- `ChatSubtitleTest`, `ChatDockTest`, `TrMinorsTest`, `ComposerTr4Test`: rename-only reference updates.

## Gate (scratch, base + RD5b's ui/chat)
- `testDebugUnitTest --tests 'io.github.justcallmesu.aristotle.ui.chat.*'`: BUILD SUCCESSFUL. 29 classes, 299 tests, 0 failures, 0 errors.
- `lintDebug assembleDebug` (once): BUILD SUCCESSFUL. The only lint hit in `ui/chat` is the existing `AutoboxingStateCreation` hint at `Composer.kt` `appliedEdit`. No new `UnusedResources`; every composer hint string is still used.
- The full gate (with RD4b's tree) is the PM's.

## Mutation check (`rd5b-mutants.txt`)
All KILLED:
- 1 (overlay deleted)
- 2a (raise → `Unit`)
- 2b (`loaded` guard dropped)
- 3 (`||` → `&&`)
- 4a (`confirming = false`, pure)
- 4b (confirm step never drawn)
- 5 (Deny not filtered)
- 6a and 6b (waiting chip, at the call site and in the pure rule)
- B1 (covered never hides)
- B2 (attach menu not a cover)
- B3 (model sheet not fed)
- B4 (raise while covered)
- MJ1 (`sheet.visible` back in the key)
- MJ2 (column at `chipIcon`)
- MN2 (approval measured uncapped)
- MN3 (Lower → None)

## Deviations
1. **The attach menu counts as a covering window.** It is not in the brief's list, but it is a popup window that opens over the dock.
2. **`hide()` also clears `confirmAlways`.** Covering the dock during "Always allow"'s second step drops it back to the first step, as Back did in v2. This errs on the safe side; the arming starts again anyway.
3. **MINOR-3 lowers only when nothing new arrived since the raise.** Also, sheets hidden only by the dock's own cover-hide come back when the window closes (they were up before).
4. **TalkBack behaviour of the new top-bar button is reasoned, not checked on a device.** It should read the P14 description as the button, then the title as its own heading node.
5. **MINOR-2 is verified by pure and source tests plus reasoning only** (no device or emulator).

## For the PM (files I may not edit)
- design.md §5 Approval dock says "the composer's Send is disabled behind it as today; Steer is off while a prompt waits". That is still true for messages. Add that Stop, Queue and `/` commands work during an approval (MAJOR-1), and that any window over the chat disarms the dock until it closes (BLOCKER-1).
- spec P12 could add "only while nothing covers the chat; covered approvals are hidden and re-armed from zero", plus the MINOR-3 rule.
- `strings.xml`: `composer_model_chip` now names the top-bar line (a leftover name). Rename it when strings are touched.
