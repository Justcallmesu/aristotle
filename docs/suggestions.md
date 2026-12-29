# Suggestions

Review findings that are not needed for what the user asked for. Nothing here is scheduled or counted until the user picks it.
Reported once, at the end of the feature.

| Id | From | Suggestion | Why it may matter |
|---|---|---|---|
| S1 | TB1b review MINOR-1 (`ChatMarkdown.kt:303-309`) | Chat tables: draw the scrolling columns as a separate pane beside the fixed first column instead of sliding under it | TalkBack/keyboard focus can scroll a cell under the fixed column (speech correct, highlight hidden). The split pane would also remove the tap sink and the column clamp |
| S2 | TB1b review NIT-1 (`ChatText.kt:292`) | Floor the scrolling-column clamp at 64 dp (`coerceAtLeast(min)`) instead of 1 px | Unreachable at today's minimum window width |
| S3 | TB1b review NIT-2 (`ChatTableUiTest.kt:120-127`) | Tall-table test with multi-line rows (about a tenth of the rows) | Test takes 20 s today |
| S4 | TB1b review NIT-3 (`docs/design.md:382`) | "each cell with text is one TalkBack node" | Blank cells are not focusable |
| S5 | TB1b review NIT-4 (`ChatTableUiTest.kt:134,145,217`) | Measure the real viewport in the table test helper | Assertions only hold at the scroll positions used |
| S6 | TB1 review nits | First-layout cost of big tables (~2 text layouts per cell); inline code chip lighter than the header band in light theme | Possible hitch when a large table first appears; small contrast mismatch |
