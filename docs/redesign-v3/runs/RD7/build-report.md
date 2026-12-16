# RD7 build report

Base `0d504c1`. Nothing committed. Scratch evidence lives in `~/.hermes/profiles/pm/cache/scratch/`: `rd7-red/run-*`, `rd7-full/run-*`, `rd7-gate.log` and `rd7-probe/`.

**Stop-and-report (F5): the condition is met.** At font scale 2.0, content can shift inside the height-capped approval block while the block stays put, and the buttons stay armed. Nothing was fixed; the PM decides. Details are under F5.

## Dependencies (test-only, P18)

| Alias | Artifact | Version | Scope | Why this version |
|---|---|---|---|---|
| `androidx-compose-ui-test-junit4` | `androidx.compose.ui:ui-test-junit4` | 1.11.4 (from BOM 2026.06.01, no version in the catalog) | testImplementation | The BOM pins it, so it matches the app's Compose |
| `androidx-compose-ui-test-manifest` | `androidx.compose.ui:ui-test-manifest` | 1.11.4 (BOM) | debugImplementation | Same as above; the brief puts it in debug |
| `robolectric` | `org.robolectric:robolectric` | 4.18.1 | testImplementation | Newest stable; runs SDK 36 (compileSdk/targetSdk); needs JDK ≥ 21 (JDK 27 here) |
| `robolectric-android-all` | `org.robolectric:android-all-instrumented` | `16-robolectric-13921718-2-i7` | `robolectricRuntime` (test runtime only) | The SDK 36 jar that 4.18.1 loads, resolved by Gradle so `--offline` works |
| `kotlinx-coroutines-test` | `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.9.0 | testImplementation | F1's virtual-time dispatcher; the version ui-test already brings (no new resolve) |

None of these conflicts with AGP 9.4.1, Kotlin 2.4.21 or the BOM. Robolectric runs Compose here: every UI test executes.

Build wiring in `app/build.gradle.kts`:
- `testOptions.unitTests.isIncludeAndroidResources = true`
- a `robolectricRuntime` configuration and a `syncRobolectricJars` Sync task into `build/robolectric-deps`
- system properties `robolectric.offline=true` and `robolectric.dependency.dir`

`app/src/test/resources/robolectric.properties`: `sdk=36`, `application=android.app.Application`.

## F4: injectable clock (the only production change)

In `ApprovalDock.kt`, `internal val LocalApprovalClock = staticCompositionLocalOf<() -> Long> { SystemClock::uptimeMillis }`. Every P19 read in `ApprovalDock` now goes through `clock()`:
- the two reads in the redraw tick (old `:68` and `:71`)
- the tap guard
- the placement in `onGloballyPositioned`

The default is the same uptime clock, so behaviour is unchanged. `ChatRd5dSourceTest`, which checks the source text, had 2 expected lines changed from `SystemClock.uptimeMillis()` to `clock()` (guard, placement), and 2 lines added (`var now = clock()`, `now = clock()`).

## Tests and RED evidence

All tests are JVM tests in `src/test`, using Robolectric and `createComposeRule`, with `mainClock.autoAdvance = false`. Time moves only through `advanceTimeBy` and `advanceTimeByFrame`; there are no sleeps.

RED runs use a scratch copy of `android/` (`scratch/rd7-red/android`). The script `rd7-red.sh <set>` rsyncs the tree's sources into it, applies one mutant set with `sed`, and runs the guarding tests. The diff of each mutant and its results are in `run-<set>/`. git was never used.

### `ui/chat/ApprovalDockUiTest` (5 tests, 411×891 dp)

| Test | Guards |
|---|---|
| a tap inside 600 ms of the block appearing is dropped, after 600 ms Allow once answers exactly once | P19 arming. At 300 ms both buttons are disabled and taps on them record nothing. At 700 ms Allow once is enabled and records `[Once]` exactly once. |
| a layout change below the block moves it and re-arms the 600 ms | P17/P19 re-arm on a layout change. A 48 dp spacer appears; the test asserts the block's bounds changed. At +500 ms the button is disabled and a tap is dropped. At +700 ms it answers. |
| a tap on the frame the block moved, before the buttons redraw as off, is dropped by the clock check | The P19 tap guard. On the frame of the move the button still draws as enabled, and the guard's clock check drops the click. |
| F6 tapping a stack header moves the block, so Allow once 100 ms later is dropped until it held still again | F6. This uses the real `StatusStack`. A tap on the subagents header lifts the block (bounds checked). 100 ms later Allow once is disabled and the tap is dropped. 1 s later it answers. |
| F4 every P19 clock read follows the injected clock, not the frames | F4. Frames run for 2 s while the injected clock stands still, and the button stays disabled. After the injected clock moves 600 ms, it answers. |

### `ui/components/FloatingBarUiTest` (3 tests)

| Test | Guards |
|---|---|
| modes are labelled tabs, actions are labelled buttons that are never selectable | Every mode has a content description and `Role.Tab`. Every action has a label and `Role.Button` and is not selectable. |
| the active mode is announced as selected and follows the caller | `Selected = true` is set only on the active mode, and it follows a state change. |
| each tap reaches its own callback and nothing else | Each mode tap gives `onSelectMode(thatMode)`. Each action tap calls only its own callback. |

### RED runs

Each mutant set breaks one guarded line.

| Set | Mutant (scratch only) | Killed by |
|---|---|---|
| A | `ChatDock.kt`: `off = … \|\| !still` loses `\|\| !still`, so the buttons no longer wait for P19. `FloatingBar.kt`: `role = Role.Tab` → `Role.Button`. | 4/4 approval tests at the time (`is not enabled` failed: "Node … Role = 'Button'", enabled). FloatingBar "modes are labelled tabs…": `Failed to assert (Role = 'Tab') … Role = 'Button'`. |
| B | `ApprovalDock.kt`: `if (placed == null) placed = ApprovalStill.place(…)`, so only the first placement counts and a move never re-arms. `FloatingBar.kt`: `selectable(selected = false, …)`. | The layout-change and F6 tests (`is not enabled` failed after the move; arming and F4 correctly still pass). FloatingBar "announced as selected": `Failed to assert (Selected = 'true') … Selected = 'false'`. |
| C | F4: the redraw tick reads `SystemClock.uptimeMillis()` again. `FloatingBar.kt`: a mode tap reports `selectedMode`. | 4/4 approval tests (`is enabled` failed, because the buttons never redraw as on under the test clock). FloatingBar taps: `expected:<[Stocks]> but was:<[Chats]>`. |
| D | F4: the tap guard reads `SystemClock.uptimeMillis()` again. | 4/4 approval tests: `expected:<[Once]> but was:<[]>`. |
| F | P19 tap guard: `ApprovalContent(…, actions)` instead of `guarded`. | "a tap on the frame the block moved…": `expected:<[]> but was:<[Once]>`. The other 4 still pass, so this test is the only cover for the guard. |

Sets A–D ran before the frame-of-move test was added, so "4/4" means the four approval tests that existed then. F ran on the final file. The first F run used `performClick()` and stayed green, because the injected tap's up event lets the redraw frame run first. The test now uses `performSemanticsAction(OnClick)` and is RED on the mutant.

Test-side finding: with the clock paused, a state write made by the test reaches composition only after `rule.waitForIdle()`, which sends snapshot changes without running a frame. `advanceTimeBy` alone kept the old layout, so the first versions of the move tests asserted against an unmoved block. Both move tests now call `waitForIdle()` and assert that the block's bounds changed before checking the re-arm.

## F5: finding (stop-and-report, not fixed)

`ui/chat/ApprovalDockFontScaleTest` uses `@GraphicsMode(NATIVE)` and `@Config(qualifiers = "w1000dp-h1000dp", fontScale = 2f)`; it asserts `density.fontScale == 2`.

The test, step by step:
1. It scans the block width from 280 dp in 2 dp steps, with the block uncapped, for the first width where the countdown going from "10:xx" to "9:xx" moves Allow once within the block.
2. It caps the block (`heightIn(max)`) at 1 dp under its shorter content, which stands in for a short `approvalRoom`.
3. It ticks the countdown.

Measured (run E, `F5PROBE` line):
- First shifting width: **490 dp**. Cap: 489 dp.
- Block bounds before and after the tick are identical: `DpRect(0, 511, 490, 1000)`.
- Allow once's offset in the block goes from **310 dp to 274 dp**: it moved 36 dp up while the block did not move.
- `Allow once` stays enabled, and a tap at its new place answers `[Once]` at once.

So P19 sees no move and does not re-arm: **content can shift inside the capped block with the buttons armed.** That is the brief's stop condition. No approval logic was changed.

Notes for the PM:
- The shift appeared only at widths of 490 dp or more with this prompt and the English strings. From 280 to 488 dp the tick did not change the header's wrap. Other prompt text, Indonesian strings or other font scales may shift at other widths; only this case was measured.
- `Countdown` (`PromptSheet.kt:189`) reads `System.currentTimeMillis()`, not P19's clock. The test therefore sets the deadlines to 650 s and 590 s, so the text reads 10:xx and 9:xx whatever the wall clock says.
- The test describes the current behaviour: it passes while the defect exists. Whichever fix the PM picks (for example re-arm on the content's own placement, or a fixed-width countdown) must flip the final assertions.

## F1: `HomeLimitsTest` "nothing is read while offline or hidden"

**Cause.** The base test ran `HomeLimitsPoller` on `Dispatchers.Default` with `settle() = delay(100)` inside `runBlocking`. `combine(link, visible, profile)` collects each flow in its own coroutine. The test writes `visible = false` and then `link = Online` back to back, and Default's workers may resume the two collectors in either order. If the link collector runs first, combine emits `(Online, visible = true)` from the stale value. The key is then non-null and a read starts while `visible` is already false.

The scratch probe `rd7-probe/HomeLimitsF1Probe.kt` (run E) repeats the test body on two dispatchers:
- A dispatcher that resumes the newest task first: exactly one read, `read while link=Online visible=false`.
- A FIFO test dispatcher: 0 reads.

The probe could not reproduce the timing on Default under load: 300 rounds with 16 busy threads gave 0 bad rounds. The ordering proof above is the evidence. As a side note, the same stale pair can start one read in production when Home hides at the same moment the link comes online; `collectLatest` then cancels it. Production was not touched.

**Fix (test only).** `HomeLimitsTest` uses one `StandardTestDispatcher`, and `settle() = dispatcher.scheduler.advanceUntilIdle()`. There is no `runBlocking`, `delay` or sleep left. Collectors resume in write order, so the stale pair never forms. The class now runs in about 0.1 s.

**3 full-suite runs** (`testDebugUnitTest --rerun --offline`, in the tree, `scratch/rd7-full/run-{1,2,3}`):

| Run | Tests | Failures | HomeLimitsTest |
|---|---|---|---|
| 1 | 2039 | 0 | 15/15 |
| 2 | 2039 | 1: `PcStatusPollerTest.nothingIsReadUntilBothHold` (`expected:<0> but was:<1>` at `:87`) | 15/15 |
| 3 | 2039 | 0 | 15/15 |

The run 2 failure is not F1. It is the sibling poller test with the identical body and the same Default-plus-sleep setup, so it has the same race. It is already logged as a watched flake in `docs/multi-pc/tickets.md` row MPD5 (failed once in MP2b; PM 0/10). It was left unchanged because it is outside F1's scope. **Proposed new row:** give `PcStatusPollerTest` the same test-dispatcher fix. The RD7 UI tests add CPU load to the suite and may raise its failure rate.

## Gate

`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` → **exit 0**, `BUILD SUCCESSFUL in 13m 6s` (`scratch/rd7-gate.log`). `lintDebug` and `assembleDebug` ran. `testDebugUnitTest` was UP-TO-DATE: its inputs were unchanged since full run 3 (2039 tests, 0 failures).

## Deviations

1. The F4 clock is a CompositionLocal, `LocalApprovalClock`, not an `ApprovalStill.now()`. Each test composition provides its own clock. It covers all four P19 reads (tick ×2, tap guard, placement), not only `:68`/`:71`, because the test can control arming only if every read shares one clock.
2. `kotlinx-coroutines-test` 1.9.0 was added (test-only), which the brief does not list. It is needed for F1's virtual time.
3. The Robolectric SDK jar comes through a Gradle configuration plus a Sync task, with `robolectric.offline=true`, instead of Robolectric's own download.
4. `robolectric.properties` sets `application=android.app.Application`, so the UI tests skip the app's `Application` setup.
5. Two tests were added beyond the brief: the frame-of-move tap guard test and the F4 test. `ChatRd5dSourceTest` expects `clock()` (2 lines changed, 2 added).
6. The F5 test asserts the current (defective) behaviour; see F5.
7. `PcStatusPollerTest` flaked in 1 of 3 full runs and was left unchanged (see F1).
8. The gate's `testDebugUnitTest` was up to date from full run 3 and did not re-execute.
