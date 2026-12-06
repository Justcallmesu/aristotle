# MP2 review brief (deep, fresh context, READ-ONLY) — foundation ticket

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP2/build-brief.md` and `build-report.md`, spec
`docs/multi-pc/spec.md` (Q152, Q157, Q159), red-team `docs/multi-pc/runs/MP-RT/red-team-report.md` (B1, M5, M6, m2, m4),
board `docs/multi-pc/tickets.md` (MP2b, MP3, MP4, MP5 build on this).

## Scope
`git diff -- android` plus new `data/StoredPc.kt`, `CredentialStorePcListTest.kt` (under
`android/app/src/{main,test}/java/io/github/justcallmesu/aristotle/data/`). MP1 (`server/`) is uncommitted in the same tree: ignore.
PM edit to know about: the builder stopped because 3 `PcRecordsOrderTest` cases assert the exact key set of one commit; the PM
added the `used.<id>` keys to those literals (`PcRecordsOrderTest.kt:69`, `:76-77`, `:95`). Check each still tests what its title
says (one commit; nothing orphaned).

## Check
1. Foundation fit: does the API carry what MP2b/MP3/MP4/MP5 need (list without Keystore, activate decode-first, remove with
   pointer move, last used, collision refusal)? Name anything they will have to change here again.
2. Kill safety: every operation is ONE `commit()` (entry + pointer + `used.` key). Any path with two edits or an edit outside
   `locked { }`? `remove` of the active PC when the next candidate is Keystore-unavailable (builder: pointer cleared + state
   `Unavailable`) — after a restart, does `load()` recover the right PC, or can the user land on the pair screen with PCs stored?
3. Builder assumption: `load()` falls back to ANOTHER stored PC when the pointer's entry is missing or unreadable. Today (one PC)
   unreadable = D28 path to the pair screen with a notice. Does this change today's single-PC behaviour or the D28 notice? With 2
   PCs, does it silently switch PCs without the Q157 banner (which arrives in MP4)? Is that acceptable as an interim state, or
   must MP2 keep today's behaviour until MP4? Recommend one.
4. Rollback: an entry + `used.` keys written by this build, read by the v2.3.0 code (`git show v2.3.0:<path>` into a SCRATCH
   copy; never `git worktree`): pointer, state, Unpair of the old app (removes only the active, `used.` keys left behind — orphan?).
5. `CredentialCodec.peek` reads clear-text fields: can it ever touch the Keystore or log a token?
6. Concurrency: `pcs` refresh vs `remember`/`forgetAddress` from the link while `activate` runs.
PM mutants already caught: M13 (collision not refused) by `saveRefusesAnIdCollisionWithADifferentFingerprint`; M14 (oldest-used
first) by `removingTheActivePcMovesToTheMostRecentlyUsedRemaining` + `anEmptyPointerWithEntriesLoadsTheMostRecentlyUsed`.
Hunt elsewhere (decode-first in `activate`, Unreadable removes only that entry, one-commit).

## Rules
READ-ONLY; write only `docs/multi-pc/runs/MP2/review-report.md`. Experiments and mutants in a scratch COPY under
`/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp2-review/`, never in the shared tree. No git checkout/restore/stash/reset/
commit. Shell: one simple command per call or a script run with plain `bash`; no `bash -c`, heredocs, chained `$(...)`. One Gradle
run at a time; wait with the process tool; kill only PIDs you started (never `gradlew --stop`). No installs, no adb. Do not edit
skills, memory or agent config.

## Output
Verdict + findings (BLOCKER/MAJOR/MINOR/NIT, `file:line`, evidence, fix), and the answer to item 3 with a recommendation.
