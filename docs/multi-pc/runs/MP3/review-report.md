# MP3 review report (commit 84fe6a9, read-only, fresh context)

Reviewed `git show 84fe6a9 -- android`, the build brief and report, red-team §M6, and spec Q150-Q160. I read every file at
84fe6a9 from a `git archive` copy (`~/.hermes/profiles/pm/cache/scratch/mp3-review/src/`). I made one Gradle run there
(targeted, `--no-daemon`). It ran 3 probe tests I wrote (`ReviewProbeTest`) plus `RepairTest` and `PcDataMigrationTest`:
14 tests, 0 failures. Each probe asserts the commit's behaviour as it is, so a pass confirms the behaviour exists.

## Verdict: CHANGES REQUESTED (1 MAJOR, small fix). Everything else is APPROVE quality.

The start step is right: it runs in one place before every reader, uses no flag, is idempotent, and does one edit per file.
The draft migration cannot overwrite text the user typed. The sweep never touches legacy keys. The v2.3.0 interop holds.
The one problem is item 4. Today's single-PC "Pair again" in Settings now loses every draft. The drafts disappear at once,
not at the next start, and the next start deletes them for good. The fix is about ten lines and belongs in MP3, not MP5.

## Findings

### MAJOR-1: "Pair again" in Settings drops every draft: hidden at once, deleted at the next start
- `data/PcRecords.kt:41-50`: `replace` still says "Drafts stay". But drafts are now keyed by pcId, and the old pcId's
  `pc.<id>` entry is removed in the same commit (`CredentialStore.kt:116-119`).
- A re-pair ALWAYS produces a new pcId. `PairViewModel.kt:248` sets `pcId = result.deviceId`, and the server mints a fresh
  random `dev_<12 hex>` on every pairing (`server/internal/devices/devices.go:106`, `Store.Add`). So "Pair again"
  (`ui/AristotleApp.kt:168`) never gets the same-pcId case.
- Right after the re-pair, Home and the chat ask for the NEW pcId (`AristotleApp.kt:149`, `:510`;
  `SessionsViewModel.kt:553`). Every draft badge and every composer is empty at once, in the same process.
- At the next process start, `PcDataMigration.kt:36` sweeps all `pcdraft:<old>:*` keys, because `pc.<old>` is gone.
- Probe `settingsPairAgainHidesEveryDraftAtOnceAndTheNextStartDeletesThem` passes: `drafts.get(new, "s1") == ""` right after
  `replace`, and after a start step the drafts file is empty.
- Before MP3, drafts were global `draft:<sid>` keys and survived a re-pair. That was intended: see TS1 and the test title
  `RepairTest.successReplacesTheOldPairingAndItsSettingsButKeepsDrafts`. Spec Q153 lists drafts among what a re-pair keeps.
- The build brief says "With one PC the user sees exactly what he sees today". This breaks that.
- `RepairTest.kt:140` now reads `drafts.get(old.pcId, "s1")`, a key the app never reads again. The test stays green, but it no
  longer tests its title in user terms. The build report says it does ("but see assumption 4"). That is not accurate.
- The board's MPD7 understates it. It says the drafts are "swept at the next start", but they are invisible at once.
- Fix in MP3: `ChatDrafts.copy(from, to, durable)`, one edit, which runs `ensureMigrated(from)` first. In `replace`, when
  `old != paired.pcId`, call `drafts.copy(old, paired.pcId, durable = true)` on `io` BEFORE `credentials.save`.
  - The sweep makes this safe against kills and cancels with no extra code. If the save is cancelled, fails, or the process
    is killed before the save, the copies sit under a pcId with no `pc.<id>` entry, and the next start sweeps them. After a
    successful save, the old keys are orphans, and the next start sweeps them (or delete them right away).
  - This follows the M7 order (copy, save, delete) for the one file that holds the user's words.
  - Restore `RepairTest`'s last assert to `drafts.get("dev_new000000000", "s1")`. Add: a start step after the re-pair keeps
    the draft; a cancelled re-pair leaves no `pcdraft:dev_new…` keys after a start step.

### MINOR-1: connection history is lost on a Settings re-pair (same mechanism)
`PcRecords.replace` does not touch history. The old pcId's lines vanish from Settings › history at once
(`ConnectionLog.kt:140` filters by pc), and `ConnectionLog.sweep` (`:193-201`) deletes them at the next start. The probe
asserts `entries` is gone. Before MP3 the history survived a re-pair. It is diagnostics only, so MP5 can carry it, but MPD7
should name it. Optional: if MP3 takes the MAJOR-1 fix, re-stamp the old lines to the new pcId the same way.

