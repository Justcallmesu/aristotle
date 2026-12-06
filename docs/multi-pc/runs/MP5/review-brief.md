# MP5 review brief (deep, fresh context, READ-ONLY) — review the COMMIT (sha in the dispatch) + the MP3b diff `b0adce0`

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP5/build-brief.md` + `build-report.md`,
`docs/multi-pc/runs/MP4/review-report.md` (Part A came from it), `docs/multi-pc/runs/MP3/review-report.md` + `fix-brief.md` +
`fix-report.md` (MP3b, committed WITHOUT its own review: you cover it), spec `docs/multi-pc/spec.md` (Q153, Q156, Q157, Q159, Q160,
Q162, Q163, P10-P15), red-team §M7, m1, m12. Read code with `git show <sha>:<path>` (the MP6 UI builder edits the working tree in
parallel). Experiments in `git archive <sha> android | tar -x` under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp5-review/` (plus CHANGELOG.md, docs/quotes.json; add `local.properties`
with the SDK path as the MP4 reviewer did). RAM tight: at most ONE Gradle run, targeted classes.

## Check (user data again: drafts, pins, profile; and pairing = security)
1. MP3b (`git show b0adce0`): drafts + history copy before save, old cleared after; cancel/kill orphans swept; any path that
   still loses a draft on re-pair (Settings, Home "Pair again", Keystore page — now via MP5 item 7).
2. Carry-over of all seven kinds: copy -> save -> delete; kill/cancel between steps; one durable write per file on copy (builder:
   delete step up to three edits on the settings file — any kill window that loses data or leaves a half state the user sees?).
3. Same-PC / same-name detection: bytes compare; a different PC with the same hostname offered "Replace" — can the user end up
   overwriting the wrong PC's settings? Is "Add as a separate PC" safe for the duplicate (suffix in MP6)? Can a name match
   (untrusted server text) ever cause a re-pair WITHOUT the user's choice?
4. `SaveResult`: every caller handles Refused/Cancelled; the form never stays busy; `Refused(Full)` vs `addPc` cap.
5. Part A: A1 (`alerts_active`, Q156) across restarts — same PC after restart still notifies, other PC catches up silently; key
   not swept when its PC is removed (builder's call) — harmless? A3 removal lock; A4 announced unreadable PC.
6. Changed expected values (`PcRecordsOrderTest` pins write before the credential commit; `AlertsTest`/`StockAlertsPerPcTest`
   `alerts_active`): each follows from the brief and still tests its title?
PM mutants caught: see `docs/multi-pc/runs/MP5/pm-gate-mut.out` (M24 same-fingerprint, M25 catch-up key, M26 cap); M23 (MP3b
draft copy) caught by RepairTest/PcRecords tests. Hunt elsewhere.

## Rules
READ-ONLY; write only `docs/multi-pc/runs/MP5/review-report.md`. No git checkout/restore/stash/reset/commit/worktree. Shell: one
simple command per call or a script with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started. Do
not edit skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line` at the commit, evidence, fix).
