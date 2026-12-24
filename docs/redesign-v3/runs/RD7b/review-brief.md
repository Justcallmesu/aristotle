# RD7b review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted RD7b diff on HEAD `0fac8e5` (`git diff`, `git status` for new files).
Read `docs/redesign-v3/runs/RD7b/build-brief.md`, `build-report.md` (incl. "P21 follow-up"), `docs/redesign-v3/spec.md` P17–P21,
`docs/redesign-v3/runs/RD7/review-report.md` (the findings this ticket closes). The PM runs Gradle now: **do not run Gradle**; edit only
your report.

## Check
1. **P20 (approval safety):** exactly one position reading feeds `placed`, on the answer-rows column; every way the buttons can move
   (block move, content shift inside a capped block, scroll inside it, keyboard, font scale, stack header) now re-arms 600 ms; no path
   where the buttons never arm (two readings alternating, a column that re-measures every frame, e.g. countdown text inside it);
   visual spacing identical to before (`spacedBy(Spacing.m)` vs old layout). Any new way a tap is accepted that was dropped before?
2. Tests: F5 flipped test, tap at Allow once's old position, capped-scroll re-arm, source-test updates: do they guard the claim and
   would they fail if P20 were undone? `ChatRd5bSourceTest` change justified?
3. MINOR-1 pin test and NIT-4 `selectableGroup` assertions: real or tautological.
4. P21 rule (`testutil/RegisterComposeActivityRule.kt` + wiring): correct order, no leak into `src/main` or any APK; `ui-test-manifest`
   is `testImplementation` only.
5. `docs/design.md` P19 cost sentence accurate.

## Report → `docs/redesign-v3/runs/RD7b/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
