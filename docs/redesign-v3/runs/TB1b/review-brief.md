# TB1b review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted diff on HEAD `dee3ad5` = TB1 + TB1b (chat tables). Read
`docs/redesign-v3/runs/TB1/review-report.md` (the findings TB1b closes), `TB1b/build-brief.md`, `TB1b/build-report.md`, spec Q-TB1,
`docs/design.md` Tables entry (§5 ~377-392, ~503). The PM runs Gradle now (markers `/*M21*/`..`/*M23*/` may appear briefly in
`ChatText.kt`/`ChatMarkdown.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. Each TB1 review finding (MAJOR-1/2, MINOR-1..6) really closed, with a test that fails without the fix.
2. New risks: the tap sink on first-column cells (`ChatMarkdown.kt:374`, never consumes) — does it break link taps inside fixed cells,
   long-press, the transcript's vertical scroll/fling starting on a table, or text interactions? Per-row measurement: any remaining
   constraint built from a summed height/width? `horizontalScroll(enabled = …)` on a fitting table: overscroll stretch or drag stealing
   still present? Merged cell semantics: link inside a cell still reachable/activatable by TalkBack?
3. Test hygiene: the main-thread clock change (`CalledFromWrongThreadException` workaround) — sound, or hiding a real threading bug in
   production? `ChatTable` made `internal` for a test — acceptable?
4. design.md entry matches the code.

## Report → `docs/redesign-v3/runs/TB1b/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
