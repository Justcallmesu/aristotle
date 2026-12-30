# W2e4 fix round (review `runs/W2e4/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2e4/build-brief.md`. Start only when the PM says the PM gate has finished (one
Gradle at a time). Append a "Fix round" section to `runs/W2e4/build-report.md`. Test-only, except the KDoc line in item 5.

1. **MINOR-1:** the holding-row TalkBack test asserts the **exact** description (`stocks_holding_description` filled in + spoken labels);
   render one row with a setup label so the labels part is covered; fix the message that claims lots.
2. **MINOR-2:** a render test for one news row: one merged clickable node reading meta + headline, the ticker chip its own clickable node
   (not part of the row's text).
3. **MINOR-3:** render tests instead of source pins for `selectableGroup` on the chips block, the check icon on the selected chip only,
   and the muted colour (offline row, stale row, stale summary) where the test can read it (if colour cannot be read in Robolectric,
   say so and keep a pin scoped to one statement).
4. **NIT-1:** assert "no divider" or rename the test. **NIT-2:** drop source pins that only repeat render tests.
5. **NIT-3:** add the missing look-only changes to Deviations (heading style `SectionHeader` → `blockTitle`, ripples clipped to
   `shapes.medium`, holding row padding, summary text inset); close the news-row TalkBack "open" item (review traced it). Fix the stale
   KDoc at `StocksPages.kt:93` (comment only).

Each new or changed test RED on a single one-line mutation in the scratch copy refreshed from the working tree; record results as they
finish; several short runs, not one long script. Full gate once at the end. Stop and report if a fix would change main code.
