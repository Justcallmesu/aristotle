# MP6 review brief (deep, fresh context, READ-ONLY) — UI, review the COMMIT `0a52199`

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP6/build-brief.md` + `build-report.md`, the
binding `docs/design.md` §5 (PC chip, Switch sheet, Settings › Connection & PCs, Unpair one PC, Replace dialog, Rename PC, Ongoing
notification, Banners, Error pages note), spec `docs/multi-pc/spec.md` Q149-Q164, P10-P22 (P17-P22 are being applied NOW by the
MP6b fix round in the working tree — do not report those as findings; read `docs/multi-pc/runs/MP6/fix-brief.md` to know what it
covers). Read code with `git show 0a52199:<path>` only. Load the `antislop-ui` skill (skill_view).

## Check
1. Every §5 requirement vs the code (one row per requirement: met / not met / deviates, with file:line). Especially: the chip on
   EVERY Home state incl. Stocks mode, offline notice and style-B error pages; one shared composable per element.
2. The project has no Compose UI test harness; MP6 tests are pure-rule, source checks and AWT text measurement. Are the measured
   widths the ones the screen uses (same style, same font scale path incl. the app text-size setting)? Any layout claim that is
   only true in the test's recomputation?
3. TalkBack labels, touch targets, Large text ellipsis/no-overlap on 393 dp and ~490 dp tall.
4. Strings: every new key in EN and ID; P10 renames done; no hardcoded user text.
5. Data calls: the UI never decides a business rule itself (switch, remove, next PC, cap, name precedence) — it calls MP4/MP5.
6. What an on-device check must cover (list for the user's device QA).
PM mutants caught: M27 (non-active unpair says "switches"), M28 (log line when another PC stays) by `PcSettingsUiTest`.

## Rules
READ-ONLY; write only `docs/multi-pc/runs/MP6/review-report.md`. No Gradle needed (if you must, scratch `git archive` copy under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp6-review/`, one targeted run). No git checkout/restore/stash/reset/commit/
worktree. Shell: one simple command per call or a script with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Do not edit
skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line` at 0a52199, evidence, fix), the §5 requirement table, the device-QA list.
