# RD4 + RD5 review (deep, read-only)

Repo /home/justcallmesu/project/personal/Aristotle. Review **commits `aeae18e` (RD4 Home) and `28916a3` (RD5 Chat)** via `git show`
/ `git show <sha>:<path>`, not the working tree: a fix-round builder (RD3b) is editing shared components, `Composer.kt` Send/Stop,
`HomeBar.kt`, `StocksHome.kt` and strings right now. Read: `docs/redesign-v3/runs/RD4/build-brief.md` + `build-report.md`,
`docs/redesign-v3/runs/RD5/build-brief.md` + `build-report.md`, `docs/redesign-v3/runs/common-rd4-rd5.md`, `docs/design.md` §5
(Home v3, Chat v3, Approval dock, Composer, "Behaviours kept in v3"), `docs/redesign-v3/spec.md` (Q173–Q175, P1–P16).

Already decided (do not re-open): P11 keep limits reset lines, P12 approval auto-raise, P13 link line in the stack, P15 Stocks bar
fix and P16 Send/Stop on the shared button are in RD3b. PM gate GREEN; PM mutants M3 (Home approval line off) KILLED by
HomeStatusTest, M4 (approval not docked) and M5 (withdrawn approval shown in the sheet) KILLED by ChatDockTest. Hunt elsewhere.

## Highest stakes: behaviour first, look second
1. **Approval** (RD5): compare the v2 sheet path (`git show 4dc778d:android/.../ui/chat/PromptSheet.kt`, `PromptSheetState.kt`,
   `ChatScreen.kt`) with the dock: arming delay, Q41 order, Always's second step, only `choices` present, withdrawn "Answered
   elsewhere", `already_resolved` snackbar, timeout, busy/double-tap guard, answerable rules, not dismissible, P12 auto-raise (can it
   loop, steal focus from a clarify sheet the user is typing in, or raise on every recomposition?), the approval drawn over the
   subagent page. Anything that lets an approval be answered twice, answered without the arm delay, or sit unreachable = BLOCKER.
2. **Composer** (RD5): Stop never confirms; Steer off while a prompt waits; Queue/Steer only with text; disconnected; queued rows;
   attachments; secret masking; secure-window flags; long-press message actions.
3. **Home data** (RD4): `session.active_list` read — when it runs (every refresh? offline? per profile switch? PC switch race: a late
   answer for PC A marking rows on PC B), id matching, failure silence (P10), no new poll loop; stale-list rules.
4. **Home behaviour** (RD4): PC name button = old chip's a11y contract and sheet focus rules (`HomePcSwitcher` refactor of `PcChip.kt`:
   did error pages / Stocks lose anything?), New chat enabled rule and "Creating…", mode switch remembered per PC (Q162), Scheduled /
   More / Running badge, search mode, pull-to-refresh, paging, long-press, error pages keeping the head.
5. Then fidelity to design.md v3 (tokens, order, no dividers), large text (1.15 / 1.3), and code shape (file size, duplication,
   dead code left from v2, comments).
6. Existing tests the builders changed: does each still test what its title says?

READ-ONLY: no edits, no commits, no Gradle (memory is tight; one builder is running Gradle). Do not edit skills/memory/config.
Shell: one simple command per call; no `bash -c`, heredocs, `{ ...; }`, nested `$(...)`.
Write `docs/redesign-v3/runs/RD45/review-report.md` (the only file you may write): verdict per ticket (APPROVE /
APPROVE-WITH-FINDINGS / CHANGES-REQUIRED), findings BLOCKER / MAJOR / MINOR / NIT with `file:line` at the commit and a concrete fix,
and mutants you predict would survive.
