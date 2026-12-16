# RD7 — first real Compose UI tests (P18) + F1, F4, F5, F6

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD (`a584a09` or later). Read `PROJECT.md`, `docs/redesign-v3/spec.md`
(P17, P18, P19), `docs/redesign-v3/tickets.md` rows F1, F4–F6, `docs/redesign-v3/runs/RD5cd/review-report.md`. Another worker edits
only `docs/design/v3-redesign/wave2-*` at the same time; do not touch those files. Nobody else runs Gradle.

## Goal
Add Robolectric + Compose UI test (`androidx.compose.ui:ui-test-junit4`, `ui-test-manifest` as debugImplementation, Robolectric as
testImplementation) as **test-only** dependencies (user approved, P18) through `gradle/libs.versions.toml` and `app/build.gradle.kts`.
Pick versions compatible with the existing Compose BOM, AGP and compileSdk; say which and why. One online dependency resolve is allowed
(`./gradlew --no-daemon testDebugUnitTest --tests 'nothing*'` without `--offline`); after that everything runs `--offline`.
No production dependency or production code change except F4 below.

## Tests to write (JVM, `src/test`, Robolectric + `createComposeRule`)
1. Approval dock (`ui/chat/ApprovalDock.kt`, `ChatDock.kt`): buttons do nothing until the block has been still 600 ms (P19); a tap
   inside 600 ms after it appears is dropped; after 600 ms "Allow once" calls back exactly once; a move (layout change / stack header
   tapped above it) re-arms the 600 ms (F6: tap a stack header, then Allow once 100 ms later → dropped). Drive time with the compose
   test clock (`mainClock.autoAdvance = false`, `advanceTimeBy`), never sleeps.
2. FloatingBar (`ui/components`): each action has a label/role for TalkBack, the active mode is announced as selected, taps call the
   right callback.
3. **F4:** the two clock reads at `ApprovalDock.kt:68`/`:71` go through one injectable `now()` so the test clock controls them; a
   test proves it. This is the only production change allowed; behaviour must stay identical.
4. **F5:** add a test at font scale 2.0 showing whether content can shift inside the height-capped approval block without the block
   moving. If it can and the buttons stay armed: **stop and report** (do not fix; it is approval logic, PM decides).
5. **F1:** `HomeLimitsTest` "nothing is read while offline or hidden" flakes under full-suite load (sleep-based `settle()`). Find the
   cause (load `flaky-test-triage` skill), make it deterministic (virtual time / test dispatcher, no longer sleeps), prove with 3 full
   suite runs.

## Rules
- RED evidence for 1–3: break the guarded line in a scratch copy of `android/` (never via git in the tree) and show the test fails.
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0. 11 GB RAM: one Gradle
  at a time; wait with the process tool, no long sleeps.
- Never `git checkout/restore/stash/reset`, no commits/pushes, no adb. Kill only PIDs you started.
- Shell: one simple command per call or a script file run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
- Do not edit skills, memory or agent config. Load `antislop-code`.
- Stop and ask (report) if: a needed version conflicts with the BOM/AGP, Robolectric cannot run Compose here, or any approval
  behaviour would have to change.

## Report → `docs/redesign-v3/runs/RD7/build-report.md`
Dependencies + versions, each test with what it guards and RED evidence, F1 cause + 3 runs, F5 finding, gate result, deviations.
