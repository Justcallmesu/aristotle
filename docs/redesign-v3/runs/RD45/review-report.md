# RD4 + RD5 review report (deep, read-only)

Reviewed `aeae18e` (RD4 Home) and `28916a3` (RD5 Chat) via `git show` / `git diff 4dc778d <sha>`. I did not read the working tree. RD4 files are byte-identical between the two commits. No Gradle was run. I read: the RD4/RD5 build briefs and reports, `common-rd4-rd5.md`, design.md §3–§5 at `28916a3`, and spec Q173–Q175 / P1–P16. For the approval comparison I used v2 `PromptSheet.kt`, `PromptSheetState.kt` and `ChatScreen.kt` at `4dc778d`. `PromptSheetState.kt` and `ChatViewModel.kt` are unchanged.

## Verdicts

| Ticket | Verdict | Why |
|---|---|---|
| RD4 Home | **APPROVE-WITH-FINDINGS** | The data path is sound. One MAJOR: the Switch PC sheet is torn down on list ↔ error-page flips. |
| RD5 Chat | **CHANGES-REQUIRED** | BLOCKER-1: the approval can be answered without its on-screen arm time. MAJOR-1: Stop/Queue are dead while an approval is docked. MAJOR-2: the model line's touch target is about 18 dp. |

## Findings

### BLOCKER-1 (RD5): the docked approval arms while another window covers it
`ui/chat/ChatScreen.kt:366-368` (dock), `:402-408` (MessageActionSheet, SelectTextScreen), `:431-433` (ModelSheet, ModelConfirmDialog, StopProcessDialog); arming in `PromptSheetLogic.track` (unchanged).

**What happens.** The dock is drawn in the chat window. `PromptSheetLogic.track` starts the 600 ms arm clock as soon as `open && withdrawn == null`, whether or not the dock can be seen. These are separate windows that sit above it:
- the model sheet, which the top-bar line opens even while the approval waits;
- the long-press message sheet;
- the full-screen select-text dialog;
- the Stop-process dialog and the model-confirm dialog.

An approval that arrives, or is already docked, while one of these is up arms invisibly behind it. When the window goes away, the dock appears under the finger already armed.

**Concrete path.** `ChatModelControl.pickModel` closes the sheet on the first tap (`ModelControl.kt:115-117`). The second tap of a double tap, or a quick follow-up tap, lands on Allow once (bottom right, thumb zone) and is sent. The same happens after a tap on a message-sheet row.

**v2 did not have this.** The approval was a `ModalBottomSheet` window added later than these windows, so it sat on top of them. Its arm time measured time actually on screen (T12 MAJOR-1).

**Fix.**
1. In `ChatContentView`, compute `overlaid = state.model.open || state.model.confirm != null || sheetFor != null || selecting != null || state.background.confirm != null`.
2. While `overlaid && dock.approval != null && state.sheet.open`, call `actions.hide()`. This sets `open = false` and `shown = null`, so the approval is disarmed.
3. Gate the P12 raise on `!overlaid`. When the window closes, `openSheet()` then starts a fresh `Shown(at = now)` and the 600 ms arm.

This uses existing transitions only. Put the decision in `ChatDock` (for example `raise(current, open, overlaid)` and `lower(...)`) and add a test.

### MAJOR-1 (RD5): while an approval is docked, the visible composer is in `Covered` mode, so Stop, Queue and `/` Send are dead
`ui/chat/ComposerState.kt:90` (`sheet.visible(chat) -> ComposerMode.Covered`), `ui/chat/Composer.kt:285, 291, 294, 289/305, 326`.

**What happens.** `visible()` is true while the approval is docked (`open == true`). The mode is then `Covered`, which gives `busy = false`:
- Stop is shown but disabled for the whole wait (up to `timeout_s`);
- Queue is disabled;
- a slash command cannot run.

Meanwhile `BusyHint` still reads "Queue sends this after the turn" (`composer_blocked_hint`) next to a disabled Queue.

**Why this is a regression.** In v2 the composer sat under a modal. Back lowered the sheet to `open = false`, which gave `Busy` + `blocked`: Stop on, Queue on, Steer and Send off. v3 removes that path twice: the dock cannot be lowered, and P12 re-raises `open` at once. "Stop is always there while a turn runs" (Q69) is now false during every approval. design.md only says "the composer's Send is disabled behind it".

**Fix.** Make `Covered` mean "a modal prompt sheet is up": `ChatDock.sheetShows(current, withdrawn, open)` instead of `sheet.visible(chat)` in `ComposerLogic.key`. Keep `blocked = current != null`, so Send and Steer stay off. Add a `ComposerLogic` test: "an approval in the dock leaves Stop and Queue on, Steer and Send off".

PM call: this restores a v2-reachable state; it does not invent a new one.

### MAJOR-2 (RD5): the model line, the only way to the model sheet, has an ~18 dp touch target
`ui/chat/ChatScreen.kt:566-571`.