### MINOR-2: the other "pair again" paths now lose drafts too (no MP3 fix possible; widen MPD7 for MP4/MP5)
These paths forget the entry first and pair later, so no successor pcId is known when the drafts get swept:
- Home's connection-page "Pair again" (`AristotleApp.kt:362`)
- the Keystore page's "Pair again" (`AristotleApp.kt:138`)
- a D28 unreadable wipe (`CredentialStore.kt:288-294`)
- a revoke (`AppContainer.kt:389`)

Before MP3, the global drafts survived these and reappeared after the next pairing (only Unpair cleared them, TS1b). Now
the next start sweeps them. Red-team M5 already says users choose Home's "Pair again" to re-pair, not to forget. For revoke
the loss is defensible. PM/UX call: list these in MPD7 so MP4 (Q157/Q160 forget paths) or MP5 decides keep vs drop.

### NIT-1: a legacy draft with no timestamp always beats a newer per-PC draft
`data/chat/ChatDrafts.kt:99-101`: a time-less legacy draft gets `now`, so it is newer than anything held. Probe
`aLegacyDraftWithoutATimeBeatsANewerHeldDraft` passes. v2.3.0 always writes `draft_time:`, so this needs a corrupted file.
Cheap fix: when the legacy draft has no time, keep the held draft and stamp `now` only when nothing is held.

### NIT-2: the sweep would delete a stored PC's `profile.`/`pins.` keys if its pcId held a `.`
`data/PcDataMigration.kt:44-47` takes `substringBefore('.')`. Probe `aPcIdWithADotLosesItsProfileAndPinsOnEveryStart`
passes: a stored `pc.dev.x` loses `profile.dev.x` and `pins.dev.x.*` on every start. Real ids are `dev_<hex>` (no `.` or
`:`), and `SessionPins.forget` already assumes this, so it is unreachable today. A robust form costs nothing:
`pcIds.none { rest == it || rest.startsWith("$it.") }`. The same goes for `ChatDrafts.ownerOf` and `:`. Profiles that
contain dots are safe, because the split is at the first `.` after the pcId. `alerts_*` and `used.` compare the whole id.

### NIT-3: `PcForget.active()` with the Keystore unavailable no longer clears any history
`data/PcForget.kt:21` passes `null`, so `clearLogs` (`AppContainer.kt:256`) skips the clear. Before MP3 it cleared
everything. The lines are invisible and the next start sweeps them, so only the PcForget doc ("leaves no log behind") is
temporarily untrue. `active_pc` is clear text, so the pcId could come from there.

### NIT-4: `PcDataMigrationTest.kt:108` checks `edits <= 2` per file
That bound allows a migration split into two edits when the file has nothing to sweep. The per-store tests pin exactly 1
edit, so the property is covered. Tighten it or drop the line.

### NIT-5: `ChatDrafts.clear(pcId, durable = true)` commits to disk while holding the lock
`ChatDrafts.kt:57-61`. During Unpair, a main-thread `get`/`put` (Home badges, composer) waits for the disk commit. That is
short and only during Unpair. Do the edit outside the lock, or accept it.

## Check items

1. **Every reader runs after the start step.** Yes.
   - `PcDataMigration.run()` is the first statement of `AppContainer.init` (`AppContainer.kt:314`).
   - Kotlin runs property initialisers in order before `init`. None of them reads drafts, history, alert keys, `profile.` or
     `pins.`. `StockAlertStore`'s constructor read was removed. `ProfileSelection`, `SessionPins` and `HomeViewStore` read
     lazily. `activePcId` and `appUpdates.target` only collect credential/link state.
   - Started in `init` after the step: `connectionLog.start`, `reloadCredentials`, link, `LanAutoFind`, the
     `profileSelection.follow` collector, `watchSessions` and `watchStockAlerts`.
   - ViewModels are built later by the UI.
   - Entry points: `MainActivity` (including `attachBaseContext`), `LinkService` (a sticky restart), `AlertDismissReceiver`,
     `UpdateInstallReceiver` and `PackageReplacedReceiver`. All of them reach data only through
     `AristotleApplication.container` (a synchronized `lazy`), so each builds the container, and runs the step, first.
   - Single process: no `android:process`. No WorkManager or jobs: the datatransport scheduler is removed in the manifest.
   - `Diagnostics` is built before the container but reads none of these files.
   - No entry point skips `AppContainer` init.
