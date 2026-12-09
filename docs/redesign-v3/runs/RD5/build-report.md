# RD5 — Chat restyle (v3, option B): build report

Status: **built, own tests GREEN, lint + assemble GREEN** (run in a scratch mirror, see "Gradle"). No commit. Base `4dc778d`.
Snapshots: `pre/` (8 main files + 1 test as they were); diff of my files only: `RD5.diff` (13 files). RED evidence: `red/`.

## Files
Changed (all under `android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/`):
- `ChatScreen.kt`: top bar (filled back `SquareIconButton`, `chatTitle`, model line `ModelLine` = profile mark · profile · model · effort ▾,
  `bodySmall`, one clickable row → `models::open`, content description `composer_model_chip`); v2 `Subtitle`/`LeadIcon`/`linkLabel` removed;
  dock wiring (approval dock, status stack, composer), raise effect, sheet gating, approval overlay over the subagent page.
- `PromptSheet.kt`: approval branch moved out (`ApprovalBody` gone; `if (shown is Prompt.Approval) return`); shared helpers made
  `internal` and parametrised for the dock: `promptBusy`, `promptArmed` (the exact v2 busy/armed expressions, lifted, not changed),
  `Headline(docked)` (`blockTitle`), `CommandBlock(docked)` (`shapes.small`, max 5 lines then both-way scroll), `Countdown(compact)` (tnum),
  `AlwaysConfirm`, `Withdrawn(docked)` (same 3 s auto-close and Close; docked title is a polite live region).
- `Composer.kt`: one `Block` (gutter 8, inner 12), field on `onBlock` (`shapes.medium`), attach ghost square, Send/Stop/Queue/Steer
  unchanged in logic, queued rows `shapes.medium` `onBlock`, waiting chip only for sheet prompts (`waitingChip`), model chip removed.
- `ComposerState.kt`: `showsModelChip` removed; `chipLabel` kept (now the top bar's label), KDoc updated.
- `StatusStack.kt`: one `Block`; new first line `LiveLineRow` ("Running · step N" `tertiary` + 14 dp spinner + See all, or the link state
  with cloud-off when offline); See all on the first line shown; Subagents / Background rows, folds, IME fold, 40 % cap and Stop → dialog unchanged.
- `ChatItems.kt`: opened step list `Surface(shapes.medium, AristotleSurfaces.block)`; notification card's `Surface` gone (icon + one
  `bodySmall` `onSurfaceVariant` line, still taps open the mono text); fold header ripple clipped `shapes.small`.
- `AttachmentViews.kt`: attach button = `SquareIconButton(filled = false)` (menu unchanged).
- `ChatText.kt`: KDoc of `SubtitleLead` / `ChatSubtitle` only (logic unchanged).

New:
- `ui/chat/ChatDock.kt`: pure dock logic (`ChatDock.of/docked/sheetShows/raise/waitingChip/linkDown/liveLine/seeAll`, `Dock`, `LiveLine`, `SeeAllPlace`).
- `ui/chat/ApprovalDock.kt`: the approval dock (`ApprovalDock`, `ApprovalContent`, `NeedsApproval`, `DenyAllowRow`, `LaterChoices`).
- tests `ui/chat/ChatDockTest.kt`, `ui/chat/ChatV3LayoutTest.kt`.

Not touched: `ChatViewModel.kt`, `PromptSheetState.kt`, strings, theme, components, RD4 paths.

## Tests added
`ChatDockTest` (9): `anApprovalIsDockedAndNeverSheeted`, `otherPromptsKeepTheSheetAndTheWaitingChip`, `aWithdrawnPromptStaysWhereItWasShown`,
`theDockRaisesALoweredApprovalOnly`, `theDockFollowsThePromptStateWithoutChangingIt` (drives the real `PromptSheetLogic.onChat`: raise,
answered here → gone, settled elsewhere → "Answered elsewhere" in the dock, closed → gone), `theFirstLineIsTheLinkOrTheRunningTurn`,
`theStackShowsWhileThereIsSomethingToSay`, `theLinkLineShowsForEveryLinkThatIsNotPlainOnline`, `seeAllSitsOnTheFirstLineShown`.

