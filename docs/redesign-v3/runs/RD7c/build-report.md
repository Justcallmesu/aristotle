# RD7c build report: MAJOR-1 (unclipped rows rect), MINOR-1 (a real old-place tap), nits

Base 0fac8e5 plus the uncommitted RD7b diff, kept. No commits, no git checkout/restore/stash/reset, no adb. `spec.md` not edited.

## Gate (in tree)

`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: **exit 0**, BUILD SUCCESSFUL in 13m 15s.
- lintDebug: passed. assembleDebug: passed.
- testDebugUnitTest: 2042 tests (RD7b had 2041; +1 for the MAJOR-1 test), 0 failures, 0 errors, 0 skipped.

## Items

### 1. MAJOR-1: the still-check reads the rows' unclipped rect
- **Change:** `ApprovalDock.kt:91`
  - Now `placed = ApprovalStill.place(placed, IntRect(it.positionInWindow().round(), it.size), clock())`.
  - One-line why at `:89`. Imports `positionInWindow` and `round` replace `boundsInWindow` and `roundToIntRect`.
  - KDoc wording at `:106` and `:111` says "unclipped rect". `ApprovalStill` logic is unchanged, and it is still the one
    `onGloballyPositioned`.
- **Test:** `ApprovalDockUiTest.kt:238-275`, `MAJOR-1 answer rows taller than the capped block re-arm when a scroll moves them, though their visible part stays the block`. Helpers `drag` (`:277-289`), `rowsTop`/`rowsBottom` (`:291-296`).
  - Setup: 4 choices plus a long reason. The block is capped 80 dp under the rows' own height (Allow once top to the Always
    note bottom).
  - A first drag scrolls Allow once 30 dp above the block's top. After 700 ms the test asserts the rows run past both
    edges and Allow once is enabled.
  - A 20 dp drag then follows. The test asserts the block did not move, Allow once moved, and the rows still straddle
    both edges. Then:
    - `assertIsNotEnabled`;
    - a semantic click records nothing;
    - still disabled at +400 ms;
    - enabled at +700 ms;
    - the click answers `Once`.
  - `ChatRd5dSourceTest.kt:112` pins the new expression. `:114` fails if `boundsIn` appears anywhere in the file's code.
- **RED (scratch R1):** the tree with only the reading put back to `it.boundsInWindow().roundToIntRect()`.
  - The new test fails at `ApprovalDockUiTest.kt:264` (`allowOnce().assertIsNotEnabled()` after the 20 dp drag) with
    `Failed to assert the following: (is not enabled) … Role = 'Button'`.
  - The pin fails with `missing: placed = ApprovalStill.place(placed, IntRect(it.positionInWindow().round(), it.size), clock())`.
  - 13 tests, 2 failed. The other P20 tests (F5, the RD7b capped scroll) pass under the clipped reading: their rows are
    shorter than the visible area, which is why they missed this.

### 2. MINOR-1: the old-place tap lands on a clickable answer
- **Change:** `ApprovalDockFontScaleTest.kt`
  - `:97` keeps Allow once's shown bounds before the shift (`oldAllow`).
  - `laterChoiceOver` (`:176-182`) finds the later choice whose shown bounds overlap `oldAllow` after the shift and returns
    the centre of the overlap. It errors if none overlaps.
  - `:113-118`:
    - asserts the clickable nodes at that point are exactly that choice (`listOf(label)`);
    - clicks there;
    - asserts nothing is sent.
  - `allowCentre()` is removed, and `LATER` labels are added at `:201`.
- **What it hits:** **Always allow**, the escalation case.
- **RED (scratch R2):** HEAD `ApprovalDock.kt` (block measured, no P20) under two copies of the F5 test. Both copies drop
  the earlier P20 checks (the frame-of-shift semantic click and the first `assertIsNotEnabled`) so the run reaches the
  tap.
  - `F5NewTapMutantTest` (RD7c's tap) passes the "a clickable answer is there" check, then fails at the tap's assertion:
    `a tap at Allow once's old place is dropped expected:<[]> but was:<[Always]>`.
  - `F5OldTapMutantTest` (RD7b's tap at the old centre) passes that same assertion with nothing recorded. It fails only one
    line later, at `assertIsNotEnabled`. This confirms the reviewer's finding: the RD7b tap hit nothing.

### 3. Nits
- **NIT-1:** `RD7b/build-report.md:56-57` swapped back:
  - F5 → `a tap on the frame of the shift is dropped … but was:<[Once]>`;
  - capped scroll → `(is not enabled)`.
  - This matches `rd7b-2/r1.log:80-84` (FontScaleTest:100 is the current :103; UiTest:224 is the current :227).
- **NIT-4:** `build.gradle.kts:166-167`. The comment now says:
  - the dependency's only effect is ComponentActivity in the merged unit-test manifest, which Robolectric does not read;
  - `RegisterComposeActivityRule` registers the activity;
  - as `testImplementation` it stays out of every APK.
  - The dependency is kept.
- **NIT-5:** `ApprovalDock.kt:159-166`. The rows column is emitted only when `buttons.main`, `buttons.confirming` or
  `buttons.later` offers something, so no 12 dp gap follows the reason when no button is offered.
  - Pinned by `ChatRd5dSourceTest.kt:117`: the column must sit inside that `if`.
  - When the column is absent, nothing is measured and nothing can be tapped.
- **NIT-2 (done, small):** `ChatRd5dSourceTest.kt:129-134`.
  - The clock pin now reads `code(source(…))`, so a commented-out copy no longer satisfies it.
  - The `provides` scan walks every source set under `src/` except `test*`/`androidTest*`, so `src/debug`, `src/release`
    and flavours are covered.
  - RED (scratch R3b): default changed to `System::currentTimeMillis` with the old line left in a comment →
    `missing: internal val LocalApprovalClock = … { SystemClock::uptimeMillis }`.
  - RED (scratch R3a): a provider in `src/debug/…/DebugProvides.kt` →
    `only tests may provide LocalApprovalClock expected:<[]> but was:<[DebugProvides.kt]>`.
- **NIT-3 (done, small):** `ChatRd5dSourceTest.kt:32-43` adds `braced(text, opening)`, a brace-matched body.
  - `:117-118` takes the body of the "any button" `if`, then the body of `Column(measured, …) {`, and asserts the three
    rows are inside it.
  - RED (scratch R3a): `Column(measured, …) {}` followed by the rows →
    `missing: if (buttons.main.isNotEmpty()) DenyAllowRow(prompt.key, buttons, actions)`.
  - RED (scratch R3b): the column back outside the `if` (NIT-5 undone) → the same message.

## GREEN before the gate
Targeted tree run, exit 0, all passing:

| Test class | Tests |
|---|---|
| ApprovalDockUiTest | 7 |
| ApprovalDockFontScaleTest | 1 |
| ChatRd5dSourceTest | 5 |
| ChatRd5bSourceTest | 10 |
| ChatV3LayoutTest | 8 |
| ApprovalStillTest | 10 |

## Deviations
- The RED runs used a fresh scratch copy, `~/.hermes/profiles/pm/cache/scratch/rd7c/`:
  - an rsync of `android/` without build dirs, plus `docs/quotes.json` and `CHANGELOG.md`;
  - HEAD's `ApprovalDock.kt` for R2 via `git show`;
  - mutants built by `mutate.py`;
  - scripts `red.sh` (R1, R2) and `red-src.sh` (R3a `rows debug`, R3b `always clock`);
  - logs `r1.log`, `r2.log`, `r3a.log`, `r3b.log`, `targeted1.log`, `gate.log`.
- The MINOR-1 RED needs the earlier P20 checks removed. Under HEAD, those checks fail before the tap, so the tap could
  not be tested without dropping them.
- MAJOR-1's test scrolls rather than re-wrapping the header (the brief allows either). The reviewer suggested the
  scroll, and it makes the straddle deterministic at the default font scale.
- The new test's `drag` adds the touch slop to the distance. The straddle assertions keep the test valid even if the
  slop is not subtracted, with 20 dp or more of margin on each edge.
- The `ApprovalDockUiTest`/`ApprovalDockFontScaleTest` `createComposeRule` deprecation warnings are unchanged.
- P19 row "scroll-inside cost" in `spec.md`: left for the PM, per the brief.
