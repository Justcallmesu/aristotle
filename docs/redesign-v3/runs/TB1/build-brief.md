# TB1 — readable chat tables (Q-TB1 = A)

Repo /home/justcallmesu/project/personal/Aristotle, base = HEAD + whatever is uncommitted from W2a/W2a2 (keep it; do not touch those
files). Read `docs/redesign-v3/spec.md` row **Q-TB1**, `docs/design.md` (tokens, §3 code/output blocks, §7), `docs/v1-tickets/runs/TU1/audit.md`
row C6 (why the old rule existed: cells were ellipsized). Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`.

## Today (verified by the PM)
- `ui/chat/ChatMarkdown.kt:222-263`: `ChatTable` — ≤3 columns: equal-width cells (`ChatTables.cellWidth`, 120–240 dp), one divider
  under the header, no row lines; `columns == 0 || ChatTables.asMono(columns)` (4+) → `MonoBlock` of the raw markdown source.
- `ui/chat/ChatText.kt:266-275`: `object ChatTables` (pure sizing). Test: `ChatLayoutTextTest.kt`.

## Goal (Q-TB1 A)
1. Every table with ≥1 column is a grid. Remove the mono fallback for column count (keep `MonoBlock` only if the table has no
   header cells / cannot be parsed).
2. Header row: shaded band (theme token, e.g. `secondaryContainer`/`onSecondaryContainer` or the token design.md uses for headers;
   W600 as today). Thin `outlineVariant` line between body rows. Outer shape `shapes.small` as today. No column lines unless needed
   for legibility (decide, justify in report).
3. Column widths from content: each column = its widest cell's natural (single-line) width, clamped to [min, max] (start from
   min 64 dp, max 240 dp; justify if you change). Cells past max wrap (never ellipsize, never clip). Pure sizing stays in
   `ChatTables` (unit-testable without Compose); measure text with `rememberTextMeasurer` or `SubcomposeLayout`, whichever is simpler
   and stable for streaming text.
4. If the total width fits, no scroll and the table may fill the width. If not: the first column stays fixed at the start and the other
   columns scroll sideways together (header and body in one horizontal scroll state), with a hairline/shadow edge on the fixed column so
   it reads as fixed. All rows keep equal height across the fixed and scrolling parts (a long wrapped first-column cell must not
   misalign rows).
5. Inline markdown in cells (bold, code, links) keeps rendering as today (`MarkdownTableBasicText`).
6. TalkBack: reading order row by row, header announced; text selection behaviour unchanged vs today.

## Tests
- `ChatTables` unit tests: content widths clamp, fits vs scrolls, first-column-fixed decision; update `ChatLayoutTextTest` where it pins
  the 3-column/mono rule, with the reason.
- Robolectric Compose UI test (pattern `ui/components/FloatingBarUiTest.kt` + `testutil/RegisterComposeActivityRule`): a 5-column table
  renders as a grid (no `|` source text visible), the header and first column cells stay at the same x after a horizontal scroll while a
  later column moves, row heights equal across fixed and scrolling parts with a long wrapped first cell, nothing is ellipsized.
- RED for the UI test and unit tests in a scratch copy of `android/` (never via git in the tree).

## Rules
- Only `ChatMarkdown.kt`, `ChatText.kt` (ChatTables) and their tests; no change to other markdown elements, the composer, approval code.
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; one Gradle at a time
  (11 GB RAM), wait with the process tool.
- No commits/pushes, no git checkout/restore/stash/reset, no adb, no new dependencies. Shell: simple commands or script files with
  plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not edit skills, memory or agent config.
- Stop and report if: the fixed first column cannot keep row heights aligned without a heavy custom layout (describe options), or
  measuring cells makes streaming messages visibly re-layout / jank.

## Report → `docs/redesign-v3/runs/TB1/build-report.md`
Per goal item: change with `file:line`, sizing numbers, tests + RED evidence, gate result, deviations.
