# MP4 review: commit `8278c94` (deep, fresh context, read-only)

I reviewed `git show 8278c94` only. Every cite below is at that commit, and `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

**Experiments.** They ran in a `git archive 8278c94 android` copy under `~/.hermes/profiles/pm/cache/scratch/mp4-review/copy/`, with CHANGELOG.md, docs/quotes.json and local.properties added.
- The probe class is `copy/android/app/src/test/java/io/github/justcallmesu/aristotle/data/Mp4ReviewProbeTest.kt`. The log is `run.log`.
- I made one Gradle test run. The run before it failed at configuration (no SDK path) and ran no task.
  - It covered 8 classes: my probes, PcSwitcherTest, StockAlertsSwitchTest, SessionWatcherPerPcTest, LanAutoFindSwitchTest, BackgroundPerPcTest, PcSettingsTest and NotificationTapPcTest.
  - Result: 56 tests, 0 failures, BUILD SUCCESSFUL.
- Each probe asserts what the code does today, so a green probe confirms a gap.

## Verdict: APPROVE (no BLOCKER/MAJOR; two MINORs worth a small MP4b before MP6)

I could not break the core races:
- M1: the watcher is keyed by PC, generation and profile.
- M2: the epoch and `isActive` checks under the store lock, and posting through `ActivePcGate`.
- M4: `collectLatest` on (Wi-Fi, active PC), plus the `findRun` token.
- The revoke event: sent on an UNLIMITED channel before the state.

All five forget callers remove only their own pcId. The gaps sit in four places:
- the Q156 catch-up trigger (it lives in memory and fires only on an in-process change);
- a check-then-act on removals;
- entries found dead while a removal picks the next PC;
- the container wiring (`SwitchEffects`, the gate, `openTap`), which no test reaches.

## Findings

| # | Sev | Where (`8278c94`) | Finding + evidence | Fix |
|---|---|---|---|---|
| 1 | MINOR | `A/AppContainer.kt:529-538`, `A/data/stocks/Alerts.kt:180`, `:231` | **Q156 catch-up is missed whenever the first PC of a process is not the PC whose alerts were last read.** `switchedTo` runs only when `from != null`, and `catchUpPc` exists only in memory. Probes, all green: (a) D28 at start with A unreadable lands on B and reports `(null, B)`, then B's long-poll notifies `[11, 12, 13]`, raised while the user was on A; (b) the Keystore page "Pair again" with two PCs: same, `[11, 12, 13]`; (c) `switchedTo(B)` followed by a process death before B's first answer: the new process notifies `[11, 12, 13]`. Q159 (empty pointer, start picks B) takes the same path. The 30-minute freshness rule bounds the buzz, but the whole backlog also counts as "N new". | Persist which PC's alerts were last read as active (e.g. `alerts_active` = pcId, written in `take`). Treat the first answer for a pcId that differs from it as catch-up, and persist the `switchedTo` mark too. The same PC across a restart still notifies, which keeps TBA2 one-PC behaviour (see item 3). Add tests for (a)-(c). |
| 2 | MINOR | `A/AppContainer.kt:527-551` (`SwitchEffects`), `:430`, `:456` (`gate.postIf`), `:474` (`openTap`) | **The Q156/Q158 production wiring is untested, the same pattern as MP2b MINOR 1.** No test builds `AppContainer` or `SwitchEffects`. PcSwitcherTest passes its own `ActivePcEffects`, and StockAlertsSwitchTest calls `switchedTo` by hand. Its `onPc1()` even calls `switchedTo("pc1")` for the first PC, which the container never does. Deleting `to?.let(stockAlerts::switchedTo)`, the `gate.change` clear, either `postIf`, or `openTap`'s route would survive the suite: a grep finds no test that references them (`NotificationTapPcTest` only greps `MainActivity` for `openTap(`). | Move `SwitchEffects` and the tap routing into a small class that `AppContainer` only builds (gate, router reset, tray clear, `switchedTo`, `openChat`/`stockOpen`, tap route), and test it. Fix StockAlertsSwitchTest's first-PC setup to match the container. |
| 3 | MINOR | `A/data/PcSwitcher.kt:216-219`, `:187-192` | **Check-then-act on removals.** `revoked()` checks "still stored" outside `removals`, and `remove()` has no check at all. Probes: (R1) a revoke of A queued while the user's Unpair of A is in flight ends with `pairScreen = Revoked` (the pair screen says the PC revoked the phone after the user's own Unpair), and `forgetting(A)` runs twice (epoch +2). (R2) A second `remove(B, Unpaired)` of a PC already gone (double tap, stale Settings row) raises `PcRemoved(name = "dev_bbbbbbbbbbbb")`, a banner named by the raw pc id, and runs a second forget. | Inside `removals.withLock`, return early when `pcId` is no longer in `credentials.pcs`, for every caller. Add both probes as tests. |
| 4 | MINOR | `A/data/CredentialStore.kt:342-346`; `A/data/PcSwitcher.kt:199-203` | **Entries found dead while `remove` picks the next PC are dropped silently.** Probe N: A (active), B (unreadable, still listed) and C. `nextAfterRemoving(A)` = B, but `remove(A)` lands on C, deletes B's entry in the same commit and announces only A. B's `profile.`, `pins.`, `pcname.`, `homemode.` and `pcdraft*` keys stay until the next start's sweep, and Q157's banner for B never shows. The Unpair confirm (Q164) named B. The KDoc says "expected, not a promise", which is acceptable if documented, but no banner and no data clear goes beyond that. | Return the dead pcIds from `remove` (as `open()` does with `LoadResult.removed`). Have `PcSwitcher` forget their data and announce them (the second banner replaces the first, Q164). Optionally, `nextAfterRemoving` could skip entries already known unreadable. |
| 5 | NIT | `A/data/PcRecords.kt:64-66`, `:76` | **Unlisted one-PC change.** Any re-pair (Settings "Pair again" and now Home "Pair again") gets a new pcId, and `replace` forgets `homemode.<old>`. A user on Stocks lands on Chats after re-pairing. Before MP4, `home_mode` was global and survived. This is within Q162 ("MP5 carries it on re-pair"), but the build report's one-PC list says "the view the user sees is the same". | List it. MP5's carry-over includes `homemode.` and `pcname.user.`. |
| 6 | NIT | `A/data/PcForget.kt:38-40` vs `A/data/PcRecords.kt:40` | Unpair forgets the names again after the entry goes. The PcForget paths (revoke, unreadable, Keystore page) do not, so a `/v1/me` answer that lands between `clearData` and `remove` leaves `pcname.server.<id>` until the next sweep (m3). In practice this can't happen: a revoked PC answers 401, and the other two have no link. | Re-run `names.forget` after `removeEntry()` in `PcForget.forget` for symmetry, or note it. |
| 7 | NIT | `A/data/HomeModes.kt:37-44`, `A/data/PcDataMigration.kt:34` | Migration edges (item 7): (a) with an empty pointer (Q159) the old `home_mode` waits one start, and that run shows Chats; (b) a pointer naming an entry that turns out unreadable (D28) gets the value, which is then forgotten with it. | Accept, or document in the KDoc. |

## Item 1: races (staggered probes)
- **M1, holds.** `ProfileSelection.publish` sets `PcProfile(pcId, profile)` at once (`ProfileSelection.kt:79-82`).
  - The watcher runs only when `selection.pcId == socket.pcId` and keys `Watch(pcId, generation, profile)` (`SessionWatcher.kt:110-121`).
  - `fallBack(pcId, …)` is guarded, and the foreground `SessionRepository`/`SessionsViewModel` read only their own PC.
  - The builder's staggered and both-order tests are green in my run. I agree with technical call 10 (a global generation names one socket).
- **M2, holds.** `take` drops on epoch or `!isActive` under the store lock, and the post goes through `gate.postIf`, which shares the monitor with the tray clear.
  - The racy order is: B's held poll answers after the credentials moved but before `switchedTo` runs on the main thread. B's alerts then count as new, but `gate.postIf(B)` fails (the gate is still A), and the next answer is the catch-up, which sets `seen` to its seq. The end state is correct.
  - The cursor survives every switch (test green). Finding 1 is the restart variant.
- **M4, holds.** `scan`+`drop(1)` keeps the last non-null PC, so a Loading blip is not a switch. `collectLatest` cancels the search, a late `useFound` is dropped by pcId (MP2b), and the Settings `findRun` token blocks a stale result.
- **Revoke event, holds except finding 3.**
  - `revoked.trySend(pcId)` comes before `current.value = Revoked` (`LinkManager.kt:258-259`), on an UNLIMITED channel with one consumer.
  - "Revoked(A) + activate(B) removes A, A dialled ≤ 2" is green, with no loop.

## Item 2: the five forget callers
- **Scope.** Rows a-e each remove only their pcId; the tests assert the key sets and are green.
- **Data.** `forgetData` runs before the entry goes on every path, and alert keys are cleared again after it (`AppContainer.kt` forget lambda).
- **Debug log (P14).** It is cleared only when `pcs` is empty after the removal. The exception is an unreadable entry, which keeps it even when it was the last PC. That matches today's start path (the old `load()` never cleared it), so it is consistent with P14's "as today".
- **`nextAfterRemoving` vs `remove`.** Same order (last used desc, then id) over the same keys. They differ only for dead entries (finding 4), and with a null pointer, which is unreachable after `load` (Q159 writes one).
- **Q157 vs the pair-screen notice.** `announce` sets exactly one of the two, `pairNoticeFollows` maps only non-null values, and `Paired` clears `pairNotice` (`AristotleApp.kt:148`). The two are never visible together. A second removal replaces the first banner (test green).

## Item 3: Q156 "switched to = backlog seen"
**Answer: the rule is consistent with Q150/Q156. The trigger is too narrow.**
- Q150 and Q156 speak only of alerts raised "while you were on another PC".
- Alerts that the same PC raised while the app was closed are not covered, so they should still notify (TBA2 one-PC behaviour). The builder is right to keep that.
- But "first PC after a restart" is a proxy for "the same PC as last time", and it fails in four cases (finding 1):
  - D28 fallback at start;
  - the Keystore page's "Pair again" with two PCs;
  - Q159;
  - a process death between a switch and the new PC's first answer.

**Recommendation:** key the catch-up on a persisted "last PC whose alerts were read as active" instead of `from != null`.

## Item 4: one-PC behaviour
The listed changes match the decisions:
- Home "Pair again" opens that PC's re-pair form, and Back returns to Home (Q160, M5 c; RepairRoute is the Settings flow already in use).
- The ongoing notification names the PC, with "Reconnecting to X…" and "Hermes isn't running on X" (Q164, P11). The EN/ID strings are added.

Not listed:
- The Home mode resets on re-pair (finding 5).
- The Keystore page "Pair again" now also clears that PC's history, and revoke/D28 now delete drafts, profile and pins at once instead of leaving them for the next start's sweep. Both are invisible, because the next pairing has a new pcId.
- Session alerts that arrive before `gate.follow` runs at start are dropped. That window is milliseconds.

## Item 5: notification taps
- **Validation.** `OpenSession.validPc`/`OpenStock` reject an empty or over-256-character `pc`.
- **Routing.** `MainActivity` sends both taps through `openTap`, which waits for a non-Loading state. `NotificationTaps.route`: a tap with no pc (an older build's) opens; another PC's, or any tap while Unavailable, opens Home only (`openHome`, which resets the page and the stock stack).
- **Stamping.** `Notifier` stamps `postedFor()` = `gate.current` inside the gate's monitor.
- **Route keys.** Chat, cron and running keys include the pcId (`AristotleApp.kt:695`, `:732`, `:770`).
- **Behaviour is correct.** Only the wiring is unguarded (finding 2).

## Item 6: API shape for MP6 (design.md §5)
Enough for the chip, the switch sheet rows (name, address, `lastUsedAt`, active), the Unpair dialog (`nextAfterRemoving` + `container.unpair`), Rename (`PcNames.rename`, `serverName` for the hint), the banner (`removed`/`removedShown`) and the dialogs.

MP6 would have to add here:
- (a) **The pin fingerprint in `PcView`.** The duplicate-name suffix `· 4F2A` needs it; `StoredPcInfo` has it, but `PcView` drops it.
- (b) **"Pair again" for a non-active Settings row.**
  - `pairAgain(pcId)` sets `repairRequest`, but `AristotleApp.kt:343` ignores any request that is not the active PC. It stays set until the next switch.
  - `RepairRoute` needs that PC's decoded `PcCredentials`.
  - MP6 must switch first, or route by pcId.
- (c) **Banner copy by `reason`.** "removed this phone" is wrong for Unreadable, PairAgain and Unpaired. MP6 picks the text; the reason is there.
- (d) **A message for `SwitchResult.Unavailable`/`Unreadable` after a sheet tap.**
- (e) **The 32-character display cut.** Storage caps at 64.

## Item 7: `HomeModeSettingTest` rewrite and migration
- **The rewrite is legitimate.** The test still checks Chats first, the pick remembered, and a damaged value giving Chats. The key changed per Q162.
- **The old value is not lost.**
  - `PcDataMigration.run` (first in `AppContainer.init`, before anything reads) calls `HomeModes.migrate(active)`. It moves the global `home_mode` to `homemode.<active pc>` in one edit and deletes the old key.
  - If the PC already has its own value, that value wins.
  - Both are tested: `q162TheOldGlobalViewBecomesTheActivePcsInOneWriteOnce` and the sweep test (green).
  - `HomeModes` is read lazily, so its first read follows the migration.
- **Edges:** see finding 7. Today's user with one PC and a valid pointer keeps the last pick.

## Probes (reviewer, scratch only; all asserted the current behaviour and passed)
| Id | Shows | Output |
|---|---|---|
| Q156-D28 | first PC after D28 = B, B's backlog notified | `notified=[11, 12, 13] seen=8` |
| Q156-keystore | Keystore page Pair again with two PCs | `notified=[11, 12, 13]` |
| Q156-restart | `switchedTo` lost on process death | `notified=[11, 12, 13]` |
| R1 | revoke queued during the user's Unpair of the same PC | `pairScreen=Revoked forgotten=[A, A]` |
| R2 | second remove of a PC already gone | `PcRemoved(name=dev_bbbbbbbbbbbb)`, forgotten twice |
| N | dead next candidate | `next=B state=C pcs=[C]`, B's six per-PC keys left, banner names A only |
