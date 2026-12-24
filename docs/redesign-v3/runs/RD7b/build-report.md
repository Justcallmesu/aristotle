# RD7b build report: STOPPED at MAJOR-1 (brief's stop condition hit)

Base 0fac8e5. Continued the interrupted worker's 8 uncommitted files (RESUME.md); reviewed each edit, kept all, changed one comment (NIT-3). No commits, no git restore/stash/reset, no adb.

**Result:** items 1 (P20), 3 (MINOR-1) and 4 (NIT-3, NIT-4) are done and proven in scratch. Item 2 (MAJOR-1, `ui-test-manifest` to `testImplementation`) keeps ComponentActivity out of the APK, but Robolectric then cannot launch the compose rule's activity. Per the brief I stopped and did **not** put it back in debug. The tree is RED on `testDebugUnitTest` (10 Compose UI tests) until the PM decides; options at the end.

## Gate (in tree)

`cd android && ./gradlew --no-daemon --offline --continue lintDebug testDebugUnitTest assembleDebug`: **exit 1**, 10m 23s.
- `lintDebug`: passed. `assembleDebug`: passed.
- `testDebugUnitTest`: 2041 tests, **10 failed**, all `RuntimeException: Unable to resolve activity for Intent { … cmp=io.github.justcallmesu.aristotle/androidx.activity.ComponentActivity } -- see robolectric#4736`. Every createComposeRule class fails: ApprovalDockUiTest (6), ApprovalDockFontScaleTest (1), FloatingBarUiTest (3).

## Why item 2 fails

AGP does merge `testImplementation` manifests into the unit-test manifest:
- `merged_manifest/debugUnitTest/…` and `packaged_manifests/debugUnitTest/…` both contain the activity (count 1).

Robolectric still reads the binary manifest inside `apk_for_local_test/debugUnitTest/packageDebugUnitTestForUnitTest/apk-for-local-test.ap_`, which `processDebugResources` builds from the **main debug** manifest:
- `aapt2 dump xmltree` on that `.ap_`: 0 ComponentActivity lines.
- So `includeAndroidResources` uses the app manifest, and only `debugImplementation` puts the activity where Robolectric looks.

## Manifest grep

`grep -c androidx.activity.ComponentActivity`:

| Manifest | Before (HEAD build.gradle.kts, scratch R1) | After (tree) |
|---|---|---|
| `packaged_manifests/debug/processDebugManifestForPackage/AndroidManifest.xml` | 1, at :199-202, `android:exported="true"` | 0 |
| `merged_manifests/debug/processDebugManifest/AndroidManifest.xml` | not measured | 0 |
| `merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml` | not measured | 0 |
| `merged_manifest/debugUnitTest/mergeDebugUnitTestManifest/AndroidManifest.xml` | not measured | 1 |
| `app-debug.apk` via `aapt2 dump xmltree` | not measured | 0 |
| release manifests (merged and packaged) | not measured | 0 |

"Before" is the scratch R1 build (HEAD `build.gradle.kts`); only the packaged debug manifest was grepped there. The tree's own pre-gate `build/` already came from the previous worker's `testImplementation` build (0 everywhere except the two unit-test manifests), so it is not a "before".

## Items

### 1. P20: the still-check reads the answer rows
- **Change:**
  - `ApprovalDock.kt:81` `Block(modifier = modifier.fillMaxWidth())` no longer measures.
  - `:88-92` has the one `onGloballyPositioned` (`measured`), passed only to the guarded `ApprovalContent`.
  - `:136-163` wraps the three answer rows in `Column(measured, verticalArrangement = Arrangement.spacedBy(Spacing.m))`. That is the same spacing as the block, so nothing moves on screen.
  - `ApprovalStill` is unchanged. KDoc at `:59` and `:105`. `docs/design.md` approval "Still = tappable" now names P20 and its cost: a scroll inside a height-capped approval re-arms.
- **Tests:**
  - `ChatRd5dSourceTest.kt:84,98`: the guarded call passes `measured`, and the single reading is on the rows. The count stays 1. `ChatRd5bSourceTest.kt:87` follows the new call.
  - `ApprovalDockFontScaleTest.kt:72-113` (F5 flipped):
    - After the 10:00 to 9:59 shift, Allow once is not enabled.
    - `performSemanticsAction(OnClick)` on the shift frame records nothing.
    - A real `click` at Allow once's **old** centre chooses nothing.
    - Still disabled at +400 ms, enabled at +700 ms.
  - New `ApprovalDockUiTest.kt:198`: `P20 scrolling inside a height-capped block moves the answer rows and re-arms the 600 ms`.
- **RED (scratch R1, HEAD `ApprovalDock.kt` + HEAD build.gradle.kts under the new tests):**
  - `missing: Block(modifier = modifier.fillMaxWidth()) {`
  - `missing: ApprovalContent(prompt, …, guarded, measured)`
  - F5: `a tap on the frame of the shift is dropped expected:<[]> but was:<[Once]>`
  - Capped-scroll test: `Failed to assert … (is not enabled) … Text = '[Allow once]'`
- **GREEN (scratch R3, tree `ApprovalDock.kt`, debug manifest restored in scratch only):** all ApprovalDock UI, FontScale and source tests pass (24/25; the 1 failure is the NIT-4 mutant below).

