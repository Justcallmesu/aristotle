# MP2b review: commit `2119b86` (deep, fresh context, read-only)

Reviewed `git show 2119b86` only. Every cite below is at that commit; `A/` = `android/app/src/main/java/io/github/justcallmesu/aristotle/`.
Experiments ran in a `git archive 2119b86 android` copy under `~/.hermes/profiles/pm/cache/scratch/mp2b-review/`
(`mutate.py`, `run.sh`, `run.log`, probe `copy/android/app/src/test/.../data/MissedRevokeProbeTest.kt`). I made one targeted
Gradle run: 10 classes, 63 tests, 0 failures, BUILD SUCCESSFUL, `testDebugUnitTest` executed (not up to date).

## Verdict: APPROVE

B1 is closed. No path lets a revoke act on "the active PC", and the builder's `collectLatest` claim holds for `LinkState`.
There are no BLOCKER or MAJOR findings. Four MINORs are test gaps or leftovers that belong in the MP4 brief. Three of my
mutants survived the suite. None of them is wrong behaviour at `2119b86`; each shows a guard that a later edit could remove
without any test failing.

## Findings

| # | Sev | Where (`2119b86`) | Finding | Fix |
|---|---|---|---|---|
| 1 | MINOR | `A/AppContainer.kt:308`, `:369-388` | The fix's production wiring is untested. Reviewer mutant R2 changed `collect { pcId -> forgetRevoked(pcId) }` back to `collect { forgetPc(PairNotice.Revoked) }`, which is exactly the B1 bug. It compiled and passed `PcForgetTest` and the rest of my run: no unit test reaches `AppContainer`, because it needs a `Context`. M17 guards only `PcForget.revoked`. | MP4 rewrites this wiring anyway (four forget paths, Q157 banner). Move "Revoked(pcId) -> forget that pcId" plus the screen clears into a small class that `AppContainer` only builds, and kill R2 with a test. |
| 2 | MINOR | `A/ui/stocks/ScreenerViewModel.kt:426`, `TrackRecordViewModel.kt:141`, `BriefViewModel.kt:223`, `StockAlertsViewModel.kt:125`, `StockDetailViewModel.kt:295` (and their `shownAndReachable` / `active` gates) | Five of the six stocks ViewModels have no wrong-PC test. Mutant R1 reverted all five to PC-less `serverEndpoint` with no `forPc`. ScreenerViewModelTest, TrackRecordViewModelTest, BriefPickTest, Tba2ViewModelsTest, StockDetailViewModelTest, StockDetailAnalysisTest and StockDetailTrackTest all stayed green (50 tests). M18 only catches a global break of `forPc`; a single VM going back to `serverEndpoint` would send B's token to A's address unnoticed. | One small test per VM: another PC's `Online`/`HermesDown` gives no request and `uiState.link == Connecting`; the same PC loads (copy `StocksViewModelTest.anotherPcsLinkIsNotReachableAndShowsAsConnecting`). MP4 or a small MP2bf. |
| 3 | MINOR | `A/data/PcRecords.kt:27-35`; `A/AppContainer.kt:377-388`; `A/data/PcForget.kt:23-27` | Two forget paths still act on the active PC. (a) Settings Unpair, `PcRecords.unpair(pcId)`, takes a pcId but calls `credentials.wipeActive()` (`:33`). It is a fifth forget path: the MP4 board row lists only four (revoke, unreadable, Home Pair again, Keystore page). (b) A revoke of A handled while B is active still runs the global clears on B, as the brief required: `notice = Revoked` stays set while B stays paired, `epoch++`, B's notifications, B's stock slot (`stockAlerts.clear()`), the whole connection history and the debug log. No B entry is removed. | Add both to the MP4 brief: `unpair` -> `remove(pcId)`, and per-PC clears with no stale notice after a fallback (extends MPD2 NIT-2). |
| 4 | MINOR | `A/background/LinkService.kt:72-77`, `A/data/BackgroundRules.kt:30` | The board's MP2b row includes "ongoing notification ignore state for a PC that is not active". The build brief made notifications a non-goal, so they were left as they were. The ongoing notice still pairs B's label with A's address for a moment, and MPD5 does not list it. Label only, no token involved. | Add to MPD5 / MP6 (Q164 already rewrites the notice). |
| 5 | NIT | `A/data/LinkManager.kt:444`; `A/data/CredentialStore.kt:183-191` | `refresh = scope.launch { refreshAddresses(...) }` runs in the manager's `scope`, not in the session, so it is cancelled but not joined. If it is already inside `remember`'s locked block when the switch lands, it can write A's entry (safe: keyed by pcId) and record `ConnectionEvent.Saved` (no pcId) after B's session started. It never writes `current`. | MP3: stamp `Saved` with `remember`'s `pcId`. Don't take the comment at `:159-160` to cover history lines. |
| 6 | NIT | `A/data/LanDiscovery.kt:597`, `:605` | `forPaired` in the settle wait is unguarded: mutant R3 (`settled(it, now)`) kept all 7 `LanAutoFindTest` green. The skip decision (`:599`, `forPc`) is guarded; only timing differs. | Optional: a test where another PC's LAN `Online` is followed by this PC's offline state within `settleMillis`. |
| 7 | NIT | `A/data/LinkManager.kt:170-173`, `:580-583`, `:238-240` | `sessionPc = null` in `noSession` and the pcId guard in `updateOffline` cannot be observed: the next session resets `found`, and a cancelled `sleep` throws before `updateOffline`. They are fine as defence but can't be mutation-tested. `found = null` runs before `sessionPc = pcId`, so a find for the new PC that lands in that line is dropped (needs a search to finish inside microseconds). | None needed; say so in the KDoc if you keep them. |
| 8 | NIT | `A/data/terminal/TerminalAccess.kt:52-55` | The target is keyed on the link only. After A->B with the link still `Online(A)`, the target stays (A's credentials, A's address). The pair is consistent, so no cross-PC token, but a Terminal tap in that moment opens A. | MP4 (switch clears). |

