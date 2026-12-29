# W2d3 re-review (fix round): Stock detail AI analysis and past calls

Fresh-context re-review of the whole uncommitted diff on `eb7962b` (`AnalysisSection.kt`, `TrackParts.kt`, new
`StockDetailAnalysisBlocksUiTest.kt`; `tickets.md`/`suggestions.md` ignored). I read `review-report.md`, `fix-brief.md`, the
build report's "Fix round", spec W2-Q2a/W2-Q3a, and compared every `AnalysisPhase` branch against
`git show HEAD:…/AnalysisSection.kt`. I did not run Gradle. For the gate and RED runs I rely on the build report and the PM's
mutation script. Paths are under `android/app/src/{main,test}/java/io/github/justcallmesu/aristotle/ui/stocks/`.

## Verdict: **APPROVE-WITH-FINDINGS**

The code is correct. Failure plus an older verdict is now one block with one heading. The live region covers what HEAD's
covered. No behaviour changed, and no BLOCKER or MAJOR finding remains. What is left: one fix-brief item done only in part (a test
name), one test name that again claims more than the test checks, a dead parameter, and stale lines in the build report.

## 1. Phases vs HEAD
| Phase | HEAD | Now | Same? |
|---|---|---|---|
| Unknown + read problem | header; read-failed text; Retry (`conn_retry_now` → `onReadAgain`) only if reachable | one block; same text, same Retry rule (`AnalysisSection.kt:93,185-200`) | yes (unchanged since round 1) |
| Unknown, none | loading if reachable, else not loaded | same strings, `QuietRow` (`:94`) | yes |
| Idle / Starting | hint; tonal Analyze, `enabled = reachable && !starting`; "Starting…" label | identical body (`:134-141`) | yes |
| Running | spinner, tertiary timer, hint; result hidden | identical (`:145-168`); `showCard` false while Running/Starting (`:90`) | yes |
| Failed, no result | header; error-colour "Analysis failed", cause, Retry `enabled = reachable` → `onAnalyze`; live region on the body | own block (`:99`, `showCard` false); same `FailedBody` (`:172-182`) | yes |
| Failed + result | header; failure surface; `Spacer(s)`; verdict card without Analyze again | **one** block: `FailedBody` first, `Spacer(m)`, then the verdict (`:115,245-248`); `onAnalyzeAgain` still only on `Done` (`:110`) | yes (gap only) |
| Done | verdict card with Analyze again (`enabled = reachable`) | same; Analyze again is tonal (approved in round 1) | yes |

Verdict card content order, colours, the record line (`muted = !enabled`) and its click are unchanged. Retry in the merged block
has the same text, `enabled` state and callback as HEAD. TalkBack reading order is failure → verdict, as on HEAD, and the merged
state has one "AI analysis" heading.

## 2. Live region: same as HEAD
HEAD put `liveRegion = Polite` on `FailedRow`'s `SectionSurface`, which held the failed text, the cause and Retry, but not the
header and not the verdict card (a separate surface). Now it is on `FailedBody`'s `Column` (`:173`), which holds exactly those
three items, in both the own-block state and the merged state. The block title (in `RowGroup`) and the verdict body are siblings
outside it. Nothing is added or lost. One small difference: M3 `Surface` was also a traversal group and the `Column` is not.
This has no effect on what is announced or on reading order inside a single column (FYI).

## 3. Tests
- **Starting** (`StockDetailAnalysisBlocksUiTest.kt:201-209`) renders `AnalysisPhase.Starting`. It checks the real "Starting…"
  label, that no "Analyze" label is shown, `assertIsNotEnabled`, and that a click does not call back. It goes RED on M76
  (`&& !starting` removed) and would also catch the label being lost. It guards what it claims.
- **One block** (`:244-255`): one title node, failure under the title, verdict under Retry, no Analyze again. RED on M75
  (`if (!showCard)` → `if (true)`: second title, second live region). It counts title text nodes, not `Heading` semantics; the
  heading property itself is checked in `:162-171`. Fine.
