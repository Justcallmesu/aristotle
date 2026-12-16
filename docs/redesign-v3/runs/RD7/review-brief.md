# RD7 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted RD7 diff on top of HEAD (`git diff`, `git status` for new files;
ignore `docs/design/v3-redesign/wave2-*` and `docs/redesign-v3/runs/W2D/*`, another ticket). Read the brief
`docs/redesign-v3/runs/RD7/build-brief.md`, the builder's report `build-report.md`, `docs/redesign-v3/spec.md` P17–P20, `PROJECT.md`.
The PM is running the gate and mutation checks right now: **do not run Gradle**, do not edit any file except your report.

## Check
1. Dependencies are test-only (no `implementation` leak; `ui-test-manifest` as debugImplementation does not ship in release).
   Versions coherent with the BOM/AGP; nothing pulls a newer Compose into the app's runtime classpath.
2. `ApprovalDock.kt` F4 change: behaviour identical in production (same uptime clock, same four reads); the CompositionLocal cannot be
   provided accidentally in app code; no new path where a tap is accepted that was dropped before.
3. Tests really guard what they claim (P19 arming, re-arm on move, F6, tap-time check, FloatingBar semantics); no sleeps; virtual time
   correct; would they catch regressions or are any tautological / testing the test double.
4. F1 fix (`HomeLimitsTest`): deterministic, still tests the original claim (nothing read while offline or hidden), not weakened.
5. `robolectric.properties` with a plain Application: any test that now silently skips setup it needs?
6. F5 test: P20 (just decided) says the fix is RD7b. Check the measurement is sound and advise the simplest correct P20 implementation
   (button row bounds vs block bounds) with the files/lines.

## Report → `docs/redesign-v3/runs/RD7/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line`, each with why it
matters. Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
