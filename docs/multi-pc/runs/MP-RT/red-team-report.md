# MP-RT — red-team of the multi-PC plan

Brief: `docs/multi-pc/runs/MP-RT/red-team-brief.md`. Read-only; nothing built or run. Paths below are relative to the repo
root `/home/justcallmesu/project/personal/Aristotle/`; every cite was re-opened before writing. **VERIFIED** = read in the
code at that line. **ASSUMED** = not proven, with what would confirm it.

Short form used only in this report: `app/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.

## Summary

| # | Sev | Finding | Plan change |
|---|---|---|---|
| B1 | BLOCKER | The link's outputs do not say which PC they belong to (link state, `Revoked`, connection events, found addresses), so no ticket can close the switch races, and a revoke can wipe the wrong PC | New ticket **MP2b** "PC identity on link outputs", before MP3/MP4 |
| M1 | MAJOR | Profile follows credentials on the main thread, the link follows later: the watcher lists **B's profile on A's socket**; `profile_mismatch` then deletes B's saved profile, or A's sessions notify after the switch | MP4: key the watcher by (pcId, generation, profile); `fallBack(pcId, profile)`; race test |
| M2 | MAJOR | "Clear stock state on every switch" with today's `clearStockState()` deletes the cursor and seen marker, so the per-PC cursor of MP3 would be wiped on every switch. A late `take`/`notify` can still post A's alert after the tray clear | MP3/MP4: separate `switchedTo(pcId)` from `forget(pcId)`; `take` refuses a non-active PC; tests |
| M3 | MAJOR | Spec Q150 says A's alerts read "as already seen" when you return. With MP3's per-PC cursor they would notify (if < 30 min old) and count as "N new" | User decision U1, then fix the spec row and pin MP3's test to the answer |
| M4 | MAJOR | Resetting `found` is not enough: a LAN search started for A can finish after the switch and hand A's address to B's round, which can show a false "certificate changed" | MP4: `useFound(pcId, …)` dropped on a mismatch; auto-find keyed on (Wi-Fi, active PC); cancel the Settings search on a switch |
| M5 | MAJOR | `forgetPc` has 4 callers; the plan covers only revoke. Home's "Pair again" and the Unavailable page would *forget* a PC the user wanted to re-pair. The revoke/D28 notice shows only on the pair screen | MP4 acceptance per caller; user decisions U2/U6; MP6 banner |
| M6 | MAJOR | Migration design (one-time flag, history read "as active PC") breaks after a rollback and on every switch; the draft migration races the first draft read | MP3: idempotent migrations on every start, history stamped once, drafts migrated synchronously, new prefix, orphan sweep |
| M7 | MAJOR | Q153 carry-over spans 5 preference files with no shared commit; the kill/cancel order is unspecified | MP5: copy (durable) → `save(replacing, commitIf)` → delete old; cancel deletes the copies; kill tests |
| M8 | MAJOR | Q149's "tap the PC name on Home" has no stable spot: the PC line is hidden in Stocks mode and behind the status card, and replaced while offline; error pages have no way to switch | **MP6-D** design ticket before MP6; MP6 gains ongoing notification, per-PC history, switch on error pages |
| m1-m12 | MINOR | Identity edge cases, pcId collision, name sanitising, Keystore, background service, route keys, history cap, update download, diagnostics, orphans, Home mode, PC cap | See §MINOR |

---

## BLOCKER

### B1. The link's outputs carry no PC identity
VERIFIED:
- `LinkState.Online` carries an endpoint and a generation, no pcId (`app/data/LinkState.kt:12`). `Revoked` is a bare object (`app/data/LinkState.kt:37`).
- `AppContainer` turns any `Revoked` into `forgetPc` (`app/AppContainer.kt:301`). `forgetPc` suspends twice (history clear, `diagnostics.clear()` on IO) and only then calls `credentials.wipeActive()` (`app/AppContainer.kt:367-372`). `wipeActive` removes **whatever PC is active when it runs** (`app/data/CredentialStore.kt:97-100`, `:176-181`). If the user switches A→B in that window (Home still shows A, because `Paired(A)` holds until the wipe), **B's working pairing is deleted**. The same happens if the `Revoked` set by A's session (`app/data/LinkManager.kt:224-226`) is collected after the credentials already say B.
- Consumers build their target from (credentials, link state) as two separate flows: stock long-poll `AlertPolicy.target` (`app/data/stocks/Alerts.kt:144-149`), updater `UpdateTarget.of` (`app/data/update/AppUpdate.kt:28-31`), terminal (`app/data/terminal/TerminalAccess.kt:50-53`), ongoing notification (`app/background/LinkService.kt:72-77`). Between the credential change and the end of A's session (`collectLatest` cancels and joins it, `app/data/LinkManager.kt:151-160`), they see **B's credentials with A's endpoint**. With pinning this fails safely (see "Verified safe"), but it shows up as failed checks, a wrong notification label and backoff.
- Connection events have no PC (`app/data/ConnectionLog.kt:26-40`, `record` at `:130-133`); `useFound(endpoint)` has none either (`app/data/LinkManager.kt:183-187`). So MP3's "pcId per line" has no correct source. Taking the active PC at write time mislabels the old session's late `Offline` line, a late `remember` → `Saved` line (`app/data/CredentialStore.kt:110-117`) and a late `Found` line.
- New B Home ViewModel: `SessionsViewModel` follows `link.state` (`app/ui/sessions/SessionsViewModel.kt:167`, `:502-514`). While the link still says `Online(A)`, B's Home can list A's sessions for a moment, because `live` is A's RPC until A's `finally` runs (`app/data/LinkManager.kt:456-460`).

Plan change: add **MP2b (android, deep)** before MP3/MP4:
- `LinkState.Online`, `Offline`, `HermesDown`, `HermesUpdated` and `Revoked` carry `pcId`.
- `ConnectionEvents.record(pcId, event)` at every source: PcSession, CredentialStore, PcFinder.
- `useFound(pcId, endpoint)`.
- Every target (`AlertPolicy.target`, `UpdateTarget.of`, `TerminalAccess`, `LinkService` notice, `SessionsViewModel`) is null or ignored unless `link.pcId == credentials.pcId`.
- Revoke and forget act on the pcId the state names, never on "active".

Tests:
1. `Revoked(A)` collected after credentials = B removes A only; B's entry and pointer stay.
2. `AlertPolicy.target(B creds, Online(A))` is null.
3. A `Saved`/`Offline` event of A recorded after the switch is stored under A.

---

## MAJOR

### M1. The watcher lists B's profile on A's socket (switch race)
VERIFIED chain:
1. The profile follows the credentials on `Dispatchers.Main.immediate` (`app/AppContainer.kt:123`, `:303`; `follow` publishes at once, `app/data/ProfileSelection.kt:24-28`).
2. The link restarts on `Dispatchers.Default` and must cancel and join A's session first (`app/data/LinkManager.kt:151-160`, `:404-406`).
3. The watcher keys on `(generation, profile)` (`app/data/SessionWatcher.kt:96-104`). When the profile changes on the same generation, it detaches A's sessions and runs `Connection(n, profileB)` on A's socket: `session.list` with B's profile (`:176-183`).
4. If A does not serve that profile, `onUnserved` → `fallBack` → `select(null)` → **removes `profile.<B>`** and shows "profile no longer served" on B (`app/data/ProfileSelection.kt:32-36`, `:43-48`; `app/AppContainer.kt:346`).
5. If A does serve a profile with that name, A's running sessions get resumed under the new watch and post notifications after the switch, breaking Q150.
6. B's own `SessionsViewModel` can reach the same `fallBack` (`app/ui/sessions/SessionsViewModel.kt:529-532`).

ASSUMED: how often it happens. The ordering above makes it likely whenever A and B keep different profiles. Confirm with the MP4 test below.

Plan change (MP4):
- The watcher keys on `(pcId, generation, profile)`, and the profile is read for the link's pcId (needs B1).
- `ProfileSelection.fallBack(pcId, profile)` is a no-op unless `pcId` is the PC it follows.

Test: switch A ("work") → B ("home") while A's fake session lingers `Online`. Assert: no `session.list` with "home" on A's generation, `profile.<B>` still stored, and no alert from A after the switch.

### M2. Stock alert state on a switch
VERIFIED:
- Today `clearStockState()` → `StockAlertStore.clear()` deletes `alerts_pc`, `alerts_after` and `alerts_seen` and bumps the epoch (`app/AppContainer.kt:413-416`; `app/data/stocks/Alerts.kt:211-216`).
- MP4 says "clear … stock tray on every active-PC change" (`docs/multi-pc/tickets.md:13`). Reused as written, every switch erases the per-PC cursor MP3 adds.
- `take` checks the epoch under the lock, but `notify` runs after it, outside the lock (`app/data/stocks/AlertWatcher.kt:54-55`). A tray clear that lands between them leaves A's notification in the tray.
- `take` also resets the one in-memory feed whenever the stored PC differs (`app/data/stocks/Alerts.kt:183`). A late answer from A would replace B's list.
- The feed's `seenSeq` is read from disk only at construction (`app/data/stocks/Alerts.kt:161`).

Plan change:
- MP3: the store gets three operations:
  - `forget(pcId)`: delete that PC's keys.
  - `switchedTo(pcId)`: epoch++ and reload the in-memory feed and `seenSeq` from that PC's keys. No disk delete.
  - `take(pcId, …)`: returns nothing and writes no feed when `pcId` is not the active PC.
- MP4: the switch calls `switchedTo`, never `clear()`. `postStockAlerts` re-checks the epoch before posting.

Tests:
1. A→B→A keeps A's cursor.
2. An A answer taken after `switchedTo(B)` changes neither the feed nor the tray.

### M3. Spec Q150 contradicts MP3
VERIFIED:
- Spec: "a stock alert raised on an inactive PC is never notified; after switching back it shows in that PC's list as already seen" (`docs/multi-pc/spec.md:24`). That describes today's single slot: the first read of another PC notifies nothing and marks everything seen (`app/data/stocks/Alerts.kt:124-126`, `:182-184`).
- With a kept per-PC cursor, the read after returning is not a first read. It notifies every non-silent alert under 30 minutes old (`FRESH_MILLIS`, `app/data/stocks/Alerts.kt:112`, `:124-127`) and counts the rest as unseen (`:100`).

Plan change: user decision U1. Then update the Q150 row and make MP3's test assert the chosen rule. If the answer is "silent, as seen", MP3 needs an explicit "first read after a switch = mark seen, notify nothing" path.

### M4. A found address from a search started before the switch
VERIFIED:
- `LanAutoFind` restarts only on a Wi-Fi change and captures the PC when it starts (`app/data/LanDiscovery.kt:589-600`, PC read at `:596`). A credential change does not cancel it.
- The finder hands its result to `link::useFound` with no PC (`app/data/LanDiscovery.kt:473`, `:516`; `app/AppContainer.kt:172`).
- "Find PC on this Wi-Fi" runs in the activity-scoped Settings ViewModel (`app/ui/AristotleApp.kt:640-649`, `app/ui/settings/SettingsViewModel.kt:72-80`) for the PC active when it started (`app/AppContainer.kt:178-180`). It survives a switch, and its result row stays on screen.
- B's next round tries the hint first (`app/data/LinkManager.kt:265-266`). A's certificate there is a pin miss, and a pin miss wins the offline cause (`app/data/LinkState.kt:148-157`). So a reset at session start (`:217-219`) does not stop a hint that arrives later.

Plan change (MP4):
- `useFound(pcId, endpoint)` is dropped unless it names the running session's PC (B1).
- `LanAutoFind` collects (Wi-Fi, active pcId) with `collectLatest`. That cancels A's search and also gives the "search after a switch" item.
- The Settings search is cancelled and its result cleared on a switch.

Test: a discovery for A that completes after switching to B never reaches B's round, and B's offline cause is never `CertificateChanged` from it.

### M5. Every `forgetPc` caller needs a multi-PC meaning
VERIFIED callers:
1. `Revoked` (`app/AppContainer.kt:301`).
2. Home's connection-error "Pair again" (`app/ui/AristotleApp.kt:362`).
3. The Keystore-unavailable page's "Pair again" (`app/ui/AristotleApp.kt:136-139`).
4. The D28 unreadable wipe at load (`app/data/CredentialStore.kt:168-171`).

Each wipes the active entry, clears the whole history and debug log (`app/AppContainer.kt:367-372`) and lands on the pair screen, which is the only place `PairNotice` shows (`app/ui/AristotleApp.kt:140-145`). MP4 mentions only "revoke forgets only that PC".

Under multi-PC:
- (2) is a user who wants to re-pair A (the certificate-changed page). Forgetting A and switching to B loses A's settings. It should open the re-pair flow for A, which keeps A until the new pairing succeeds (`app/ui/AristotleApp.kt:159-182`).
- (3) during a switch should offer "use another PC", never just a wipe.
- (1) and (4) with other PCs stored need a notice on Home.

Plan change: MP4 acceptance gets one row per caller, with history/log handling per PC. MP6 adds the Home banner. User decisions U2 and U6.

### M6. Migrations: idempotent, not flag-based
VERIFIED:
- **Old apps keep writing the old format.** Drafts: `draft:<sid>` (`app/data/chat/ChatDrafts.kt:51-56`). Stock alerts: the single slot (`app/data/stocks/Alerts.kt:184`). History: lines without a PC (`app/data/ConnectionLog.kt:155-157`). So the one-time flag suggested in `docs/multi-pc/discovery.md:139` never migrates anything an old build writes after a rollback.
- **History read "as the active PC's" moves between PCs.** If unstamped lines are attributed at read time (`docs/multi-pc/discovery.md:140`), they follow whichever PC is active and move on every switch. They must be stamped once, by a write.
- **Drafts are read early.** `ChatViewModel` reads the draft when it is created (`app/ui/chat/ChatViewModel.kt:108`), and Home reads them for row badges (`app/ui/sessions/SessionsViewModel.kt:553`). An async migration started at container init can overwrite text typed before it finished.
- **Storage facts.** Drafts use an `apply()` store: in memory at once, file written atomically (`app/AppContainer.kt:212`, `app/data/AppSettings.kt:166-177`). One `edit()` per file is all-or-nothing. A draft without a timestamp is kept forever (`app/data/chat/ChatDrafts.kt:31-33`).
- **Clearing.** `ConnectionLog.clear()` bumps one global generation, which drops queued lines of every PC (`app/data/ConnectionLog.kt:122`, `:135-141`).

Plan change (MP3 acceptance):
1. Every start, before any reader, each file migrates its own legacy keys in **one edit**, with no flag. The legacy shapes are `draft:<sid>`, `draft_time:<sid>`, the `alerts_pc`/`alerts_after`/`alerts_seen` slot, and history lines without `pc`. They move to the pcId in `active_pc`, which is clear text and readable without the Keystore (`app/data/CredentialStore.kt:156-157`). Running it twice changes nothing.
2. Drafts migrate synchronously inside `ChatDrafts` (lazily on first access, under a lock) and get a timestamp when they had none.
3. New drafts use a different prefix (e.g. `pcdraft:<pcId>:<sid>`). pcIds are `dev_<12 hex>` with no `:` (`server/internal/devices/devices.go:106`), so the key parses. An old build's Unpair, which wipes `draft:*` (`app/data/chat/ChatDrafts.kt:46-49`), then leaves other PCs' drafts alone.
4. For the stock slot: if per-PC keys already exist for that pcId, take the larger cursor and the larger seen value. That avoids re-notifying after a rollback, and `FRESH_MILLIS` bounds the damage.
5. A per-PC history clear removes only that PC's lines and queued items.
6. **Orphan sweep at start:** delete every per-PC key whose pcId has no `pc.<id>` entry (drafts, `profile.`, `pins.`, `pcname.`, alert keys, history lines). This also cleans the orphans today's `forgetPc` leaves (m10) and those an old build's re-pair leaves.

Tests:
1. A kill between the per-file migrations.
2. A second run.
3. Rollback-write-then-upgrade.
4. Text typed before the migration.
5. Sweep vs an interrupted carry-over (M7).

ASSUMED: a rollback that keeps app data happens only on debug builds via `adb install -r -d`. Android refuses downgrades for normal installs (`docs/multi-pc/discovery.md:149`). Confirm on the phone if the PM wants in-place rollback QA.

### M7. Q153 carry-over is not atomic
VERIFIED:
- `replace` saves the new entry and removes the old one in one commit, then forgets the old settings (`app/data/PcRecords.kt:44-50`).
- `commitIf` is asked last, under the lock (`app/data/CredentialStore.kt:80-94`).
- Carry-over has to touch `settings`, `pins`, `drafts`, `stock_alerts` and `connection_history`, which are separate files (`app/AppContainer.kt:429-437`). No commit spans them.

Plan change (MP5), in this order:
1. Copy the old pcId's keys to the new pcId in each file, durable.
2. `save(paired, replacing = old, commitIf = wanted)`.
3. Delete the old keys.

If `save` returns false (cancelled mid-pair), delete the copies. With the sweep from M6, a kill at any step leaves either the old pairing with its settings or the new one with them. Kill tests at each step plus cancel.

### M8. MP6 needs a design pass
VERIFIED:
- The PC line, the only place a PC name could go on Home, is hidden in Stocks mode and when the status card shows (`app/ui/sessions/SessionsScreen.kt:253`, `:354`).
- Offline it is replaced by "Offline since … Retry now" (`:379-396`).
- Full error pages (`:292`) offer only Retry and Pair again.

So Q149's tap target is missing in exactly the states where you want to switch (your PC is down).

The board's MP6 (`docs/multi-pc/tickets.md:15`) also dropped "ongoing notification uses the name" from the discovery's MP6 (`docs/multi-pc/discovery.md:234`). The ongoing notification still shows an address (`app/data/BackgroundRules.kt:29-38`).

Plan change: add **MP6-D (design, light)** before MP6. It covers:
- the Home head in all link states and in Stocks mode;
- the picker;
- the Settings PC list;
- per-PC connection history;
- "Switch PC" on error pages and the Unavailable page;
- the revoke/unreadable banner (M5);
- name truncation and duplicate names (m3).

MP6 then adds the ongoing notification name and the per-PC history screen.

---

## MINOR

- **m1. Fingerprint as PC identity.**
  - The key pair lives in the state dir (`server/internal/tlscert/tlscert.go:46-73`), next to `devices.json` (`server/internal/devices/devices.go:4`, `:27`).
  - A copied state dir means the same fingerprint and the same accepted tokens on two PCs. Dedupe merges them, and LAN discovery for A can land on B with A's token valid. ASSUMED not the case here; confirm by comparing the pairing fingerprint shown on little-boy and cachyos-asus-1.
  - A regenerated key gives a new fingerprint, so a new row appears and the old row shows "certificate changed" forever.
  - After a revoke or a D28 wipe no entry is left, so Q153's carry-over never applies in the common re-pair cases.
  - Change, MP5: dedupe on parsed fingerprint bytes, not the stored string (`app/ui/pair/PairViewModel.kt:251`). Same fingerprint with a different server name → ask. Same name with a different fingerprint → offer "Replace little-boy?" (U5). That needs MP1's pair-201 `pc.name`, so make that part of MP1 required.
  - MP7 QA: check the two fingerprints differ.
- **m2. pcId collision.** pcIds are 48-bit random ids issued independently by each PC (`server/internal/devices/devices.go:106`). A collision would make `save` overwrite the other PC's entry silently (`app/data/CredentialStore.kt:89`). Negligible odds, catastrophic result. MP2: `save` without `replacing` refuses when `pc.<id>` exists with another fingerprint; unit test.
- **m3. PC name is untrusted text.**
  - The server only cuts at the first dot (`server/internal/discovery/discovery.go:90-92`; hostname from `os.Hostname()`, `server/internal/app/serve.go:138`).
  - MP1: drop control characters, cap the length, omit when empty.
  - MP6:
    - strip Cc/Cf, including bidi overrides U+202A-202E and U+2066-2069;
    - cap at about 32 characters and ellipsize;
    - add an fp8 suffix when two names collide.
  - Store the server name and the user's rename in separate keys (`pcname.server.<id>`, `pcname.user.<id>`), so `/v1/me` on every connect (`app/data/ServerClient.kt:180-193`) never overwrites a rename.
  - Write only if the pcId is still stored: `ServerVersions` records "even if the caller was cancelled" (`:182-183`), and the same pattern for names would leave orphans.
- **m4. Credential store.**
  - `activate(pcId)` must decode the target before moving the pointer. On `Unavailable` (transient Keystore, `app/data/CredentialCodec.kt:107-108`) stay on the current PC and say so; on `Unreadable` remove only that entry.
  - One Keystore key seals every entry (`app/data/KeystoreTokenKey.kt:44`). Losing it makes all PCs unreadable at once; detect that once rather than surprising the user on each switch.
  - Empty pointer with entries stored: U4.
- **m5. Background service after an automatic switch.**
  - `keepRunning` is false on `Revoked` and `HermesUpdated` (`app/data/BackgroundRules.kt:10-17`), and the service then finishes (`app/background/LinkService.kt:66-69`).
  - It is started again only when the app leaves the screen or after an update (`app/background/BackgroundController.kt:54-59`, `:68-70`).
  - So a background revoke of A followed by a switch to B leaves B unwatched until the app is opened.
  - MP4: keep the service through a switch, or document it.
- **m6. Route keys and notification taps.**
  - Chat, cron and running route keys lack the pcId (`app/ui/AristotleApp.kt:670`, `:744`, `:706`). The chat store is not cleared while locked (`:667`), so A's chat ViewModel can outlive a background switch.
  - Notification taps carry no PC (`app/OpenSession.kt:14-33`; `app/AppContainer.kt:113`).
  - MP4: add the pcId to these keys; add a PC extra validated like `EXTRA_PROFILE`; clear `openChat` on a switch; on a mismatch, apply U3.
- **m7. History.**
  - "Clear history" clears every PC (`app/ui/settings/SettingsViewModel.kt:88-92`).
  - The 200-line cap is shared (`app/data/ConnectionLog.kt:143-146`, `:160`), so a chatty PC pushes the other's lines out.
  - The `paired` gate is "any PC paired" (`app/AppContainer.kt:133`), so late lines of a removed PC are still written.
  - MP3: per-PC clear, a per-PC cap (or 200 per PC), drop lines for unstored pcIds.
- **m8. Update download.** A running download keeps the PC and endpoint it started with (`app/data/update/AppUpdates.kt:384-387`). It goes on against a PC the user just forgot. MP4: cancel it on `forget(pcId)` of that PC.
- **m9. Diagnostics.**
  - Any Unpair empties the debug log and crash report (`app/AppContainer.kt:238-241`).
  - Log lines don't name the PC (`app/AppContainer.kt:423-427`).
  - PM decision: wipe the log on a per-PC unpair or not. Log a non-secret PC tag (fp8) on each switch so an exported log can be read.
- **m10. Orphans today.** `forgetPc` (revoked, D28) never forgets `profile.<id>` or `pins.<id>.*` (`app/AppContainer.kt:361-376`). They stay forever; the M6 sweep removes them.
- **m11. Home mode is global** (`app/data/AppSettings.kt:162`). Switching to a PC with no stocks keeps you in an empty Stocks view. PM/UX call; per-PC mode is cheap.
- **m12. No ticket caps the stored PCs.** The discovery suggested 8 (`docs/multi-pc/discovery.md:221`). Add it to MP5.

## Verified safe (what the brief asked to confirm)
- **A switch always bumps the generation.** `generation` is one counter for the process, incremented on every relay that comes up and never reset (`app/data/LinkManager.kt:122`, `:413`). `ResumedSessions` drops an older socket and starts a newer one empty (`app/data/ResumedSessions.kt:104-113`).
- **A resume in flight ends cleanly.** A closed relay fails all pending calls (`app/data/LinkManager.kt:456-460`). The watcher then releases its claim (`app/data/SessionWatcher.kt:204-205`).
- **The busy auto-retry (AE2) stops.** It runs only while the chat is visible and online (`app/ui/chat/BusyRetry.kt:21-22`). Leaving the chat stops it (`app/ui/chat/ChatViewModel.kt:421-438`) and clears its store (`app/ui/AristotleApp.kt:662-668`).
- **A pin never crosses PCs.**
  - Each client trusts one pin (`app/data/HttpClients.kt:44-57`), checked during the TLS handshake, before any header is sent (`app/data/PinnedTls.kt:24-27`).
  - LAN discovery's `/healthz` sends no token (`app/data/ServerClient.kt:175-177`).
  - So A's token never goes to B, and B's never to A's address.
  - After a forget, only in-flight calls to the forgotten PC itself remain until cancelled, plus m8.
- **MP1 is additive for old apps.**
  - `/v1/me` and the pair 201 response are decoded with `ignoreUnknownKeys` (`app/data/ServerClient.kt:196`, `:205-206`; `app/data/RpcFrames.kt:18-22`).
  - The QR parser refuses unknown keys (`app/data/PairPayload.kt:42`, `:52`), so the plan correctly leaves the QR alone.
  - Today's `/v1/me` shape: `server/internal/httpapi/auth.go:43-71`.
- **The quote screen** does not return on a switch: "content shown" lasts for the whole process (`app/data/QuoteGate.kt:20-40`).
- **App lock:** nothing is composed while locked (`app/ui/AristotleApp.kt:110-116`), so no switch happens from a locked UI.

## USER decisions (what the user would see differently)
- **U1 (M3).** You were on cachyos-asus-1; little-boy raised a BBCA stop 10 minutes ago. When you switch back:
  - (a) you get that notification and Stocks shows "1 new"; or
  - (b) nothing notifies and it sits in the list as already seen (today's spec text).
- **U2 (M5).** little-boy revokes this phone, or its pairing can't be read, while cachyos-asus-1 is stored:
  - (a) switch to cachyos-asus-1 with a banner "little-boy removed this phone — pair again"; or
  - (b) stop on a page that asks.
- **U3 (m6).** When you switch, should little-boy's notifications leave the tray? The plan says yes: an unread one disappears but stays in the app's lists. If one is tapped after the switch anyway:
  - (a) switch back and open it; or
  - (b) do nothing.
- **U4 (m4).** After an old build emptied the active pointer and other PCs are still stored, which PC opens? The last used one, or the picker?
- **U5 (m1).** "Pair again" on a PC whose certificate changed (new fingerprint): keep its profile, pins and drafts as Q153 does for the same fingerprint? And when "Add a PC" scans a PC with the same name but a new certificate, offer "Replace little-boy?"
- **U6 (M5).** Home's "Pair again" on little-boy's error page:
  - (a) re-pair little-boy, keeping it until the new pairing succeeds (recommended); or
  - (b) forget it.

Technical, PM decides: B1; M1, M2, M4, M6, M7, M8 (design ticket); m1 (dedupe on bytes, require MP1's 201 name), m2, m3, m4 (decode before activate), m5, m6 (route keys, tap extra), m7, m8, m9 (log wipe policy), m10, m11, m12.

## Plan ordering changes
1. **MP2 → MP2b** (new, deep: PC identity on link outputs, B1) → MP3 → MP4. MP3's per-PC history and MP4's race tests both depend on MP2b.
2. **MP1:** the pair-201 `pc.name` is no longer optional if U5 = offer replace.
3. **MP6-D** (design) before MP6. MP6 depends on MP6-D, MP4, MP5 and MP1.
4. **MP7** QA checklist adds:
   - the two PCs' fingerprints differ (m1);
   - switch with different profiles (M1);
   - a revoke in the background with keep-connected on (m5);
   - rollback-and-return, debug build only (M6).

## Corrections to the discovery and the board
1. **§2a "the profile selection" follows the link.** It does not. It follows the credentials on the main thread, unordered with the link (`app/AppContainer.kt:303` vs `app/data/LinkManager.kt:151-160`). This is the root of M1.
2. **§2a "a switch = change the pointer and publish `Paired(other)`" is incomplete.** Consumers that combine credentials with link state see a mixed (new PC, old endpoint) target (B1). `LinkState` has no pcId (`app/data/LinkState.kt:12`, `:37`).
3. **§2 gap 1: resetting `found` is not sufficient.** Searches are not cancelled by a switch and `useFound` has no PC (M4; `app/data/LanDiscovery.kt:589-600`).
4. **§8 and spec Q150** ("shows … as already seen") holds only for today's single slot. MP3's per-PC cursor changes it (M3; `app/data/stocks/Alerts.kt:124-126`, `:182-184`).
5. **§10, two migration rules:**
   - "move unkeyed drafts once (flag in settings)" should be an idempotent migration on every start;
   - "read history lines without a PC field as the active PC's" should be a one-time stamp, not a read-time rule (M6).
6. **§3 / Q153:** fingerprint dedupe never fires after a revoke, a D28 wipe or a key regeneration, because the entry or the fingerprint is gone (m1). Also missing from the discovery: today's `forgetPc` leaves `profile.<id>` and `pins.<id>.*` orphaned (`app/AppContainer.kt:361-376`).
7. **§7 cite** for "an older build drops an unknown field": the mechanism is decode with `ignoreUnknownKeys` and re-encode (`app/data/CredentialCodec.kt:72`, `:234`, `:236`). The cited `:162-170` is only `withLink`'s copy. The conclusion stands.
8. **Board MP6** (`docs/multi-pc/tickets.md:15`) lost the discovery's "ongoing notification uses the name" (`docs/multi-pc/discovery.md:234`). Restore it (M8).
9. **Spot-checked and correct:** the six preference files (`app/AppContainer.kt:429-437`), pcId = device_id (`app/ui/pair/PairViewModel.kt:247-249`), per-pcId profile, pins and views (`app/data/ProfileSelection.kt:62`, `:95`; `app/data/ProjectTree.kt:227`), the single alert slot (`app/data/stocks/Alerts.kt:220-224`), lenient `/v1/me` decoding, and the strict QR parser.
