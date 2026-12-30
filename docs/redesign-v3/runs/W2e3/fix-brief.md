# W2e3 fix round (review `runs/W2e3/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2e3/build-brief.md`. Start only when the PM says the PM gate has finished (one
Gradle at a time). Append a "Fix round" section to `runs/W2e3/build-report.md`. Test-only unless stated.

1. **MINOR-2 (must fix):** a test that goes RED when the day-chip `Block(` at `BriefScreen.kt:175` becomes `Column(` (render the chip
   block or pin that one statement).
2. **MINOR-1 (PM decision: keep the merge, list it):** News/Risks point text + cite values are now one TalkBack stop (news chips stay
   separate), as W2e1 `EmptyRow`. Record it under Deviations, fix `build-report.md:31`, and add a test that pins it (one merged node
   holding point text + cite values; the chip still its own clickable node).
3. **MINOR-3 + NIT-1:** complete the code-only list (problem / loading / not-loaded and "no brief yet" quiet blocks, older-day footer
   without Run again); test count 12, not 13.
4. **NIT-3:** scope the footer source pin at `BriefBlocksUiTest.kt:258` to one statement. **NIT-4:** import `AnalysisNews` (`:177`),
   drop or fix the self-fulfilling assertion at `:184`.

Each new or changed test RED on a single one-line mutation in the scratch copy refreshed from the working tree; list them. Full gate.
Stop and report if a fix would change main code.
