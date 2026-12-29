# W2b review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2b diff on HEAD `cbd92b8` (`git diff`, `git status`; ignore
`docs/redesign-v3/tickets.md`). Read `runs/W2b/build-brief.md`, `build-report.md`, `runs/W2a2/review-report.md`, spec (W2-Q4, P22),
`docs/v2-stocks/spec.md` rows Q51-adjacent (secret prompt) and **Q91** (stock colours ≥ 5.4:1 both themes). The PM runs Gradle now
(markers `/*M24*/`, `/*M25*/` may appear briefly in `FloatingSheet.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. **Security (highest priority):** the sudo/secret `PromptSheet` keeps exactly its old window behaviour: secure flag when `secret`
   (Q51; also `SecureWhileShown`), no swipe dismiss, no outside-tap dismiss (scrim AND the new margin tap), Back dismiss, no secret text in
   logs/semantics beyond before. Any path where the new margin `pointerInput` or `hideThenDismiss` could dismiss it or answer it?
   Compare with `git show HEAD:android/.../ui/chat/PromptSheet.kt`. Is the secure flag test-guarded?
2. `FloatingSheet.kt`: `hideThenDismiss` — double dismiss (margin tap + scrim tap / Back during the animation), the `isVisible` check if
   the hide is cancelled, caller that hides the sheet itself; removal of the `dismiss` semantics action justified by the M3 1.4.0 scrim
   node (javap `~/.gradle/caches`). Insets applied once, keyboard above text fields (holding form, code search, prompt field).
3. Moved sheets: content, order, callbacks, validation, keyboard actions identical to HEAD; only look changed.
4. **Q91:** the holding preview's gain/loss text on `onBlock` measures 5.12/5.11:1 in light theme (builder's figure). Verify the numbers
   and list every place in this diff where StockColors text now sits on `block`/`onBlock` with its contrast in both themes.
5. Tests guard what they claim; insets-once pin actually fails without the fix?

## Report → `docs/redesign-v3/runs/W2b/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
