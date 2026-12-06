# MP3 review brief (deep, fresh context, READ-ONLY) — review the COMMIT `84fe6a9`; data migration of user data

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP3/build-brief.md` + `build-report.md`, red-team
`docs/multi-pc/runs/MP-RT/red-team-report.md` §M6 (the binding migration rules), spec `docs/multi-pc/spec.md`. Review
`git show 84fe6a9 -- android` ONLY (the MP4 builder edits the working tree in parallel: read files with
`git show 84fe6a9:<path>`, never from the working tree). Experiments in a scratch copy made with
`git archive 84fe6a9 android | tar -x -C <scratch>` under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp3-review/`
(also extract CHANGELOG.md and docs/quotes.json from the same commit next to it). RAM is tight: at most ONE Gradle run of yours,
targeted classes only.

## Check (user data: drafts are the user's unsent words — losing one is a MAJOR)
1. Every reader runs AFTER the start step: list every reader of drafts, history, alert keys, `profile.`/`pins.` (ChatViewModel,
   SessionsViewModel, ConnectionLog.start, alert watcher, ProfileSelection, background service, receivers, WorkManager jobs, a
   process started by a notification tap or the update receiver). Any entry point that skips `AppContainer` init?
2. Draft safety: any path where a draft the user typed is lost or overwritten (migration vs early put; newer-wins compares
   timestamps from two clocks?; a draft for a session while `active_pc` is empty; the sweep vs a PC whose entry is briefly
   absent during re-pair `replace` = save new + remove old: does the sweep ever run between them, or after a kill between them?).
3. The two expected-value changes the builder made despite the brief's stop (ConnectionLogTest `pc = "pc"`, AlertsTest
   `alerts_seen.pc1`): confirm each follows from the prescribed format and the test still tests its title.
4. Builder's assumptions: rollback round-trip misattributes history (acceptable?); re-pair to a new pcId loses the old PC's drafts
   until MP5 (board MPD7: is it worse than that — e.g. today's single-PC "Pair again" from Settings now silently drops every draft
   on the next start?) — quantify the user impact and say whether MP3 must keep drafts on re-pair NOW (a small fix) rather than
   wait for MP5.
5. Sweep: can it delete keys of a STORED PC (prefix parsing: `pins.<id>.<profile>#view`, profiles containing dots, pcIds
   containing `.`)? Never legacy keys?
6. One edit per file; idempotency (run twice); v2.3.0 reading the new files (drafts file: v2.3.0 sees no `draft:` keys — what
   does the old app show; alerts: old slot absent).
PM mutants caught: M19 (legacy draft always wins) by `ChatDraftsPerPcTest`; M20 (sweep keeps `used.<orphan>`) by
`PcDataMigrationTest`. Builder reports 20 own mutants killed. Hunt elsewhere.

## Rules
READ-ONLY; write only `docs/multi-pc/runs/MP3/review-report.md`. No git checkout/restore/stash/reset/commit/worktree. Shell: one
simple command per call or a script with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started.
Do not edit skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line` at 84fe6a9, evidence, fix), and the item-4 recommendation.
