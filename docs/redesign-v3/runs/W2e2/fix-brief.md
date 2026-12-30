# W2e2 fix round (review `runs/W2e2/review-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2e2/build-brief.md`. Start only when the PM says the PM gate has finished (one
Gradle at a time). Append a "Fix round" section to `runs/W2e2/build-report.md`.

1. **MINOR-1 (must fix: breaks design.md "no pills"):** the partial-scan note uses the existing `QuietBlock(text)` (`AlertsScreen.kt`)
   instead of `NoteBlock`; delete `NoteBlock`. Test: the note block is not a stadium (height ≥ 56 dp or equivalent), RED on the old code.
2. **MINOR-2 (must fix: two notices in the same place look different):** the stale notice sits in a `Block` on the slot like the offline
   line, icon and text on the 28 dp line; same texts, Scan now action, colours of the text, TalkBack and `StaleNoticeSourceTest` intent
   (update that test only if it pins the old surface, reason in the report). Render test: stale notice inside a block surface, text at
   28 dp, Scan now calls its callback.
3. **MINOR-4 (must fix):** tests for Loading with a problem (error text shown), Empty+All with flags (flags block and footer shown;
   RED when `|| flags.isNotEmpty()` is dropped at `ScreenerScreen.kt:176`), NoBars body arguments.
4. **MINOR-3 + NIT-1:** complete the board-vs-code list (board "Nothing matched" 24 sp Literata in two paragraphs vs code `titleMedium` +
   one string; board chips wrap vs code scroll with a different set; subline format; code-only mode choice, gear, notices, extra states,
   footer). Fix the TalkBack sentence (state title + body are still two stops as at HEAD), the mutations-file path, and note the bottom
   padding `l` → `xxl`.
5. **NIT-2:** `ModeChoice` and `FilterRow` back to `private` (no test renders them); keep `PageBody` reachable, renamed
   `ScreenerPageBody`. **NIT-3:** make the assertion at `ScreenerBlocksUiTest.kt:217` able to fail or remove it.

Each new test RED on a single one-line mutation in the scratch copy refreshed from the working tree; list them. Full gate. Stop and
report if a fix would change behaviour.
