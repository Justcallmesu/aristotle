# MP2b review brief (deep, fresh context, READ-ONLY) — review the COMMIT `2119b86`

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP2b/build-brief.md` + `build-report.md`, red-team
`docs/multi-pc/runs/MP-RT/red-team-report.md` §B1, spec `docs/multi-pc/spec.md`. Review `git show 2119b86` ONLY: the MP3 builder
is editing the working tree in parallel — read files with `git show 2119b86:<path>`, never from the working tree, and ignore
later edits. Experiments only in a scratch copy made with `git archive 2119b86 android | tar -x -C <scratch>` under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp2b-review/` (copy CHANGELOG.md and docs/quotes.json from the same commit
next to it). RAM is tight (~3 GB, a parallel Gradle build runs): at most ONE Gradle run of your own, targeted classes only.

## Check
1. B1 closed: is there ANY path left where a revoke or a forget acts on "the active PC" instead of the PC the state names?
   (`AppContainer`, `PcForget`, `forgetPc`, `LinkManager` producing `Revoked`). Builder's claim: "a cancelled session cannot
   publish after the next one starts, because `collectLatest` waits for the old session to finish first" — prove or break it
   (a `finally`/`NonCancellable` block that writes `current.value`, a child coroutine launched in `scope` instead of the session).
2. Builder's assumption: "a revoke can be missed, never misapplied": a switch overwrites `Revoked(A)` before `AppContainer`
   collects it (StateFlow conflation). Is "missed" acceptable until MP4, or does it hide a worse case (A keeps its dead token,
   switching back to A loops on Revoked -> remove)? Recommend.
3. Consumers: every place that pairs credentials with a link address now checks the PC. Grep for remaining PC-less reads
   (`serverEndpoint` without `forPc`, `as? LinkState.Online` used with credentials) and name each.
4. The 39 test files changed "constructors only": spot-check 8 of them that each still tests its title (look for a test that now
   passes because the pcId mismatch makes a helper return null where the test expected the old non-null path).
5. `Connecting` left PC-less (builder's call, ten UI defaults): any consumer that would act on another PC's `Connecting`?
PM mutants already caught: M17 (revoke -> wipeActive) by `PcForgetTest`; M18 (`forPc` ignores pcId) by `LinkPcIdentityTest`,
`StocksViewModelTest`. Hunt elsewhere.

## Rules
READ-ONLY; write only `docs/multi-pc/runs/MP2b/review-report.md`. No git checkout/restore/stash/reset/commit/worktree. Shell:
one simple command per call or a script run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you
started (never `gradlew --stop`/`pkill`). Do not edit skills, memory or agent config.

## Output
Verdict (APPROVE / CHANGES-REQUIRED) + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line` at 2119b86, evidence, fix), answer to 2.
