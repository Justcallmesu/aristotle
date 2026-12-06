# MP2f — MP2 review follow-ups (std, small)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP2/review-report.md` (APPROVE with minors) and
`docs/multi-pc/runs/MP2/build-report.md`. MP2 is uncommitted in the tree; you finish it. File:
`android/app/src/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt`, tests in
`android/app/src/test/java/io/github/justcallmesu/aristotle/data/CredentialStorePcListTest.kt`.

## Do
1. MINOR-1: the id-collision refusal (`CredentialStore.kt:105-108`) must also apply when `replacing` is set and
   `credentials.pcId != replacing` (a re-pair whose new id matches a THIRD stored PC with another pin). Same refusal: false,
   nothing written. Test: three PCs, replace A with a credential whose pcId = C's id and a different pin -> refused, disk unchanged.
2. MINOR-4: `remove(active)` when the next candidate's Keystore is Unavailable: in the SAME commit set the pointer to that next
   candidate (not cleared), state `Unavailable`; a later `load()` retries that PC. Test: after this, the pointer names the next
   PC, and `load()` with the Keystore back yields `Paired(next)`.
3. MINOR-6: tests for the `load()` fallback paths that the reviewer's mutants showed untested: pointer entry missing -> falls
   back to the most recently used readable PC in ONE commit; pointer entry unreadable -> that entry removed and fallback, one
   commit; dead entries listed by `pickReadable` are removed (not left behind). Also `forgetAddress` refreshes `pcs`.
   Each test must fail against a mutant of its rule (say which mutant you tried, in a scratch COPY).
Do NOT change `save`'s Boolean result type or `load()`'s return type (those are MP4/MP5's, review MINOR-2/3).

## Acceptance
RED first for 1 and 2 (new tests fail on the current code). Run only:
`cd android && ./gradlew --no-daemon testDebugUnitTest --tests '*CredentialStore*' --tests '*PcRecords*'` (one Gradle at a
time; wait with the process tool). All pass, including the PM-edited `PcRecordsOrderTest` literals (do not touch them unless a
key set really changes; then say so). Report `docs/multi-pc/runs/MP2/fix-report.md`.

## Files you may edit
`CredentialStore.kt`, `CredentialStorePcListTest.kt`, `docs/multi-pc/runs/MP2/fix-report.md`. NOT yours: `server/**`,
`docs/protocol.md` (MP1f runs in parallel), everything else.

## Hard rules
Never git checkout/restore/stash/reset/commit/push; mutants and RED runs only in a scratch COPY under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp2f/`. Shell: one simple command per call or a script with plain `bash`;
no `bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started (never `gradlew --stop`/`pkill`). No installs, no adb. Do not
edit skills, memory or agent config.
