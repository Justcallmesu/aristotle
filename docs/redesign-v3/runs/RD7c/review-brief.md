# RD7c review (fresh context, read-only, short)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted diff on HEAD `0fac8e5` = RD7b + RD7c. Scope: the RD7c changes only.
Read `docs/redesign-v3/runs/RD7b/review-report.md` (the findings RD7c closes), `RD7c/build-brief.md`, `RD7c/build-report.md`,
`docs/redesign-v3/spec.md` P19–P21. The PM runs Gradle now: **do not run Gradle**; edit only your report.

## Check
1. `ApprovalDock.kt:88-92`: unclipped `IntRect(positionInWindow().round(), size)` is the right reading for P20; still exactly one reading
   feeds `placed`; can it ever keep the buttons from arming (size/position jitter each frame, sub-pixel rounding flapping)?
2. NIT-5 (rows column only when a button is offered): no path where buttons show but the column (and so the reading) is absent, or
   the reading is absent and `still` therefore never/always true.
3. New tests (`ApprovalDockUiTest.kt:238-275` straddle scroll, `ApprovalDockFontScaleTest.kt` `laterChoiceOver` tap) guard what they
   claim; source-test helper (`ChatRd5dSourceTest.kt:32-43`, `:112-134`) not brittle in a way that blocks harmless refactors.
4. Anything in RD7b's review left open.

## Report → `docs/redesign-v3/runs/RD7c/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
