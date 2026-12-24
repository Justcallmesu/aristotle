# RD7b review report

Reviewer: a fresh reviewer, read-only. I did not run Gradle; the PM's gate was running while I reviewed.
Scope: the uncommitted `git diff` on `0fac8e5`, the new `testutil/`, the `spec.md` P21 row, and the `design.md` edit. I checked
the RED claims against the scratch logs (`~/.hermes/profiles/pm/cache/scratch/rd7b-2/r1.log`, `r3.log`).

## Verdict: APPROVE-WITH-FINDINGS

- P20 is wired the way the RD7 advice said. There is exactly one position reading, it sits on the answer rows' column, and it is
  passed only at the guarded call.
- `ApprovalStill` is unchanged. Spacing is identical, except when no button is offered (NIT-5).
- No path keeps the buttons from ever arming, and the change lets through no tap that a real button move used to block.
- The tests guard P20. Under the HEAD `ApprovalDock.kt`, both UI tests fail at their first P20 assertion.
- P21 is correct and stays test-only.

One MAJOR remains. The reading uses *clipped* bounds, so a rows column taller than the block's visible area does not re-arm when it
shifts or scrolls. That is the F5 class again, under narrower conditions. The fix is one line plus one test, and I recommend doing it
before the commit.

## Findings

### MAJOR-1: clipped bounds miss shifts when the rows column is taller than the visible area
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/ApprovalDock.kt:89-91`
(`it.boundsInWindow().roundToIntRect()`); pinned by `ChatRd5dSourceTest.kt:99`

**What the reading sees.** `boundsInWindow()` intersects the rows column with every clipping ancestor. Here the clip is
`verticalScroll`'s clip, which is the block's visible area. Suppose the column is taller than that area and runs past both its top
and its bottom edge. Then the clipped rect equals the visible area. It stays the same while the content shifts or scrolls, so the
buttons stay armed while Allow once, Session or Always slide under the finger. The RD7 advice relied on "a row shorter than the
visible area". Nothing enforces that.

**When it happens (estimate, not run).**
- At font scale 2 with 4 choices, the column is roughly 250–300 dp: the Deny/Allow row at about 60 dp, the later choices wrapping
  to 2 lines at about 112 dp, the Always note at 3–4 lines, and the gaps.
- In landscape the approval's room (`ChatDock.approvalRoom`) is about 200 dp. Landscape is also the only width (≥ 490 dp) where
  F5's 10:00 → 9:59 header re-wrap was measured.
- In portrait with the keyboard up, the room is near that size too.
- So the F5 shift still goes unseen whenever the user has scrolled the block so that the rows straddle both edges. A scroll inside
  the block in that state does not re-arm either. That contradicts `design.md:401`.

**Fix.** Read the unclipped rect:
`placed = ApprovalStill.place(placed, IntRect(it.positionInWindow().round(), it.size), clock())`.
- The window position already includes the scroll offset and every ancestor move. It changes exactly when the rows move.
- A fully hidden column that moves would also re-arm. That is harmless, because a hidden column cannot be tapped.
- It is still one reading, with no new failure mode, so the P20 "two readings" rule holds.

**Test.** Cap the block below the rows column's own height. Scroll so that Allow once is partly above the top edge, then drag
20 dp and assert `allowOnce().assertIsNotEnabled()`. This should be RED on the current code. Then update
`ChatRd5dSourceTest.kt:99` to the new expression.

### MINOR-1: the old-position tap does not prove what it hits
`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/chat/ApprovalDockFontScaleTest.kt:107-110`

The click at `oldCentre` most likely lands in the 12 dp gap between the Deny/Allow row and the later choices. The reasoning, from
Material metrics at 2× (not run):
- Allow once is about 56 dp tall and moves up 36 dp.
- The old centre is therefore about 8 dp below the button's new bottom.
- The gap below the row is `Spacing.m` = 12 dp, so the old centre falls inside it.

If the click hits nothing, the assertion at :110 passes whether or not P20 exists. The escalation hazard that the RD7 advice asked
to exercise (the old point now lies on Session or Always) is then not exercised. The test still fails without P20 (`r1.log`: the
first failure is at the current line 103), but because of :102-103 and :106, not because of this tap.

**Fix.** Assert the target first, for example
`rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().any { it.boundsInRoot.contains(oldCentre) }`.
If nothing is clickable there, tap the centre of the later choice that now covers Allow once's old rows instead.

### NIT-1: the build report swaps the two RED messages
`docs/redesign-v3/runs/RD7b/build-report.md:56-57`

The report gives F5 "is not enabled" and the capped-scroll test "a tap on the frame of the shift is dropped". It is the other way
round:
- `r1.log:81` fails at scratch `FontScaleTest:100`. That is the current :103, which carries the "frame of the shift" message.
- `r1.log:84` fails at scratch `UiTest:224`. That is the current :227, `assertIsNotEnabled`.

The scratch test files are 3 lines shorter because they predate the P21 wiring. Both tests are genuinely RED; only the report text
is wrong.

### NIT-2: the clock pin reads raw source, comments included
`ChatRd5dSourceTest.kt:114`

`assertContains(source(...))` would also pass if the real declaration were changed and the old line were left in a comment. Use
`code(source("ApprovalDock.kt"))`, as the neighbouring tests do.

Related: the `provides` scan covers only `src/main` (:115). There is no `src/debug` today. If one is added, it ships in the installed
`app-debug.apk` and is not scanned. Scanning `src/` minus `test*`/`androidTest*` would cover that.

### NIT-3: the rows check does not prove the rows are *inside* the column
`ChatRd5dSourceTest.kt:103-108`

`substringAfter("Column(measured, …) {")` only shows that the three lines come after the column opens. A
`Column(measured…) {}` followed by the rows would still pass. The UI tests would catch it, so this is low risk.

### NIT-4: the `ui-test-manifest` dependency is inert, and its comment overstates it
`android/app/build.gradle.kts:166-167`

The build report's own analysis (`build-report.md:15-20`) shows that Robolectric reads `apk-for-local-test.ap_`, built from the main
debug manifest. The activity now comes from `RegisterComposeActivityRule`, not from this dependency. Its only effect is an entry in
the unused merged unit-test manifest. P21 says to keep it, so either:
- reword the comment, e.g. "kept only for the merged unit-test manifest; Robolectric gets the activity from
  RegisterComposeActivityRule"; or
- ask the PM whether to drop it.

### NIT-5: an empty rows column adds 12 dp
`ApprovalDock.kt:159`

The column is always emitted. When `buttons.main`, `buttons.later` and `confirming` are all empty, `spacedBy(Spacing.m)` still puts
a 12 dp gap before the zero-height column. That happens when `choices` maps to nothing (`Prompts.kt:92` drops unknown strings).
Before this change, nothing followed the reason. It is cosmetic and rare.

## FYI

- The PM's mutant M15 (`pm-gate-mut.sh`) removes the measurement entirely. The buttons then never arm, so every UI test dies for a
  trivial reason. That mutant does not test P20 itself. A sharper mutant puts the reading back on `Block(modifier = …)`: that is
  what `r1.log` effectively did, and it kills exactly the F5 and capped-scroll tests.
- The `spec.md` P19 row still says only "transcript scroll does not move the dock". `design.md` now records the scroll-inside cost,
  but the spec does not.
- `placed` is not keyed on the prompt, so a new prompt whose rows sit at the same bounds keeps the old timestamp. This is not new
  (HEAD behaved the same for the block), and T12b arms new prompts.

## Checks from the brief

1. **P20, approval safety**
   - **One reading:** `onGloballyPositioned` appears once (`ApprovalDock.kt:89`), on the column at `:159`, and is passed only at the
     guarded call (`:92`). `Withdrawn` gets none, as before, and its actions are not guarded, also as before.
   - **Each way the buttons can move:**
     - A block move, the keyboard, font scale and stack changes all move the block, and the rows are its descendants, so these
       re-arm.
     - A content shift and a scroll inside a capped block re-arm only while the rows column is shorter than the visible area
       (MAJOR-1).
   - **Never arming:** I found no path.
     - The countdown sits in the header FlowRow, outside the column.
     - The column holds only buttons and static text.
     - `buttons.off` toggles only `enabled`. `ChatDock.buttons` builds `main`, `later` and `confirming` without `still`
       (`ChatDock.kt:172-181`), so arming cannot change the column's size and loop.
   - **Spacing:** the outer `spacedBy(m)` sits between the reason and the column, and the inner `spacedBy(m)` sits between the
     rows. That gives the same offsets as before, and horizontal alignment and width are unchanged. The one exception is NIT-5.
   - **New accepted taps:** only when the block's bounds change while the rows hold their window position. That is P20's intent,
     because the thing tapped did not move. Every case where the rows move, and are visible or partly visible, still re-arms,
     subject to MAJOR-1's clamping.
2. **Tests**
   - **F5 flip:** the tap-time guard on the shift frame (`:102-103`), the disabled state (`:106`, `:111`), and armed at 700 ms
     (`:113-117`). The timing has margin: it is well under 600 ms even if `click` advances the clock.
   - **Capped scroll** (`ApprovalDockUiTest.kt:201-237`): the block is unchanged, Allow once has moved, then disabled, then armed
     after 700 ms. The drag ends without a fling.
   - **Would they fail if P20 were undone?** Both do (`r1.log:80-84`). The old-position tap is weak (MINOR-1).
   - **`ChatRd5bSourceTest.kt:87`:** the edit is justified. The call string had to gain `measured`, and it still pins `still` and
     `guarded`.
   - **`ChatRd5dSourceTest`:** the count of 1 and the new "block not measured" pin are both sound.
3. **MINOR-1 pin and NIT-4**
   - Both are real, with RED shown:
     - `r1`/`r2` show the default mutated and an app-side provider;
     - `r3.log:56` shows the missing `selectableGroup`, with the selector `('Chats').parent`.
   - The actions' `!selectableGroup` check reaches the outer bar node, so it is not a tautology either.
   - Small gaps are covered in NIT-2.
4. **P21**
   - `RuleChain.outerRule(Register).around(compose)` registers the activity before `ActivityScenarioRule` launches it.
   - The Robolectric sandbox is up before rules run, and the shadow package manager resets per test.
   - The rule lives under `src/test` only. No `src/debug` or `src/androidTest` exists, and nothing in `src/main` references it.
   - `ui-test-manifest` is `testImplementation` only (`build.gradle.kts:167`; it is the only reference besides `libs.versions.toml:49`).
   - The build report's APK greps show 0. The dependency itself is now inert (NIT-4).
5. **`design.md:398-401`, the P19 cost sentence**
   - It is accurate: "transcript scroll does not move the dock, but scrolling inside a height-capped approval re-arms it too."
   - It stops being fully true in the MAJOR-1 case, and fixing MAJOR-1 makes it unconditional.