### 2. MAJOR-1: ui-test-manifest out of the debug APK
- **Change:** `android/app/build.gradle.kts:166-167`, `debugImplementation` → `testImplementation`, with a P18 comment.
- **Effect:** the activity is gone from every debug and APK manifest (table above), but Robolectric cannot launch it. **Stop condition; left as-is in the tree.**
- **RED/GREEN:**
  - Scratch R2 (tree build file): the 10 resolve failures.
  - In-tree gate: the same 10.

### 3. MINOR-1: pin the production clock
- **Test:** `ChatRd5dSourceTest.kt:113` `theProductionClockIsUptimeAndNoAppCodeProvidesAnother` checks two things:
  - `ApprovalDock.kt:102` reads exactly `internal val LocalApprovalClock = staticCompositionLocalOf<() -> Long> { SystemClock::uptimeMillis }`.
  - No file under `src/main` contains `LocalApprovalClock provides`.
- **RED:**
  - R2, default mutated to `System::currentTimeMillis`: `missing: internal val LocalApprovalClock = … { SystemClock::uptimeMillis }`.
  - R1, with an added `src/main/.../RedProvides.kt` providing the clock: `only tests may provide LocalApprovalClock expected:<[]> but was:<[RedProvides.kt]>`.

### 4. Nits
- **NIT-3:** `ApprovalDockFontScaleTest.kt` companion comment.
  - The inherited rewrite still said the tick "comes after the shift is checked", which is wrong: the restarted 1 s tick is never reached.
  - It now says Countdown reads the wall clock at first composition and again only on a 1 s test-clock tick that each deadline change restarts and the test never reaches. Comment-only change.
- **NIT-4:** `FloatingBarUiTest.kt:59,63,92`.
  - Each mode's parent asserts `SelectableGroup`; each action's parent asserts it does not.
  - RED (R3, `BarGroup(modes.size, Modifier)` without `.selectableGroup()`): `Failed to assert the following: (SelectableGroup is defined) … IsContainer = 'true'`.

## Deviations
- I ran the gate with `--continue` so lint and assemble also report past the known test failure. The exit code is the same (1).
- The RED runs used a fresh scratch copy (`~/.hermes/profiles/pm/cache/scratch/rd7b-2/`, rsync of `android/` without build dirs, plus `docs/quotes.json` and `CHANGELOG.md` that the build reads). The old files came from `git show HEAD:<path>`. Scripts: `setup-r1.sh`, `setup-r2.sh`, `setup-r3.sh`, `red.sh`. Logs: `r1.log`, `r2.log`, `r3.log`, `gate.log`.
- The previous worker's scratch and transcript had been pruned, so nothing from them was reused.
- R3 puts `debugImplementation` back **in scratch only**, to prove items 1, 3 and 4 independently of item 2. The tree keeps `testImplementation`.

## PM decision needed (MAJOR-1)
Pick one; none is applied:
1. **Test-only registration.** An outer test rule, chained before the compose rule, registers `ComponentActivity` with Robolectric's `ShadowPackageManager` (`addActivityIfNotPresent`). This keeps `testImplementation`, adds no APK surface, and touches the 3 UI test classes.
2. **Keep `debugImplementation`** plus `src/debug/AndroidManifest.xml` overriding that activity to `android:exported="false"` (`tools:replace="android:exported"`). The activity stays in the debug APK but is no longer reachable from other apps.
3. **Revert to `debugImplementation` and accept the finding.** It is a debug-only dependency, so the release APK does not get the activity (release manifests after: 0).

## P21 follow-up: MAJOR-1 closed with option 1

PM decision P21 (option 1): test-only registration. `ui-test-manifest` stays `testImplementation`; no production change.

**Rule:** `android/app/src/test/java/io/github/justcallmesu/aristotle/testutil/RegisterComposeActivityRule.kt`
- `RegisterComposeActivityRule` (an `ExternalResource`) calls `shadowOf(packageManager).addActivityIfNotPresent(ComponentName(packageName, ComponentActivity))` in `before()`.
- `registeredFirst(compose)` = `RuleChain.outerRule(RegisterComposeActivityRule()).around(compose)`.

**Wiring:** in `ApprovalDockUiTest`, `ApprovalDockFontScaleTest` and `FloatingBarUiTest`, `val rule = createComposeRule()` lost its `@get:Rule`; a new `@get:Rule val ordered = registeredFirst(rule)` carries it, so registration runs first.

**Evidence** (`grep -c androidx.activity.ComponentActivity`, `aapt2 dump xmltree`):

| Artifact | Count |
|---|---|
| `merged_manifest/debug/processDebugMainManifest` | 0 |
| `merged_manifests/debug/processDebugManifest` | 0 |
| `packaged_manifests/debug/processDebugManifestForPackage` | 0 |
| `app-debug.apk` (`AndroidManifest.xml`) | 0 |

- Targeted run of the 3 classes: BUILD SUCCESSFUL. Results XML: ApprovalDockUiTest 6/0 failures, ApprovalDockFontScaleTest 1/0, FloatingBarUiTest 3/0 (10 total, all pass).
- Gate `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: **exit 0**, BUILD SUCCESSFUL in 6m 5s. testDebugUnitTest: 2041 tests, 0 failures, 0 errors, 0 skipped.

Deviations: the three classes still emit the existing `createComposeRule` deprecation warning (unchanged). Evidence script: `~/.hermes/profiles/pm/cache/scratch/p21-evidence.sh`.
