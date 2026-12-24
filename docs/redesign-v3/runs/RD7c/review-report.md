# RD7c review report

Reviewer: a fresh reviewer, read-only. I did not run Gradle. Scope: the RD7c part of the uncommitted diff on `0fac8e5`
(`ApprovalDock.kt`, `ApprovalDockUiTest.kt`, `ApprovalDockFontScaleTest.kt`, `ChatRd5dSourceTest.kt`, `build.gradle.kts` comment,
`RD7b/build-report.md:56-57`). I checked the RED claims against `~/.hermes/profiles/pm/cache/scratch/rd7c/` (`mutate.py`, `r1.log`,
`r2.log`, `r3a.log`, `r3b.log`, `gate.log`).

## Verdict: APPROVE-WITH-FINDINGS (nits only, none blocking)

- RD7b MAJOR-1 is closed. The reading is unclipped, it is still the only reading, and it cannot keep the buttons from arming.
- NIT-5 is correct. No path shows a button without the measured column.
- The new tests guard what they claim. The RED evidence matches the line numbers:
  - `r1.log:81-82`: the MAJOR-1 test fails at `:264` under the clipped reading.
  - `r2.log:149-152`: the new tap fails at its own assertion, `F5NewTapMutantTest:114` (tree `:118`). RD7b's old tap passes that
    assertion and fails only at the next line (`F5OldTapMutantTest:112`, tree `:119`).
- `gate.log:91` shows BUILD SUCCESSFUL.
- All RD7b findings are closed (see "RD7b items" below). Three nits follow, plus FYIs.

## Findings

### NIT-1: `braced` hides a missing opening and blames the rows instead
`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/chat/ChatRd5dSourceTest.kt:33-34`, used at `:117-118`

If the opening string is not found, `braced` returns `""`. The test then fails with
`missing: if (buttons.main.isNotEmpty()) DenyAllowRow(...)`, although the rows are still there and only the `if`/`Column` header
changed.
- Harmless changes all trip it and send the reader to the wrong line: ktlint re-wrapping, `Column(modifier = measured, …)`, swapped
  `||` operands, or pulling the condition into a `val`.
- Exact-string pins are the established style of this file, so the brittleness alone is acceptable. The misleading message is the
  part worth fixing.
- Fix: in `braced`, fail with `error("not found: $opening")` instead of returning `""`.

### NIT-2: the `boundsIn` ban covers the whole file
`ChatRd5dSourceTest.kt:114`

`text.contains("boundsIn")` rejects any `boundsInRoot`, `boundsInParent` or `boundsInWindow` anywhere in `ApprovalDock.kt`, not just
in the still-check reading.
- `:112` already pins the exact unclipped expression, and `:106` pins the count of one `onGloballyPositioned`. Together they rule out
  the clipped reading.
- The ban adds little, and it would block a legitimate, unrelated use later.
- Optional: drop it, or limit it to the body of the `measured` lambda.

