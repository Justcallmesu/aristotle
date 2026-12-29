# W2d3 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2d3 diff on HEAD `eb7962b` (`git diff`, `git status`; ignore
`tickets.md`). Read `runs/W2d3/build-brief.md`, `runs/W2d3/build-report.md`, spec **W2-Q2a** (look only both ways), **W2-Q3a**, and the
board `docs/design/v3-redesign/wave2-stocks.py:85-91,124-129` + `wave2-lib.py`. Pattern: W2d2 as committed (`StockDetailScreen.kt`
`BlockSlot`, `HoldingLoading`). The PM runs Gradle now (markers `/*M69*/`..`/*M74*/` may appear briefly in `AnalysisSection.kt` or
`TrackParts.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:` of `ui/stocks/AnalysisSection.kt` and `ui/stocks/TrackParts.kt`
   (package path `android/app/src/main/java/io/github/justcallmesu/aristotle/`): every phase (Unknown with/without read problem and
   reachable, Idle, Starting, Running with timer, Failed with/without problem, Done; result shown beside Failed; stale verdict) keeps its
   text, order inside the verdict card, number formats, verdict tone and muted/stale colours, confidence chip, record line click, enabled
   states (Analyze, Retry incl. the read-problem Retry only when reachable, Analyze again), the live region on Failed, headings and
   TalkBack. Past calls: null view draws nothing, empty state text, 3-row collapse, Show N more / less, chip muted, "daily" meta.
   Did the read-problem Retry (was a TextButton beside text) keep its condition and label? Did removing reason dividers lose anything?
2. Spacing: does the page still have exactly one block gap between analysis, past calls and the neighbours (no double or missing
   `BlockSlot` gap, nothing drawn when past calls are null or when phase is Done without result)?
3. Look vs board within W2-Q2a: titles inside blocks, 28 dp text inset, one title size in every phase, Analyze again tonal.
4. Tests (`StockDetailAnalysisBlocksUiTest.kt`, 23) guard what they claim; idle/running/failed bodies; existing `VerdictCardTest`
   unchanged or changed with reason.
5. No unrelated changes, no dead code (`SectionSurface`, `HorizontalDivider`, `SectionHeader`, `QuietLine`, unused imports/constants like
   `PAST_ROW_MIN`, `ROW_PADDING`).

## Report → `docs/redesign-v3/runs/W2d3/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