`ChatV3LayoutTest` (8, source scans): `theApprovalLeftTheSheetForTheDock`, `theApprovalDockFollowsQ41sOrderOnABlock` (order 1–6, Deny
before Allow once, both `LargeButtonShape` + `weight(1f).defaultMinSize(Sizes.largeButton)`, Session before Always + note),
`theDockedCommandIsSmallAndScrollsAfterFiveLines`, `theTopBarCarriesTheModelAndNotTheStatus`, `theComposerIsOneBlockWithoutTheModelChip`,
`theStatusStackIsABlockLedByTheLiveLine`, `theTranscriptLosesItsCards`, `noDividersInTheChatsBlocks`.

RED first (scratch tree = `git archive 4dc778d` + the new test, never in the shared tree): `ChatV3LayoutTest` 8/8 failed
(`red/TEST-…ChatV3LayoutTest.xml`; 2 by `FileNotFoundException` for `ApprovalDock.kt`, 6 by assertion); `ChatDockTest` failed to compile
(`Unresolved reference 'ChatDock'`, the logic did not exist). GREEN: all 25 `ui.chat` classes (ChatDockTest 9/9, ChatV3LayoutTest 8/8),
plus `ui.theme.*` (TouchTargetTest, V3ThemeTokensTest, TypeScaleTest), `ui.components.*`, `IcuRegexGuardTest`; 0 failures.

## Existing tests changed
- `ComposerTr4Test.chipHidesWhenTheRowIsFull` (asserted `showsModelChip` true for Send/Stop, false for StopQueueSteer/StopSend) → **removed**,
  with `showsModelChip`. Superseded by design.md §5 Chat "The model chip leaves the composer (v3)" and §5 Composer "The model is not here
  (top bar)". Replacement assertion: `ChatV3LayoutTest.theComposerIsOneBlockWithoutTheModelChip` (no `ModelChip`, no `showsModelChip`).
  Class KDoc line updated. No behaviour test changed; `ChatSubtitleTest`, `TrMinorsTest` (chip label + waitingFor), `StatusStackLogicTest`,
  `PromptSheetLogicTest`, all `ChatViewModel*Test` pass unchanged.

## Acceptance
1. Approval dock: content in design.md order (needs-approval line with countdown at the end → `blockTitle` → command (small, ≤5 lines,
   scrolls) → reason → Deny | Allow once 48 dp equal → For this session / Always allow + note; Always's confirm step in place, Deny/Allow
   hidden during it as in the sheet). Only offered choices. Not dismissible (no swipe, no close; Back leaves the chat as for any screen
   content). Gone when the prompt settles (`sheet.current` skips answered keys at once). Withdrawn → "Answered elsewhere", dimmed command,
   only Close, auto-close 3 s via the same `Withdrawn`; `already_resolved` snackbar unchanged (same `sheet.message` path).
2. Clarify / sudo / secret / on-PC: same `ModalBottomSheet`; waiting chip (`shapes.small`, 12 dp) only for them (`ChatDock.waitingChip`).
3. `ChatDock.of` decides the blocks; tests above.
4. Status stack first line while live and running; top-bar subtitle no longer carries status. Background Stop still `askStop` → dialog with arm delay.
5. Composer per design; Send/Stop/Queue/Steer enablement code unchanged (`ComposerLogic`, `TrailingActions` untouched in logic).
6. Same `ModelSheet` via `models::open`; content description `composer_model_chip` with the same `chipLabel` text.
7. Bubble unchanged (`secondaryContainer`, `large`); step list `shapes.medium` block; code Copy untouched (`ChatMarkdown.kt` not edited);
   notification card surface gone. Rhythm 4/12/20 unchanged (`ChatRhythm` untouched).
8. Secure flags (secret sheet `SecureOn`, `SecureWhileShown`), secret masking, long-press actions: untouched code paths.
9. Approval block scrolls inside (`verticalScroll`), header and text-button rows are `FlowRow`s (wrap at 1.3), command capped at 5 lines.

