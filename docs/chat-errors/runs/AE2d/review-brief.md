# AE2d review brief (deep, fresh context, READ-ONLY)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/chat-errors/runs/AE2c/review-report.md` (MINOR-1, NIT-1), the AE2d
brief and report (`docs/chat-errors/runs/AE2d/build-brief.md`, `build-report.md`).

## Scope
Only AE2d's delta: `android/app/src/main/java/io/github/justcallmesu/aristotle/data/SessionWatcher.kt` (refusal path ~`:198-205`),
`.../data/chat/ChatFeed.kt` (shortcut branch `ownClaim = false`, ~`:139`), tests `SessionWatcherTest.kt`, `ChatFeedTest.kt` (3 new).
Use `git diff -- <those files>`. Another ticket (AE3, UI) is uncommitted in the same tree: ignore every other file.

## Check
1. A watcher refusal never drops a subscription Hermes confirmed; without one it still releases. Any path where the claim now
   leaks forever (a refused watcher resume on a session nobody subscribed, then the chat closes)? Interaction with AE2c's chat
   paths (`ChatFeed.subscribe` own-claim release, rebuild `releaseFirst`), and with a replay gap.
2. NIT-1: keeping the own fresh claim on the shortcut path: can that leave a claim with no subscription behind it?
3. `requestFor` (sudo/secret routing) and notifications after the fix: shown for a confirmed subscription in the race the
   previous reviewer reproduced (probe in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2c-review/`; copy to a NEW scratch
   dir `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2d-review/` with the current `android/` and re-run it).
4. PM mutant M7 (guard forced off) result: `docs/chat-errors/runs/AE3/pm-gate-mut.out`.

## Rules
READ-ONLY; write only `docs/chat-errors/runs/AE2d/review-report.md`. Experiments only in the new scratch dir. No git
checkout/restore/stash/reset/commit. Shell: one simple command per call or a script run with plain `bash`; no `bash -c`, heredocs,
chained `$(...)`. Kill only PIDs you started. Do not edit skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line`, evidence, fix).
