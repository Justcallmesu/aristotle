# RD5b + RD4b focused re-review (deep, read-only)

I reviewed `8658c4d` (RD5b, Chat) and `5ff39f9` (RD4b, Home) via `git show` and `git diff 52cbb69 5ff39f9`. I did not use the working tree. I ran no Gradle and checked nothing on a device. Everything below is from reading the code; geometry claims are worked out by hand.

I read:
- the RD45 report;
- the RD5b and RD4b briefs and build reports;
- design.md §5 "Approval dock" and spec P12 as amended at `5ff39f9`;
- `PromptSheetState.kt` and `ChatViewModel` (`openSheet`, `hideSheet`, `choose`, `afterCheck`, `onResume`), which are unchanged.

Line numbers are at `5ff39f9`.

## Verdicts

| Ticket | Verdict | Why |
|---|---|---|
| RD5b Chat | **CHANGES-REQUIRED (one narrow MAJOR)** | BLOCKER-1 is closed for every window, and the step machine has no loop and no lost approval. MAJOR-1 and MAJOR-2 are fixed. New MAJOR-A: the armed dock moves under the finger when the user taps the status stack or opens a subagent page, and its arm time is not restarted. This is the same accident class as BLOCKER-1. It is older than RD5b (RD5 had it; RD45 missed it). |
| RD4b Home | **APPROVE** | There is one sheet host. The coalesced read is bounded and checks the profile. The waiting set is cleared when the link drops. The tests prove what their titles say. |

## Real findings (BLOCKER / MAJOR)

### MAJOR-A (RD5, still in RD5b): the armed approval moves under the finger without re-arming

Where:
- `ChatScreen.kt:327` (`host`), `:391-412` (`DockArea`: approval above the stack, bottom-anchored), `:440-452` (the approval drawn over the subagent page, `BottomCenter`);
- `StatusStack.kt:127-129` and `:139` (section headers fold their rows, animated);
- `PromptSheetState.kt:73-80`: `track` keeps `Shown.at` while the prompt key is the same.

Nothing restarts the 600 ms arm when the dock moves. Only the key, the `confirming` step, `open` / `hide`, or `onResume` do. The dock is no longer modal, and v3 puts tappable controls directly under it, so two tap-driven moves can put an armed button where the finger just was.

**Path 1: collapse a stack section.** The DockArea is bottom-anchored, and the approval sits on top of the stack. When the user taps "N Subagents" (or "N Background") to collapse it, the stack shrinks by 56 dp per row. The approval slides down by the same amount, so its bottom row moves to where the header was:
- "For this session" / "Always allow" if those are offered;
- otherwise Deny / Allow once.

With one row and no live line, or with two or more rows, the shift (56·n dp) is larger than the header's distance from the top of the stack. The second tap of a double tap then lands on the approval. That is "Allow once", "Deny" or "For this session" answered by accident. The collapse is animated, and with reduced motion it is instant.

**Path 2: open a subagent from the stack.** Tapping a Subagents row opens the page, and the approval is redrawn at the screen bottom over it. At default sizes, the moved block's Deny / Allow row is about 120–168 dp above the bottom when "later" choices are offered. The last Subagents row starts about 170 dp up (composer about 160 dp plus the 6 dp gap). The margin is only a few dp. At font scale ≥ 1.3, the "Always" note wraps and the buttons rise into the row's band.

This is a natural flow: "what is the child doing that needs approval?" A double tap then answers the approval. I reasoned this out; I did not measure it on a device. Opening a subagent from a transcript delegate row is safe, because the moved block always sits below that row.

**Why MAJOR and not deferrable.** It is an approval answerable by accident, the harm BLOCKER-1 was raised for, by the same double-tap mechanism. v2 could not do this: its modal sheet sat over the stack. It is not BLOCKER, because it needs a quick second tap on specific stack controls.

