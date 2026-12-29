# W2c3 — W2c fix round (review CHANGES-REQUIRED + PM mutation survivors)

Same tree as W2c (uncommitted, on HEAD `f9da684`). Read `runs/W2c/review-report.md` and `runs/W2c/pm.out`. Fix, test, RED, gate.

1. **MAJOR-1** `SettingsScreen.kt:463-484` (`SettingRowLayout`, also via `UpdateRow.kt:81`): each row is one TalkBack node again, as
   `ListItem` was (`semantics(mergeDescendants = true) {}` on the row). UI test: a non-clickable row (About Version) and a saved address
   row expose title + body as one merged node.
2. **MAJOR-2** `FloatingDialog.kt:75,116-129`: `FloatingDialog` always sets **light** bar icons (60 % dim scrim: dark icons ≈ 2.4:1 in Light);
   Select text (`MessageActions.kt:289`, opaque full-window surface) keeps following the theme. One parameter on `DialogBarIcons`, no
   duplicate function. Fix the KDoc (the M3 sheet comparison is wrong: its scrim is 32 %). `DialogBarIconsTest`: Light FloatingDialog
   expects light icons (that test must fail on HEAD and on the current tree), Select text keeps both themes.
3. **MINOR-1** `SettingsScreen.kt:209-213`: the "Settings" hero starts 20 dp from the screen edge (board, row text). **MINOR-2**
   `SettingsConnection.kt:143`: the fingerprint block title uses the block-title style like the other block titles.
4. **MINOR-4** `SubPageTopBar.kt:23,40`: at large font scale a title wraps to a second line instead of being cut with an ellipsis. UI
   test at fontScale 1.5 with the longest Indonesian sub-page title: full text present, no ellipsis.
5. **PM mutation survivors** (both survived the current tests):
   - M37: `heightIn(min = if (twoLine) Sizes.twoLineRowHeight else Sizes.listRowHeight)` → `heightIn(min = Sizes.listRowHeight)` must fail
     a test. Use a two-line row whose text alone is shorter than 64 dp (e.g. fontScale < 1 or a short body under a test density), and
     assert exactly 64 dp.
   - M38: `RowGroup`'s `Block(modifier = Modifier.fillMaxWidth()) {` → `Column(modifier = Modifier.fillMaxWidth()) {` must fail a test
     (e.g. the group's background colour/shape from a drawn bitmap as `FloatingDialogUiTest` does, or a test tag on `Block`).
   - NIT: `SettingsBlocksUiTest.kt:61` "four blocks" must check four blocks, or be renamed.
6. Report RED for every new/changed test (scratch copy of `android/`, never via git) — specifically apply M37 and M38 in the scratch copy
   and show the failing test names.

Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0. Same rules as W2c (no commits,
no git checkout/restore/stash/reset, no adb, simple shell, one Gradle at a time, `tickets.md`/`spec.md`/`suggestions.md` are the PM's).
Stop and report if a fix needs a look change beyond the above. Report → `docs/redesign-v3/runs/W2c3/build-report.md`.