## Item 1: is B1 closed? Yes

- **Revoke path.** `LinkManager.kt:247` writes `Revoked(pcId)` with the session's own `paired.pcId` (`:228`). Every `RoundEnd.Revoked`
  source (`:397`, `LinkEnds.ofClose`/`ofFailure`) goes through it. `PcForget.revokes` (`PcForget.kt:31`) reads the pcId from the
  state, and `forgetRevoked` -> `PcForget.revoked` -> `credentials.remove(pcId)` (`PcForget.kt:18`). `remove` of a non-active PC leaves
  the pointer and state alone (`CredentialStore.kt:321-326`). This is the only production caller of `remove`, and nothing calls `activate` yet.
- **Paths still on "active"** are the ones the brief kept for MP4: `forgetPc` from Home "Pair again" (`AristotleApp.kt:362`,
  fed by an unfiltered `SessionsViewModel` link, so A's cert-changed page could show on B for milliseconds), the Keystore page
  (`:138`), and Unpair (finding 3a). None is a revoke.
- **Builder's claim proven.** In kotlinx, `collectLatest` is `mapLatest(...).buffer(0)`. Its `transformLatest` does
  `previous.cancel(); previous.join()` before it launches the next block, so B's `run()` (`:237-241`) starts only after A's session has
  fully completed. Nothing in A's session outlives that join:
  - No `NonCancellable` anywhere.
  - The `finally` blocks (`:432-434`, `:484-489`) set only `live = null`, `failAll` and cancel jobs. None writes `current`.
  - Every relay pump and trial is launched in the attempt's `coroutineScope` (`:320`, `:363`, `:516`), so it is a child of the session.
  - The one job launched in `scope` is `refresh` (`:444`, finding 5). It touches the store and history, never `current`.

  A's last writes (for example a real `Revoked(A)`) can land after the credentials say B but before the join. They are stamped with A's pcId
  and are handled as A's. `LinkManagerTest.afterASwitchToAnotherPcNoStateOfTheOldPcFollowsOnceTheNewSessionRuns` guards the ordering.

## Item 2: "a revoke can be missed, never misapplied". Accept until MP4

- **Probe** (`MissedRevokeProbeTest`, green): two PCs stored, A refuses with 401, and `Revoked(A)` is published. Then:
  1. `activate(B)` runs before any revoke collector; a late collector stands in for conflation. Result: A is still stored, B is paired and online, and no revoke is seen.
  2. `activate(A)`: A is dialled once and refused again. This time the revoke is collected: A is removed, the store falls back to B, the link is online on B, and A was dialled exactly 2 times. There is no loop.
- **Why no loop.** The manager never retries after `Revoked` (`run()` returns at `:248`). Once a session ends in `Revoked`, nothing writes
  `current` until the credentials change, and that change is either the forget itself or a user action. `remove` excludes the revoked
  pcId when it picks the next PC (`:327`).
- **Not reachable in production yet.** Nothing calls `activate` at `2119b86`. The only credential changes that could overwrite `Revoked(A)` are
  Unpair, re-pair and the D28 load of A itself, and each removes A anyway. The same conflation existed before MP2b and is
  unchanged (a `Stopped` can only come from the service's Stop button, which is gone once `Revoked` finishes the service).
- **Hidden costs once MP4 lands, but no misapply:**
  - A missed A sits in the switch sheet looking healthy.
  - Tapping it bounces the user to B. The Q157 banner then comes from that second revoke, and the global clears (finding 3b) run at that moment on B.
  - Process death in the same window behaves like a miss and heals the same way.
- **Recommendation for MP4.**
  - Deliver revokes as a non-conflated event: LinkManager `trySend`s pcId into a `Channel.UNLIMITED` (or a buffered `SharedFlow`) right before `current.value = Revoked(pcId)`, and the forget wiring (finding 1) consumes that, not the StateFlow.
  - Acceptance test: `Revoked(A)` then `activate(B)` before collection removes A.
  - Keep a no-loop test; the probe can be adopted as is.

## Item 3: remaining PC-less reads (none pairs credentials with an address)

**Credentials + address, all PC-checked now:** `UpdateTarget.of` (`AppUpdate.kt:34`), `AlertPolicy.target` (`Alerts.kt:150`),
`TerminalAccess` (`:55`), `PcStatusPoller` (`:36`), `ConnectionRows.addresses` (`SettingsModel.kt:36`), all six stocks VMs'
`api()` and their gates, and `LanAutoFind` (`LanDiscovery.kt:597-599`).

**PC-less `serverEndpoint`, still fine:** only the stocks UiStates' `reachable` getters and `StocksHome.kt:252` use it. They read a state their VM already
passed through `forPc`.

**PC-less reads left (labels or relay RPC; no token+address pairing):**
- `BackgroundRules.kt:16`: `keepRunning` stops on any `Revoked` (MPD5).
- `BackgroundRules.kt:30` and `LinkService.kt:72-77`: the ongoing notice (finding 4).
- `SessionsViewModel.kt:502-511` and `SessionsScreen.kt:248`, `:266`, `:298`, `:318`, `:359`, `:404-405`: Home link, address and pages (MPD5/M1).
- `SettingsConnection.kt:273-276` (status text with the link's address) and `SettingsPage.kt:51` (network word): labels, MP4/MP6.
- Relay-generation readers over `live`: `SessionRepository.kt:89`, `ChatFeed.kt:74`, `SessionWatcher.kt:96`, `RunningWork.kt:292`,
  `HomeLimits.kt:95`, `CronViewModel.kt:94`, `:166`, `:169`, `RunningViewModel.kt:27`, `:46`, `RunningNav.kt:37`, `ChatViewModel.kt:71`, `:134`,
  `:299`, `ChatText.kt:48`, `ComposerState.kt:89`, `BusyRetry.kt:22`. These are red-team M1 (MP4).
- `TerminalAccess.kt:71` (`turnedOff` generation) and `AppContainer.kt:412` (`addressRemoved(endpoint)` has no pcId; the active PC's
  address can be added to an ending session's `removed`): harmless.
- `AppUpdates.kt:387`: a running download keeps its old target (red-team m8, MP4).

## Item 4: the 39 constructor-only test files

I spot-checked 10: BackgroundRules, PcStatusPoller, TerminalAccess, ConnectionRows, Alerts, SessionsViewModel, StocksViewModel,
TrackRecordViewModel, LanDiscovery and LinkManager. A script listed every literal pcId in `LinkState`/`ConnectionEvent` constructors across all 39 files against
each file's `PcCredentials` fixture. Every class that checks the PC is fed its own fixture's id:
- stocks: `pc1`
- Sessions/Projects: `pc-1`
- Terminal: `pc`, plus `PcStatusPoller(..., "pc", ...)`
- ConnectionRows/LanDiscovery: `dev_0123456789ab`
- LinkManager/BackgroundRules: `dev_1`

The only mismatched ids (`dev_another0000`, `another-pc`, `pcA` in StocksViewModelTest, `dev_other`) appear in the new MP2b tests, as
intended. Classes fed `"pc"` without a matching fixture (chat, cron, running, notice, summaries) do not read `pcId`. No assertion or expected value changed in the diffs I read, and no test now passes vacuously
because a helper returns null. The new assertions are not vacuous:
- `TerminalAccessTest` runs on `Unconfined`.
- `PcStatusPollerTest.anotherPcsRelayIsNotRead` ends with an exact `listOf(lan)`, which a read of the other PC's relay would break.

## Item 5: `Connecting` left PC-less. No harmful consumer

`Connecting` holds no address, so no consumer can pair credentials with it. What consumers do on it:
- `TerminalAccess` -> no target.
- Stocks VMs, `UpdateTarget` and `AlertPolicy` -> null / not reachable.
- `BackgroundPolicy` -> keep running.
- `ConnectionNotice` -> "Reconnecting <active PC label>".
- `DiscoveryRule` -> not settled, discover. `LanAutoFind` then searches for `paired()`, the active PC, and a find before its session starts is dropped (NIT 7).
- Chat, Home and Cron show "connecting".

A's session writes `Connecting` only on `RoundEnd.Switch` (`:260`) and at its own start. After B's session begins, it can't write it at all (item 1).
`forPc` turning A's states into `Connecting` for B's screens is the intended reading.

## Mutants and probe (reviewer, scratch copy only)
| Id | Change | Classes run | Result |
|---|---|---|---|
| R1 | 5 stocks VMs back to `serverEndpoint`, no `forPc` | Screener, TrackRecord, BriefPick, Tba2, StockDetail ×3 | SURVIVED (50/50 green), finding 2 |
| R2 | `AppContainer.kt:308` -> `forgetPc(PairNotice.Revoked)` | PcForgetTest (+ all above) | SURVIVED (no test reaches it), finding 1 |
| R3 | `LanDiscovery.kt:597` `settled(it, now)` | LanAutoFindTest | SURVIVED (7/7), finding 6 |
| P1 | `MissedRevokeProbeTest` on unmutated LinkManager/CredentialStore/PcForget | itself | PASS: missed, then healed, A dialled 2×, no loop (item 2) |
