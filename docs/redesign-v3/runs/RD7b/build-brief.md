# RD7b — P20 (approval still-check on the button row) + RD7 review MAJOR-1, MINOR-1, NIT-3/4

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD (RD7 committed; `git log -1`). Read `PROJECT.md`,
`docs/redesign-v3/spec.md` P17–P20, `docs/redesign-v3/runs/RD7/review-report.md` (all of it, especially "P20 advice"),
`docs/redesign-v3/runs/RD7/build-report.md` (F5). Nobody else edits the tree or runs Gradle.

## Items
1. **P20:** the 600 ms still-check measures the answer buttons' position, not the block. Follow the reviewer's advice: move the single
   `onGloballyPositioned` from the block (`ApprovalDock.kt:81-83`) to one wrapper column around the three answer rows (`:157-159`),
   `Arrangement.spacedBy(Spacing.m)` so the look is identical, modifier passed only at the guarded call (`:92`). `ApprovalStill`
   unchanged. **Exactly one position reading feeds `placed`** (two readings would alternate and never arm).
   Tests: update `ChatRd5dSourceTest.kt:91-101`; flip `ApprovalDockFontScaleTest`'s last checks to the desired behaviour (after the
   countdown shift the buttons are disarmed for 600 ms) and add a tap at Allow once's OLD position inside the window → nothing sent;
   add a test that scrolling inside a height-capped block re-arms. Add one sentence to P19's cost in `docs/design.md` approval section:
   scrolling inside a capped approval also re-arms.
2. **MAJOR-1:** `ui-test-manifest` from `debugImplementation` to `testImplementation` (`app/build.gradle.kts:166`). Prove: UI tests
   still pass, and `app/build/intermediates/merged_manifests/debug/**/AndroidManifest.xml` (or the packaged debug manifest) no longer
   lists `androidx.activity.ComponentActivity`; show the grep before/after. If Robolectric then cannot launch the compose rule's
   activity, stop and report (do not put it back in debug).
3. **MINOR-1:** source test pins the production default clock to `SystemClock::uptimeMillis` and fails if `LocalApprovalClock provides`
   appears anywhere under `src/main`.
4. **NIT-3:** fix the wrong wall-clock comment (`ApprovalDockFontScaleTest.kt:155`). **NIT-4:** assert `selectableGroup` on FloatingBar.

## Rules
- RED evidence for 1 and 3 in a scratch copy of `android/` (old files via `git show HEAD:<path>`), never via git in the tree.
- Approval behaviour may change only as P20 says. Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest
  assembleDebug` exit 0; wait with the process tool.
- No commits/pushes, no git checkout/restore/stash/reset, no adb. Shell: simple commands or script files with plain bash; no
  `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config. Load `antislop-code`.

## Report → `docs/redesign-v3/runs/RD7b/build-report.md`
Per item: change with `file:line`, tests + RED evidence, manifest grep, gate result, deviations.
