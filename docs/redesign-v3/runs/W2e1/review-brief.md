# W2e1 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2e1 diff on HEAD `f3b5414` (`git diff`, `git status`; ignore
`tickets.md`). Read `runs/W2e1/build-brief.md`, `runs/W2e1/build-report.md`, spec **W2-Q2a** (look only, both ways), the board
`docs/design/v3-redesign/wave2-stocks.py:132-157` + `wave2-lib.py`. Pattern: W2d2/W2d3 as committed (`StockDetailScreen.kt` `BlockSlot`,
`AnalysisSection.kt`, `TrackParts.kt` `PastCalls`). The PM runs Gradle now (markers `/*M78*/`..`/*M83*/` may appear briefly in
`AlertsScreen.kt` or `TrackRecordScreen.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:` of `ui/stocks/AlertsScreen.kt` and `ui/stocks/TrackRecordScreen.kt` (package path
   `android/app/src/main/java/io/github/justcallmesu/aristotle/`). Alerts: problem line + list both shown when both exist, empty vs
   not-loaded text, row texts and order (title, time, text, notes "data as of · silent"), row click → stock, one merged TalkBack item with
   Button role. Track record: every `TrackPageView` branch (Loading, Offline, Failed, NoHistory, OnlyPending, Content with/without
   pending, noMatch); subline; filter menus (labels, options, checked state, select callbacks, Clear all); `VerdictRecordCard` content,
   averages, split bar colours; footer text and How; info icon → sheet; `ScoringSheet`. Texts, order, plurals, enabled states, clicks,
   headings, TalkBack. Is How still announced as a button? Did `FilterRow` taking callbacks keep every wiring?
2. Spacing: one block gap between blocks, nothing double-slotted, the subline and the top bar unchanged.
3. Look within W2-Q2a: titles inside blocks, one title size in every state, 28 dp text inset, 12 dp row padding on alerts per board.
4. Tests (`AlertsTrackBlocksUiTest.kt`, 14) guard what they claim; source pins scoped to one statement; new `internal` visibilities fine.
5. Board-vs-code list in the report complete. No unrelated changes, no dead code (old `SectionHeader`, `QuietLine`, `GroupedRows`
   imports, unused helpers), no duplicated helper where a shared one exists (`QuietBlock` vs W2d2 `HoldingLoading`?).

## Report → `docs/redesign-v3/runs/W2e1/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
