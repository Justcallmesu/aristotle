# RD5c + RD5d focused review: approval arming

## Scope

- Commits: RD5c `c57d218` and RD5d `2750d4b`, on base `024aa38`.
- Read with `git diff 024aa38 2750d4b` and `git show 2750d4b:…` only. The working tree under `ui/chat` (main and test) matches `2750d4b`.
- Files: `ui/chat/` `ChatDock.kt`, `ChatScreen.kt`, `StatusStack.kt`, `ApprovalDock.kt`, and their tests.
- Context: spec P12, P17 and P19; the RD5c and RD5d build reports; RD45b MAJOR-A; design.md §5 Approval dock.
- I also read the parts these changes rely on: `PromptSheet.kt` (`PromptActions`, `AlwaysConfirm`, `Countdown`, `Withdrawn`), `PromptSheetState.track`, `ChatViewModel.hideSheet` / `openSheet`, and the top of `Composer.kt`.
- No Gradle run, no device. Line numbers are at `2750d4b`.

## Verdict: **APPROVE-WITH-FINDINGS**

I found no BLOCKER and no MAJOR. Under both rules (RD5c state re-arm, RD5d still rule), I see no path where a tap the user did not aim lands as an answer on the docked approval. I also see no path where the approval becomes unreachable. The findings below can all wait.

## Real findings (BLOCKER / MAJOR)

None.

## Deferrable findings

### MINOR-1: test survivor. The tick's clock is not pinned, so the buttons can look on while taps are dropped
- Where: `ApprovalDock.kt:68` and `:71` (`var now = SystemClock.uptimeMillis()` / `now = SystemClock.uptimeMillis()` in the `LaunchedEffect(movedAt)` tick).
- `ChatRd5dSourceTest.theButtonsTurnOnByOneTickAfterTheLastMove` pins the `while`, the `delay` and `checkedAt = now`, but not these two clock reads.
- Mutant: either read becomes `System.currentTimeMillis()`. Then `accepts(movedAt, wall)` is true at once and `checkedAt` becomes a wall-clock value. After that, `still = accepts(movedAt, checkedAt)` stays true after every later move. No test fails.
- Effect: safety holds, because the tap-time `Guard` (`:77`) uses the right clock and still drops the taps. But the buttons look enabled while they move, and a tap in the first 600 ms does nothing without any sign.
- Fix: pin both reads. Better, give `ApprovalStill` one `now()` used by the three sites (`:68/:71`, `:77`, `:80`), and pin that.

### MINOR-2 (deferrable): the still rule measures the block, not the buttons inside its own scroll
- Where: `ApprovalDock.kt:79` measures the `Block`. The content scrolls inside it (`:84`, `verticalScroll`).
- When the block is capped by the room (keyboard up, large text), its bounds are fixed. If content above the buttons changes height, the buttons shift inside the block while the bounds do not change.
- Only one cause is not the user's own act: `Countdown` (`:138`, `PromptSheet.kt:189`, `"%d:%02d"`) changing digit count at 10:00 → 9:59. At a large font scale this can unwrap the `NeedsApproval` / `Countdown` `FlowRow` by one line.
- This happens once, is driven by a timer, and is not caused by a tap. A double tap cannot set it off.
- The other content change, the Always confirm step, is the user's tap on the block itself, and it restarts the prompt arm (`Shown.confirming`).
- design.md says "whatever moved it"; strictly, that is about the block. Leave it for RD7, or measure the button rows if it ever matters.

### NIT-1: what P19 costs while typing in the composer during an approval wait
- Each keystroke that changes the slash menu's filtered row count (`Composer.kt:157`) resizes the composer. So does each new line in the draft. The dock moves each time, and the buttons stay off until 600 ms after the last such keystroke.
- P19 accepts this cost, and it cannot block for good: the user is typing, not tapping the approval.
- Worth a look in device QA.

### NIT-2: test titles that claim more than they check; no composition test
- `ChatDockRd5cTest.aTranscriptScrollOrAnyFrameWithoutALayoutChangeDoesNotReArm` proves only that the same layout gives `None` with the same memory. The "transcript scroll" half is a claim about layout that no test checks: `DockArea` sits outside the weighted transcript `Box` (`ChatScreen.kt:386-436`).
- `ApprovalStillTest.theGuardAsksTheClockAtTapTime` drives `Guard` with a test lambda. The real lambda (`ApprovalDock.kt:77`) is pinned only as source text.
- Nothing runs `onGloballyPositioned` → `place` → `Guard` in a real composition. That is RD7's job (P18). Its first test should be: tap a stack header, then tap Allow once at +100 ms; the second tap must be dropped.

## Brief checks (checked and fine)

