# W2e2 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2e2 diff on HEAD `5f8d5ee` (`git diff`, `git status`; ignore
`tickets.md`). Read `runs/W2e2/build-brief.md`, `runs/W2e2/build-report.md`, spec **W2-Q2a** (look only, both ways), the board
`docs/design/v3-redesign/wave2-stocks.py:160-172,218` + `wave2-lib.py`. Pattern: W2d–W2e1 as committed (`StockDetailScreen.kt`
`BlockSlot`, `TrackRecordScreen.kt`, `AlertsScreen.kt`). The PM runs Gradle now (markers `/*M88*/`..`/*M93*/` may appear briefly in
`ScreenerScreen.kt` / `ScreenerParts.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:` of `ui/stocks/ScreenerScreen.kt` and `ui/stocks/ScreenerParts.kt` (package path
   `android/app/src/main/java/io/github/justcallmesu/aristotle/`). Every `ScreenerKind` branch (Loading with/without problem, NotLoaded,
   NoBars + Settings, NoScanYet, Empty with All filter + Settings, nothing-for-filter, List with candidates / flags / both, footer
   condition), partial-scan note, offline line vs stale notice, mode + filter choices (options, selected, callbacks), top bar (subline,
   settings icon, scan menu), pull-to-refresh, snackbars. Texts, order, plurals, row content and merged TalkBack description, Button
   role, row click → stock, muted colours, enabled states, headings. Did the Stocks Home screener (`ScreenerHomeSection`, `CandidateRow`,
   `StateBlock`, `Note` defaults) stay exactly as at HEAD? The LazyColumn content padding changed (top xs, bottom l → bottom xxl): look only?
2. Spacing: one block gap between blocks, nothing double-slotted, 28 dp text inset, row clip shape, top bar unchanged.
3. Look within W2-Q2a: titles inside blocks, one title size in every state.
4. Tests (`ScreenerBlocksUiTest.kt`, 15) guard what they claim; source pins scoped to one statement; new `internal` visibilities fine.
5. Board-vs-code list in the report complete; TalkBack grouping deviations (state title + body as one stop) listed. No unrelated changes,
   dead code (old `SectionHeaderLine`, `QuietLineOr`, `CandidateList` still used?), unused imports, duplicated helpers where a shared one
   exists (`NoteBlock` vs `QuietBlock`, `StateBlockSlot` vs `HoldingLoading`).

## Report → `docs/redesign-v3/runs/W2e2/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
