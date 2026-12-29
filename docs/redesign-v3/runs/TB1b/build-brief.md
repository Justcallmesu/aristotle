# TB1b — TB1 review fixes (MAJOR-1, MAJOR-2, MINOR-1..6)

Repo /home/justcallmesu/project/personal/Aristotle. Base = HEAD `dee3ad5` + the uncommitted TB1 diff (keep it; the PM commits TB1+TB1b
together). Read `docs/redesign-v3/runs/TB1/review-report.md` (all), `TB1/build-brief.md`, `TB1/build-report.md`, spec row Q-TB1,
`docs/design.md` (§3, §7, line ~486 "no dividers on Chat"). Load `antislop-code`, `antislop-ui`, `antislop-layoutmobile`. Nobody else
edits the tree or runs Gradle; PM files in `runs/TB1/` (pm-gate-mut.sh, pm.out, gate/, review-*) stay untouched.

## Items
1. **MAJOR-1 crash:** no child may be measured with the whole table height (`ChatMarkdown.kt:275`, `:298`; Compose throws above
   262,142 px). Draw the fixed-column edge hairline from the first-column cells or with `drawWithContent` on the grid. Also guard any
   other `Constraints.fixed` that takes a summed height. Test: a table of ~3,000 one-line rows (or fewer rows at font scale 2) composes
   without throwing (Robolectric; RED on TB1 code).
2. **MAJOR-2 widest column unreadable:** when the table scrolls, clamp every scrolling column to `available − widths[0]` so each column
   fits on screen whole (`ChatText.kt:290-293`). Unit test in `ChatLayoutTextTest` with the review's numbers; UI fixture's Notes column
   fully visible at some scroll position.
3. **MINOR-1 RTL:** `placeRelative` (or explicit mirroring) so columns mirror and the fixed column stays at the start edge in RTL. UI test
   with `LocalLayoutDirection` RTL: first column stays put during scroll.
4. **MINOR-2 tap-through:** a tap on the fixed first column must never reach a link in a cell scrolled under it (e.g. a pointer sink on
   first-column cells that does not consume their own link taps). UI test: link cell under the fixed column, tap the fixed cell → link
   handler not called.
5. **MINOR-3:** apply `horizontalScroll` only when the table scrolls; remove the dead `Constraints.Infinity` branch and its wrong comment.
6. **MINOR-4 TalkBack:** merge each body cell so its row/column info sits on the focused node; an empty header cell is not a heading.
   UI test pins heading, collection item info and row-by-row traversal order.
7. **MINOR-5 tests:** ragged rows (short and long rows), the remaining mono-block path (no header), a fitting table (no scroll, fills width).
8. **MINOR-6 docs:** add a "Tables" entry to `docs/design.md` (grid, header band token, row lines as the one exception to "no dividers on
   Chat" with the reason, 64–240 dp, 40% fixed column, scrolling-column clamp), and note the exception at `design.md:486`.
- Not here (→ `docs/suggestions.md` by the PM): review NITs (first-layout cost, inline code chip vs header band contrast).

## Rules
- RED evidence for items 1–4, 6 in a scratch copy of `android/` (never via git).
- Verify: `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` exit 0; wait with the process tool.
- Only `ChatMarkdown.kt`, `ChatText.kt`, their tests, `docs/design.md`. No commits/pushes, no git checkout/restore/stash/reset, no adb, no
  new dependencies. Shell: simple commands or script files with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`. Do not
  edit skills, memory or agent config.
- Stop and report if a fix for item 4 would break link taps inside fixed-column cells, or item 6 conflicts with the custom layout.

## Report → `docs/redesign-v3/runs/TB1b/build-report.md`
Per item: change with `file:line`, tests + RED evidence, gate result, deviations.
