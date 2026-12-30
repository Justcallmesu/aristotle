# W2e1 fix round (review `runs/W2e1/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2e1/build-brief.md`. Append a "Fix round" section to `runs/W2e1/build-report.md`.

1. **MINOR-1 (must fix: the build moved the filter wiring from the ViewModel into callbacks, so the new wiring needs proof):** tests that
   go RED on each single-line mutation: `onModel`/`onTrigger`/`onConfidence` swapped or set to `{}` at `TrackRecordScreen.kt:131`;
   `HowBlock(onClick = {})` in NoHistory (`:112`) and OnlyPending (`:118`); Failed's `onRetry = {}` (`:108`). Prefer a UI test that taps
   the menu choice and records which callback fired; if the screen needs the ViewModel, a source pin scoped to that one statement is fine.
2. **MINOR-2:** complete the board-vs-code list: board's empty-alerts screen (large title + body; code one muted line), board's top-bar
   subline (code keeps it in the body), code-only elements (footer note, pending block, no-match/problem/empty states).
3. **NIT-1:** note the empty/no-match title + body as one TalkBack stop (same text) as a deviation. **NIT-2:** make the assertion at
   `AlertsTrackBlocksUiTest.kt:210` able to fail. **NIT-5:** fix the line reference at `build-report.md:15`.
4. **PM mutations:** PM gate GREEN, M78–M83 all KILLED; nothing extra.

No main-code change unless a test proves a bug; stop and report if one does.