**Fix** (small; existing `hide()` / `openSheet()` only, no new timer, no `PromptSheetState` transition change). When the docked approval's on-screen position changes while it is current and open, restart its arm with `actions.hide()` then `onOpenSheet()`:
1. `track` nulls `shown`, then sets a fresh `Shown(now)`.
2. Detect the move with `ChatDock.host` changes, plus the dock's window-y from `onGloballyPositioned` changing by more than the touch slop.
3. Put the decision in `ChatDock` (for example `step(..., moved = …)` → `DockMove.Rearm`) and add a pure test plus a source pin.

Re-arming on any move is acceptable; it is what T12's "rises under the finger" asked for. It also covers stack rows appearing or vanishing (a subagent ends, the live line goes) and the keyboard folding the stack. Note that `hideSheet` clears `confirmAlways`, so a move during "Always allow" drops back to step one. That is the safe side, as with covering windows.

## Checked and fine (focus items)

### 1. BLOCKER-1 is closed

**Window list.** Grepping `ui/chat` for `ModalBottomSheet(`, `AlertDialog(`, `Dialog(`, `Popup(`, `DropdownMenu(`, `startActivity` and the launchers finds exactly the seven inputs to `ChatDock.covered`:
- model sheet;
- model-confirm dialog;
- message long-press sheet;
- select-text dialog;
- Stop-process dialog;
- the prompt sheet (`sheetShows`, including a withdrawn clarify over a current approval);
- the attach `DropdownMenu`.

The slash menu is inline in the composer block and lies below the dock, so it is not a window over it. The secret field's text-selection toolbar is a small floating bar. The subagent page is not a window (see MAJOR-A for its relocation). Pickers, the share chooser and link activities pause the activity, and `onResume` restarts the arm (D38).

**AttachButton.** It reports the menu through `DisposableEffect(open)` with `onDispose → false`. The flag cannot stick when the composer leaves composition (reload, offline).

**Whole time covered, including the first frame.** The cover flag is computed in the same composition that first composes the window. The window (a dialog or focusable popup) owns input from then on. `Hide` runs one effect later; `track` then sets `shown = null`, and the VM's `armed()` refuses. While covered, the step is `None` (approval branch: `covered && !open`), so the approval never re-arms under a window.

An approval that arrives under a window:
1. `onChat` sets `open = true` and `Shown(now)`.
2. `Hide` follows in about a frame and nulls it.
3. A raise only follows uncovering, so the stale `Shown` never survives.

**Re-arm from zero.** In the frame the last window closes, `open` is still false, so the buttons are off. Then `Raise` → `openSheet` → `track` makes a fresh `Shown(now)`. Two windows (sheet, then confirm dialog) are ORed, so the arm starts after the last one closes.

**Closing taps cannot reach the dock.** A scrim tap or item tap is delivered to the window that received the down event. After the window goes, the dock is unarmed for 600 ms. The `ChatDockRd5bTest` VM test drives this on the real `ChatViewModel` and `PromptSheetLogic`: taps at +0 and +599 ms are dropped, and the tap at +600 ms is sent.

### 2. `ChatDock.step`

**No loop.** `Hide` needs `covered`; `Raise` needs `!covered`. Raising cannot create a cover: with an approval current, `sheetShows` depends only on `withdrawn`. A non-approval restore raise, once open, goes to `None` and resets memory.

**No lost approval.** For a current approval that is not covered and `!open`, the move is always `Raise`, whatever the memory holds. Every `open = true` state maps to `None`, so the key changes and the effect fires again.

Cases I traced:
- two windows closing in either order;
- the approval arriving under a window;
- a withdrawn clarify over the approval (hidden until `closeWithdrawn`, then raised);
- the approval withdrawn while hidden: it vanishes, because `withdrawn` requires `open` — see NIT-3;
- reload (`!loaded` → `None`; the dock is not drawn);
- rotation (memory saved; model sheet in the VM; `sheetFor` / `selecting` reset, then raise);
- process death (`seen` empty → `onChat` reopens).

**MINOR-3.** A sheet the user lowered stays lowered after the raised approval leaves. A fresh prompt still raises the sheets.

**"Always allow".** `hideSheet` clears `confirmAlways`. `afterCheck` re-checks `open` after the app-lock prompt.

