# TB1 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted TB1 diff on HEAD `dee3ad5` (`git diff`, `git status`). Read
`docs/redesign-v3/runs/TB1/build-brief.md`, `build-report.md`, `docs/redesign-v3/spec.md` row Q-TB1, `docs/design.md` (§3, §7, tokens),
`docs/v1-tickets/runs/TU1/audit.md` row C6. The PM runs Gradle now (markers `/*M19*/`, `/*M20*/` may appear briefly in
`ChatMarkdown.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. Q-TB1 delivered: any table with a header is a grid; header band; row lines; content-sized columns 64–240 dp with wrap, never
   ellipsis/clip; fixed first column while the rest scroll; inline markdown unchanged.
2. The custom `Layout` (`ChatMarkdown.kt` ~255-315): intrinsic measurement of `MarkdownTableBasicText` cells — correct for wrapping
   text (min vs max intrinsic), cost on long tables and during streaming (re-measure per token? O(cells) each frame while scrolling?),
   crash risks (0 columns, ragged rows, empty cells, a cell wider than the screen, `Constraints.fixed` with huge heights, unbounded width
   inside a horizontally scrolling parent), placement math with `scroll.value` (does the pinned column overlap/hide cells correctly at
   both scroll ends; does the 40% cap leave the last column reachable).
3. TalkBack semantics (`traversalIndex`, collection info, heading): correct and not making TalkBack worse than before; selection behaviour
   unchanged (text inside a SelectionContainer?).
4. Deviations (intrinsic sizing, 40% cap, fill past 240 dp, `surfaceContainerHighest` header vs the spec's example token): acceptable
   against design.md, or should any go back to the user?
5. Tests guard the claims; `ChatLayoutTextTest` replacement not weaker than what it removed.

## Report → `docs/redesign-v3/runs/TB1/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
