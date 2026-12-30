# W2e2 fix round 2 (review 2 `runs/W2e2/review2-report.md`) — same uncommitted tree

Rules, verify command and report format as in `runs/W2e2/build-brief.md`. Append a "Fix round 2" section to `runs/W2e2/build-report.md`.

1. **MINOR-1 (must fix: breaks design.md "no pills"):** the stale notice row gets `vertical = Spacing.s` like `OfflineLine`, so the block is
   never a stadium. Render test with a one-line notice (short text or wide screen): block height > 56 dp; RED when the vertical padding is
   removed.
2. **MINOR-2 (must fix: the guard lost scope):** `StaleNoticeSourceTest` checks that no `liveRegion` sits anywhere from `BlockSlot` to
   `Icon(` in `StaleNotice` (not only on the `Row(` line); RED when the live region is moved onto the `Block(` modifier.
3. **NIT-1:** partial-note height check without the 6 dp slot gap. **NIT-2:** either assert the icon position or drop "icon" from the test
   name. **NIT-3:** fix the Changes section of the build report (`NoteBlock` gone, `ScreenerPageBody`, `ModeChoice`/`FilterRow` private).
   **NIT-4:** import order.

Each new or changed test RED on a single one-line mutation in the scratch copy refreshed from the working tree; list them. Full gate.
Start only when the PM says no Gradle is running.
