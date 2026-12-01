# AE2d + AE2e review brief (deep, fresh context, READ-ONLY)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/chat-errors/runs/AE2d/review-report.md` (MAJOR-1 this round fixes),
AE2d and AE2e briefs/reports (`docs/chat-errors/runs/AE2d/`, `docs/chat-errors/runs/AE2e/`).

## Scope
Uncommitted delta in `android/app/src/main/java/io/github/justcallmesu/aristotle/data/SessionWatcher.kt`,
`.../data/chat/ChatFeed.kt`, tests `SessionWatcherTest.kt`, `ChatFeedTest.kt`, new `data/chat/ChatWatcherRaceTest.kt`.
`git diff -- <those>` + the new test file. AE3b (UI files) is uncommitted in the same tree: ignore it.

## Check
1. The watcher-refusal race in BOTH orders, using Hermes' in-order dispatch (`~/.hermes/hermes-agent/tui_gateway/ws.py:583-594`):
   prompts reach `requestFor` and the alert router; the claim and id are kept only behind a confirmed subscription.
2. The re-claim at `ChatFeed.kt:162` before `resumed.subscribed`: can it create a claim nobody releases (chat closed, rebuild,
   replay gap, generation change), or let a stale generation claim? Interaction with AE2c's own-claim release and `releaseFirst`.
3. Re-run the previous reviewer's probes (`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2d-review/ReviewProbeAE2dTest.kt`
   and `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2c-review/` race probe) on the current code in a NEW scratch copy
   `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/ae2e-review/`. Report the counts.
4. `ChatWatcherRaceTest`: deterministic? (AE3b's gate saw it fail once while AE2e was mid-edit; the PM loops it 20x, results in
   `docs/chat-errors/runs/AE3b/pm-gate-mut.out`.) Mutant M9 (re-claim broken) result is in the same file.

## Rules
READ-ONLY; write only `docs/chat-errors/runs/AE2e/review-report.md`. Experiments only in the new scratch dir. No git
checkout/restore/stash/reset/commit. Shell: one simple command per call or a script run with plain `bash`; no `bash -c`, heredocs,
chained `$(...)`. Kill only PIDs you started; one Gradle run at a time. Do not edit skills, memory or agent config.
This is the last fix round for AE2d: separate real BLOCKER/MAJOR (lost prompts, a chat that looks live but is not) from deferrable.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line`, evidence, fix).
