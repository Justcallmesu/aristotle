# RD5c — the docked approval re-arms when it moves (RD45b MAJOR-A, P17) + RD45b MINOR-1/2: build report

Status: **built. Full gate GREEN in the tree** (`./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`,
BUILD SUCCESSFUL, 243 classes / 2002 tests / 0 failures; `ui.chat` 31 classes / 324 tests). No commit. Base `024aa38`.
`PromptSheetState` / `PromptSheetLogic` / `ChatViewModel` are unchanged. No `PromptSheetState` transition change was needed.

Scratch (`~/.hermes/profiles/pm/cache/scratch/`):
- RED tree: `rd5c-red/` (`rd5c-red-setup.sh`, `rd5c-red-step2.sh`, `rd5c-extras.sh`); logs `rd5c-red1.log`, `rd5c-red2.log`.
- Mutants: `rd5c-mut/` (`rd5c-mutate.py`), results `rd5c-mutants.txt`, per-mutant logs `rd5c-mut-logs/`.
- Tree runs: `rd5c-green1.log` (ui.chat), `rd5c-gate.log` (full gate).

## Files
- Main (`ui/chat`): `ChatDock.kt`, `ChatScreen.kt`, `StatusStack.kt`.
- Tests (`ui/chat`): new `ChatDockRd5cTest.kt` (19), `ChatRd5cSourceTest.kt` (6). Changed for the new `step(…, layout)`
  argument only: `ChatDockRd5bTest.kt`, `ChatDockTest.kt`, `ChatRd5bSourceTest.kt`, `ChatV3LayoutTest.kt`.
- `docs/design.md` §5 Approval dock: one sentence ("Moved = re-armed", P17).

## Change
- `DockLayout(host, keyboard, liveLine, subagentLines, processLines)`: where the approval block sits. `ChatDock.layout(...)`
  builds it from what the screen draws. Over the subagent page it keeps only host and keyboard, because the stack under
  the page does not move the block. A section counts as header + shown rows (0 = no section; 1 = folded or keyboard up).
- `ChatDock.rearm(before, now) = before != null && before != now`: the pure decision.
- `ChatDock.step(..., layout)`, approval branch, in this order:
  1. covered → Hide / None (as RD5b);
  2. **open && rearm(memory.layout, layout) → Hide** (`hidFor = key`);
  3. open → None;
  4. not open → Raise (a restore, since `hidFor` is set).
- `DockMemory.layout` records where the waiting approval last settled. It is written on every approval step **except a
  Hide**. So if a frame still sees `open` before `hide()` lands, it yields the same Hide step: no double effect, and the
  move cannot be "settled" unseen. The layout is not saved across a rotation; the rotation's `onResume` re-arms anyway.
- `ChatScreen`:
  - the stack's fold state (`subagentsOpen`, `processesOpen`, `rememberSaveable(chat.sessionId)`) moved up from `StatusStack`;
  - the keyboard is read once in `keyboardUp()` (`derivedStateOf`, so it recomposes on open/close, not per frame) and passed to `StatusStack`;
  - `layout` is built from those and passed to the one `ChatDock.step` / `LaunchedEffect(dockStep)` path. That path still
    uses only `actions.hide()` and `onOpenSheet()`.
- `StatusStack` takes `keyboard`, the two fold flags and their toggles. It uses `ChatDock.rowsShown(open, keyboard)`, the
  same rule `layout` uses, so what is drawn and what is compared cannot drift apart.
- `dockMemorySaver` is now `internal` (tested).

## Mechanism chosen and why
I used the brief's **layout signature**, extended, rather than measured positions (`onGloballyPositioned`):
- Measured y changes on every frame of the keyboard animation and of the 300 ms fold animation. Re-arming on it would
  hide/raise every frame, and a slop or settle filter needs a timer.
- The signature changes once per cause: a fold toggle, a page open or close, a keyboard open or close, a line coming or
  going. Transcript scroll and new messages are not inputs, so they never re-arm.
- The fold animation (300 ms) ends inside the fresh 600 ms arm.

The signature covers more than the brief's "host + sections expanded + stack visible" (see Deviations 1).

No loop with the cover rule:
- Hide needs `open`, Raise needs `!open`.
- A move is consumed only by a non-Hide step.
- Hide and raise do not change any layout input: the dock draws the approval whether or not `open` is set.

## Tests (`ChatDockRd5cTest` unless noted)
Rule:
- `collapsingAStackSectionReArmsTheApproval`: Hide → Raise → None; expanding again re-arms too.
- `openingOrClosingASubagentPageReArmsTheApproval`: both directions, also with no stack.
- `theStackComingGoingOrChangingItsLinesReArmsTheApproval`: stack shown or hidden, Background folded, a subagent row
  gone, the live line gone.
