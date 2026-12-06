# MPF — final polish before device QA (std)

Repo `/home/justcallmesu/project/personal/Aristotle`, HEAD `45e2a4d`. Read `docs/multi-pc/runs/final-review-report.md` (APPROVE;
items 1-15), spec `docs/multi-pc/spec.md` P17-P23, `docs/design.md` §5, `docs/multi-pc/qa-checklist.md`, `CHANGELOG.md` Unreleased.

## Do
- Item 1: `docs/multi-pc/qa-checklist.md:75` — sheet focus and focus return ARE built (MP6b); make it a check with the expected result.
- Item 2: step 19 (8 PCs): say how to get extra rows (each needs its own certificate: another PC/VM, or "Add as a separate PC" on a
  same-named PC with a new certificate); or test the cap by the message only if fewer PCs are available. Be honest about effort.
- Item 3: add steps for P21 (Pair again on A answered by B -> "This is B, not A"), P22 (two same-named PCs -> no Replace), P23
  (last-PC Unpair text, progress line, Stocks offline "Offline since" once); mark P18 (unreadable pairing) as not producible on a
  device.
- Item 4: P22 dialog (`ui/pair/PairScreen.kt:129,135,143`): a title that does not ask "Replace X?" (new string EN + ID, e.g.
  "Several PCs are called %1$s") and drop the "On this phone" pin row in that variant. Test (source/pure-rule style as MP6).
- Item 6: P22 counts namesakes case-insensitively, like the PC list. Test.
- Item 7: Settings › Pair again on another row: show the same message the sheet shows for Unavailable/Missing. Item 8: try/finally
  clears the pending re-pair marker in `switchAndPairAgain`. Item 13: clear the spent code after a P21 refusal.
- Item 9: `docs/design.md` §5: add P18 banner variant, the P22 dialog variant, and the host-based name rule (rename > server name >
  host[:port if not 8760]). Item 10: CHANGELOG Phone lines: an unreadable pairing is dropped (the app moves to another PC) — keep
  true to code; "Replace" line mentions the several-namesakes case. Item 11: checklist quotes match the app strings exactly.
- Leave items 5, 12, 14, 15 (note them in the report).

## Acceptance
RED first for items 4, 6, 8 (scratch COPY). Own classes, then ONE full `testDebugUnitTest`, `lintDebug` 0 errors.

## Files you may edit
`android/app/src/main/**`, `android/app/src/test/**`, `docs/design.md`, `CHANGELOG.md` (Unreleased), `docs/multi-pc/qa-checklist.md`,
`docs/multi-pc/runs/MPF/report.md`.

## Hard rules
Never git checkout/restore/stash/reset/commit/push. RED in a scratch COPY under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mpf/`
(copy CHANGELOG.md, docs/quotes.json, local.properties). Shell: one simple command per call or a script with plain `bash`; no `bash -c`,
heredocs, `{ }`, chained `$(...)`. One Gradle run at a time; wait with the process tool; kill only PIDs you started. No installs, no
adb. Do not edit skills, memory or agent config.

## Report
`docs/multi-pc/runs/MPF/report.md`: each item, tests + RED, strings added, full test result.
