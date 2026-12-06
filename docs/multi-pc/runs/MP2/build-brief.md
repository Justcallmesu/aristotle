# MP2 — Android data: the credential store holds a PC list (std)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `PROJECT.md` first, then `docs/multi-pc/spec.md` (Q152, Q157, Q159),
`docs/multi-pc/discovery.md` §1 and §10, `docs/multi-pc/runs/MP-RT/red-team-report.md` (B1, M5, M6, m2, m4).
Code (read it, you build on it): `android/app/src/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt`,
`CredentialCodec.kt`, `PcCredentials.kt`, `KeystoreTokenKey.kt`, and their tests under
`android/app/src/test/java/io/github/justcallmesu/aristotle/data/`.

## Goal
Today the store keeps one entry per PC (`pc.<pcId>`, `CredentialStore.kt:183`) plus an `active_pc` pointer (`:186`), but its API
only reads and wipes the active one. Give it the data-layer API the later tickets (MP2b, MP4, MP5) build on. No caller
behaviour changes in this ticket: every existing call keeps working exactly as today.

## Add
1. `pcs: StateFlow<List<StoredPc>>` — every stored PC from the clear-text fields only (pcId, pin fingerprint, addresses or a
   display address, last used time); NEVER touches the Keystore. Updated on every save/remember/remove/activate.
2. `suspend fun activate(pcId): ActivateResult` (red-team m4): decode the target FIRST; only then move the pointer and publish
   `Paired(target)`. Results: `Activated`, `Unavailable` (Keystore temporarily unavailable, `CredentialCodec.kt` Unavailable
   path: pointer unchanged, current PC stays), `Unreadable` (remove ONLY that entry, pointer unchanged), `Missing`.
3. `suspend fun remove(pcId)`: entry removed in one commit; when it was the active one, the pointer moves to the most recently
   used remaining readable PC (Q157, Q159) or is cleared (`Unpaired`) when none is left. Publishes the new state.
4. Last used: a separate key `used.<pcId>` (epoch millis) in the same preferences file, written when a PC becomes active
   (save, activate). Separate key, NOT a field inside the entry, so an older app's codec never meets an unknown field.
5. Empty pointer with entries stored (an older app removed the active PC, Q159): `load()` picks the most recently used readable
   entry and writes the pointer; with no `used.` keys, any readable entry (stable order: pcId).
6. `save` without `replacing` (red-team m2): refuse (return false, nothing written) when `pc.<pcId>` already exists with a
   DIFFERENT pin fingerprint. Same fingerprint = overwrite as today.
7. `wipeActive()` stays (callers use it today); implement it on top of `remove(activeId)` only if the behaviour is identical
   for today's single-PC case (pointer cleared, `Unpaired`). Check `removeActive` `:176-181`.

All writes under the existing `locked { }` mutex; entry + pointer + `used.` key in ONE `commit()` per operation (kill-safe,
TS1b comment at `CredentialStore.kt:80-85`).

## Non-goals
No change in `AppContainer`, `PcRecords`, `LinkManager`, UI, notifications (MP2b/MP4/MP5/MP6). No new pcId on `LinkState`
(MP2b). No migration of drafts/history (MP3).

## Acceptance (unit tests, Robolectric or the existing test style of CredentialStoreTest)
- `pcs` lists 2 PCs after two plain saves, without a Keystore call (fake codec that fails on decrypt still lists them).
- `activate`: Activated switches state; Unavailable leaves pointer + state; Unreadable removes only that entry; Missing.
- `remove`: of an inactive PC (pointer unchanged), of the active PC with another stored (pointer -> most recently used), of the
  last PC (`Unpaired`, pointer gone).
- Empty pointer + 2 entries + `used.` keys -> load picks the newer; no `used.` keys -> picks the first by pcId.
- `save` id collision with a different fingerprint refused, nothing changed on disk.
- Kill order: each operation's prefs end in one commit (assert by a fake/instrumented SharedPreferences or by reading the file
  between steps the way existing tests do).
- An entry written by this build is still read by the 2.3.0 codec: decode it with `git show v2.3.0:<CredentialCodec.kt path>`
  copied into your SCRATCH project copy (never into the shared tree). Report the result.
- Every existing CredentialStore/PcRecords/AppContainer test still passes unchanged.
- RED first: write the tests, run them against a scratch COPY of the project with the old `CredentialStore.kt` (they fail /
  don't compile — say which), then implement.
- Run only your own test classes: `cd android && ./gradlew --no-daemon testDebugUnitTest --tests '*CredentialStore*'`
  (and any new class), with `-Pandroid.builder.sdkDownload=false` if the build would download. The PM runs the full gate.

## Files you may edit/create
`android/app/src/main/java/io/github/justcallmesu/aristotle/data/CredentialStore.kt`, a new `StoredPc.kt` next to it if needed,
`CredentialCodec.kt` only if a read-only helper for clear-text fields is required, tests under
`android/app/src/test/java/io/github/justcallmesu/aristotle/data/`, `docs/multi-pc/runs/MP2/**`.
NOT yours (parallel workers): `server/**`, `docs/protocol.md`, `CHANGELOG.md` (MP1), `docs/design/**` (MP6-D).

## Hard rules
Never git checkout/restore/stash/reset/commit/push (restore from your own copy or `git show HEAD:<f> > <f>`). RED runs and the
old-codec check happen in a scratch COPY under `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp2/`, never by swapping
files in the shared tree. Shell: one simple command per call or a script file run with plain `bash /abs/path.sh`; no `bash -c`,
heredocs, `{ }` groups, chained `$(...)`; never retry a blocked command in the same form. One Gradle run at a time; wait on it
with the process tool's wait. Kill only PIDs you started (never `pkill`/`gradlew --stop`). No installs, no adb. Do not edit
skills, memory or agent config.

## Stop and ask if
`activate` cannot decode without changing the codec's public behaviour; an existing test must change its expected value;
the 2.3.0 codec cannot read an entry written by the new code.

## Report
`docs/multi-pc/runs/MP2/build-report.md`: API added (signatures), files, tests (names) + RED evidence, old-codec result, assumptions.
