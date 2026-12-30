# W2f1 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2f1 diff on HEAD `1b0571b` (`git diff android/`, new
`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/components/StatePagesBlocksUiTest.kt`; ignore `tickets.md`). Read
`runs/W2f1/build-brief.md` and `runs/W2f1/build-report.md`. The PM runs Gradle now (markers `/*M126*/`..`/*M128*/` may appear briefly in
`ErrorPage.kt` / `StatePages.kt`; ignore them). **Do not run Gradle**; edit only your report.

## Check
1. Behaviour unchanged vs HEAD (`git show HEAD:<path>`): texts, order, actions and callbacks, heading + only live region on `ErrorPage`,
   cue/details lines, action pinned on `ErrorPage`. Both callers (`ui/sessions/ConnectionPage.kt:87`, `ui/chat/ChatScreen.kt:921`) get
   the new title size: any caller where Literata 28 breaks layout (e.g. chat page inside a chat top bar, long Indonesian titles in
   `values-in/strings.xml` at large app text size) — check the longest titles.
2. `AristotleTextStyles.pcName` is the right wave-2 page-title style (`components/SubPageTopBar.kt:43`, `theme/Type.kt:182`); scaling
   by app text size the same way the old `headlineSmall` was (or the difference listed).
3. `CredentialsUnavailablePage`: padding/gaps match `ErrorPage`'s; full-width buttons in the scrolling column acceptable vs the brief.
4. Tests guard what they claim; any test relying on Robolectric default width in a way that hides a bug; untested claims listed.
5. Report deviations/gaps complete; no unrelated changes.

## Report → `docs/redesign-v3/runs/W2f1/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`; no git checkout/restore/stash/reset.