- **Live region** (`liveRegionBounds` `:218-223`): exactly one `LiveRegion` node, equal to `Polite`. RED on M72.
  - The own-block test (`:235-242`) checks that the failed words and the cause are inside and the title is outside. Its name says
    "…holds its words **and Retry**", but Retry's position is never asserted (see MINOR-B).
  - The merged test (`:257-263`) checks that the failure is inside and the verdict is outside. If the region were moved up to the
    body or the block, this test or the own-block test would catch it.

## 4. Report and NITs
- Board-vs-code: the Fix round item 3 (`build-report.md:55`) lists all six gaps the first review named, so the list is complete.
  I found no further board control or data gap. The board's black-bold "Analysis failed" against the code's error colour is a
  style difference, not a missing control (FYI). However, the list was put in the Fix round section, not in the board-vs-code
  section the brief named, and that section still says "No other difference found" (see NIT-C).
- NIT-2: done. The `ColumnScope` import is in order (`AnalysisSection.kt:5`). NIT-3: done (`buildList` at `TrackParts.kt:163`).

## 5. Hygiene
- No new behaviour change, and no ViewModel or navigation change. No unrelated changes.
- Imports: all imports in both main files are used. `ButtonDefaults` (`AnalysisSection.kt:17`) was already unused at HEAD (FYI,
  as in round 1). The test file's imports are all used, but see NIT-D.
- First review's findings: MINOR-1 and MINOR-2 are fixed. MINOR-3 is fixed only in part (MINOR-A). MINOR-3's issue (a name that
  claims an untested case) appears again in MINOR-B.

## Findings

**MINOR-A: fix-brief item 2 not fully done. `Analyze again asks again when the PC is reachable and is off when it is not`
(`StockDetailAnalysisBlocksUiTest.kt:320`) still has its misleading name.** This is the first review's `:281`, and the brief
says to fix both `:190` and `:281`. The test covers only the reachable path; the disabled case is `:328`. Rename it to e.g.
"Analyze again asks again when the PC is reachable". The build report mentions only the idle rename.

**MINOR-B: `the failure is a polite live region that holds its words and Retry` (`:236`) never checks Retry.** Add one line, e.g.
`assertTrue("Retry is inside", live.contains(boundsOf(string(R.string.conn_retry_now)).center))`, or drop "and Retry" from the
name. The code is right (`AnalysisSection.kt:178` is inside the live `Column`). Only the guard is missing.

**NIT-A: dead parameter `AnalysisBody(modifier: Modifier = Modifier, …)` (`AnalysisSection.kt:128-129`).** Its only user was
round 1's `FailedRow`, which passed the live-region modifier. No caller passes it now, so remove the parameter.

**NIT-B: unused `ColumnScope` receiver on `FailedBody` (`:172`) and on `VerdictCard`'s `failure` type (`:240`).** Nothing in
`FailedBody` uses the scope. `failure: (@Composable () -> Unit)?` and a plain `@Composable fun FailedBody(…)` would be simpler.
Relatedly, in `if (result != null && showCard)` (`:102`) the null check repeats `showCard` (Kotlin 2.4 smart-casts through the
local `val`). Both are optional. The `VerdictCard` KDoc (`:222-227`) does not mention the leading failure.

**NIT-C: stale lines in `build-report.md`.** `:12` ("Failure plus older verdict stays two blocks") and `:22` ("No other difference
found") contradict the Fix round. Move the six gaps into the "Board vs code" section (`:18-22`) as the brief asked, and strike
`:12`/`:22`, or mark them as superseded.

**NIT-D: test import order** (`StockDetailAnalysisBlocksUiTest.kt:18-22`). `LiveRegionMode` comes after
`SemanticsProperties`, and `androidx.compose.ui.test.SemanticsMatcher` sits inside the `ui.semantics` group. This is the same
kind of issue as round 1's NIT-2.

**FYI:** the traversal-group change from `Surface` to `Column` (§2). The gap between the failure and the verdict is now
`Spacing.m` inside one block (HEAD had `Spacing.s` between two surfaces); this is look only.
