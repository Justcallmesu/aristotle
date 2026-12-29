# W2d2 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2d2 diff on HEAD `66a4c25` (`git diff`, `git status`; ignore
`tickets.md`; `spec.md` has the PM's new row W2-Q3a). Read `runs/W2d2/build-brief.md`, `runs/W2d2/build-report.md`, spec **W2-Q2a**
(look only both ways), **W2-Q3**, **W2-Q3a**, and the board `docs/design/v3-redesign/wave2-stocks.py:60-125` + `wave2-lib.py`.
The PM runs Gradle now (markers `/*M61*/`..`/*M65*/` may appear briefly in `StockDetailScreen.kt`; ignore them). **Do not run Gradle**;
edit only your report.

## Check
1. **Behaviour first**, against `git show HEAD:android/app/src/main/java/io/github/justcallmesu/aristotle/ui/stocks/StockDetailScreen.kt`:
   every branch (quote null/stale/unreachable; chart loading/problem/retry, ranges, type toggle, crosshair readout; key numbers with
   missing values; held / not held / holdings loading or not loaded; news empty/problem/list) keeps its text, values, number format, muted
   look, enabled state, click actions (Edit, Add, retry, range, type, All news, news item), TalkBack descriptions and headings, chart
   gestures and the chart's content description. Order and ⋮ unchanged (W2-Q3a). Was Edit a different button kind on HEAD, and did its
   move change what TalkBack reads? Is the Stop/Target line unchanged?
2. `StocksHome.kt` `BlockItem` → `internal`: no other change, Stocks Home unchanged.
3. Look vs board within W2-Q2a/W2-Q3: chart in one block, 28 dp insets as on Stocks Home and Settings; `StockColors` plus arrow and sign
   everywhere. Not-held row 64 dp (builder kept the 48 dp touch target): acceptable?
4. Tests (`StockDetailBlocksUiTest.kt`, 10) guard what they claim; source pins scoped to their own function; the changed pin in
   `StocksHomeBlocksUiTest.kt` still guards what it did.
5. No unrelated changes, no dead code (e.g. leftover `SectionHeader`/`ProblemLine` use, unused imports).

## Report → `docs/redesign-v3/runs/W2d2/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
