# RD7 review report

Reviewer: a fresh reviewer, read-only. I did not run Gradle; the PM's gate and mutants are running now.
Scope: `git diff` plus the new files in `android/` and the `spec.md` P20 row. The wave2/W2D files were left out.

## Verdict: APPROVE-WITH-FINDINGS

- The F4 production change behaves the same.
- The tests guard what they claim, and none sleep.
- F1 is deterministic and was not weakened.
- The F5 measurement is sound.

One MAJOR should be fixed before install: `ui-test-manifest` ends up in the APK the user installs. It is a one-line fix. Everything else is MINOR or NIT.

## Findings

### MAJOR-1: `ui-test-manifest` ships in the APK that goes on the phone
`android/app/build.gradle.kts:166` (`debugImplementation(libs.androidx.compose.ui.test.manifest)`)

- "Does not ship in release" is true, but release is not what gets installed. `PROJECT.md:30` installs `app-debug.apk`.
- The packaged debug manifest now declares an exported, empty activity: `build/intermediates/packaged_manifests/debug/processDebugManifestForPackage/AndroidManifest.xml:199-202` has `androidx.activity.ComponentActivity`, `android:exported="true"`.
- Any app on the phone can therefore start an activity in Aristotle's process and task. This breaks P18's "test-only" and the brief's "no production change".
- The real risk is small, since the activity is blank. Still, the installed component surface changed without anyone deciding it.
- **Second effect (inferred, not run):** `testReleaseUnitTest` (`./gradlew test` or `check`) has no `ComponentActivity` in its manifest, so the Compose UI tests would fail there. The gate only runs the debug variant.
- **Fix:** use `testImplementation(libs.androidx.compose.ui.test.manifest)` instead.
  - AGP already merges the manifests of test dependencies into the unit-test manifest. `merged_manifest/debugUnitTest/mergeDebugUnitTestManifest/AndroidManifest.xml:200-223` contains androidx.test's `InstrumentationActivityInvoker$*` activities, which come only through `testImplementation`.
  - This fix also covers the release unit-test variant.
- **Verify:** the UI tests still pass, and the packaged debug manifest no longer lists `androidx.activity.ComponentActivity`.

### MINOR-1: no test pins what `clock()` is in production any more
`ApprovalDock.kt:102`, `ChatRd5dSourceTest.kt:77-120`

- Before RD7, the source test pinned `SystemClock.uptimeMillis()` in the guard and the placement, 2 of the 4 reads.
- RD7 replaced those pins with `clock()`. Every UI test injects its own clock, so nothing checks the default.
- Changing the default to `System::currentTimeMillis` would pass every test. A wall-clock jump forward (NTP) could then arm the buttons at once.
- Nothing stops app code from providing `LocalApprovalClock` either. Today no code under `src/main` does (I checked with grep).
- **Fix:** add two checks to `ChatRd5dSourceTest`:
  - assert the line `staticCompositionLocalOf<() -> Long> { SystemClock::uptimeMillis }`;
  - assert that no file under `src/main` contains `LocalApprovalClock provides`.

### MINOR-2: `PcStatusPollerTest` flake has no ticket row
The flake is `PcStatusPollerTest.nothingIsReadUntilBothHold` (build report run 2).

- It has the same Default-plus-sleep race as F1.
- The RD7 UI tests add CPU load to the suite, which makes this flake more likely to hit future gates.
- The builder proposed a row, but `docs/redesign-v3/tickets.md` has none.
- **Fix:** the PM adds the row, with the same `StandardTestDispatcher` fix as `HomeLimitsTest`.

### NIT-1: Robolectric jars are not a declared input of the test task
`build.gradle.kts:137-141`

- The jar directory reaches the test only as a system property string, not as an input.
- If only `robolectricAndroidAll` is bumped, `testDebugUnitTest` can stay UP-TO-DATE when it should rerun. The builder's gate already ran with tests UP-TO-DATE.
- **Fix:** add `inputs.files(syncRobolectricJars)` inside `configureEach`.

### NIT-2: the F5 test passes while the defect exists
`ApprovalDockFontScaleTest.kt:87-92`

