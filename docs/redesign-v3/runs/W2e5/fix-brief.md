# W2e5 fix round (review `runs/W2e5/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2e5/build-brief.md`. Start only when the PM says the PM gate has finished (one
Gradle at a time). Append a "Fix round" section to `runs/W2e5/build-report.md`.

1. **MINOR-1:** a test that renders `SettingsOfflineNotice` at a wide width (the message on one line, e.g. 840 dp or a wide `Box`) and
   asserts the block height ≥ 56 dp; it must turn RED when the Row's vertical padding (`ScreenerSettingsScreen.kt:378`) is removed.
2. **MINOR-2:** the "banner inside the universe block" test checks the block colour at 10 dp in from the slot's left edge, level with
   the banner (pixel check as in earlier wave-2 tests), so a banner drawn outside the block turns it RED.
3. **MINOR-3:** pin the TalkBack grouping: a setup row's title + description is one stop and the Switch its own node (with its title
   description); the universe count + source one stop and Edit list its own clickable node.
4. **NIT-1:** `NumberStepper` back to `private` (no test renders it). **NIT-2:** rename or fix the test at `:259`. **NIT-3:** wrap the
   `SettingsEdits` at `:101` in `remember(viewModel)`. These are the only main-code edits allowed.

Each new or changed test RED on a single one-line mutation in the scratch copy refreshed from the working tree; record results as they
finish; several short runs, not one long script. Full gate once at the end. Stop and report if a fix needs any other main-code change.
