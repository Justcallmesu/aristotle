# W2e3 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2e3 diff on HEAD `909257a` (`git diff`, `git status`; ignore
`tickets.md`). Read `runs/W2e3/build-brief.md`, `runs/W2e3/build-report.md`, spec **W2-Q2a** (look only, both ways), design.md "no
pills", the board `docs/design/v3-redesign/wave2-stocks.py:175-186` + `wave2-lib.py`. Pattern: W2d–W2e2 as committed
(`StockDetailScreen.kt` `BlockSlot`, `TrackRecordScreen.kt`, `AlertsScreen.kt` `QuietBlock`, `ScreenerScreen.kt`). The PM runs Gradle now
(markers `/*M100*/`..`/*M106*/` may appear briefly in `BriefScreen.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/BriefScreen.kt`.
   Every branch: latest missing, no brief with problem / loading / not loaded, brief with and without result, status line present or
   not, empty focus/news/risks, meta line only when written != null (and only with a result, as at HEAD's early return), disclaimer,
   Run again only for today, enabled = `canRerun`, running label, click → `runAgain(lang)`; day chips (labels, selected, `pick`). Texts,
   order, headings, focus row: one merged Button, opens only a valid code; cites text and news chips (link opening). Top bar, snackbar,
   LazyColumn padding. Was `SettingRowLayout` used before in stocks pages, and does it change text styles/colours/min heights vs HEAD
   (look only is fine, behaviour not)? `BriefHomeCard` exactly as at HEAD?
2. Spacing: one block gap between blocks, nothing double-slotted, 28 dp text inset, no pills (head block min height, quiet blocks,
   footer, chip block), focus/news rows as the block row pattern.
3. Tests (`BriefBlocksUiTest.kt`, 13) guard what they claim; source pins scoped to one statement; new `internal` visibilities needed.
4. Board-vs-code list complete (code-only elements: day chips, status line, headline, cites, the problem/loading lines); TalkBack
   deviations listed. No unrelated changes, dead code, unused imports (`HorizontalDivider`, `SectionHeader`, `QuietLine`, `GroupedRows`?),
   duplicated helpers where a shared one exists.
5. The worker saw one `PcStatusPollerTest > nothingIsReadUntilBothHold` failure on an unchanged rerun: say whether anything in this diff
   could touch it (expected: no).

## Report → `docs/redesign-v3/runs/W2e3/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
