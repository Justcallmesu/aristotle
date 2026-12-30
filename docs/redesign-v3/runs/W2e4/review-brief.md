# W2e4 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2e4 diff on HEAD `1260fe6` (`git diff`, `git status`; ignore
`tickets.md`). Read `runs/W2e4/build-brief.md`, `runs/W2e4/build-report.md`, spec **W2-Q2a** (look only, both ways), design.md "no
pills". These pages are not drawn on the board; the pattern is W2d–W2e3 as committed (`StocksHome.kt`, `StockDetailScreen.kt`
`BlockSlot`, `AlertsScreen.kt` `QuietBlock`, `ScreenerScreen.kt`, `BriefScreen.kt`, `settings/SettingsScreen.kt` `RowGroup`/
`SettingRowLayout`). The PM runs Gradle now (markers `/*M109*/`..`/*M114*/` may appear briefly in `StocksPages.kt`; ignore them).
**Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/StocksPages.kt`.
   Holdings: every branch (loading / not loaded / empty / rows), summary texts, colours and muted rule, fee rule, "By value" order, row
   texts, label line, muted value/change, **row TalkBack**: HEAD had `semantics(mergeDescendants = true) { contentDescription }` +
   Button role — is it still one stop reading exactly the description (no doubled text from children)? FAB only when reachable,
   pull-to-refresh, FAB clearance, sheets, visibility effects. News: chips (labels, check icon, selected, RadioButton role,
   `selectableGroup`, `setNewsFilter`), failing-sources text and when it shows, quiet texts per branch, day order/labels, item meta,
   headline, ticker chips (quote, muted, open stock, still separate clickable nodes), item click → link, TalkBack grouping of a news row
   vs HEAD (the worker did not test it). Keys stable and unique. Any text-style, colour or min-height change is look only — fine if
   listed; behaviour not.
2. Spacing: one block gap, nothing double-slotted, 28 dp text, no pills (summary, chips block, quiet blocks, one-row day block).
3. Tests (`StocksPagesBlocksUiTest.kt`, 8): guard what they claim; source pins scoped to one statement; the worker says most wiring is
   only source-pinned — say which deserve a render test. New `internal` visibilities needed.
4. No unrelated changes, dead code (`GroupedRows`, `HorizontalDivider`, `SectionHeader`, `QuietLine` imports/usages), duplicated helpers.
   Report deviations complete (incl. 64 dp news rows, failing line inside chips block, TalkBack).

## Report → `docs/redesign-v3/runs/W2e4/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