### 3. MAJOR-1 is fixed

`ComposerLogic.key` uses `sheetShows`. While an approval is docked, the composer is `Busy` with `blocked`:
- Stop is on;
- Queue is on (`busy && hasContent`);
- `/` commands run (`sendEnabled` allows a command in Busy);
- Steer is off (`!blocked`), and a message Send is off (`Idle && !blocked`).

The hints are true in this state. Hiding or raising for a cover does not change the composer key, so the composer does not re-arm on every cover. The approval's arrival and departure change `blocked`, so the composer re-arms then (safe). The changed `aClosingPromptSheetArmsTheComposerAgain` (approval → clarify) is correct: the dock block leaving does not move the composer.

### 4. MAJOR-2 is fixed

The whole title + model `Column` is one `clickable(Role.Button)` with `heightIn(min = 48.dp)`. The P14 description sits on the column. The title is its own merging `heading()` node. The `Row` has no clickable left.

### 5. RD4b

**One sheet host.** `HomePcSwitcher` wraps the whole content view, with one `sheetOpen` and one `FocusRequester`. The chip line and the PC block never show together (`chipLine = stocks || page != null`; the block needs `page == null && !stocks`), so the shared requester is never attached twice. A list ↔ error-page flip keeps the sheet, and focus returns to whichever control is composed.

**Coalesced read.** It runs on `viewModelScope` (Main), so there is no race on `waitingReadAgain`. Each extra loop needs a new listing during a read that ends within 5 s at most, so it cannot spin.

It cannot run for a stale profile:
- `applyProfile` cancels the read and clears the flag;
- every iteration re-checks the profile;
- `HomeApproval.read` lets cancellation pass.

**Offline clear.** Leaving `Online` cancels the read, clears the flag, clears `waiting` and rebuilds.

### 6. Tests

New titles match what the tests assert. Examples: the `CompletableDeferred` list-first test, the `suspendCoroutine` profile-drop test, the real 5 s timeout test, the per-window cover tests, and the step and arm-restart tests.

The PM's M8, M9 and M10 being KILLED fits the assertions I read.

## Deferrable (MINOR / NIT): none blocks shipping once MAJOR-A is fixed

- **MINOR-1: predicted survivors** (not run):
  - (a) `rememberSaveable(stateSaver = dockMemorySaver)` → `remember` (`ChatScreen.kt:341`). No test pins it. After a rotation, a window-hidden approval's sheets would come back as user-lowered and be lowered again.
  - (b) `open -> DockStep(None, memory.copy(hidFor = null))` → `memory` (`ChatDock.kt:95`). Likely survives. The effect: once a restored approval is answered, the user's next Back on a sheet is undone once.
  - (c) `current == null -> DockMemory()` → `memory`: little effect.
- **MINOR-2:** `ChatRd5bSourceTest.everyWindowTheChatOpensFeedsTheCoverRule` pins a closed list. A window added to `ui/chat` later would not fail it. Add a count of window constructors in `ui/chat` (currently 3 `ModalBottomSheet(`, 2 `AlertDialog(`, 1 `Dialog(`, 1 `DropdownMenu(`) that must match the covered list.
- **NIT-1:** the attach cover is released at `open = false` while M3's `DropdownMenu` still animates out. The arm starts a few ms early, still 600 ms behind the window. Harmless.
- **NIT-2:** a fresh approval B arriving after a dock raise is not recorded in `DockMemory`. After B, the user-lowered sheet is lowered again, while v2 would have shown it. Arguably correct (the user lowered it).
- **NIT-3:** an approval settled elsewhere while a window hid it disappears without "Answered elsewhere" (`withdrawn` requires `open`). It can be visible meanwhile under the attach menu or a partial sheet.
- **NIT-4 (RD4b):** `waitingReadAgain = false` in `onLink` is redundant (the loop resets it). `HomeV3SourceTest` counts `var sheetOpen` across all of `ui/`, which is brittle if another feature uses the name.
- **F1–F3** as deferred in `tickets.md`: I agree.
