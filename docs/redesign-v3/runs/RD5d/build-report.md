# RD5d — approval taps need a still position (P19): build report

Status: **built. Full gate GREEN in the tree** (245 classes / 2016 tests / 0 failures). No commit. Base `c57d218`.
`PromptSheetState` / `PromptSheetLogic` / `ChatViewModel` are unchanged; no `hide()` / `openSheet()` call was added.

Scratch (`~/.hermes/profiles/pm/cache/scratch/`):
- RED tree `rd5d-red/` (`rd5d-red-setup.sh`, `rd5d-red-step2.sh`, `rd5c-extras.sh` for CHANGELOG / quotes); logs `rd5d-red1.log`, `rd5d-red2.log`.
- Mutants: `rd5d-mut/` (`rd5d-mut-setup.sh`, `rd5d-mutate.py`), results `rd5d-mutants.txt`, logs `rd5d-mut-logs/`.
- Tree runs: `rd5d-green1.log` (ui.chat), `rd5d-gate.log` (full gate, `rd5d-gate.sh`).

## Files
- Main (`ui/chat`): `ApprovalDock.kt` (the rule, the measurement, the tick, the tap guard), `ChatDock.kt` (`buttons(…, still)`).
- Tests (`ui/chat`): new `ApprovalStillTest.kt` (9), `ChatRd5dSourceTest.kt` (4). Changed for the new `still` argument only:
  `ChatDockRd5bTest.kt` (calls pass `still = true`), `ChatRd5bSourceTest.kt`, `ChatV3LayoutTest.kt` (pins).
- `docs/design.md` §5 Approval dock: one sentence ("Still = tappable", P19).

## Mechanism
- `ApprovalStill` (pure, in `ApprovalDock.kt`):
  - `Placed(bounds: IntRect, at: Long)`;
  - `place(before, bounds, now)`: same bounds → `before` (same instance, same time); new bounds → `Placed(bounds, now)`;
  - `accepts(lastMovedAt: Long?, now) = lastMovedAt != null && now - lastMovedAt >= PromptSheetLogic.ARM_MS`;
  - `Guard(actions, still)`: a `PromptActions` that drops `choose`, `confirmAlways` and `cancelAlways` while `still()` is
    false and forwards everything else.