### NIT-3: one KDoc still says "the block"
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ChatDock.kt:53`

`ApprovalButtons.off` is documented as "the block has not held still that long, P19". RD7c updated every `ApprovalDock.kt` KDoc to
"the answer rows" (`:58-59`, `:106-118`) but missed this one. Suggested wording: "or the answer rows have not held still that
long, P19/P20".

## Checks from the brief

1. **`ApprovalDock.kt:88-92`, the unclipped reading**
   - **Right reading for P20:** yes. `positionInWindow()` sums every ancestor offset, including the `verticalScroll` offset, so it
     changes exactly when the rows move. `size` changes when the rows' own layout changes, for example when the confirm step
     replaces Deny/Allow (D38). Clipping no longer collapses the rect to the viewport.
   - **One reading:** yes. `onGloballyPositioned` appears once (`:90`) and is applied once, on the rows column (`:161`). The source
     test pins both (`ChatRd5dSourceTest.kt:106`, `:116`).
   - **Jitter: no path keeps the buttons from arming.**
     - Layout positions are whole px. `positionInWindow` is fractional only under an ancestor `graphicsLayer` transform. A static
       transform rounds to the same value every pass, so `.round()` cannot flap. An animating one is a real move, and re-arming
       for it is correct.
     - `onGloballyPositioned` fires only when the placement changes, not every frame.
     - Nothing inside the column changes size on its own. `buttons.off` toggles only `enabled`, and `ChatDock.buttons` builds
       `main`, `later` and `confirming` without `still` (`ChatDock.kt:172-182`). So arming cannot resize the column, and there
       is no feedback loop.
     - The countdown sits outside the column, in the header `FlowRow`. It uses `m:ss` with tabular digits, so it re-wraps only
       when the digit count changes (10:00 → 9:59). That is a single shift.
     - A scroll inside the docked command is in a fixed-height box, so it does not move the rows.
     - A fully hidden column that moves re-arms. That is harmless, because a hidden column cannot be tapped.
2. **NIT-5 (`ApprovalDock.kt:160-166`)**
   - **No buttons without the reading:** every button and the confirm step are drawn only inside the measured column, and the
     column exists whenever one of them is offered.
   - **Absent reading:** this happens only when nothing is offered, or in `Withdrawn`, whose actions were never guarded. `still`
     then keeps its last value, but no answer button exists to use it.
   - **The column coming back:** this happens on a new prompt, since `confirming` keeps the column. It produces a fresh rect
     (re-arms) or an identical one (keeps the old timestamp). The identical case is the pre-existing "`placed` not keyed on the
     prompt" FYI, covered by T12b's per-prompt arm.
   - **No loop:** whether the column exists does not depend on `still`.
3. **Tests**
   - **`ApprovalDockUiTest.kt:238-275` (the straddle scroll)**
     - `Block` is a bare `Surface` (`Block.kt:11-12`), and the padding sits inside the scroll. So the clip equals `block()`, and
       the straddle checks (`:255-256`, `:263`) prove the clipped rect is constant across the second drag. That is exactly the
       MAJOR-1 case.
     - `:257` proves the buttons were armed before the drag.
     - The drag ends after a 100 ms pause, so no fling.
     - The margins hold whether or not the touch slop scrolls: after the second drag the rows still pass the bottom edge by
       about 14 dp in the worst case. The `:263` assertion would catch it if they did not.
     - The timing has margin: about 670 ms at `:270`, about 370 ms at `:267`.
   - **`ApprovalDockFontScaleTest.kt` (`laterChoiceOver` and the tap, `:97`, `:112-119`, `:176-182`)**
     - `:115` proves that exactly one clickable node, the chosen later choice, lies under the tap point.
     - `r2.log` shows the tap records `Always` without P20. So it now exercises the escalation hazard that RD7b's tap missed.
   - **Source-test helper (`ChatRd5dSourceTest.kt:32-43`, `:112-134`):** sound, apart from NIT-1 and NIT-2. Two smaller gaps:
     - `braced` does not skip `'{'` char literals or raw strings. There are none in `ApprovalContent`.
     - The `src/` scan of shippable source sets (`:131-134`) is correct, and R3a shows it RED for a `src/debug` provider.
4. **RD7b items**
   - MAJOR-1: closed.
   - MINOR-1: closed.
   - NIT-1: fixed (`RD7b/build-report.md:56-57` now match `rd7b-2/r1.log`).
   - NIT-2: done, with RED (R3a, R3b).
   - NIT-3: done, with RED (R3a, R3b).
   - NIT-4: the comment is accurate (`build.gradle.kts:166-167`).
   - NIT-5: done.
   - FYI on the P19 spec row: the PM added the scroll-inside cost (`spec.md:51`).
   - Still open, and not RD7c's scope: `placed` is not keyed on the prompt (RD7b FYI).

## FYI

- **The MINOR-1 tap is dropped by the disabled button, not the Guard.** At `:116` the buttons have already redrawn as off.
  That is the real user path, and the Guard's tap-time check is covered separately by the semantic click at `:107`.
- **`size` is the untransformed size.** A pure scale animation whose pivot sits exactly on the column's top-left corner would go
  unseen. The old `boundsInWindow` would have seen it. This is theoretical: nothing in the app scales around that corner.
- **Overscroll stretch is draw-only.** It moves the rows visually without re-arming. That is unchanged from HEAD and RD7b, it is
  small, and it ends on lift.
- **The PM's `/*M16*/` mutation marker:** it was not present in the file when I read it, and I did not consider it.
