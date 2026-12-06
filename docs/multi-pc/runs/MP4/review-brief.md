# MP4 review brief (deep, fresh context, READ-ONLY) — review the COMMIT (sha given in the dispatch)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP4/build-brief.md` + `build-report.md`, spec
`docs/multi-pc/spec.md` (Q150-Q164, P10-P15), red-team `docs/multi-pc/runs/MP-RT/red-team-report.md` §M1-M5, m5, m6, m8, m9,
`docs/multi-pc/runs/MP2b/review-report.md`. Review the MP4 commit ONLY: the MP3b builder edits the working tree in parallel
(ChatDrafts, ConnectionLog, PcRecords); read with `git show <sha>:<path>`. Experiments in `git archive <sha> android | tar -x`
under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp4-review/` (plus CHANGELOG.md, docs/quotes.json from the commit).
RAM tight: at most ONE Gradle run of yours, targeted classes.

## Check
1. Races: M1 (watcher/profile per PC + generation), M2 (late stock answer after a switch posts nothing; per-PC cursor survives),
   M4 (search cancelled, late find ignored), revoke event (non-conflated, sent before the state; `Revoked(A)` + `activate(B)`
   still removes A; no loop). Try to break each with a staggered probe in the scratch copy.
2. The five forget callers: each removes ONLY its pcId's data; the debug log rule (P14); `nextAfterRemoving` vs what `remove`
   actually picks; the Q157 notice vs the pair-screen notice (never both); a second removal replaces the first.
3. Q156 "switched to = backlog seen": builder's call "only an active-PC change triggers the catch-up; the first PC after a
   restart keeps old behaviour (alerts raised while the app was closed still notify)". Consistent with Q150/Q156? Recommend.
4. One-PC behaviour changes the builder lists (Home "Pair again" now opens re-pair; notification names the PC): match Q160/Q164?
   Anything else that changed for a one-PC user and is not listed?
5. Notification tap with pcId (Q158, m6): a tap for a non-active PC opens Home only; route keys include pcId.
6. API shape for MP6 (`PcSwitcher`, `PcNames`, `HomeModes`): enough for the chip/sheet/Settings list/banner/dialogs in
   `docs/design.md` §5? Name what MP6 would have to add here again.
7. `HomeModeSettingTest` rewritten (expected key `home_mode` -> `homemode.pc1`): migration of the existing global `home_mode`
   value for current users? (Today's value must not be lost: the user's last pick.)
PM mutants caught (see `docs/multi-pc/runs/MP4/pm-gate-mut.out`): M21 (forget removes the active PC), M22 (service stops on a
revoke with another PC stored). Builder killed 20 own mutants. Hunt elsewhere.

## Rules
READ-ONLY; write only `docs/multi-pc/runs/MP4/review-report.md`. No git checkout/restore/stash/reset/commit/worktree. Shell: one
simple command per call or a script with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started. Do
not edit skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line` at the commit, evidence, fix), answers to 3 and 7.