## Safety notes (approval path)
- `PromptSheetState`, `PromptSheetLogic`, `ChatViewModel` are byte-identical to `4dc778d`. Arming (`shown`/`armed`, 600 ms), sending,
  `answered`, withdrawal, timeout, reconnect and the app-lock check run exactly as before; the dock reads the same state the sheet read.
- `ComposerMode.Covered` still comes from `sheet.visible(chat)`, so the composer is "covered" while the approval is docked, exactly as
  while the approval sheet was up (Send and Stop off behind it; Steer off while a prompt waits).
- **Raise** (`ChatDock.raise`): v2 could leave an approval lowered (Back on an earlier clarify sheet, then that clarify settles) and
  showed the chip. The dock has no chip and cannot be lowered, so when the current prompt is an approval and `open` is false the screen
  calls the existing `openSheet()` (the chip's own action). No transition function changed; this only fires the existing one in a state
  v2 left to a chip tap. Without it the dock's buttons would never arm in that state. Flagging it for review.
- **Subagent page**: v2's approval sheet was a window above the subagent page; the dock lives in the chat, which that page covers. While
  the page is open the same `ApprovalDock` is drawn over the page's bottom (inset, scrollable) so an approval never hides.

## Deviations
- Status stack first line also shows the link state (Offline / Reconnecting / Connecting / Hermes not running…) when the link is not plain
  online. design.md says the old subtitle's status moves to the stack's first line, and the subtitle carried the link state; without it
  the chat would no longer name its link. This shows the stack while offline even with no live work ("only while there is live work").
  While a prompt waits the first line is empty (the dock / chip says it), matching v2's subtitle priority (waiting > running).
- Step list "a `Block` with `shapes.medium`": `Block` takes no shape, so it is `Surface(shape = shapes.medium, color = AristotleSurfaces.block)`.
- Model line: design says `bodySmall`; the board shows mono. Used `bodySmall` (design.md wins).
- Live line uses `labelLarge` (the section headers' style) in `tertiary`, not v2's 12 sp `liveStatusSmall`.

## For the PM (shared files I may not edit)
- `ui/theme/Shape.kt`: `ComposerShape` has no user left; remove it (and its design.md row is already struck).
- `strings.xml` (+ `values-in`): `composer_waiting_chip` ("Waiting for your approval") and `chat_needs_answer` are now unused (lint
  `UnusedResources`); remove both locales. No new strings needed.
- Optional component change: `Block(shape = …)` parameter would let the step list use `Block` literally.

## Open questions
1. Raise behaviour above: OK as the v3 rule (an approval is always up and arming), or should the dock show disabled buttons until a tap?
2. TalkBack: the model line is one node read as "Model and reasoning: claude-opus-5-5 · Medium" (spec'd label); the profile name in that
   line is no longer spoken (v2's subtitle spoke it). Add the profile to the description (needs a string) or leave?
3. Link line in the status stack while offline (deviation 1): keep, or drop it and accept that the chat no longer names its link state?

## Stop-and-ask checks
- No `PromptSheetState` transition changed (see Safety notes).
- 393 × 873 dp, approval pending, keyboard up (~330 dp): the composer is an unweighted child measured before the weighted dock area, so its
  field always keeps its room (~170 dp block); the approval block gets what is left (~270 dp at 1.0) and scrolls inside, so nothing clips.
  Not verified on a device or emulator (no instrumented tests in this project).

## Gradle
- A concurrent in-tree build (RD4's daemon) broke my first in-tree run at `compileDebugUnitTestKotlin` ("Could not pack tree … Could not
  get file mode", shared `app/build`). After that every run used a scratch mirror of the tree (`rsync android/` + `CHANGELOG.md` +
  `docs/quotes.json`, excluding `build/`), so RD4's build dir was never touched. Final run there:
  `testDebugUnitTest --tests 'ui.chat.*' 'ui.theme.*' 'ui.components.*' IcuRegexGuardTest lintDebug assembleDebug` → BUILD SUCCESSFUL.
  Lint on my files: no new issue (the only `ui/chat` hit is the pre-existing `AutoboxingStateCreation` hint at `Composer.kt` `appliedEdit`).
- Tip: two builders in one tree should each build in their own mirror; the shared `app/build` cannot take two Gradle processes.
