# RD7c — RD7b review MAJOR-1 (unclipped button-row position) + MINOR-1 + nits

Repo /home/justcallmesu/project/personal/Aristotle. Base = HEAD + the uncommitted RD7b diff (keep it; the PM commits RD7b+RD7c together).
Read `docs/redesign-v3/runs/RD7b/review-report.md` (all), `RD7b/build-brief.md`, `RD7b/build-report.md`, `docs/redesign-v3/spec.md`
P19–P21. Nobody else edits the tree or runs Gradle; the PM's files under `docs/redesign-v3/runs/` stay untouched except where listed.

## Items
1. **MAJOR-1:** the still-check reads clipped bounds (`boundsInWindow()`, `ApprovalDock.kt:89-91`). Use the unclipped place of the rows
   column: `IntRect(it.positionInWindow().round(), it.size)`. Add a UI test where the rows column is taller than the block's visible
   area (capped block, rows straddling the edge) and a scroll / header re-wrap moves the buttons: buttons must disarm for 600 ms. RED:
   the test fails with `boundsInWindow()`. Update the source pin `ChatRd5dSourceTest.kt:99`.
2. **MINOR-1:** `ApprovalDockFontScaleTest.kt:107-110`: choose the old-position tap point so it lands on a clickable answer node after
   the shift (assert a clickable node is at that point before tapping), then assert nothing is sent.
3. **NIT-1:** fix the swapped RED messages in `RD7b/build-report.md:56-57`. **NIT-4:** correct the `ui-test-manifest` comment in
   `build.gradle.kts:166-167` (keep the dependency; say what it still does or doesn't). **NIT-5:** no 12 dp gap when no button is
   offered (`ApprovalDock.kt:159`). NIT-2/NIT-3: improve only if it is a small change; otherwise note why not.
4. Add the scroll-inside cost to the P19 row is the PM's job; do not edit `spec.md`.

## Rules
- Approval behaviour changes only as above. RED evidence in a scratch copy of `android/`, never via git in the tree.
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; wait with the process tool.
- No commits/pushes, no git checkout/restore/stash/reset, no adb. Shell: simple commands or script files with plain bash; no `bash -c`,
  heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config. Load `antislop-code`.

## Report → `docs/redesign-v3/runs/RD7c/build-report.md`
Per item: change with `file:line`, tests + RED evidence, gate result, deviations.
