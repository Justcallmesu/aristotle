# Final batch review (deep, fresh context, READ-ONLY): MP6b `4421565` + MP6c `45e2a4d` (+ MP7 docs)

Repo `/home/justcallmesu/project/personal/Aristotle`. Neither fix round had its own review. Scope:
`git diff 0a52199 45e2a4d` (android, docs/design.md, docs/spec.md, CHANGELOG.md, docs/multi-pc/qa-checklist.md). Nobody edits the
tree now. Read `docs/multi-pc/runs/MP6/fix-brief.md`, `fix-report.md`, `sweep-brief.md`, `sweep-report.md`, `review-report.md`,
`docs/multi-pc/runs/MP5/review-report.md`, spec `docs/multi-pc/spec.md` P17-P23, `docs/design.md` §5.

## Check
1. P21 (re-pair answered by another stored PC refused, A intact) and P22 (several namesakes: no Replace): any path around them
   (stale dialog, rotation, the Keystore-page route, the banner's Pair again -> Add a PC)?
2. MINOR 3 fix: post-commit cleanup in app scope + `NonCancellable` around save + `recordName` (builder deviation): can a
   cancelled pair form now leave a half state, or block the UI thread?
3. `switchAndPairAgain`: atomic vs `followActive`; what if the switch returns Unavailable/Unreadable?
4. MP6c naming rule moved to the data layer; the ongoing notification now uses it — "if `pcSwitcher.pcs` is empty when the
   service starts it falls back to the address": any wrong-PC name possible after a switch?
5. Each MP6 review MINOR 1-8 really closed (one line each, file:line).
6. Docs: CHANGELOG Phone lines true to the code (each claim -> file:line or report); `docs/multi-pc/qa-checklist.md` steps and
   expected results match behaviour (P18-P23 included); design.md §5 matches code after P17/P19/P23.
PM mutants caught: M29 (P21), M30 (P22), M31 (last-PC unpair text), M32 (label shows the full URL).

## Rules
READ-ONLY; write only `docs/multi-pc/runs/final-review-report.md`. At most ONE targeted Gradle run in a `git archive 45e2a4d`
scratch copy under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/final-review/` (plus CHANGELOG.md, docs/quotes.json,
local.properties). No git checkout/restore/stash/reset/commit/worktree. Shell: one simple command per call or a script with plain
`bash`; no `bash -c`, heredocs, chained `$(...)`. Do not edit skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, file:line, evidence, fix). Separate real BLOCKER/MAJOR (wrong PC's data touched,
lost drafts, false text to the user) from what can be deferred.
