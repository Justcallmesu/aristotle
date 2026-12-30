# W2f2 review (fresh context, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Uncommitted W2f2 diff on HEAD `3f48ad9` (`git diff android/`, new
`android/app/src/test/java/io/github/justcallmesu/aristotle/ui/pair/PairBlocksUiTest.kt`; ignore `tickets.md`). Read
`runs/W2f2/build-brief.md` (W2-Q2a look only: nothing added or removed) and `runs/W2f2/build-report.md`. The PM runs Gradle now
(markers `/*M129*/`..`/*M132*/` may appear briefly in `PairScreen.kt` / `FingerprintCard.kt`; ignore them). **Do not run Gradle**; edit
only your report.

## Check (behaviour first, against `git show HEAD:<path>`)
1. Every pair step (Entry, Compare, Confirmed scanned / typed), busy, 401 code error + help line, 403 address error, wrong-PC message,
   scan errors (Unavailable vs other), repair mode (top bar, `NoticeBanner`, BackHandler), notice banner, focus request on Unavailable:
   same texts, order, enabled states, callbacks and live regions as HEAD. Note the fingerprint card moved out of the form column into
   its own block after it, and the message line moved out of the form padding: confirm the reading/focus order is unchanged.
2. Additions: the worker added `heading()` to the pair title (HEAD had none; the brief said not to add one). Any other addition or
   removal (semantics, padding that changes the touch area, keyboard/IME) is a finding.
3. Look: blocks on the 8 dp slot with text at 28 dp like the pattern (`ui/stocks/StockDetailScreen.kt:266` `BlockSlot`,
   `ui/components/Block.kt`); outlined fields on the block colour (worker computed outline contrast 4.15:1 light / 4.09:1 dark from theme
   colours: verify the colours they used are the ones the field draws); `FingerprintFromQr`/`FingerprintConfirmed` on `onBlock`; "no pills"
   (`docs/design.md:126`); nothing clipped at 360 dp or large text (repair mode top bar + banner + both blocks scroll).
4. `FingerprintGrid` untouched (shared with `ui/settings/SettingsConnection.kt:151`); Settings fingerprint look unchanged.
5. Tests guard what they claim (20 in `PairBlocksUiTest.kt`); weak or source-only pins; untested claims. Report complete.

## Report → `docs/redesign-v3/runs/W2f2/review-report.md`
Verdict APPROVE / APPROVE-WITH-FINDINGS / CHANGES-REQUIRED; findings BLOCKER/MAJOR/MINOR/NIT with `file:line` and why it matters.
Load `code-review-and-quality`. No `bash -c`, heredocs, nested `$(...)`, process substitution; no git checkout/restore/stash/reset.