This was intended, and P20/RD7b flips it. RD7b should also add a tap at the old centre of Allow once; see the P20 advice below.

### NIT-3: an inaccurate comment in the F5 test
`ApprovalDockFontScaleTest.kt:155`

- The comment says "give or take the seconds the scan takes on the wall clock".
- In fact `Countdown` reads the wall clock once, at its first composition (`PromptSheet.kt:191`). After that it reads it again only on a virtual 1 s tick, and the test never reaches one. So the text is a stable 10:50 / 9:50.
- Harmless, but the comment suggests a time dependency that does not exist.

### NIT-4: FloatingBar's tab group is not asserted
`FloatingBarUiTest.kt:53-61`

- The test does not check `selectableGroup` (`FloatingBar.kt:69`).
- That group is what lets TalkBack say "tab 1 of 2".
- **Fix:** assert `SemanticsProperties.SelectableGroup` on the parent node.

### FYI
- P18 lists "arming under cover" as a first UI test. RD7 tests only moves, which is what the build brief asked for. Cover stays tested at the ViewModel level from RD5b. Note this as a known gap, not an RD7 defect.
- F1 covered a production behaviour. When Home hides at the moment the link comes online, `combine` (`HomeLimits.kt:95-97`) can still emit the stale `(Online, visible)` pair on a multi-thread dispatcher. That starts one RPC, which `collectLatest` then cancels. The cost is one wasted `model.options` call; it is not a regression.
- `LaunchedEffect(movedAt)` (`ApprovalDock.kt:68`) is not keyed on `clock`. This does not matter in production, because the clock never changes there.

## Checks from the brief

1. **Dependencies**
   - Every new artifact is test-scoped, except `ui-test-manifest` (MAJOR-1).
   - Compose test artifacts come from the BOM at 1.11.4 (cache: ui, ui-test, ui-test-junit4, ui-test-manifest are all 1.11.4).
   - `ui-test-manifest`'s runtime dependencies are `activity 1.2.1` and `kotlin-stdlib 2.1.20`. The app already has activity 1.13.0 and Kotlin 2.4.21, so nothing moves up.
   - Its "atomic group" constraints all require 1.11.4, which equals the BOM.
   - `kotlinx-coroutines-test` 1.9.0 matches the core 1.9.0 already in the cache.
   - The `android-all-instrumented` jar is in a separate, non-consumable configuration.
   - Nothing newer reaches the app's runtime classpath.
2. **F4 (`ApprovalDock.kt:67-83, :102`)**
   - Production behaviour is the same:
     - the default is `SystemClock::uptimeMillis`;
     - `staticCompositionLocalOf` evaluates its default once, so `clock` is one stable instance and `remember(actions, clock)` does not re-key;
     - the same four reads remain (tick ×2, guard, placement).
   - Taps: the only new key is `clock`, and it never changes in production, so no tap that used to be dropped can get through.
   - Accidental providing is possible in principle (`internal`, same module) but absent today. See MINOR-1.
3. **Tests**
   - `ApprovalDockUiTest`:
     - They use the real `ApprovalDock`, `ChatDock.buttons` and `StatusStack`. Virtual time is coherent: the effect's `delay` and P19's clock are both `mainClock`.
     - Each move test asserts that the bounds changed before it checks the re-arm.
     - The 300 ms and +100 ms taps are dropped by `enabled = false`. The tap-time guard is covered only by the frame-of-move test (`:110-129`, `performSemanticsAction`, which avoids the up-event frame). That test is the only one RED on mutant F, which is fine but should be known; the PM's M14 targets the same guard.
     - The F4 test also kills a placement-read mutant (by my reasoning; not run). Robolectric's paused uptime (~100) vs the injected 10 000 would arm the buttons at once, and `:179` would fail.
     - The `StatusStack` + `Column` harness (`:202-212`) matches `DockArea`'s order (`ChatScreen.kt:514-530`).
   - `FloatingBarUiTest` tests the real component. RED runs A, B and C prove each assertion. Nothing is tautological, and no test only exercises its test double.