`Modifier.clip().clickable(role = Button)…heightIn(min = Sizes.chipIcon)` is a plain `clickable`, so it gets no `minimumInteractiveComponentSize`. The row is one `bodySmall` line, about 16–18 dp tall. v2's `AssistChip` had the 48 dp touch area (Q67, §4 Controls).

**Fix.** Make the whole title + model column one clickable `Role.Button` target. That column is already `heightIn(min = 48.dp)` at `:516`. Keep the title's `heading()` and move the `composer_model_chip` description to the column. Alternatively, put `minimumInteractiveComponentSize()` on the line, but that grows the bar.

### MAJOR-3 (RD4): the Switch PC sheet belongs to whichever control is composed, so a list ↔ error-page flip destroys an open sheet
`ui/sessions/SessionsScreen.kt:247` (`chipLine = stocksShown || page != null`), `:271-274` (PC block only when `page == null`), `:335` (`HomePcSwitcher` in `PcBlockHost`), `:455` (the chip's own `HomePcSwitcher`); state at `ui/pcs/PcChip.kt:96`.

**What happens.** Each control has its own `HomePcSwitcher` and its own `sheetOpen`. If the page changes while the sheet is up, the opening control leaves composition, the sheet disappears, and a different control (with a fresh state) appears. The page changes when:
- 4503 retries itself every 10 s;
- a `ListFailed` retry succeeds;
- Hermes stops while the user is on the list.

The user's tap on a PC row then lands on the list underneath: a History/Live row opens a chat, or New chat creates a session. Focus return is lost too. In v2 one head chip existed on every page, so the sheet survived (design.md §5 "sheet focus rules", brief item 4).

**Fix.** Hoist a single `HomePcSwitcher` into `SessionsContentView`, around the head and the list. Pass its `PcControl` to `HomeHead` (chip line) and to `PcBlockHost` (name button). Keep one `FocusRequester`; `runCatching` already covers a detached target.

### MINOR-1 (RD5): the safety wiring has no test
`ChatScreen.kt:327-329` (raise effect) and `:409-425` (approval drawn over the subagent page) are covered only by string scans (`ChatV3LayoutTest.kt:37`) or not at all. Both guard BLOCKER-class behaviour: an approval stuck unarmed, or hidden under the subagent page.

**Fix.** Move "where the dock is hosted" and "raise now?" into `ChatDock`, for example `host(child): DockHost.Chat | DockHost.OverSubagent`, and test them. Add a source rule that `SubagentPage(` is followed by `ApprovalDock(`.

### MINOR-2 (RD5): a tall approval can starve the status stack
`ChatScreen.kt:363-382`. The approval is the first unweighted child, so it is measured first against the whole area. At font scale 1.3 with a long reason and the keyboard up it takes all of it. The status stack then gets 0 dp, so Background Stop and Subagents are unreachable while the approval waits. Not worse than v2, whose modal covered them, but the dock was meant to fix that.

**Fix.** Cap the approval (for example `heightIn(max = ~60 %)` of the area via `layout`, as `StatusStack` does), or measure the stack first.

### MINOR-3 (RD5): the P12 raise also re-pops lowered sheet prompts
`ChatScreen.kt:327-329`. The raise sets the sheet-wide `open`. Sequence: the user lowers a clarify sheet; it settles elsewhere; an already-seen approval is raised and answered. Any later queued, already-seen clarify or secret sheet then pops up over the composer the user may be typing in. v2 left those behind the chip. No loop is possible: the keys are `(loaded, current?.key, open)`, and once `open` is true the effect stops firing. A clarify that is current is never raised over, so focus is not stolen mid-typing.

**Fix.** Accept and note under P12, or remember the pre-raise `open` and restore it when the raised approval leaves.

### MINOR-4 (RD4): an approval line from before a disconnect shows again on reconnect
`ui/sessions/SessionsViewModel.kt:111` and `:514`. `staleAt` turns null the moment the link is `Online` again, but `waiting` still holds the last read. So "Needs your approval" is shown again from data read before the drop, until the next listing plus read lands (or 5 s and a failure clears it).

**Fix.** In `onLink`, when leaving `Online`, set `waiting = emptySet()` and `rebuild()`.

### MINOR-5 (RD4): a test title claims more than the test proves
`HomeApprovalViewModelTest.kt:92` (`…AndTheListIsNotHeldBackByTheRead`). The fake `waitingSource` returns synchronously on `Dispatchers.Unconfined`, so the test cannot fail if the list waited for the read.

**Fix.** Suspend the fake on a `CompletableDeferred`. Assert that `items != null` and `waiting == false` while it is pending, then complete it and assert `waiting == true`.

### MINOR-6 (RD4): the read can be starved
`SessionsViewModel.kt:577-578`. Every listing cancels the read in flight. During a `sessions.changed` burst, if each gap is shorter than the `active_list` round-trip, no read ever lands and the approval line never appears.

**Fix.** Don't cancel a read for the same profile that is under way; let it finish and apply it.

### NITs
- `HomeStatus.kt:20` / `SessionsScreen.kt:331`: `newChatEnabled(listShown = …)` is always passed `true`. Drop the parameter, or pass `page == null` honestly.
- `ApprovalDock.kt:53-58`: a prompt that is neither withdrawn nor an approval draws an empty padded `Block`. Unreachable today; type the parameter so it cannot happen, or return early.
- `PromptSheet.kt:458-462` with the two `ApprovalDock` call sites (`ChatScreen.kt:367` and `:414`): opening or closing the subagent page restarts the withdrawn 3 s timer.
- `HomeBar.kt:34`: the KDoc starts a sentence in lower case ("the bar has no modes").
- `PcBlock.kt:58` uses `LocalLocale.current.platformLocale`, while `PlanLimitsRow.kt:53` uses `LocalConfiguration.current.locales[0]`. Pick one.
- `HomeBlocks.kt:64-67` duplicates `StatusStack.kt` `SeeAllButton` (same string pair).
- Leftover names: `SubtitleLead`, `ChatSubtitle`, `ComposerLogic.chipLabel`, and `composer_model_chip` now describe the status line and the top-bar line. Rename when wave 2 touches them. The unused strings `composer_waiting_chip` / `chat_needs_answer` were already reported by RD5.

## Checked and fine (no finding)
- **Approval.** Checked: Q41 order; only offered `choices`; Always → `confirmAlways` → re-armed `Shown(confirming = true)`, with Deny/Allow hidden during that step; withdrawn "Answered elsewhere" (dock) versus clarify (sheet) routing, including both mixed orders; the `already_resolved` snackbar on the same `sheet.message` path; the timeout via settle → withdrawn; the busy/double-tap guard (`promptBusy` plus the ViewModel's `sending != null` / `armed()`); `answerable`; no swipe or close.
- **Sheet / dock coexistence.** While the dock shows the approval behind a withdrawn clarify sheet, its buttons stay disarmed (`track` requires `withdrawn == null`).
- **Composer.** Checked: Stop never confirms; Steer is off while `blocked`; Queue and Steer need content; the disconnected hint and disabled field; queued rows; attachments; `SecretBody` / `SecureWhileShown` / `securePolicy` unchanged; the long-press host unchanged.
- **Home data.** `active_list` runs once per `Sessions` event of the listed profile (no new loop). It is cancelled on profile switch and when the link leaves Online, and a late answer is dropped by the profile check. The VM is scoped per PC (`RouteScope "sessions-${pcId}"`), so a late answer meant for PC A cannot mark PC B's rows. Id sets match exactly; stray ids are ignored; every failure, timeout included, reads as an empty set with no UI; the stale list hides approvals.
- **Home behaviour.** The name button keeps the chip's a11y node. New chat is disabled, not hidden, and shows "Creating…" with the same `newSession`. The mode is remembered per PC, and a tap on the active mode does nothing. More keeps Running with its badge. Also kept: search replacing the head, pull-to-refresh, paging, long-press on Live and History rows, error pages keeping the head and chip, the 38 % avatar offline, no dividers.

## Existing tests the builders changed
- `PcChipTest` (three tests), `PcSettingsUiTest.theBannerSitsUnder…`: each still tests what its title says against the v3 head. Dropping the profile-name term from the chip column is correct, because the chip line now spans under the whole head.
- `ComposerTr4Test.chipHidesWhenTheRowIsFull`: removed together with `showsModelChip`. Superseded by design.md; the replacement scan is in `ChatV3LayoutTest`.
- `SessionsViewModelTest` / `ProjectsViewModelTest`: fakes only; behaviour assertions unchanged.
- New-test titles that overclaim: MINOR-5 above. `ChatDockTest.theDockRaisesALoweredApprovalOnly` tests the pure function only, not the effect that calls it (MINOR-1).

## Mutants I predict would survive
RD5:
1. Delete the subagent-page overlay `dock.approval?.let { … ApprovalDock(…) }` (`ChatScreen.kt:412-424`). The approval hides under the subagent page.
2. Replace `onOpenSheet()` in the raise effect with `Unit`, or drop `feed.loaded &&` (`ChatScreen.kt:328`). The scan only looks for the `ChatDock.raise(` string.
3. In `ApprovalDock.kt:56`, change `promptBusy(..) || !promptArmed(..)` to `&&`. The buttons look live before arming; the ViewModel still drops the tap, so only the UI guard dies.
4. In `ApprovalDock.kt:57`, set `confirming = false`. The Always second step never shows, so Always can never be confirmed.
5. Remove the `if (ApprovalChoice.Deny in offers)` guard (`ApprovalDock.kt:111`). Deny then shows when it was not offered.
6. Change `if (online && waitingChip)` to `if (online)` (`Composer.kt:152`). The chip comes back for approvals.

RD4:
7. Drop `profile != state.value.profile ||` in `readWaiting` (`SessionsViewModel.kt:581`).
8. Drop `if (link !is LinkState.Online) waitingRead?.cancel()` (`:514`).
9. Remove `withTimeoutOrNull` in `HomeApproval.read` (`HomeApproval.kt:22`). No test covers a slow read.
10. Remove `waiting = emptySet()` in `applyProfile` (`:428`).