2. **Draft safety.** No loss inside the start step. Losses come only from MAJOR-1 and MINOR-2.
   - An early put cannot happen before the step in the app. If one did, the lazy `ensureMigrated` under the lock moves the
     legacy keys first, then writes, so the typed text wins.
   - Newer-wins compares one wall clock (`Instant.now()`, which v2.3.0's drafts also use). A tie goes to the held draft.
   - No draft can be typed without a pcId: chat and Home exist only in `Paired`. With no valid `active_pc` at start, nothing
     moves, and the first access with the active PC's id does it.
   - Sweep vs re-pair: `replace` is ONE commit on the credentials file (save new and remove old). The sweep runs only during
     container construction in the single process, so it can never run between the two halves, and a kill cannot split a
     commit. The real exposure is the end state after the commit (MAJOR-1).
3. **The two expected-value changes are legitimate.**
   - `ConnectionLogTest`: every line is now stamped from its event, so the expected `LogEntry`s gain `pc = "pc"`.
     `newestFirstAndKeptAcrossARestart` still pins order and restart; `nothingSecretCanBeStored` still pins every field
     (the pcId is a device id, not a secret).
   - `AlertsTest`: `alerts_seen.pc1` is exactly rule 4's key, and `kv.map.isEmpty()` after `clear("pc1")` still proves
     nothing is left. Both still test their titles.
   - `RepairTest` is the one changed test that does NOT (MAJOR-1).
4. **The builder's assumptions.** See the recommendation below.
   - The rollback round trip that misattributes history is acceptable. Rollback is debug-only (`adb install -r -d`, red-team
     M6), history is diagnostics with a 7-day cap, and with one PC there is no other PC to misattribute to.
   - "Re-pair loses the old PC's drafts until MP5" understates the impact (MAJOR-1).
5. **Sweep and stored PCs.**
   - `pins.<id>.<profile>` and `pins.<id>.<p>#view` parse to `<id>`.
   - `profile.<id>`, `alerts_after.<id>`, `alerts_seen.<id>` and `used.<id>` parse exactly.
   - Drafts split at `:`. pcIds come from clear-text `pc.*` keys, with no Keystore.
   - Legacy keys are never swept: `draft:`/`draft_time:` have no owner, `alerts_after`/`alerts_seen`/`alerts_pc` do not
     match the dotted prefixes, and unstamped history lines are kept.
   - The only gap is a hypothetical dotted pcId (NIT-2). No other key in the settings or pins files starts with `profile.`
     or `pins.`.
6. **One edit per file, idempotency, and v2.3.0.**
   - Each migration is one `edit`, and each sweep is one `edit` that runs only when something is orphaned. A second run
     writes nothing (asserted per store and in `PcDataMigrationTest`). A kill between files leaves each file whole, and the
     next start finishes the work.
   - v2.3.0 and the drafts file: it sees no `draft:` keys, so composers and Home badges are empty. It never touches
     `pcdraft:*`: its `prune` and `clear` match only `draft:`. So the drafts come back on roll-forward, unless v2.3.0
     Unpairs or re-pairs, and then the sweep removes them correctly. Text sent in v2.3.0 leaves the stale `pcdraft` behind,
     so it reappears after roll-forward (rollback-only, NIT-level). A draft typed in v2.3.0 with a newer time wins.
   - v2.3.0 and alerts: it sees no slot, so `cursor` is null and the first read marks everything seen. Nothing floods.
     Badges may show "new" until that read. On return, the larger cursor and the larger seen are kept.
   - v2.3.0 and history: it reads the lines (`ignoreUnknownKeys`) and drops `pc` on its next write. That is assumption 1,
     acceptable.

The PM mutants M19 and M20 are covered as stated. Hunting elsewhere found the issues above, not uncaught mutants in the
migration code. `AppContainer` wiring (`clearStockState(pcId)` vs `clearAll`) has no unit test, but with one PC the
behaviour is the same (MP4 owns per-PC forget tests).

## Item-4 recommendation
**Keep drafts on a Settings re-pair NOW, in MP3 (an MP3f fix of about ten lines plus two tests). Do not wait for MP5.**

Why:
- Every Settings "Pair again" on today's single-PC app makes ALL unsent drafts disappear at once, and deletes them for good
  at the next start.
- Before this commit they survived. The spec (Q153) and the TS1 test title both say a re-pair keeps drafts.
- MPD7's "do not release between MP3 and MP5" is a process gate only. It leaves `main` with a known data-loss regression for
  two tickets (MP4 is deep), and a test that hides it.
- The fix needs nothing from MP5: copy before save; the sweep cleans up after a cancel or a kill. MP5 generalises it to
  pins, profile, views and history.

Also update MPD7:
- drafts are invisible at once, not only after the next start;
- history is lost the same way (MINOR-1);
- the four forget-then-pair paths lose drafts, and MP3 cannot fix that (MINOR-2), so MP4/MP5 must decide keep vs drop.

## Scratch
`~/.hermes/profiles/pm/cache/scratch/mp3-review/`: `src/` (the archive plus `ReviewProbeTest.kt`), `probe.sh`, `probe.log`.
One Gradle run, `--no-daemon`, exited; no process of mine is still running.
