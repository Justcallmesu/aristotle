# RD5 — Chat restyle (v3, option B)

Read `docs/redesign-v3/runs/common-rd4-rd5.md` first (shared rules, file ownership, test rules). Then design.md §5 "Chat (v3, Q173)",
"Chat transcript", "Tool card", "Composer", "Approval dock", "Sheet prompts", "Clarify sheet", "Behaviours kept in v3", and §3/§4
tokens. Spec rows Q41 (order), Q173, Q174 (6) approval dock and (7) model under the title, P1, P2, P8.

## Goal
Chat = top bar (filled back `SquareIconButton`, `chatTitle`, second line = profile · model · effort as a button that opens today's
model sheet) + transcript (rhythm unchanged; notification card becomes a quiet line) + a **dock** of `Block`s at the bottom, 6 dp apart,
gutter 8: approval dock (while an approval waits), status stack (first line = live state, then Subagents / Background), composer.

## Files you may edit / create
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/*` and new files there; tests under
`android/app/src/test/.../ui/chat/`. Report: `docs/redesign-v3/runs/RD5/build-report.md`. `ComposerShape` in `ui/theme/Shape.kt`
loses its last user here: do not edit `Shape.kt`; report it so the PM removes it.

## Acceptance
1. Approval dock: content order and buttons exactly as design.md "Approval dock" (Q41 order: Deny + Allow once 48 dp equal width,
   then For this session / Always allow with Always's second step); not dismissible; disappears when the prompt settles; withdrawn →
   "Answered elsewhere" behaviour and `already_resolved` snackbar exactly as the sheet does today (reuse `PromptSheet` /
   `PromptSheetState` logic; move, do not fork it). Only choices present in `choices` show. Countdown `tnum`.
2. Clarify / sudo / secret / on-PC prompts keep the `ModalBottomSheet` and its waiting chip (12 dp, P2) as today; the approval no
   longer opens a sheet or a chip.
3. Which dock blocks show is a pure function of chat state (approval pending? live work? subagents/background?) with tests.
4. Status stack: a `Block`; first line "Running · step N" (`tertiary`, spinner, See all) while a turn runs; the top-bar subtitle no
   longer carries the status. Background Stop still opens the confirm dialog with its arm delay (Q77).
5. Composer: one `Block`; field on `onBlock`; attach ghost square; Send `primary` square / Stop; busy row Stop · Queue (tonal) · Steer
   (filled) + hint; queued prompt as a `shapes.medium` `onBlock` row; Steer off while a prompt waits; Queue/Steer only with text;
   Stop never confirms (Q69); disconnected state as today. The model chip is gone from the composer.
6. Top bar model line: same sheet, same `composer_model_chip` content description as the chip had.
7. Transcript: user bubble `secondaryContainer` `shapes.large`; opened step list in a `Block` with `shapes.medium`; code blocks keep
   Copy; the subagent notification card's `Surface` goes (icon + quiet line). Chat rhythm 4/12/20 unchanged.
8. Secure-window flags, secret masking and message long-press actions unchanged.
9. Text size 1.15 / font scale 1.3: the dock scrolls or wraps, never clips the approval buttons; a long command scrolls inside its
   block (max 5 lines).

## Stop and ask (in the report) if
- moving the approval out of the sheet would change any `PromptSheetState` transition (answer, withdraw, timeout, resolved elsewhere);
- the dock plus keyboard cannot keep the composer field visible on a 393 × 873 dp screen with an approval pending.
