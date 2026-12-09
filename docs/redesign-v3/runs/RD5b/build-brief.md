# RD5b — fix round for RD5 (Chat), from the RD45 review

Repo /home/justcallmesu/project/personal/Aristotle, base = the RD3b commit (PM gives the sha in your context). Read: `PROJECT.md`,
`docs/redesign-v3/runs/RD45/review-report.md` (findings + predicted surviving mutants), `docs/redesign-v3/runs/RD5/build-report.md`,
`docs/design.md` §5 Chat v3 / Approval dock / Composer / "Behaviours kept in v3", `docs/redesign-v3/spec.md` P12, P13.
A parallel builder (RD4b) edits `ui/sessions/` and `ui/pcs/` only; never touch those.

## Fix (all required)
1. **BLOCKER-1 — approval armed under another window.** While any window covers the chat (model sheet, model-confirm dialog,
   message long-press sheet, select-text screen, Stop-process dialog, a clarify/secret sheet), the approval dock must not be armed
   and its buttons must not accept taps. When the last covering window closes, the dock re-arms from zero (the existing 600 ms arm
   via `PromptSheetState` — reuse `hide()` / `openSheet()` or the existing arm reset; do not add a second timer and do not change
   `PromptSheetState` transitions). The P12 raise happens only when nothing covers the chat. Put "is the chat covered" in one pure
   function fed by every window flag, with a test per window; plus a test that a covered → uncovered transition restarts the arm.
2. **MAJOR-1 — composer dead while an approval is docked.** The composer counts as covered only while a modal *sheet* shows
   (`ChatDock.sheetShows`), not while the dock shows: Stop, Queue and `/` commands work during an approval wait; Send and Steer stay
   off while a prompt waits (as today). The hint text must be true in that state. Tests on the pure rule.
3. **MAJOR-2 — model line touch target.** The title + model column is one button with ≥ 48 dp touch height opening the model sheet,
   keeping the P14 description. Test (source or pure) that the target is the column.
4. **MINOR-2** — the dock never squeezes the status stack to 0 dp: at large text with the keyboard up, the approval block scrolls
   within a capped height so the stack's first row (with Background Stop) stays visible. State how you verified.
5. **MINOR-3** — after a raised approval is answered, a clarify/secret sheet the user had lowered stays lowered.
6. **MINOR-1 + predicted survivors** 1–6 in the review report (approval overlay on the subagent page, raise effect, `busy ||
   !armed`, `confirming`, Deny-offered check, waiting chip for approvals): add tests that kill each; extract pure functions where
   the logic lives in composables.
7. NITs in `ui/chat/`: `ApprovalDock` empty-block case, "Answered elsewhere" timer restarting when the subagent page opens/closes,
   leftover names `SubtitleLead` / `ChatSubtitle` / `chipLabel` (rename only if the change stays inside `ui/chat/` and its tests).

## Files you may edit
`android/app/src/main/java/io/github/justcallmesu/aristotle/ui/chat/*`, tests under `android/app/src/test/.../ui/chat/`, report
`docs/redesign-v3/runs/RD5b/build-report.md`. Not `PromptSheetState` transitions (you may add a pure read helper next to it).
No strings, theme, components or docs; if one is needed, stop that item and list it.

## Rules
- New tests RED first in a scratch copy of `android/` (old file via `git show <base>:<path> > <scratch path>`), never via git in the tree.
- Run only `--tests 'io.github.justcallmesu.aristotle.ui.chat.*'` while iterating; at the end `lintDebug assembleDebug` once. The PM
  runs the full gate. Process wait, never long sleeps. Lint clean on new files.
- Never `git checkout/restore/stash/reset`, no commits/pushes. Kill only PIDs you started. No installs.
- Shell: one simple command per call or a script file run with plain bash; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
- Do not edit skills, memory or agent config. Load `antislop-code`.
- Stop and report if BLOCKER-1 cannot be fixed without changing a `PromptSheetState` transition.

## Report
Per item: change, test names, RED evidence; the covering-window list you found (grep every window the chat screen can show) and
how each feeds the cover rule; gate result; deviations.