4. **F1 (`HomeLimitsTest.kt:74-111, :161-171`)**
   - Deterministic: one `StandardTestDispatcher` and `advanceUntilIdle`, and the poller has no `withContext`.
   - The claim still bites:
     - a poller that ignores `visible` reads on `(Online, false)`;
     - one that ignores the link reads on `(Connecting, true)`.
   - Not weakened.
5. **`robolectric.properties` with a plain `Application`**
   - The only Robolectric tests are the three new classes, and none needs `AristotleApplication` (its `container` is used only from `MainActivity`, `LinkService`, `AppInstaller` and `AlertDismissReceiver`).
   - The bundled fonts still load (`isIncludeAndroidResources`).
   - A future test that launches `MainActivity` would fail loudly with a `ClassCastException`, not skip silently. Such a test can use `@Config(application = AristotleApplication::class)`.
6. **F5 measurement**
   - Sound:
     - `NATIVE` graphics with the bundled Atkinson fonts gives real text metrics;
     - the test asserts `fontScale == 2`;
     - `heightIn(max)` is the same constraint `DockArea` applies (`ChatScreen.kt:519`);
     - the block bounds are asserted identical while Allow once's unclipped offset changes (310 → 274 dp).
   - Limit: the shift appears only at widths of 490 dp or more with this text in English. That is wider than the user's phone in portrait (411 dp minus gutters), so this exact case needs landscape, an unfolded device or other text. P20's rule is still right, since the class is general.

## P20 advice (RD7b): measure the answer group, not the block

Simplest correct implementation, with one measurement point and `ApprovalStill` unchanged:

1. In `ApprovalContent` (`ApprovalDock.kt:138`), add a parameter `measured: Modifier`.
2. Wrap the three answer rows (`:157-159`: `DenyAllowRow`, `AlwaysConfirm`, `LaterChoices`) in
   `Column(measured, verticalArrangement = Arrangement.spacedBy(Spacing.m)) { … }`.
   This is the same spacing as the outer column at `:87`, so the look stays the same. `LaterChoices` emits two siblings, at `:208` and `:220`.
3. In `ApprovalDock`, move the `onGloballyPositioned { placed = ApprovalStill.place(placed, it.boundsInWindow().roundToIntRect(), clock()) }` from the `Block` modifier (`:81-83`) into that `measured` modifier. Pass it only at the guarded call (`:92`).

Why this is enough:
- The group is a descendant of the block, so any block move also moves the group in the window. All current re-arm tests stay valid.
- Any shift inside the block moves the group: header wrap, the confirm row appearing, or scrolling the capped block.
- `boundsInWindow` is clipped by the scrolling block. A clipped rect still changes whenever a row shorter than the visible area moves. A fully clipped group cannot be tapped, and its bounds change when it scrolls back into view.

Pitfall: do **not** add a second `onGloballyPositioned` that feeds the same `placed`, for example one on the block and one on the row. The two rects would alternate on every layout pass and re-stamp `at` each time, so the buttons would never arm. If both are wanted, the key must be one combined value, which is not needed here.

Behaviour to record in the spec: scrolling the content of a capped approval re-arms the 600 ms. That matches P19's intent, but P19's cost sentence ("transcript scroll does not move the dock") should mention it.

Tests to change in RD7b:
- `ChatRd5dSourceTest.kt:91-101`, `theBlockItselfIsMeasuredInTheWindow`: the expected modifier moves to the answer group. The count at `:93` stays 1.
- `ChatRd5dSourceTest.kt:67-73`: still holds if the three lines are unchanged inside the wrapper.
- `ApprovalDockFontScaleTest.kt:89-92`: flip it.
  - After the tick, Allow once is not enabled.
  - A `performSemanticsAction(OnClick)` on the shift frame records nothing.
  - After +700 ms, Allow once is enabled.
  - Also tap the **old** centre of Allow once with `onRoot().performTouchInput { click(old) }` and assert that nothing is chosen. With `CHOICES` including Session and Always, the old point (36 dp lower) may now lie on a later choice. That escalation is the real hazard.
- New UI test: scrolling inside a capped block re-arms the 600 ms.