- `theKeyboardReArmsItOnceWhenItOpensAndOnceWhenItCloses`: also, with the keyboard up a header tap moves nothing.
- `aTranscriptScrollOrAnyFrameWithoutALayoutChangeDoesNotReArm`: 30 frames → None, memory identical, so the effect is not restarted.
- `theStackUnderASubagentPageDoesNotMoveTheApproval`.
- `aFrameThatStillSeesItOpenHidesItAgainRatherThanSettling`: the same `DockStep` value.
- `theReArmRestartsTheArmTime`: on the real `PromptSheetLogic.track` / `armed`.

With the cover rule (a frame driver that applies each move as the effect does):
- `aMoveAndAWindowTogetherHideAndRaiseItOnce`, `aMoveUnderAWindowAddsNoSecondCycle`,
  `aWindowOpeningRightAfterTheMoveKeepsItHiddenUntilItCloses`: each yields exactly `[Hide, Raise]`.
- `repeatedFoldsSettleOnceTheyStop`: Hide/Raise pairs, ending on Raise.

Withdrawn approval:
- `anApprovalSettledWhileHiddenForAMoveIsNotRaisedAgain`: None, memory reset.
- `anAnsweredElsewhereApprovalIsNotReArmedWhenTheDockMoves`: real `onChat` withdrawal, then 3 layout changes → None.

On the real `ChatViewModel`:
- `aDoubleTapThatFoldsASectionCannotAnswerTheApprovalThatSlidDown` and
  `aDoubleTapThatOpensASubagentCannotAnswerTheApprovalOverItsPage`. In each, the approval is armed before the move; after
  it, taps at +0 and +599 ms are dropped and the tap at +600 ms is sent.

Wiring (`ChatRd5cSourceTest`):
- `theDockStepGetsTheLayoutTheScreenDraws`: 8 layout inputs; the stack gets the same keyboard, folds and toggles.
- `theStackFoldsLiveInTheScreenAndFollowTheSameRule`: no `rememberSaveable` or `WindowInsets.ime` left in `StatusStack`;
  `Fold(…RowsShown)`.
- `theKeyboardIsReadOncePerChangeNotEveryFrame`.

### RD45b MINOR-1
(a) Dock memory across a rotation:
- `ChatRd5cSourceTest.theDockMemoryIsSavedAcrossARotation` pins `rememberSaveable(stateSaver = dockMemorySaver)`.
- `theDockMemorySurvivesARotation` round-trips the real saver.
- `aWindowHiddenApprovalStillRestoresTheSheetsAfterARotation`: after save and restore, the raise is a restore and the
  clarify behind it is not lowered.

(b) The "hid it" marker:
- `theHidItMarkerIsClearedOnceTheApprovalShows`: `hidFor` is kept through the raise and is null once the approval shows,
  after a cover and after a move.
- Finding: I found no reachable behaviour difference for this mutant. A stale `hidFor` is reset by the next non-approval
  step, and an approval is only `!open` after the dock's own Hide, which sets `hidFor` anyway. So the test pins the
  contract directly.

### RD45b MINOR-2
`ChatRd5cSourceTest.everyWindowUiChatOpensIsCountedAndFedIntoTheCoverRule`:
- Scans every `ui/chat/*.kt`, with strings and comments stripped, for `ModalBottomSheet`, `AlertDialog`,
  `BasicAlertDialog`, `Dialog`, `DropdownMenu`, `ExposedDropdownMenu`, `Popup`, `DatePickerDialog` and
  `TimePickerDialog`, each followed by `(` or `{`. Each hit is keyed by its enclosing function.
- The set found must equal the 7 known windows. Today that is 3 `ModalBottomSheet`, 2 `AlertDialog`, 1 `Dialog`,
  1 `DropdownMenu`.
- `ChatDock.covered` must have 7 parameters, and the screen's call must pass 7 arguments.
- Each window's feed must be in the call, and its own show-line must be in the screen.

`everyFullScreenPageTheChatDrawsIsAccountedFor`:
- Scans calls to `*Page(` / `*Screen(` and requires exactly `SelectTextScreen` (a dialog, covered), `SubagentPage`
  (`ChatDock.host`, P17) and `ErrorPage` (only before load, when no dock is drawn), each with its pin.

## RED evidence
1. Base main files (`git show 024aa38:…`) with this round's tests: compile RED (`rd5c-red1.log`):
   - `Unresolved reference 'DockLayout'` / `'rearm'` / `'layout'`;
   - `No parameter with name 'layout'`;
   - `Cannot access 'val dockMemorySaver': it is private in file`.
2. Base main files and base tests, plus only `ChatRd5cSourceTest` (it compiles at base): 3 of 6 fail by assertion
   (`rd5c-red2.log`):
   - `theDockStepGetsTheLayoutTheScreenDraws` ("missing: val keyboard = keyboardUp()");
   - `theStackFoldsLiveInTheScreenAndFollowTheSameRule` ("missing: var subagentsOpen by rememberSaveable…");
   - `theKeyboardIsReadOncePerChangeNotEveryFrame` (keyboardUp missing).
   The other 3 (memory pin, window count, page count) are guards that hold at base. Their RED is mutants M1a, M2a and M2b.