- `ApprovalDock`:
  - `Block(modifier = modifier.fillMaxWidth().onGloballyPositioned { placed = ApprovalStill.place(placed, it.boundsInWindow().roundToIntRect(), SystemClock.uptimeMillis()) })`.
    The reading sits on the block itself (after the caller's padding), so it sees every move of the block, whatever
    caused it. Both call sites (chat dock, over the subagent page) get it; a host switch is a fresh `remember`, so it
    starts at "never placed".
  - Look: `still = ApprovalStill.accepts(movedAt, checkedAt)` goes into `ChatDock.buttons(prompt, sheet, answerable, still)`,
    whose rule is now `promptBusy || !promptArmed || !still`. So `off` also covers the Always confirm step (`AlwaysConfirm(prompt.key, buttons.off, …)`).
  - Tick: `LaunchedEffect(movedAt)` delays until `movedAt + ARM_MS`, then sets `checkedAt`; one recomposition turns the
    buttons on. It restarts only when `movedAt` changes. While the block stays put, `place` returns the same
    instance, so the state write is a no-op: no recomposition, no loop.
  - Taps: `ApprovalContent` gets `Guard(actions) { accepts(placed?.at, SystemClock.uptimeMillis()) }`, checked at tap
    time. `Withdrawn` keeps the raw actions (its Close is not an answer).
- Clock: `SystemClock.uptimeMillis()`, used only against itself. The ViewModel's arm clock is untouched.

## "Blocked forever" check (brief's stop condition)
Nothing found that changes the block's bounds every frame while idle:
- the countdown in the block ticks once a second, in `tnum` digits on one line, so its width and the block height hold;
- the block's own `verticalScroll` scrolls content inside the block, not the block;
- transcript scroll and new messages sit above the dock in their own weighted `Box`; the dock's top is fixed by the
  composer and the dock area height;
- `adjustResize` (manifest), so the keyboard resizes the window rather than panning it.
Animations (keyboard, 300 ms fold) move the block every frame while they run; the buttons arm 600 ms after the last
frame (`anAnimationKeepsTheButtonsOffUntil600msAfterItSettles`). If some cause did move the block every frame
indefinitely, the buttons would stay off; I found none, but this is reasoned from code, not seen on a device.

## Tests
`ApprovalStillTest` (pure):
- `aBlockNeverPositionedRefusesEveryTap`;
- `aTapCountsFrom600msAfterTheLastMove`: t → refuse, t+599 → refuse, t+600 → accept;
- `theFirstPlacementStartsTheTime`;
- `aSecondMoveResetsTheTime`: move at t+400, t+600 and t+999 refuse, t+1000 accepts;
- `oneWholePixelOrASizeChangeIsAMove`: 1 px down, 1 px right, 1 px taller;
- `layoutPassesAtTheSameBoundsKeepTheTimeSoAStillBlockArms`: 600 passes at the same bounds → same instance, accepts;
- `anAnimationKeepsTheButtonsOffUntil600msAfterItSettles`: 15 frames of 20 px;
- `theDockButtonsLookOffUntilTheBlockIsStill`: `ChatDock.buttons(…, still = false).off` (also on the confirm step), still does not override the arm;
- `aRefusedTapDoesNothing`: Guard refusing → no call to the real actions for Deny, Allow once, Session, Always, Confirm, Cancel; accepting → all six forwarded;
- `theGuardAsksTheClockAtTapTime`: never placed / +599 dropped, +600 sent, a new move then drops the next taps.

`ChatRd5dSourceTest`:
- `everyAnswerButtonOfTheDockGoesThroughTheStillRule`: counts the button calls in `ApprovalDock.kt` (code without
  strings / comments) and requires exactly `DenyAllowRow: OutlinedButton, Button`, `LaterChoices: TextButton,
  TextButton`, each with `enabled = !buttons.off,` and `onClick = { actions.choose(…) }`; `AlwaysConfirm`'s 2 buttons
  with `enabled = !busy,` and the guarded actions; `ApprovalContent` passes `buttons.off` and its `actions` on; no
  `clickable` / `selectable` / `toggleable` / `pointerInput` in the file.
- `theButtonsGetTheStillRuleInTheirLookAndAtTapTime`: `still`, the `Guard`, the one `ApprovalContent(…, still), guarded)`, and the `|| !still` in `ChatDock.buttons`.
- `theBlockItselfIsMeasuredInTheWindow`: exactly one `onGloballyPositioned`, inside the `Block(` modifier, writing
  `ApprovalStill.place(placed, it.boundsInWindow().roundToIntRect(), SystemClock.uptimeMillis())`.
- `theButtonsTurnOnByOneTickAfterTheLastMove`: the `LaunchedEffect(movedAt)` tick, no `while (true)` / `withFrameNanos`.

## RED evidence
1. Base `ApprovalDock.kt` / `ChatDock.kt` (`git show c57d218:…`) with this round's tests: compile RED
   (`rd5d-red1.log`): `Unresolved reference 'ApprovalStill'`, `No parameter with name 'still' found`.
2. Base main files and base tests plus only `ChatRd5dSourceTest`: 3 of 4 fail by assertion (`rd5d-red2.log`, 328 tests, 3 failed):
   - `theButtonsTurnOnByOneTickAfterTheLastMove` ("missing: var placed by remember { mutableStateOf<ApprovalStill.Placed?>(null) }");
   - `theBlockItselfIsMeasuredInTheWindow` ("one position reading expected:<1> but was:<0>");
   - `theButtonsGetTheStillRuleInTheirLookAndAtTapTime` ("missing: val still = ApprovalStill.accepts(movedAt, checkedAt)").
   `everyAnswerButtonOfTheDockGoesThroughTheStillRule` holds at base (the buttons already follow `buttons.off`); its
   RED is mutants S7, S8, S10, S11.

## Own mutants (`rd5d-mutants.txt`): 18 run, 18 KILLED
| # | Mutant | Killed by |
|---|---|---|
| S1 | `|| !still` dropped from `ChatDock.buttons` (the AND) | `theDockButtonsLookOffUntilTheBlockIsStill` + 2 source |
| S1b | dock passes `still = true` | 3 source tests |
| S2 | off-by-one `> ARM_MS` | 6 `ApprovalStillTest` (t+600 cases) |
| S2b | off-by-one `>= ARM_MS - 1` | 5 `ApprovalStillTest` (t+599 cases) |
| S3 | bounds not updated (`before ?: Placed(…)`) | `aSecondMoveResetsTheTime`, animation, 1 px, source |
| S3b | dock keeps the first place only | `theBlockItselfIsMeasuredInTheWindow` |
| S3c | every layout pass restarts the time | `layoutPassesAtTheSameBounds…`, source |
| S4 | never positioned accepted | `aBlockNeverPositionedRefusesEveryTap`, guard test |
| S5 / S5b | Guard forwards `choose` / `confirmAlways` regardless | `aRefusedTapDoesNothing`, `theGuardAsksTheClockAtTapTime` |
| S5c | `ApprovalContent` gets the raw actions | 2 source tests |
| S6 | position reading deleted (labelled "on the inner Column" in the txt) | `theBlockItselfIsMeasuredInTheWindow` |
| S6b | position reading moved to the inner `Column` | `theBlockItselfIsMeasuredInTheWindow` |
| S7 | Deny `enabled = true` | 2 source tests |
| S8 | `AlwaysConfirm(prompt.key, false, …)` | 2 source tests |
| S9 | tick keeps looping while still | `theButtonsTurnOnByOneTickAfterTheLastMove` |
| S10 | a new dock button without the rule | `everyAnswerButtonOfTheDockGoesThroughTheStillRule` |
| S11 | Always confirm's Confirm `enabled = true` | `everyAnswerButtonOfTheDockGoesThroughTheStillRule` |

## Gate
- `testDebugUnitTest --tests 'io.github.justcallmesu.aristotle.ui.chat.*'` in the tree: BUILD SUCCESSFUL (`rd5d-green1.log`).
- Full gate once in the tree, `./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: **BUILD
  SUCCESSFUL** in 14 m 14 s (`rd5d-gate.log`). 245 classes, 2016 tests, 0 failures, 0 errors. The only lint hit in
  `ui/chat` is the existing one in `Composer.kt`; none in `ApprovalDock.kt` / `ChatDock.kt`.
- `git status`: only the files listed above, plus the PM's untracked `docs/redesign-v3/runs/commit-rd5c.sh` (untouched).

## Deviations
1. **A tap-time check besides the look** (`ApprovalStill.Guard`). The brief has the buttons' `enabled` carry the rule.
   But `onGloballyPositioned` runs after layout, and the recomposition that turns the buttons off comes on the next
   frame; input for that frame is dispatched before it recomposes. So one tap right after a move could still hit an
   enabled button. The guard reads the position state at tap time, so that tap is dropped too (no send, no state change).
2. **`ChatDock.buttons` got a `still` parameter** (no default), rather than ANDing inside `ApprovalDock`. The rule stays
   one line in one pure function; the existing `ChatDockRd5bTest` calls pass `still = true`.
3. **Cancel on the Always confirm step is held too.** It already shared `buttons.off` with Confirm, so it keeps doing so,
   and the Guard drops its tap while moving. A mis-tap there is harmless either way.
4. **No device or emulator check** (no UI test harness yet, P18 / RD7). The timing and "not blocked forever" claims are
   reasoned from code and the pure tests.
