# MP3b — MP3 fix round: a re-pair keeps the PC's drafts and history (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP3/review-report.md` (CHANGES-REQUIRED, MAJOR-1),
`docs/multi-pc/runs/MP3/build-report.md`, `docs/multi-pc/runs/MP4/build-report.md` (MP4 is committed just before you start; it
routes Home's "Pair again" into the same re-pair flow), spec `docs/multi-pc/spec.md` Q153, Q160.

## The bug (PM-VERIFIED)
A re-pair gets a NEW pcId (`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/pair/PairViewModel.kt:248`,
`pcId = result.deviceId`). `PcRecords.replace` (`.../data/PcRecords.kt:64-70`) saves the new entry and forgets the old PC's
settings, but MP3 made drafts and history per PC, so the old PC's drafts vanish at once (keys under the old pcId) and the start
sweep deletes them for good. Before MP3, drafts survived a re-pair. `RepairTest` (`android/app/src/test/.../ui/pair/RepairTest.kt`
~:140) now reads the OLD pcId's key, so it passes while the app shows nothing.

## Do
1. `ChatDrafts.copy(from, to, durable)` (one edit) and a matching history copy in `ConnectionLog` (old PC's lines re-stamped to
   the new pcId, one write). In `PcRecords.replace`, copy BOTH durably BEFORE `credentials.save(replacing = old, commitIf)`;
   after a successful save, remove the old pcId's drafts and lines. A cancelled/failed/killed pairing leaves copies under a pcId
   with no `pc.<id>` entry: the MP3 start sweep removes them — no extra code; test it.
   If the new pcId already holds a draft for a session (cannot happen in practice), the newer timestamp wins (same rule as the
   migration).
2. `RepairTest`: its last check reads the NEW pcId's draft (it must fail on the current code = RED).
3. Review NIT-1: a legacy draft WITHOUT a timestamp must not beat an existing per-PC draft (`ChatDrafts.kt:99-101`): the held
   per-PC draft wins. Test.
4. Review NIT-4: `PcDataMigrationTest.kt:108` asserts exactly one edit per file, not `<= 2`.
Do NOT carry profile/pins/home views/home mode/names here: that is MP5 (Q153 full carry-over, red-team M7).

## Acceptance
RED first (items 1-3) in a scratch COPY. Tests: Settings re-pair keeps drafts and history under the new pcId; Home "Pair again"
(MP4's route) the same; cancel keeps the old PC's drafts and the copies are swept at the next start; kill between copy and save
(simulate: copies written, no save) -> old drafts intact, copies swept. Run `--tests '*Drafts*' --tests '*Repair*' --tests
'*PcRecords*' --tests '*ConnectionLog*' --tests '*PcDataMigration*'`, then one full `testDebugUnitTest`.

## Files you may edit
`.../data/chat/ChatDrafts.kt`, `.../data/ConnectionLog.kt`, `.../data/PcRecords.kt`, their tests, `RepairTest.kt`,
`PcDataMigrationTest.kt`, `docs/multi-pc/runs/MP3/fix-report.md`. A read-only reviewer reviews MP4's commit in parallel.

## Hard rules
Never git checkout/restore/stash/reset/commit/push. RED runs in a scratch COPY under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp3b/` (copy CHANGELOG.md and docs/quotes.json next to it). Shell: one simple
command per call or a script with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. One Gradle run at a time, wait with the
process tool; kill only PIDs you started. No installs, no adb. Do not edit skills, memory or agent config.

## Report
`docs/multi-pc/runs/MP3/fix-report.md`: changes, tests + RED evidence, full test result.