3. Assertion-level RED for the rule: mutant R1 (`rearm` always false) fails 10 `ChatDockRd5cTest` tests, including both
   ViewModel double-tap tests.

## Own mutants (`rd5c-mutants.txt`): 18 run, 17 KILLED, 1 equivalent
| # | Mutant | Killed by |
|---|---|---|
| R1 | `rearm` → false | 10 tests (rule, VM, arm time) |
| R2 | re-arm branch deleted | 8 tests |
| R3 | Hide records the new layout | `aFrameThatStillSeesItOpenHidesItAgainRatherThanSettling` |
| R4 | stack counted under the subagent page | `theStackUnderASubagentPageDoesNotMoveTheApproval` |
| R5 | `DockHost.Chat` for `host` in the chat branch | **SURVIVED: equivalent**, that line runs only when `host == Chat` |
| R5b | host dropped in the bare layout | `openingOrClosingASubagentPageReArmsTheApproval` (no-stack case added for it) |
| R6 | keyboard fold ignored in `layout` | keyboard test + source |
| R7 | live line left out | stack-lines test |
| R8 | row count left out | stack-lines test + source |
| R9 | screen passes a fixed layout | 3 source tests |
| R10 | `Fold(subagentsOpen)` (stack's own keyboard rule) | source |
| R11 | keyboard read every frame (no `derivedStateOf`) | source |
| M1a | `rememberSaveable` → `remember` (RD45b MINOR-1a) | `theDockMemoryIsSavedAcrossARotation` |
| M1a' | saver drops `hidFor` | 2 rotation tests |
| M1b | `open -> placed` (marker not cleared, RD45b MINOR-1b) | `theHidItMarkerIsClearedOnceTheApprovalShows` |
| M1c | `current == null -> memory` (RD45b MINOR-1c) | `anApprovalSettledWhileHiddenForAMoveIsNotRaisedAgain` |
| M2a | a new `Popup {}` in `ChatItems.kt` | `everyWindowUiChatOpensIsCountedAndFedIntoTheCoverRule` |
| M2b | a new `RoguePage()` call | `everyFullScreenPageTheChatDrawsIsAccountedFor` |

## Gate
- `testDebugUnitTest --tests 'io.github.justcallmesu.aristotle.ui.chat.*'` in the tree: BUILD SUCCESSFUL.
- Full gate once in the tree, `lintDebug testDebugUnitTest assembleDebug --offline`: BUILD SUCCESSFUL in 14 m.
  243 classes, 2002 tests, 0 failures. The only lint hit in `ui/chat` is the existing `AutoboxingStateCreation` in `Composer.kt`.
- The PM's files (`spec.md`, `tickets.md`, `build-brief.md`) have the same sha256 as in `pre-tree.txt`.

## Deviations
1. **The signature is wider than the brief's** (host + sections expanded + stack visible). It also has:
   - each section's row count while it is open;
   - the live line;
   - the keyboard, open or closed.
   Each moves the block under the finger: a subagent row ending, the link line coming or going, the keyboard folding
   the stack and moving the whole dock. Each is a single change, never per frame. The cost is an extra 600 ms arm in
   those cases.
2. **The stack's fold state moved from `StatusStack` to `ChatContentView`.** It now survives the stack hiding and
   coming back within the session; before, it reset to open. It is still per session and saved across a rotation.
   `StatusStack` lost its `sessionId` parameter.
3. **No device or emulator check.** The project has no UI or instrumented tests, and adding one is an install. The
   timing claims are reasoned from the code and the unit tests:
   - the fold animation (300 ms) ends inside the 600 ms arm;
   - the keyboard flag flips once per open and once per close.
4. **As with covers, a re-arm during "Always allow"'s confirm step drops back to step one** (`hideSheet` clears
   `confirmAlways`).

## For the PM: residual, not in this brief's scope
The composer block also moves the dock, and P17's signature does not cover it. The composer's top holds:
- queued rows (`QueuedLine`, with ✕);
- the inline slash menu (`SlashMenuPanel`);
- the attachment chips.

All three sit directly under the dock (`Composer.kt:156-158`). Removing a queued row, or picking a slash command (which
closes the menu), shrinks the composer, and the approval slides down by that height. A double tap on ✕ or on a command
row can then land on the approval's bottom row (Deny / Allow once, or For this session / Always allow).

Suggested follow-up: add the composer's discrete shape to `DockLayout`: queued count, menu open, chips shown. The menu's
filtered row count changes per keystroke, so re-arming on it re-arms while the user types a command. That is harmless.
It is the same pure rule and needs no new mechanism.
