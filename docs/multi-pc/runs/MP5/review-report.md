# MP5 review: commit `c41bb39` + MP3b `b0adce0` (deep, fresh context, read-only)

I read code only through `git show` / `git archive` of the two commits. Every cite is at `c41bb39` unless marked `b0:`. `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

**Experiments.** They ran in a `git archive c41bb39 android docs CHANGELOG.md` copy under `~/.hermes/profiles/pm/cache/scratch/mp5-review/`, with `local.properties` added.
- The probe class is `android/app/src/test/.../ui/pair/Mp5ReviewProbeTest.kt`. The log is `run.log`.
- I made one Gradle run. It covered 13 classes: my probes, AddPcTest, RepairTest, PairMatcherTest, PcSwitcherTest, PcSwitchWiringTest, StockAlertsLastReadTest, AlertsTest, StockAlertsPerPcTest, PcRecordsOrderTest, PcRecordsPerPcTest, ChatDraftsPerPcTest and ConnectionLogPerPcTest.
- Result: **142 tests, 0 failures**, BUILD SUCCESSFUL.
- Each probe asserts what the code does today, so a green probe confirms a gap.

## Verdict: APPROVE (no BLOCKER/MAJOR; three MINORs, best fixed in a small MP5b or folded into MP6)

Things I checked and could not break:
- The pin is compared as parsed bytes, before the name.
- A name match never stores anything without the user's tap. Back, a stale tap after Back, and Cancel all store nothing (`AddPcTest:316-327`).
- The carry-over order holds: one durable edit per file on the copy, then one credential commit, then the delete.
- Cancel or kill before the commit leaves the old PC intact, and the start sweep removes the copies. That covers all seven kinds: `PcDataMigration.kt:40-45` sweeps `profile.`, `pcname.server.`/`pcname.user.`, `homemode.`, `pins.<id>.*`, drafts and history.
- `SaveResult` has a single caller (`PairViewModel.store`), and its `when` is exhaustive.
- Part A works as briefed.

The gaps:
- an explicit re-pair never looks at the pin (P1);
- with two stored PCs of the same name, Replace can target the wrong one (P2);
- the work after the commit runs in a scope that the commit itself causes to be cleared (P3).

## Findings

| # | Sev | Where | Finding + evidence | Fix |
|---|---|---|---|---|
| 1 | MINOR | `A/ui/pair/PairViewModel.kt:287-288`; `A/data/PcRecords.kt:76` | **"Pair again" for A, when the PC that answers is another stored PC B, deletes A and adds a second row for B.** With `replacing != null` the matcher is skipped entirely (technical call 9 says "never matches by name", but it never matches by pin either). Probe P1: A and B are stored, the user opens A's re-pair form (Settings, Home or the Keystore page) and pairs at B's address or QR. Output `rows=[dev_new…/0101 0101, dev_bbbb…/0101 0101]`: two rows with one certificate, A is gone, and A's draft now sits on the new B row. Before MP5 this could not happen (one PC only). With Add a PC it is one wrong address away (two PCs on one desk). Q153 says "one row per PC". | When `replacing != null` and the pin matches a different stored PC, store nothing and show a line ("This is <B>, not <A>"). Or re-pair B's row and leave A alone. Add the probe as a test. |
| 2 | MINOR | `A/data/PairMatch.kt:43` | **Two stored PCs with the same server name: Replace is offered only for the most recently used one, and the dialog does not say which.** This state is reachable through "Add as a separate PC". Probe P2: "desk" (pin 0303) and "desk" (pin 0404, used last) are stored, and a third certificate named "desk" is paired. The dialog shows "Replace desk?" with `On this phone 0404 0404`, and Replace removes the 0404 row. A user whose 0303 PC got the new certificate loses the working 0404 pairing: its token is deleted, and its data moves to the new row. The only hint is the 8-hex line. "Add as a separate PC" itself is safe (no carry, nothing overwritten), but the two rows look identical until MP6's `· 4F2A` suffix. | With more than one namesake, either skip the name match (offer only Add as a separate PC / Cancel) or let the user pick the row. At minimum, MP6 should put the user's rename and the fp suffix in the dialog title. |
| 3 | MINOR | `A/data/PcRecords.kt:82-90`, `A/ui/pair/PairViewModel.kt:316-317`; `A/ui/AristotleApp.kt:336`, `:449`, `:894-898` | **The work after the commit and `recordName` run in the pair form's `viewModelScope`, which the commit itself gets cleared.** The commit makes the new PC active, so `page` (`rememberSaveable(pc.pcId)`) resets and `RouteScope("sessions-<new>")` calls `RouteStores.ownerFor`, which runs `store.clear()`. That cancels the scope. The delete step is a `withContext(io)` block of 4-5 durable commits; the main thread is free, so a frame can clear the ViewModel during it. Then `clearHistory(old)`, `ServerVersions.clear(old)` and `recordName(new, pc.name)` never run. Probe P3 cancels the scope at the delete step's last write: active = new, the old history line is still there, `recorded=null`. The user loses nothing: the leftovers belong to an unstored id (invisible, swept at the next start), and the dialer's `/v1/me` records the name on the first connect (`AppContainer.kt:174`). But the documented "delete old, then record the name" is unreliable on a device. Every test runs on an Unconfined scope, so none can see this. Before MP5 the same tail existed without `recordName`. | Run everything after the commit under `withContext(NonCancellable)` in `replace`. Record the pair reply's name in `AppContainer.savePairing` after `Saved`, also under `NonCancellable`. Add a test with a scope cancelled at the commit. |
| 4 | NIT | `A/data/PairMatch.kt:40-41`; `AddPcTest.kt:229` | The same pin with a different server name re-pairs that row silently. Red-team m1 asked to ask here: with a copied state dir, two PCs share one pin. Brief item 2 and Q153 settle it as "same pin = same PC", and AddPcTest pins it on purpose. This is listed only because m1 asked for it. | PM: accept (m1 already ASSUMED no copied state dir), or ask when the names differ. |
| 5 | NIT | `A/data/PcSwitcher.kt:154` vs `A/data/CredentialStore.kt:122-123` | The cap is counted two ways. `addPc` counts the listed PCs; `save` counts the `pc.` keys. An entry whose clear text does not parse is not listed, so with 7 listed and 8 keys `addPc` answers Started, the PC spends the code, and `save` refuses `Full`. The PC then keeps a device token the phone never uses (Replace-dialog Cancel and Collision do the same, accepted per design.md §5 and TS1b). | Count `pc.` keys in `addPc` too (expose a count from the store). |
| 6 | NIT | `A/data/PcSwitcher.kt:153-162`, `A/ui/AristotleApp.kt:404-413` | `addRequest` is only consumed by `PairedPages`, and a switch or Unpaired never clears it (unlike `repairRequest`, `:280`/`:285`). An `addPc()` that lands while the app is Unavailable/Unpaired opens Add a PC later, unasked. MP6 only calls it from Paired screens. | Clear it in `followActive` with `repair`. |
| 7 | NIT | `A/data/stocks/Alerts.kt:266-273` | `alerts_active` keeps a removed PC's id, even after the LAST PC's Unpair (`clear`, not `clearAll`). It is harmless: a stale id differs from every live id, so the next PC's first answer catches up, which is right, and it was `after == null` there anyway. The only cost is a pc id left on the phone after "unpair everything". | Accept (builder's call 1), or drop the key in `unpair` when `pcs` becomes empty. |
| 8 | NIT | `b0: A/data/PcRecords.kt:73-87` | History lines the OLD link writes between the copy and the commit (it stays live while the re-pair form shows) are not carried, and `clearHistory(old)` drops them. A few diagnostic lines at most. Drafts and pins cannot change then, because no composer or list is on screen. | Accept. |
| 9 | NIT | `b0: RepairTest.kt:168` | `homePairAgainKeepsDraftsAndHistoryUnderTheNewPcIdToo` runs the same `repair()` as the Settings test, so it adds no coverage of Home's route. The fix report says so (same `RepairRoute` and `replace`), so it is honest, just redundant. | Drop it, or drive `PcSwitcher.pairAgain`/`repairRequest`. |

## Check items

**1. MP3b (`b0adce0`).**
- `ChatDrafts.copy` is one edit. Newer wins; a tie keeps the target's draft.
- `ConnectionLog.copy` is one durable edit, read from the file under the mutex.
- Both run before `save(replacing, commitIf)`, only when `wanted()` and the id changes; the old id is cleared after `Saved`.
- Cancel/kill orphans: RepairTest's cancel and kill tests, and AddPcTest's cancel and commit-kill tests, sweep them (green).
- The NIT-1 legacy rule is correct (`b0: ChatDrafts.kt:127-133`).
- Paths that still drop drafts on a later pairing, all by design or out of scope:
  - a revoke and a D28 unreadable wipe (no entry left, m1);
  - the Keystore page with NO pointer (`pairAgainUnavailable`, `AristotleApp.kt:177`);
  - Home "Pair again" for a non-active row: `AristotleApp.kt:395` ignores it, MP6 (MP4 6b);
  - and finding 1 (the wrong PC answers an explicit re-pair).
- The Keystore page with a pointer now carries the data (item 7, `AddPcTest:474-497`).

**2. Carry-over (7 kinds).** One durable edit per file on the copy: drafts, pins (with Home views, since `HomeViewStore` keys are `pins.<pc>.…#view`), settings (profile + `pcname.user.` + `homemode.`) and history.
- A kill or cancel at any point before the commit leaves the old PC fully intact, and all copies are swept at the next start (tested).
- After the commit, the delete step's up to three settings edits plus the pins, drafts and history edits only touch an id that is no longer stored. A kill between them leaves invisible orphans for the sweep: no half state the user sees.
- In-memory: `names.reload()` and `homeModes.reload()` after the copy. `ProfileSelection.forget(old)` publishes null only while it still follows old, and `follow(new)` then reads the carried key. Both orders end right.
- Copies are skipped when the new id is already stored (no overwrite of another PC's data).
- The cancellation gap after the commit is finding 3.

**3. Same PC / same name.**
- Bytes compare: `Fingerprint.parse(...).contentEquals(pin)`, `PairMatch.kt:40`. The pin is the one the pair request was pinned to, not server text.
- A name (untrusted) only ever yields `SameName` → `offer()`. Storing then needs `onReplace`/`onAddSeparately`. `cancel()` nulls `offered`, a stale tap is ignored, and a double tap is guarded (`offered = null` first). So no re-pair happens without the user's choice.
- Wrong-PC overwrite is possible only through the user's Replace tap, and it gets likely with namesakes (finding 2).
- "Add as a separate PC" is a plain save with no carry: safe. Duplicates are told apart only once MP6 adds the suffix.
- The rename is never compared (`names.of(..).server`), nor the mDNS name.

**4. `SaveResult`.**
- `Cancelled` → `busy=false`.
- `Refused(Collision|Full)` → `backToEntry` with a message.
- An exception → `StoreFailed`.
- `Saved` stays busy until the route leaves, which it always does, because every save makes the new PC active.
- `Refused(Full)` agrees with `addPc` except for finding 5.
- A re-pair at 8 is not refused (`adds` false; tested).

**5. Part A.**
- **A1.** `catchingUp = catchUpPc == pc || alerts_active ∉ {null, pc}`, and the key is written in `take`'s one commit.
  - The same PC after a restart notifies; another PC catches up. All 7 `StockAlertsLastReadTest` cases are green.
  - `switchedTo` persists nothing, so a death before the first answer still catches up.
  - The key not being swept is harmless (finding 7).
- **A2.** The wiring moved to `PcSwitchWiring`; its 9 tests are green, and the first-PC case matches the container.
- **A3.** `remove` checks `stored()` (listed or pointer) inside `removals`. A double tap or a revoke after Unpair does nothing.
- **A4.** Entries that vanished with a removal are forgotten and announced after the main notice (Q157/Q164: the second banner wins). `nextAfter` runs the same `pickReadable` without writing.

**6. Changed expected values.**
- `PcRecordsOrderTest`: the pins copy before the single credential commit follows item 4, and the title (one commit) is still asserted. That class builds records without `settings`, so the settings copy before the commit is asserted by `AddPcTest:384-399` instead.
- `AlertsTest` ×2 and `StockAlertsPerPcTest` ×2: the extra `alerts_active` key and "B after A = catch-up" follow A1. The original "B's own last look" check survives in `theFeedStartsFromAnotherPcsOwnLastLookWhenItIsBound`.
- The `AlertsTest` follow-up take switched pc2 to pc1. The title assertion (the answer is dropped) is unchanged, and with pc2 the follow-up would now rightly be a catch-up.
- `StockAlertsSwitchTest` drops the first-PC `switchedTo`, matching the container.
- All of these follow from the brief and still test their titles.

## Probes (reviewer scratch only; each asserted the current behaviour and passed)

| Id | Shows | Output |
|---|---|---|
| P1 | explicit re-pair of A answered by stored B | `rows=[dev_new…/0101 0101, dev_bbbb…/0101 0101]`, A gone, A's draft on the new row |
| P2 | two "desk" rows, third cert named "desk" | `onPhone=0404 0404` (the MRU row); Replace leaves `[new, desk1]` |
| P3 | pair VM cleared during the delete step | `active=dev_new…`, old history line kept, `recorded=null` |
