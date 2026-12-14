# RD6b build report: device findings R1–R3

Base `7a22044` (the brief says `ec277d5` or later; `git log -1` was `7a22044`). No commits, no git state changes, no adb.

## R3 (Q176): Live now shows only running or waiting chats

**Before.** `sessionListItems` (`ui/sessions/SessionRows.kt`) put every row of `session.list` scope `live` into the Live section,
and `homeList` turned that section into the Live now block. A live chat with no turn running ("307 messages · 11 Dec") was a Live now
row with no status word. The History ledger excluded all live ids from project sections (`SessionsViewModel.rebuild`, old `excluded`).
Live now was drawn only when `home.live.isNotEmpty()` (`SessionsScreen.kt:401`).

**Now.**
- Pure rule `inLiveNow(row) = row.running || row.waiting` (`HomeStatus.kt`). Stale list: the view model clears `waiting` when the link
  drops (`SessionsViewModel.onLink`), so a running row stays in Live ("Was running at …") and an idle or formerly waiting row goes to History.
  This is today's stale rule, not a new one.
- `sessionListItems`: live rows that fail the rule are merged into the History section by last activity (`mergeByActivity`: slotted
  into Hermes' stored order, an idle chat older than everything loaded ends the list instead of vanishing). Pinned rules unchanged
  (a pinned idle live chat stays under Pinned).
- `SessionsViewModel.rebuild`: project sections exclude only live rows that are in Live now or pinned, so an idle live chat shows
  in its project as a normal row.
- Empty Live now: the block was already not drawn when `home.live` is empty (`SessionsScreen.kt:401`). That check is unchanged; it now fires
  whenever nothing runs or waits, not only when there are no live chats.
- `docs/design.md` §5 Home "Live now": one sentence (Q176). `HomeBlocks.kt`: kdoc of `LiveNowBlock`.

**Tests.** New `ui/sessions/LiveNowQ176Test` (11 tests): the rule; running, waiting, idle, stale; History order by activity (between
stored rows, ahead of them, behind them); pinned idle; no Live header when nothing runs or waits; idle chat is a History row with its
clock time and day; over a fake link: approval read moves an idle chat in and its clearing moves it out, link drop keeps the running chat
and sends the waiting idle one to History, project grouping shows the idle chat once and not the running one.
RED: scratch copy `…/scratch/rd6b-red/android` with the 4 changed main files taken from `7a22044` and a stub `inLiveNow = true` (needed to compile):
**11 of 11 failed** on assertions (`LiveNowQ176Test.kt:88, 95, 108, 118, 164`, …).
Existing tests that encoded the old rule were updated (`SessionRowsTest` 4 tests, `HomeListTest` 2 tests): idle live chats now expected in History, running ones kept in Live.

## R1: Claude limits row missing on the PC block (investigated, not a regression)

No code change.

Evidence that the 2.5.0 path equals 2.4.0:
- Source: `AristotleApp.kt:515` builds `SessionsViewModel(… limitsSource = HomeLimitsSource(container.link)::read)`, identical at `v2.4.0:…/AristotleApp.kt:515`.
  `git diff --stat v2.4.0 HEAD` over `data/` and `AristotleApp.kt` shows only the added `HomeApproval.kt`, so `data/HomeLimits.kt`, `data/chat/PlanUsage.kt`
  (`PlanLimitsLogic`) and `AristotleApp.kt` are byte-identical.
- Poller: `SessionsViewModel.kt:148-151` creates `HomeLimitsPoller`, `:189-192` starts it and copies `view` into `state.limits`, `:210` forces on pull. The v2.4.0 diff
  of this file only adds the approval read (Q175), none of the limits lines moved.
- Gate: `SessionsScreen.kt:110-113` sets `homeVisible(chatsShown)` (v2.4.0 `:126-127`: same). `PcBlockHost` (`:341`) shows the row only if `state.limits.shown(now)`,
  v2.4.0 `SessionsScreen.kt:285-286` had the same condition plus `page == null` and not searching; `PcBlock` is drawn only then too. `PcBlock.kt:82` hides the row without data.
- What hides it: `HomeLimits.shown` (`HomeLimits.kt:26`) needs `usage.windows.isNotEmpty()` and a reading younger than 15 min (`PlanUsage.kt:97-98`, `STALE_MS`).
  `LimitsRefresh.merge` (`HomeLimits.kt:60-64`) clears the reading when `model.options` has no `anthropic` provider row (`PlanUsage.of`, `:37-40`) and keeps nothing while Hermes' usage cache is cold (empty windows).
  So the row is absent for a profile without an Anthropic login or with a cold cache. 2.4.0 hid it the same way.
- Limit: I could not read the device (no adb) or the PC's `model.options` answer, so "this profile has no Anthropic usage" is inferred from the identical code, not observed.
  To confirm: open a chat on that profile, model sheet; if its plan section is also empty, the data is missing on the PC side.

## R2: chat status line says "Running" without "· step N"

**Cause, traced.** The line is `ChatScreen.kt:419` `step = chat.step` → `StatusStack.kt:168` (`step?.let { chat_running_step } ?: session_running`) and `ChatDock.liveLine` (`ChatDock.kt:198`).
v2's subtitle did the same with the same `chat.step` (`v2.4.0:ui/chat/ChatScreen.kt:518`). `ChatState.step` is set only by the `agent.step {iteration}` event
(`ChatReducer.kt:160`) and reset at `message.start` (`:276`), `message.complete` (`:400`) and by a full snapshot (`:78`, `step = if (keepTurn) base.step else null`).
`ChatReducer.kt`, `ChatModel.kt` and `ChatFeed.kt` are unchanged since v2.4.0 (`git diff --stat`). A chat opened while a turn runs takes a full `session.resume` (`ChatFeed.kt:137-165`); the snapshot path reads no iteration (`ChatReducer.fromSnapshot`, `ChatModel.kt:111`), so the line reads "Running" until Hermes sends the next `agent.step` (after the current tool round). The device screenshot
(`chat-a.png`: "7 steps · terminal" then "Running") fits that: a chat opened from Home during a turn. Hermes sends `iteration` from its step callback
(`gateway/run_turn_progress.py:1092`); no code on the phone drops it.

**Result: no regression in the render path, so no change.** v2 showed the same plain "Running" in that case. The only fix would be a step source at resume
(Hermes side) or in `data/chat/*`, which this brief does not allow me to edit, and I will not show a made-up number (tool count ≠ iteration).
Decision for the PM: if you want a number right after opening, it needs a Hermes field or replaying `session.events.since` for the running turn in `ChatFeed`.

**Test (characterization, passes on current code; no RED because there is no failing behaviour).** `ui/chat/StatusStepTest`: replaying `f-busy-client1.jsonl` gives
`Running` with step 1 while the first tool runs (`:21`) and step 2 after (`:31`); a chat built from a `running` snapshot gives `Running` with `step == null`.

## Gate

`cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug`: exit 0, BUILD SUCCESSFUL in 13m 3s (lint, all unit tests incl. the 11 new and 3 StatusStepTest, assembleDebug).

## Files

Changed: `ui/sessions/{SessionRows,HomeStatus,HomeBlocks,SessionsViewModel}.kt`, `docs/design.md` (one sentence).
Tests: new `ui/sessions/LiveNowQ176Test.kt`, new `ui/chat/StatusStepTest.kt`; updated `SessionRowsTest.kt`, `HomeListTest.kt`.
Report: this file. `docs/redesign-v3/runs/RD6b/pre-tree.txt` is the PM's and untouched.

## Deviations

- Base commit is `7a22044`, not `ec277d5`.
- R1 and R2: no code change (not regressions; R2's real gap is outside the files I may edit). R2's test passes before and after.
- RED copy needed a stub `inLiveNow` (the new function does not exist in the old tree); the old behaviour equals "always true".
- An idle live chat older than every loaded History row is shown at the end of the loaded History (before "Load more"), so it is never hidden.
