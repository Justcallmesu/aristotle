# W2b3 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted diff on HEAD `cbd92b8` = W2b + W2b3 (`git diff`, `git status`; ignore
`docs/redesign-v3/tickets.md`, `spec.md`, `docs/suggestions.md`). W2b was already reviewed: read `runs/W2b/review-report.md` (findings
W2b3 must close), then `runs/W2b3/build-brief.md`, `W2b3/build-report.md`, spec row Q91-a, `docs/v2-stocks/spec.md` Q91 and Q51.
The PM runs Gradle now (markers `/*M25*/`..`/*M28*/` may appear briefly; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. W2b MAJOR-1 closed: holding preview on `surfaceContainerLowest`; `StockContrastTest` really computes WCAG contrast correctly
   (sRGB linearisation, both themes, resolved from the real theme colour schemes, not copied hex), covers every surface stock text sits
   on (grep StockColors usages yourself), bound 5.4 not weakened. Q91-a colour `#AF271D` applied only to light `loss`.
2. W2b MAJOR-2 closed: `PromptSheetWindowTest` (with `LocalActivity = null`) still tests what production does — is nulling the activity
   hiding a real case where the dialog window is not secure while the activity is? UI tests for margin tap / scrim tap / swipe with the
   guards off; source pins.
3. NIT-3 ripple clip; report corrections (MINOR-1/2) accurate.
4. No regression from W2b3 edits on the secret prompt behaviour (compare `git show HEAD:` for PromptSheet.kt).

## Report → `docs/redesign-v3/runs/W2b3/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
