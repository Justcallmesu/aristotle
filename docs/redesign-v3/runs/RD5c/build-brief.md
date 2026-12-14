# RD5c — approval re-arms when it moves (RD45b MAJOR-A, P17)

Repo /home/justcallmesu/project/personal/Aristotle, base `024aa38`. Read: `PROJECT.md`, `docs/redesign-v3/runs/RD45b/review-report.md`
(MAJOR-A, MINOR-1, MINOR-2), `docs/redesign-v3/runs/RD5b/build-report.md`, `docs/design.md` §5 "Approval dock", `docs/redesign-v3/spec.md`
P12, P17. Nobody else edits the tree.

## Problem (verified by PM)
`PromptSheetLogic.track` (`ui/chat/PromptSheetState.kt:73-80`) keeps the arm time while the prompt key and confirm step stay the same.
The approval block can move under the finger without a new arm: (1) collapsing/expanding a status-stack section ("N Subagents" /
"N Background" headers, `StatusStack.kt`) shifts it inside `DockArea` (`ChatScreen.kt`); (2) opening/closing a subagent page moves it
to the other host (`DockHost`). The second tap of a double tap can answer it.

## Fix
1. While an approval is waiting and open, any change of its host or of the dock layout that moves it (stack section expanded/collapsed,
   stack shown/hidden, subagent page opened/closed) re-arms it from zero, using only the existing `hide()` then `openSheet()` (as RD5b's
   cover rule does). No new timer, no `PromptSheetState` transition change. Decide it in a pure function in `ChatDock` (input: previous
   and current layout signature: host + stack sections' expanded state + stack visible; output: re-arm or not) and apply it in the same
   effect path RD5b uses (`ChatDock.step`), so the two rules cannot fight (no hide/raise loop).
   If you find a cleaner exact mechanism (e.g. re-arm on any measured position change of the block via `onGloballyPositioned`), you may
   use it instead, but it must not re-arm on every frame while scrolling the transcript or while the keyboard animates; say which and why.
2. RD45b MINOR-1: tests that kill (a) the dock memory not saved across rotation (`ChatScreen.kt` `rememberSaveable`/memory) and (b) the
   "hid it" marker not cleared (`ChatDock.kt` `hidFor`).
3. RD45b MINOR-2: the covered-window source test also counts every window-opening call in `ui/chat` (`ModalBottomSheet`, `AlertDialog`,
   `Dialog`, `DropdownMenu`, `Popup`, full-screen pages) and fails when one is not fed into `ChatDock.covered`.
4. Update `docs/design.md` §5 Approval dock with one sentence: the approval re-arms when it moves or changes host (P17).

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/*`, tests under `android/app/src/test/.../ui/chat/`, `docs/design.md`
(item 4 only), report `docs/redesign-v3/runs/RD5c/build-report.md`.

## Tests
Pure tests for the re-arm rule: section collapse → re-arm; subagent page open → re-arm; transcript scroll / no layout change → no
re-arm; re-arm combined with cover rule → no loop; a withdrawn approval is not re-raised. Show them RED first in a scratch copy of
`android/` (old files via `git show 024aa38:<path> > <scratch path>`), never via git in the tree.

## Rules
- Run `--tests 'io.github.justcallmesu.aristotle.ui.chat.*'` while iterating, then the full
  `cd android && ./gradlew --no-daemon --offline lintDebug testDebugUnitTest assembleDebug` once (process wait, no long sleep).
- Never `git checkout/restore/stash/reset`, no commits/pushes. Kill only PIDs you started. No installs.
- Shell: one simple command per call or a script file run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
- Do not edit skills, memory or agent config. Load `antislop-code`.
- Stop and report if the fix needs a `PromptSheetState` transition change.

## Report
Change, mechanism chosen and why, test names + RED evidence, own mutants, gate result, deviations.
