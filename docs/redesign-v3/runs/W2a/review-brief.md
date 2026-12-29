# W2a review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2a diff on HEAD (`git diff`, `git status` for new files). Read
`docs/redesign-v3/runs/W2a/build-brief.md`, `build-report.md`, `docs/redesign-v3/spec.md` (W2-Q4, P22), `docs/design.md` tokens,
the sheet frames (option A) in `docs/design/v3-redesign/wave2-mockups.html` / `wave2-sheets.py`. The PM runs Gradle now: **do not run
Gradle**; edit only your report.

## Check
1. `ui/components/FloatingSheet.kt`: transparent edge-to-edge `ModalBottomSheet` + inset `Surface`. Does the block really sit above the
   navigation bar (which `contentWindowInsets` default applies in this Material3 version; check the resolved version), and does the
   keyboard push the Model sheet's search field up correctly? Scrim tap on the transparent 8 dp margin: dismisses or swallowed? Drag,
   Back, nested scroll (long Model list) unchanged vs before? TalkBack: any "drag handle"/"dismiss" action lost by `dragHandle = null`
   (was it there before?).
2. Each moved sheet: content, order, callbacks and state identical to HEAD; only look changed. Diff carefully.
3. Tests guard what they claim; `SwitchSheetTest` / `ChatRd5cSourceTest` edits justified and not weakened.
4. Look vs board option A (radius, inset, colours via tokens, no dividers, top padding vs board's 20 dp).

## Report → `docs/redesign-v3/runs/W2a/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