### 1. The P19 still rule
- **Measurement**
  - Exactly one `onGloballyPositioned`, on the `Block` itself (`:79-81`), after the caller's padding, reading `boundsInWindow().roundToIntRect()`.
  - It fires when the block or any ancestor is placed again, so any cause counts: the stack, the composer, the IME, the host.
  - `place` (`:106`) returns the same instance for the same bounds. The state write is then a no-op: no recomposition and no loop.
  - Turning the buttons on or off changes only colours, never size, so the rule cannot feed itself.
- **Time source**
  - `SystemClock.uptimeMillis()` is used at placement (`:80`), at tap time (`:77`) and in the tick. It is never compared with the ViewModel's clock.
  - Compose runs any pending layout, and so the positioned callbacks, before it hit-tests a touch. A tap that hits the block's new position therefore always sees the new `at`.
  - A tap that arrives before the recomposition hit-tests the old layout, which is where the user aimed.
- **Tap-time guard**
  - The `Guard` (`:113-129`) wraps `choose`, `confirmAlways` and `cancelAlways`.
  - `hide` / `closeWithdrawn` pass through; they are not answers.
- **Every answer path goes through the Guard**
  - `ApprovalContent` gets only `guarded` (`:90`), so DenyAllowRow, LaterChoices and AlwaysConfirm (Confirm and Cancel) all call it.
  - TalkBack double-tap (semantics `onClick`) and hardware Enter / DPAD_CENTER on a focused button both reach the same `onClick`, so the Guard covers them. While the button is off, `enabled = !buttons.off` also removes the click action.
  - No `clickable` / `pointerInput` side path exists (pinned by the source test).
  - The approval is never shown in `PromptSheet` (`ChatDock.sheetShows`, `PromptSheet` returns early for an approval).
  - The only callers of `choose` / `confirmAlways` are the dock and the `ChatScreen` adapter.
- **Re-enable tick**
  - `LaunchedEffect(movedAt)` waits until `movedAt + ARM_MS`, re-checking against the clock, then sets `checkedAt` once.
  - `still = accepts(movedAt, checkedAt)` is false right after a new move, because `checkedAt` is older than the new `movedAt`.
  - Nothing runs while the block stays put.
- **Host switch and rotation:** each starts a fresh `remember`, so `placed = null` refuses every tap until 600 ms after the first layout.

### 2. Can it block forever?
I found no source of bounds that change every frame while idle:
- Stack rows are `maxLines = 1` throughout (`StatusStack.kt:173, 228, 250, 255, 297, 300`), so the 1 s `now` tick and step changes keep their heights.
- The 40 % cap is fixed for a fixed composer height.
- The live line and the spinners have a fixed size.
- The countdown changes size only at a digit-count change.
- Transcript scroll and the snackbar stay inside the weighted `Box`, and the banner sits above it.
- `hiddenUnderChild` changes semantics only.
- The keyboard and fold animations are bounded, and the buttons come on 600 ms after the last frame.
- Every cause of a move is a single event (folds, rows, the keyboard, composer rows, link flapping); none repeats per frame.

### 3. RD5c signature and `step`
- **No loop with the cover rule**
  - Hide needs `open`; Raise needs `!open`.
  - Hide keeps the old `layout` (`ChatDock.kt:114-120`), so a frame before `hide()` lands yields an equal `DockStep` and the effect does not run again.
  - `hideSheet` is unconditional (`ChatViewModel.kt:188`), so the Raise always follows.
  - Hide and Raise change no layout input: `dock.approval`, the waiting chip and the stack do not read `open`.
- **No lost approval**
  - A moved approval is either raised, or reset by `current == null` (tested).
  - A covered one is raised when the last window closes.
  - The layout is kept through the non-approval branch (`:129-130`). This can only add one extra hide/raise later, which is the safe side.
- **Rotation**
  - The layout is not saved, so `rearm(null, …)` is false.
  - P19's fresh `placed` and the ViewModel's `onResume` cover that first frame.
- **Consistency:** the stack draws from the same `rowsShown` and fold flags that `layout` uses, and its gate `stackActions` is the same one (pinned).
- **Known cost:** a move during the Always confirm step drops back to step one (as with covers).

### 4. Do the tests guard their titles?
- Yes for the pure rule (`ApprovalStillTest`), the step machine and the frame driver (`ChatDockRd5cTest`), the two real-ViewModel double-tap tests, and the source pins.
- The PM's M11 and M12 were killed.
- Survivor: MINOR-1 (the tick's clock).
- Titles that claim more than they check: NIT-2.
- RD5c's R5 (`DockHost.Chat` literal in the chat branch) is equivalent, as the builder says: that line runs only when `host == Chat`.
